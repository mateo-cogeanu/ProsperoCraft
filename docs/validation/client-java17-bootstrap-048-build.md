# Minecraft 1.20 Java 17 graphics allocator test 048

Build 047 passed pre-JVM GLFW initialization on PS5 and reached AMD shader
compilation. The run produced a new signal 4 fault and no new Minecraft crash
report. With the build 047 ELF and its reported load anchor, the fault
resolves to the instruction that traps after a failed allocation in the
process `operator new`. The captured stack identifies
`aco_compile_vs_prolog` and `radv_create_vs_prolog`. The failing compiler
path requests 592 bytes.

Build 048 binds the Mesa graphics object's paired scalar, array, aligned and
nothrow C++ allocation operators to its existing scoped graphics allocator.
The linker resolves ACO's allocation and sized deletion to this provider.
Disassembly confirms that the provider uses the graphics allocation,
aligned allocation and free functions. OpenAL retains its separate scoped
operator symbols.

The signed package passed the target native ELF and runtime image audits.
The four incremental ZIP entries match the full package byte for byte.
The publisher assets match build 047. All 21 fast and 14 native host
checks passed, along with the scoped C++ allocation fixture.

| Local artifact | SHA-256 |
| --- | --- |
| PPSA99878/01.000.048 full package | `79bf3a301071fe685f07af6addd7269d9e24ab9d18d7eac98742b0196aab85b4` |
| Update from 047 | `d015ff6756da3275380bab13ab11f19e3750546747f112f4902849f84cba0c5e` |
| Matching symbol ELF | `6182d60d624cefbb4022e5a23e01e8cb7fb4f8e665e5e8db65c2b7059cff7f83` |

Physical PS5 verification is pending. Run rows 1–3 and check whether Minecraft
reaches the title screen.
