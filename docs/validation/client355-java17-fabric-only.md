# Build 355 · Java-only Fabric on the 352 native base

PPSA99874 01.000.355 private test ZIP SHA-256 `a26c9e23ef2517facef2591404f6be2dce310dec333abfbe1a0e98e82b28e8cc`.

[352](client352-callbacks.md) supplies the original launcher, both Java 17 executables, runtime images, native libraries and graphics assets. The package audit pins the signed launcher and both worker hashes. The native footer and startup logs identify 352. The installed package and Java properties identify 355.

Only 16 files differ from the original 352 ZIP. These cover the Java bootstrap, Fabric handoff and compatibility classes, launcher integration, version metadata and the client JAR. All 1,066 files were checked after extraction and after reconstructing the package from the 352 overlay. The small overlay is valid only on 352. Install the full folder over 353 or 354 to replace both workers and the settings class.

The [MCVR adaptation](client353-java17-fabric.md) retains the Java-side Fabric 0.20.1 integration for 1.18, 1.20.1 and 1.20.4. Use tools/build_java17_fabric.py with --output build/workers355 and the same pinned Mixin JAR as 353. No heap selector, preset handoff, stack fallback, native file access changes or worker relinks. The original 2 GiB maximum applies. New Java 17 Fabric instances omit automatic Controlify provisioning.

The maintainer reported another pre-screen console shutdown on 354. Cyberduck readback matched the local 354 package for all 1,065 returned files. A hidden FreeType documentation .gitignore was absent from the download. No useful crash log was available. The trigger remains unknown. Removing the worker changes does not establish that the shutdown is resolved.

All 21 default and 14 native checks passed. Additional host validation covered all 13 Vanilla handoffs, direct instance settings, removal of the heap picker, loader selection, the three real Fabric profiles, Knot class initialization, mappings, Mixin field resolution, and ASM selection. PS5 launch, first-run remapping with the original file access implementation, gameplay and shaders are unconfirmed. No public binary release.
