# Minecraft 1.20 Java 17 callback test 045

In the physical PS5 run of build 044, the Java 17 startup trace reached
`GLFWErrorCallback` initialization about 48 seconds after VM startup. It ended
before the game produced output or the probe reported a result. The native fault
log matched the retained 043 file byte for byte, so it provides no new fault PC.
The failure cause remains unconfirmed.

The [reference port's libffi notes](https://github.com/tmghd272/ProsperoCraft/blob/bc7ce9cdb8f3a0a520eae76603cc0ee8897a23fc/src/shim/ps5lwjgl.c#L3370)
describe an early GLFW callback failure and prepare memory for the native callback
trampolines. Build 045 enables ProsperoCraft's existing bounded callback-page
reserve before VM creation. Its pages are written before they are made executable.
The reserve is used if normal closure allocation runs out of memory.

Before the original Minecraft Main call, a real LWJGL 3.3.1 GLFW error callback
receives a known test string through the libffi trampoline. The probe checks the
returned text and releases the callback. Java-stage messages distinguish allocation,
invocation and cleanup. The Java 17 class image, memory settings and original
Minecraft inputs are the same as in 044.

The x86-64 libffi host fixture passed actual callback invocation, exhaustion and
reuse, allocator failure controls, and 3,200 concurrent closure lifetimes under
ASan/UBSan. All 21 fast and 14 native host checks passed. The target package passed its signature, archive, image and symbol
checks. The six-file update was checked byte for byte against the full package.

| Local artifact | SHA-256 |
| --- | --- |
| PPSA99878/01.000.045 full package | `92057addbdd0ffc104f739415f4f8c52f2add70be0371ec10412ec9a509dc73d` |
| Update from 044 | `0ce06b587a5e37289efccd68c61b53f3fee62a1ca4cdc9633e879e0e29dddcab` |
| Matching symbol ELF | `18f68b475ec270f55a1f7caed7a8c20a9ace74c951870d5b621b48e867b66380` |

Physical PS5 verification is pending. Run rows 1–3 and look for the
callback round-trip marker and Minecraft title screen. If it stops early,
reopen the probe and retain the current stages and HotSpot logs.
