# Build 356 · Java 17 audio startup

PPSA99874 01.000.356 private test ZIP SHA-256 `b5f13a6e525860d9ba9e7ed6f3e2766d7f6f677bfc8c6d1ea9a884043c890cbd`.

The maintainer reached the launcher on [355](client355-java17-fabric-only.md) and reported an exit launching 1.20.1 Fabric. The retained bootstrap report shows a successful JVM start followed by check 2 returning -1724 before the first JNI class lookup. The audio constructors never logged initialization. In 355 the audio adapter always returns JNI 1.8 on completion, so this path points to the preceding environment write failing. The VM trace was inaccessible over FTP. This does not diagnose the earlier console shutdowns.

Following Shadow1363's MCVR driver lookup, the 331 worker queries the resident OpenAL adapter directly. It still runs the constructors after JVM startup. A missing PS5 backend returns -1724 and a JNI version mismatch now returns -1729. This worker also serves older Vanilla instances. The original 2 GiB heap, JVM, thread policy and NIO inputs remain unchanged. The signed 352 launcher and 332 worker remain byte-identical. The native footer still identifies 352.

Use the same Java inputs as 355 with output build/workers356. Run tools/build_java17_audio_worker.py with --runtime pointing to the runtime workspace, --kit to the extracted 352 relink kit, --jdk17 to JDK 17.0.21+9 and --output build/workers356. Use LLVM/LLD 22. The control link must reproduce the 352 worker before replacing just the consumer entry object. The package audit pins the resulting signed worker.

Host checks passed for the 21 default and 14 native checks, driver lookup with unset, empty and explicit settings, launcher menus and package audit. Console audio, Fabric initialization, world loading and shaders still need hardware testing. No public binary release.

Packaged Java handoff checks passed including Knot, mappings, Mixin and ASM for 1.18, 1.20.1 and 1.20.4. Reconstructing 356 from the 10-file overlay on 355 matched all 1,066 archive files.
