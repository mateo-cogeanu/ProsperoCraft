# Build 348 · Controlify 4 controller discovery

PPSA99874 01.000.348 release. Package SHA-256 `05683caef696ddbeb98ac6cac57bec262a9a78113a6bfd552077c787b0cc2cef`. Runtime, graphics, audio warmup, publisher inputs and worker policy follow [347](client347-fabric-terrain.md). SDL remains at 3.4.2 (683181b47cfabd293e3ea409f838915b8297a4fd) with port patch 0005. Resident object SHA-256 `8d59903bccea18caa36caa086fb74719eee46609c1851726dc32e10c6f3b9ec5`.

The maintainer reported no DualSense detection on Fabric 26.3. Retrieved build 347 logs show the scoped lookup succeeded, then Controlify 4.1.0 failed during SdlFfmProperties initialization because SDL_GetNumProperties was missing. Its embedded fda4ece2775c-12 backend binds ten functions missing from 347.

The port now counts properties, supports nonblocking joystick locking, shares the existing sensor implementations with joystick callers and gives each physical audio device a property set. The driver reports capacitive button sensing as unsupported. Controller configuration and installed JARs remain untouched.

Run `python3 tools/test_controlify_backend_exports.py BUILD/registry/builtin-libraries.cpp MOD.jar` with JDK 25 on PATH. The 347 registry reproduced ten missing names. On 348 all 303 names resolved for upstream 26.3 Controlify 4.1.0, 4.0.0 and 4.0.0-beta.1, and all 280 for 3.5.3. The linked ELF check found 1,952 matching exports on both handles with only the three expected event redirects. All 21 default and 14 native checks passed. Package audit, launcher menu checks and reconstruction of all 1,060 files from the nine-file update passed.

Symbol checks do not exercise controller input. The maintainer confirmed working Controlify input and shaders on PS5 build 348. Shader pack and profile were unspecified. No independent post-fix console capture, separate gyro or rumble checks, or sustained performance measurements. Normal and replacement OpenAL relinks reproduced the launcher and both Java 17 worker executables exactly.
