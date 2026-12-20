/* SPDX-License-Identifier: MIT */
#include <stddef.h>
#include <stdatomic.h>
#include <string.h>

typedef void (*GlProc)(void);
typedef void (*BufferDataProc)(unsigned int target, ptrdiff_t size, const void *data, unsigned int usage);

extern GlProc __real_clientgpu_ps5zink_get_proc_address(const char *name);
extern const char *SDL_GetHint(const char *name);

static _Atomic(BufferDataProc) driver_buffer_data;

#ifdef PS5_PROBE_SPLIT_UPLOAD
typedef void (*SubDataProc)(unsigned int, ptrdiff_t, ptrdiff_t, const void *);
static _Atomic(SubDataProc) driver_sub_data;
static atomic_flag reported = ATOMIC_FLAG_INIT;
extern void client_gpu_stage(const char *, int);
#endif

static void legacy_buffer_data(unsigned int target, ptrdiff_t size, const void *data, unsigned int usage)
{
    enum { GL_ARRAY_BUFFER = 0x8892, GL_DYNAMIC_DRAW = 0x88e8, MAX_UPLOAD = 256 * 1024 };
    BufferDataProc upload = atomic_load_explicit(&driver_buffer_data, memory_order_acquire);

    // Drop the old store before replacing a small immediate vertex upload.
    // Mesa otherwise reuses same-size storage through its discard path.
    if (target == GL_ARRAY_BUFFER && usage == GL_DYNAMIC_DRAW && data && size > 0 && size <= MAX_UPLOAD) {
#ifdef PS5_PROBE_SPLIT_UPLOAD
        // Test an empty allocation followed by an explicit full-range write.
        SubDataProc write_range = atomic_load_explicit(&driver_sub_data, memory_order_acquire);
        upload(target, size, NULL, usage);
        write_range(target, 0, size, data);
        if (!atomic_flag_test_and_set_explicit(&reported, memory_order_relaxed))
            client_gpu_stage("First split dynamic vertex upload (bytes)", (int)size);
        return;
#else
        upload(target, 0, NULL, usage);
#endif
    }
    upload(target, size, data, usage);
}

GlProc __wrap_clientgpu_ps5zink_get_proc_address(const char *name)
{
    GlProc address = __real_clientgpu_ps5zink_get_proc_address(name);
    if (!address || !name || strcmp(name, "glBufferData") != 0)
        return address;

    const char *enabled = SDL_GetHint("PS5_LEGACY_GUI_VERTEX_UPLOAD");
    if (!enabled || strcmp(enabled, "1") != 0)
        return address;

#ifdef PS5_PROBE_SPLIT_UPLOAD
    GlProc sub_data = __real_clientgpu_ps5zink_get_proc_address("glBufferSubData");
    if (!sub_data) {
        client_gpu_stage("Split upload unavailable", 0);
        return address;
    }
    atomic_store_explicit(&driver_sub_data, (SubDataProc)sub_data, memory_order_release);
    client_gpu_stage("Split upload resolver installed", 1);
#endif
    atomic_store_explicit(&driver_buffer_data, (BufferDataProc)address, memory_order_release);
    return (GlProc)legacy_buffer_data;
}
