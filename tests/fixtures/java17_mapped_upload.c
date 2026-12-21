/* SPDX-License-Identifier: MIT */
#include <assert.h>
#define PS5_PROBE_MAPPED_UPLOAD
#include "../../client/ports/zink/legacy_buffer_upload.c"

static unsigned char input[262145], store[262144];
static int enabled, available, fail_map, fail_unmap, maps, unmaps, writes, phase;
static ptrdiff_t length;

void client_gpu_stage(const char *msg, int code) { (void)msg; (void)code; }

const char *SDL_GetHint(const char *name) {
    assert(!strcmp(name, "PS5_LEGACY_GUI_VERTEX_UPLOAD"));
    return enabled ? "1" : NULL;
}

static void driver(unsigned target, ptrdiff_t size, const void *data, unsigned usage) {
    if (data || usage != 0x88e8 || target != 0x8892) {
        assert(data == input);
        writes++;
        phase = 0;
    } else if (!size) {
        assert(!phase);
        phase = 1;
    } else {
        assert(phase == 1 && size <= (ptrdiff_t)sizeof(store));
        length = size;
        phase = 2;
    }
}

static void *map_store(unsigned target, ptrdiff_t offset, ptrdiff_t size, unsigned flags) {
    assert(phase == 2 && target == 0x8892 && offset == 0 && size == length && flags == 2);
    maps++;
    return fail_map ? NULL : store;
}

static unsigned char unmap_store(unsigned target) {
    assert(phase == 2 && target == 0x8892 && !memcmp(input, store, (size_t)length));
    phase = 0;
    unmaps++;
    return !fail_unmap;
}

static int flushes;
static void flush(void) { assert(!phase); flushes++; }

GlProc __real_clientgpu_ps5zink_get_proc_address(const char *name) {
    if (!strcmp(name, "glFlush")) return (GlProc)flush;
    if (!strcmp(name, "glMapBufferRange")) return available ? (GlProc)map_store : NULL;
    if (!strcmp(name, "glUnmapBuffer")) return available == 2 ? (GlProc)unmap_store : NULL;
    return (GlProc)driver;
}

int main(void) {
    const char *name = "glBufferData";
    available = 2;
    assert(__wrap_clientgpu_ps5zink_get_proc_address(name) == (GlProc)driver);
    enabled = 1;
    for (available = 0; available < 2; available++)
        assert(__wrap_clientgpu_ps5zink_get_proc_address(name) == (GlProc)driver);
    BufferDataProc upload = (BufferDataProc)__wrap_clientgpu_ps5zink_get_proc_address(name);
    for (int i = 0; i < 10; i++) {
        memset(input, i + 1, sizeof(input));
        upload(0x8892, 112, input, 0x88e8);
        upload(0x8892, sizeof(store), input, 0x88e8);
    }
    assert(!maps && !unmaps && writes == 20 && !phase && !flushes);
    unsigned int light = 0x00f000f0;
    memcpy(input + 24, &light, sizeof(light));
    upload(0x8892, 112, input, 0x88e8);
    assert(!maps && writes == 21 && !flushes);
    memcpy(input + 108, &light, sizeof(light));
    upload(0x8892, 112, input, 0x88e8);
    upload(0x8893, 112, input, 0x88e8);
    assert(maps == 1 && unmaps == 1 && writes == 22 && !flushes);
    upload(0x8892, 80, input, 0x88e8);
    upload(0x8892, 80, input, 0x88e8);
    assert(flushes == 1 && maps == 1 && writes == 24);
    fail_map = 1;
    upload(0x8892, 112, input, 0x88e8);
    fail_map = 0;
    fail_unmap = 1;
    upload(0x8892, 112, input, 0x88e8);
    assert(maps == 3 && unmaps == 2 && writes == 26 && flushes == 2);
    upload(0x8892, sizeof(input), input, 0x88e8);
    upload(0x8892, 112, input, 0x88e4);
    assert(maps == 3 && writes == 28 && !phase && flushes == 3);
}
