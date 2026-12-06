# Minecraft 1.20 Java 17 GLFW startup test 047

On PS5, build 046 passed the real LWJGL 3.3.1 GLFW callback registration,
invocation and release checks. Minecraft's retained crash report identifies an
`IllegalStateException` in `GLX._initGlfw` and GLFW platform error `0x10008`.
Minecraft printed the description pointer as a decimal number. The JVM exit
hook recorded status `-1` and requested title exit. The native fault report
matched the previous capture.

Build 047 calls the real GLFW initializer on the bootstrap thread before the
JVM starts, after preparing the graphics reserves. GLFW creates no window in
this step. A temporary native callback records the GLFW error description
directly if initialization fails, and row 1 reports code `-1725`. The probe
clears the callback before Java starts so LWJGL can take ownership. Minecraft
still owns window and context creation. Earlier thread-resource setup is a
candidate fix for the platform error. The underlying error description from
build 046 is unavailable.

All 21 fast and 14 native host checks passed. The signed target package passed
the native ELF and runtime image audits. The four incremental ZIP entries
match the full package byte for byte, and the original Minecraft assets
match build 046.

| Local artifact | SHA-256 |
| --- | --- |
| PPSA99878/01.000.047 full package | `6296ee10815ab008fdf5edad568a4e64bbd00152947b927e1c0ae8b1dd38c634` |
| Update from 046 | `8beaf3560c232a048f643f8191a7be6e8e0573bad69b8d419ac16ba5197973c3` |
| Matching symbol ELF | `6795bab6e6de03baa991077d2c11399e4e641ceb277c1bc86a019aeb96437044` |

Physical PS5 verification is pending. Run rows 1–3 and check whether Minecraft
reaches the title screen.
