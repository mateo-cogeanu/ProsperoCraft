# Build 353 · Experimental Java 17 Fabric

PPSA99874 01.000.353 private PS5 test. ZIP SHA-256
`c13bb9922e1976f43858b9391a9e0cfeb51cf65c8f691a24d7dd25252bf0314f`.
Runtime, graphics, LWJGL 3.3.3 overlay and callback inputs follow [352](client352-callbacks.md).
Both Java 17 worker controls reproduced the 352 native ELFs and signed binaries before the new links.

Adapted [Tom's MCVR Java 17 changes](https://github.com/Shadow1363/MCVR/tree/924164227d1eca5d91ea0aacaa1a4d37a63b83e8) for the existing ProsperoCraft library and launcher. Fabric Loader 0.20.1 on 1.18, 1.20.1 and 1.20.4 starts without automatic Controlify installation. Try each on a fresh instance before installing mods. No VR or NeoForge in this change.

Settings → Java 17 memory selects 2–8 GiB for the next Java 17 process. The default is 4 GiB. Both Vanilla and Fabric use the new workers with a three-processor budget and two background workers. The prior 2 GiB maximum remains selectable. The 1.20.1 compatibility mod suppresses Mod Menu HTTP update checks when the Java HTTP module is absent.

## Reproduction and scope

Use tools/build_java17_fabric.py with the extracted 352 relink kit, runtime workspace, JDK 17.0.21+9 headers, output build/workers353, LLVM/LLD 22 and JDK 25 tools on PATH. The compile dependency is sponge-mixin 0.17.5+mixin.0.8.7, SHA-256 `03f0065023bfc3045d71bfb99872451d9ad5a0800a5a0dac34ab8c7d5c134f5d`. Preserve the new worker objects and link records for any later release.

- Signed 331 SHA-256 `7a4baec63377ccf8dbab67064e1421bddd1e4473298e74b953b375c35fa231b7`
- Signed 332 SHA-256 `c08af1efefdbcce6377ebd3c9f3c80e5d5af117da1dd720712b24fa47b3a28e8`

Passed 21 default and 14 native checks, heap and stack tests, settings scrolling and persistence, loader selection, package audit and reconstruction of 1,066 files from 352. tools/test_java17_instances.py --fabric checked the real Fabric profiles, encrypted handoff, Knot initialization, Mixin linkage, mappings and ASM selection under the worker's module limits. All 13 Vanilla releases reached argument validation on the host. The test resolves the macOS temporary directory before verifying parent directories for links.

Physical PS5 launch, first remap, input, memory behavior, mod compatibility, worlds, exit and shaders remain pending. No formal acceptance or release.
