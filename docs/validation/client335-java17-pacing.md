# Build 335 • Java 17 early gameplay pauses

PPSA99874 01.000.335 is a local PS5 trial. ZIP SHA-256 `28487bcc6662274a9c0e580dee7583b1d05815db2dbf992382837aa598008a7b`. Runtime c789113564deb0c6820513087e4447e5d168c3fb and graphics inputs follow [334](client334-java17-world-list.md).

The maintainer reached gameplay on 1.18 with 334 and reported choppiness. The retained stage report identifies 1.18. The corresponding Java 17 process 102 logged 769 collections totaling 20.66 seconds through 135 seconds of JVM uptime. Between 40 and 80 seconds, collections consumed 13.96 seconds, with a maximum full collection of 1.85 seconds. Later, the final nine five-second frame windows each recorded zero submission gaps over 50 ms. Submission counts do not measure displayed FPS. The logs cannot attribute every hitch to collection or establish long-term pacing.

Only the LWJGL 3.3.1 worker (Vanilla 1.18 through 1.20.1) changes. It starts at the existing 2 GiB maximum heap, sets SurvivorRatio to 5 to reduce premature promotion and sets the initial metadata collection threshold to 96 MiB. The direct Serial heap path already reserves and clears its maximum at startup. Initial commitment may increase on fallback paths. The 3.3.2 worker remains byte-identical to 334. No render distance, simulation distance or other user graphics settings change.

A synthetic Java 17 host allocation trial retaining 960 MiB and rotating 120 half-MiB buffers while allocating 20 half-MiB arrays per retained MiB recorded 32 young and two full collections with the previous settings and 21 young and zero full collections with the trial settings. This does not predict console frame times. Worker ELF checks, both linkage groups, all 13 host launch and menu checks and signed package audit passed. Nine changed files reproduce the 1,055-file installation over 334.

PS5 testing pending. Compare the first two minutes of a fresh 1.18 world at the same seed and settings, then explore, save and reload.
