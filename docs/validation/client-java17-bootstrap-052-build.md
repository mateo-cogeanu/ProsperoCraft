# Minecraft 1.20 Java 17 OpenAL file buffer test 052

Both build 051 PS5 runs passed LWJGL’s private JNI table ownership check,
submitted the first VideoOut flip and reached OpenAL initialization. Both
captured the same native signal 4. With the build 051 symbol ELF and load
anchor, the fault resolves to the trap after a failed allocation in the
process `operator new[]`. The captured stack passes through
`std::basic_filebuf<char>::setbuf` and OpenAL’s `ReadALConfig`.

Build 052 links the SDK file buffer’s array allocation and release to the
existing OpenAL allocator. The packager verifies that these two SDK symbol
imports are confined to file buffer routines. The signed target ELF resolves
the file buffer’s allocation, resizing and destructor calls to the scoped
OpenAL array operators. OpenAL configuration loading still runs normally.

All 21 fast and 14 native host checks passed. The original class image and
publisher assets match build 051. The four
incremental ZIP entries match the full signed package byte for byte.

| Local artifact | SHA-256 |
| --- | --- |
| PPSA99878/01.000.052 full package | `e6c63a619d033aa1dfbc4bc55389ae6abfbdfcf2999905047ab99ce9e040f823` |
| Update from 051 | `095a4d58bc736e7813aee61c6d5f57d8ef4d58ade09b4adc324e3ee6fc1e9aae` |
| Matching symbol ELF | `86bb614cb6d513bd9b94dc4543c77d6cddc36cf8f46bc9026523b06f77baad53` |

Physical PS5 verification is pending. Start row 1 and then row 2. Check
whether Minecraft reaches the title screen.

## PS5 result and follow-up, 2026-12-18

Row 2 crashed. The 052 bootstrap marker, matching symbols and runtime anchor
identify a load bias of `0x400000`. The first display flip succeeded and
Java reached OpenAL initialization. The signal 4 PC at image offset
`0xab6de9` is the allocation failure trap in scalar `operator new`.
The stack recorder measures offsets from the text start at `0x10`.
Adding that offset gives return sites `0x1ae169e` and `0xc05cd2`.
The caller chain is OpenAL `ReadALConfig` → SDK `path::lexically_normal`
→ a 768-byte allocation. This is a different call from 051's file buffer.
The trace does not establish why process malloc returned null.

The follow-up gives OpenAL private SDK path, filesystem operations and
string functions. Their allocation and release calls use the paired OpenAL
operators. The original process operators remain available to unrelated code.
The final link check rejects the old 052 executable and passes the unsigned
Java 17 LWJGL 3.3.1 and 3.3.2 and Java 21 LWJGL 3.3.3 links. Console
validation of this change is pending. Check for title screen, audio output
and shutdown on hardware before reporting success.
