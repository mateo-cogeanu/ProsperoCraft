# Java 17 Minecraft 1.20 probe 065

064 reached the 0% world progress screen. Deflater ran, level.dat reached 1266 bytes and four empty region files appeared. Multiple live checks found no region growth. Young collections continued through 257 seconds with about 310 MiB retained. No fresh native memory error was observed. Empty files do not establish a deadlock or prove that no chunks were generated in memory.

Minecraft 1.20 derives background parallelism from available processors minus one. The Java 17 test now exposes six processors with a five-worker limit and three common-pool workers, matching the launcher. Java 21 settings are unchanged. The Java 17 probe records fallback console output separately from Log4j. A daemon samples selected server, render, IO and worker stacks after 60 seconds and then every 15 seconds, capped at 24 samples, 32 threads and 24 frames per thread. No game files or graphics settings were edited.

The host 1.20 bootstrap passed. A Java 17 fixture verified processor and pool settings, snapshot capture with a server and five workers, output and shutdown. Target option checks, signed integrity and all six incremental file comparisons passed. PS5 progress beyond 0%, saving and reload remain pending. Text flicker is unresolved.

| Local artifact | SHA-256 |
| --- | --- |
| Full package | `5b39b9d7e6111fb4914f6ea2a5401b878eff3b9b2a2f1f49161912d8ead33652` |
| Increment from 064 | `54671e516a38d5bbe1d6772f1f7ac229ff0fb61919d6690179e278bca2e899b3` |
| Symbol ELF | `eef28d1b3850808d49059eea5821885689a5f91801daa8f0e498167663b0edac` |
