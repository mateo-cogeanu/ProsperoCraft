# Build 325 • Java 17 tiered compilation trial

PPSA99874 01.000.325 is a local hardware test. Full ZIP SHA-256 `905f1d3760dbe461b63c41c4d70963a636033c2d1d1fe76697cfddc769c62f95`. Runtime revision and dependency pins follow [324](client324-java17-uploads.md).

The maintainer reported persistently choppy gameplay. The latest retrieved session identifies Vanilla 1.20.1. During roughly 172 seconds of recorded JVM time, five full collections took 2.52 seconds and all recorded collections took 9.00 seconds combined. The last three young collections lasted roughly 18 ms each, several seconds apart. This does not explain sustained low throughput. Sparse thread snapshots include both Java and native rendering work. The console log separately reports failed raid-data saves in the Nether and End. Save integrity remains unverified.

Both Java 17 workers now permit C2 tier 4 with two compiler threads and a 144 MiB code cache. Reduce per-compilation and safepoint logging to info. Keep Serial GC, heap sizing, graphics preferences and text handling from 324. The VideoOut queue callback records up to 120 five-second windows of successful frame submissions, gaps over 50 ms and maximum interval. These measure submission pacing, not displayed frames.

The host Java 17 VM accepted the compiler settings. A sanitizer fixture checked interval accounting, a simulated 60 ms gap, queue entry exclusion and the reporting cap. Both worker ELFs contain the intended settings. The signed package audit and 13 host parser checks passed. The update over 324 reproduces the full installation.

Pending PS5 testing includes startup, compilation stability, pacing before and after warmup, text rendering and world saves. Use a disposable world.
