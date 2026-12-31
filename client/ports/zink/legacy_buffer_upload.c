/* SPDX-License-Identifier: MIT */
#include <stddef.h>
#include <stdatomic.h>
#include <string.h>

typedef void (*GlProc)(void);
typedef void (*BufferDataProc)(unsigned int target, ptrdiff_t size, const void *data, unsigned int usage);

extern GlProc __real_clientgpu_ps5zink_get_proc_address(const char *name);
extern const char *SDL_GetHint(const char *name);

static _Atomic(BufferDataProc) driver_buffer_data;

#ifdef PS5_PROBE_MAPPED_UPLOAD
typedef void *(*MapProc)(unsigned int, ptrdiff_t, ptrdiff_t, unsigned int);
typedef unsigned char (*UnmapProc)(unsigned int);
typedef void (*FlushProc)(void);
static _Atomic(FlushProc) driver_flush;
static atomic_flag flush_reported = ATOMIC_FLAG_INIT;
static atomic_bool pending_text;

// 1.20 GUI text uses four 28-byte position/color/UV/light vertices per
// glyph. Check packed light on the first and last vertex to exclude most
// unrelated draws. Use memcpy because the source need not be aligned.
static int fullbright_quads(const void *data, ptrdiff_t size)
{
    if (!data || size <= 0 || size > 256 * 1024 || size % 112) return 0;
    unsigned int first, last;
    memcpy(&first, (const unsigned char *)data + 24, sizeof(first));
    memcpy(&last, (const unsigned char *)data + size - 4, sizeof(last));
    return first == 0x00f000f0 && last == first;
}
static _Atomic(MapProc) driver_map;
static _Atomic(UnmapProc) driver_unmap;
static atomic_flag fallback_reported = ATOMIC_FLAG_INIT;
static atomic_flag reported = ATOMIC_FLAG_INIT;
#ifdef PS5_CLIENT_UPLOAD_LOG
extern void client_sdl_diagnostic(const char *);
#define UPLOAD_TRACE(message, code, client_message) client_sdl_diagnostic(client_message)
#else
extern void client_gpu_stage(const char *, int);
#define UPLOAD_TRACE(message, code, client_message) client_gpu_stage(message, code)
#endif
#endif

static void legacy_buffer_data(unsigned int target, ptrdiff_t size, const void *data, unsigned int usage)
{
    enum { GL_ARRAY_BUFFER = 0x8892, GL_DYNAMIC_DRAW = 0x88e8, MAX_UPLOAD = 256 * 1024 };
    BufferDataProc upload = atomic_load_explicit(&driver_buffer_data, memory_order_acquire);

#ifdef PS5_PROBE_MAPPED_UPLOAD
    // Submit the previous glyph batch before replacing its vertex store.
    // No GPU completion wait and no change to depth or blending.
    if (target == GL_ARRAY_BUFFER) {
        FlushProc flush = atomic_load_explicit(&driver_flush, memory_order_acquire);
        int text = usage == GL_DYNAMIC_DRAW && fullbright_quads(data, size);
        if (flush && atomic_exchange_explicit(&pending_text, text, memory_order_relaxed)) {
            flush();
            if (!atomic_flag_test_and_set_explicit(&flush_reported, memory_order_relaxed))
                UPLOAD_TRACE("Submitted full-bright quad batch before buffer reuse", 1, "PS5_GUI submitted glyph batch");
        }
        // Avoid orphaning and mapping unrelated dynamic geometry each frame.
        // Flush the preceding glyph draw above even when switching to geometry.
        if (!text) {
            upload(target, size, data, usage);
            return;
        }
    }
#endif
    // Drop the old store before replacing a small immediate vertex upload.
    // Mesa otherwise reuses same-size storage through its discard path.
    if (target == GL_ARRAY_BUFFER && usage == GL_DYNAMIC_DRAW && data && size > 0 && size <= MAX_UPLOAD) {
        upload(target, 0, NULL, usage);
#ifdef PS5_PROBE_MAPPED_UPLOAD
        // Map the new store with normal synchronization. Unmap publishes the
        // complete write before the next draw, without stalling every swap.
        enum { GL_MAP_WRITE_BIT = 0x0002 };
        MapProc map = atomic_load_explicit(&driver_map, memory_order_acquire);
        UnmapProc unmap = atomic_load_explicit(&driver_unmap, memory_order_acquire);
        upload(target, size, NULL, usage);
        void *dst = map(target, 0, size, GL_MAP_WRITE_BIT);
        if (dst) {
            memcpy(dst, data, (size_t)size);
            if (unmap(target)) {
                if (!atomic_flag_test_and_set_explicit(&reported, memory_order_relaxed))
                    UPLOAD_TRACE("First mapped dynamic vertex upload (bytes)", (int)size, "PS5_GUI mapped glyph upload");
                return;
            }
        }
        // Unmap can report a lost store. Replace all bytes in either failure case.
        if (!atomic_flag_test_and_set_explicit(&fallback_reported, memory_order_relaxed))
            UPLOAD_TRACE("Mapped upload fallback (bytes)", (int)size, "PS5_GUI map fallback");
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

#ifdef PS5_PROBE_MAPPED_UPLOAD
    GlProc map = __real_clientgpu_ps5zink_get_proc_address("glMapBufferRange");
    GlProc unmap = __real_clientgpu_ps5zink_get_proc_address("glUnmapBuffer");
    if (!map || !unmap) {
        UPLOAD_TRACE("Mapped upload unavailable", 0, "PS5_GUI map unavailable");
        return address;
    }
    atomic_store_explicit(&driver_flush, (FlushProc)__real_clientgpu_ps5zink_get_proc_address("glFlush"),
                          memory_order_release);
    atomic_store_explicit(&driver_map, (MapProc)map, memory_order_release);
    atomic_store_explicit(&driver_unmap, (UnmapProc)unmap, memory_order_release);
    UPLOAD_TRACE("Mapped upload resolver installed", 1, "PS5_GUI resolver installed");
#endif
    atomic_store_explicit(&driver_buffer_data, (BufferDataProc)address, memory_order_release);
    return (GlProc)legacy_buffer_data;
}
