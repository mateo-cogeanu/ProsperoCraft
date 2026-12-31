# Build 346 · Early OpenAL initialization trial

PPSA99874 01.000.346 private test candidate. Package SHA-256 `b6d2d93703714338dda5f8c001e8984787b3fabfba52642f02c20a3d7b9f6397`. Runtime, OpenAL, graphics and publisher inputs follow [345](client345-fabric-startup.md).

Both 345 launches crashed on firmware 14.42 with Fabric Loader 0.20.1. The retrieved startup log confirms three background workers for both. The retained 1.21.1 stderr ends at OpenAL context creation with no first PCM submission recorded. Its corresponding VM trace ends during preparation of JNI.invokePZ(JJ)Z, used by both alcMakeContextCurrent and alcCloseDevice in LWJGL 3.3.3. The 1.21.11 tail contains GL cleanup calls. Neither report identifies the faulting thread. The maintainer recalled a mixer name. Audio involvement remains a hypothesis.

Restore five workers. Only 1.21.1 and 1.21.11 Fabric exercise a temporary playback context through their matched LWJGL owner before entering Knot. Leave existing contexts untouched, release the test context and device, and let Minecraft open its own device. PS5_AUDIO_WARMUP stages distinguish early initialization from later game activity. The 345 legacy upload change and 1.21.1 frame observer exclusion remain.

All 21 default and 14 native host checks passed. Host tests cover selection, failure and interruption cleanup. A separate local test used the packaged helper and LWJGL 3.3.3 with the macOS OpenAL null driver for three complete cycles. A non-initializing check confirmed the matched PS5 class owner and six method signatures. Menu, audit and 13-file incremental reconstruction checks passed for all 1,060 package files. PS5 playback, startup, gameplay and shaders are pending.
