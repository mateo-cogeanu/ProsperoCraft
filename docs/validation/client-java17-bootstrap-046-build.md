# Minecraft 1.20 Java 17 GLFW callback handoff test 046

On PS5, build 045 initialized the reserve and completed the GLFW callback
allocation, native invocation, and release test. Minecraft then entered its
original Main. The trace ended at about 47.8 seconds, just after GLFW's function
table and the next GLX lambda initialized. The game log was empty. The native
fault log matched the earlier capture, so there is no new fault PC.

The unchanged 1.20 GLX bytecode installs a Java GLFW error callback immediately
before calling `glfwInit`. LWJGL 3.3.1 wraps the pointer returned by
`glfwSetErrorCallback` as a Java callback. Build 045 had installed a native C++
logger in that slot, which is not a Java closure. Build 046 clears GLFW's error
callback slot before handing control to Java. The existing round-trip test now
also registers and unregisters a Java callback through the same LWJGL API that
Minecraft uses. This addresses the ownership mismatch. Its role in the console
crash is pending verification.

The packaged Java 17 class image, resident runtime/native objects, compiler TLS
objects and extra link inputs match 045. The signed package passed identity,
image, CRC and symbol checks. All six entries in the incremental ZIP match the
full package. All 21 fast and 14 native host checks passed.

| Local artifact | SHA-256 |
| --- | --- |
| PPSA99878/01.000.046 full package | `684da5b8255b59b4e4748d078e7b6afcd02d2afcc869a2170010c25196e0ca6a` |
| Update from 045 | `c25840e025f0d5a347b0c0fa1d06b2a46faf95f6eade98b0e19861a5de5739e8` |
| Matching symbol ELF | `1ae6ce8d65171c3f4bf03e4ee88ebcdf0d4c5d65d6c0b42d4cf563776eef5331` |

Physical PS5 verification is pending. Run rows 1–3 and check whether Minecraft
reaches the title screen.
