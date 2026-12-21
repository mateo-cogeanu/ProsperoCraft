# Build 328 • Java 17 C2 native memory

PPSA99874 01.000.328 is a local hardware test. Full ZIP SHA-256 `5de6193aa7e4a7506b97a1af1aea5b002deddb0b5758dcb3f06abe820803a9c3`. Runtime revision, launcher graphics compatibility inputs, heap, profiling lock and save fixes follow [327](client327-java17-metaspace.md).

The maintainer reported a crash before the loading screen on 327. The retrieved Java 17 fatal error from process 119 records a failed 1,877,136-byte native allocation after 14.62 seconds with C2 compiling jdk.internal.org.objectweb.asm.Frame.execute. The LWJGL 3.3.1 worker symbols resolve the call to PhaseIFG::init inside PhaseCFG::global_code_motion. That optional pre-register-allocation scheduling pass is gated by OptoRegScheduling. The VM had reserved 128 MiB of metaspace and committed 48.88 MiB. Code cache use at the crash was about 11 MiB out of 144 MiB.

Both Java 17 workers disable OptoRegScheduling, reduce the compiler graph node limit to 16,000 with a margin of 800, and reserve 64 MiB for compiled code. C2 tier 4 and the 2 GiB maximum heap remain enabled. The node limit is not a native memory cap. Very large methods may remain at a lower compilation tier.

A Java 17 host workload generated, loaded and invoked 400 classes with computed stack frames. The compilation log showed Frame.execute reaching tier 4 with the new options. Both worker ELFs contain the intended flags and retained runtime fixes. Signed package audit and 13 host parser checks passed. Applying the incremental files over 327 reproduced the full installation.

PS5 startup, world creation, frame pacing, code cache occupancy during extended play, save and reload remain pending.
