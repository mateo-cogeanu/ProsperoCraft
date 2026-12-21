# Build 323 • Java 17 world generation

PPSA99874 01.000.323 is a local hardware test. Full ZIP SHA-256 `5478b2e7aa9b9da651626376fdd3638a230f85d56d726180a741d709c9b10c57`. Runtime revision, dependency pins, launcher graphics compatibility inputs and controller and text changes follow [322](client322-java17-controller.md).

The maintainer reported stable text and slow but progressing Vanilla 1.20 world generation on 322. The retrieved Java 17 GC log records 26 full collections totaling 23.21 seconds. Between 50 and 90 seconds of JVM uptime, 19 full collections consumed 20.93 seconds. Several left over 600 MiB live in 989 MiB of usable heap. Thread samples show all five main workers ran during the session. These pauses explain part of the wait. The logs do not establish total generation time.

Both Java 17 workers now use a 1 GiB initial heap and a 2 GiB maximum. Serial GC, C1 tier 1, the five-worker limit and user graphics settings remain unchanged. The higher initial heap increases the memory commitment at startup.

Both worker ELFs passed heap, compiler, collector, worker count and controller and text marker checks. The signed package audit and 13 host parser checks passed. The update over 322 reconstructs the full package byte for byte.

PS5 validation pending. Compare a new Vanilla 1.20 world with the same seed and settings, timing Create to first movement. Check GC pauses, text, controls, save and reload, and return to launcher.
