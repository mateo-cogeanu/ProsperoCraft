# Minecraft 1.20 Java 17 native library lookup test 050

On PS5, build 049 opened VideoOut before Java, imported the three swapchain
images and successfully submitted the first flip. The VM exited with status
`-1` after an `OutOfMemoryError` in
`jdk.internal.loader.NativeLibraries.findBuiltinLib`. Minecraft's crash
report places the failure in the resident LWJGL OpenGL library lookup.

Build 050 includes Java runtime source revision `d4da365`. The Java 17
native loader allocates temporary library and JNI entry-point names through
the existing PS5 scratch allocator and releases them through its paired
entry point. A Java 17 host fixture exercised the actual native lookup body
under ordinary heap refusal and checked successful lookups, missing names and
cleanup after injected scratch failures. The PS5 native library rebuild,
linked scratch calls, patch replay and all 21 fast and 14 native consumer
checks passed.

The signed package retains the exact class image and publisher assets from
build 049. All 15 incremental ZIP entries match the full package.

| Local artifact | SHA-256 |
| --- | --- |
| PPSA99878/01.000.050 full package | `107f074606018a7076100b6357a5d040f743286a4064bd51c8ed370d9f1a46df` |
| Update from 049 | `96790925270cdc484a9c0bae62c8165d9f2fb1409b2fd81f9a97b9f508a2846a` |
| Matching symbol ELF | `def354931e2c3e91544149b94c7ca5b720cabf84f61e4cb7d8d29cb13ee7c0be` |

Physical PS5 verification is pending. Start row 1 and then row 2. Check
whether Minecraft reaches the title screen.
