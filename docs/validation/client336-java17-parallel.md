# Build 336 • Java 17 Parallel GC trial

PPSA99874 01.000.336 is a local PS5 test. ZIP SHA-256 `2c4a756dfbf395eb808f19ecabc0c3785c4c6e4efc53fa1286a1386e31136965`. Graphics and publisher inputs follow [335](client335-java17-pacing.md).

The maintainer reported smoother 1.18 gameplay with hitches while generating terrain on 335. For 50 seconds from MinecraftServer class initialization, the retained 334 and 335 sessions recorded 15.99 and 9.81 seconds of GC pauses respectively. The longest full pause was 1.85 seconds on 334 and 2.13 seconds on 335. These were separate sessions with different menu timing and no controlled terrain workload.

[Runtime bc5c1e2](https://github.com/mateo-cogeanu/ps5-java25-homebrew/commit/bc5c1e21ce8285e96a4ef160f38726cc50150d06) extends direct heap reservation to Parallel GC with uncompressed references. The reservation remains owned as a unit. Both Java 17 launcher workers select Parallel GC with four GC threads. The 2 GiB maximum heap, per-worker initial heap settings, C2 tier 4, five Minecraft background workers and user graphics settings remain unchanged. Standalone probes retain Serial GC.

The target JVM build and audit passed. The host mock exercised mapping, rollback, zeroing and release with sanitizers. Both heap configurations completed a host allocation trial reporting Parallel GC and four workers. Both target worker ELFs contain the intended collector flags and direct heap marker. All 13 host launch checks, both linkage groups, menu checks and signed package audit passed. Seventeen update files applied to 335 reproduce all 1,056 files.

PS5 startup, actual heap placement, pauses, gameplay and save integrity are pending. Compare the same seed and settings in fresh 1.18 worlds, then explore, save and reload. Check 1.20.2 separately to exercise the other worker.
