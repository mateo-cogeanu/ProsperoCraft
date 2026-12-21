# Build 326 • Java 17 profiling locks

PPSA99874 01.000.326 is a local hardware test. Full ZIP SHA-256 `f713b6fca8953a6fc489d4f56ca333683314cce03306f7fc5568fca1c7c8d06f`. Launcher graphics compatibility inputs, C2 tier 4, frame sampling, heap and rendering settings follow [325](client325-java17-tiered.md).

The maintainer reported a Vanilla 1.20.1 startup crash on 325. The retrieved Java 17 fatal error report records PS5 mutex_init failed (12) about 12.8 seconds into the run. The current thread was C1 CompilerThread0 with C2 also active. Mapping the native frames against the 325 LWJGL 3.3.1 worker identifies PlatformMutex construction inside MethodData allocation during C1 profiling.

[Runtime 206e0299e65e4643c07512011244a2f4ab9d5bb9](https://github.com/mateo-cogeanu/ps5-java25-homebrew/commit/206e0299e65e4643c07512011244a2f4ab9d5bb9) replaces one embedded mutex per profiling record with 64 shared locks on PS5 Java 17. The stable metadata address selects a lock. Both workers also include the [nested directory fix](java17-raid-save-paths.md).

The target HotSpot and native audit passed. An eight-thread host simulation using the extracted selection code and host mutexes updated 32,768 records across 64 locks with the expected counts. The Java 17 save fixture passed. Both worker ELFs contain the new lock initialization and lookup, the File adapter and tier 4 setting. The signed package audit and 13 host parser checks passed. Applying the incremental files over 325 reproduced the full installation.

Pending PS5 testing includes 1.20.1 startup, gameplay pacing, dimension saves, reload and clean exit.
