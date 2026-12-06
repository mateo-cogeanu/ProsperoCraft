# Minecraft 1.20 Java 17 LWJGL JNI table test 051

Build 050 passed the resident OpenGL native library lookup on PS5. Minecraft
then reported `OutOfMemoryError: LWJGL331 JNI table allocation refused`
from `ThreadLocalUtil.nsetupEnvData`, called by OpenGL initialization.
VideoOut still submitted its first frame and the native fault report was
identical to build 049.

Build 051 binds the LWJGL 3.3.1 table allocator, thread record allocator and
their cleanup to the same scoped graphics allocator. It also brings the
reviewed Vorbis allocation imports into that family. The probe prepares
the private JNI table on the thread that will run Minecraft's render
initialization and checks that repeated setup returns the same owner.
The linked native routines call the scoped allocation and release functions.

The Java 17 ownership fixture passed with 234 JNI table slots, allocation
and TLS failure rollback, idempotent setup and balanced destructor frees.
All 21 fast and 14 native consumer checks passed. The signed target package
retains the class image and publisher assets from build 050. The six
incremental ZIP entries match the full package.

| Local artifact | SHA-256 |
| --- | --- |
| PPSA99878/01.000.051 full package | `5bdc6af3ed8f2deeb225ebc3e111dcef337134ac52b82c1c2b40e7c7503f0511` |
| Update from 050 | `ec90f9db41ca7912c0442512eeec880d564c3a3195751ded40beffee95105d8f` |
| Matching symbol ELF | `357210af81a47b14a1a789d990ef9536d26da54133b476ac2e5fcd41caed7ad2` |

Physical PS5 verification is pending. Start row 1 and then row 2. Check
whether Minecraft reaches the title screen.
