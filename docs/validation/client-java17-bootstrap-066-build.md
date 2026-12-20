# Java 17 Minecraft 1.20 probe 066

065 showed five runnable Worker-Main threads in terrain noise and biome sampling across the 120, 135, 150 and 165 second snapshots. The server waited for chunk work. Later samples included only one active worker. This points to expensive interpreted computation during at least part of the wait. The snapshots do not establish the entire cause of the delay.

066 switches only the Java 17 probe from interpreter-only execution to mixed mode with C1 level 1, one compiler thread and a 48 MiB reserved code cache. A separate bounded compilation log allows hardware verification. The worker limits, 1 GiB heap, world and graphics settings are unchanged. Java 21 keeps its prior options.

On the Mac a Java 17 fixture called the original signed 1.20 dwf.a(double,double,double) method through a bound method handle 200000 times per round using seed 42. The interpreter rounds took 742, 224 and 221 ms. C1 took 179, 4 and 4 ms. Output sums matched across all rounds and the host JIT log showed level 1 compilation. These timings include the harness and are not whole-world or PS5 performance measurements.

The 1.20 host startup test, signed integrity checks, target flag inspection and all four update entry comparisons passed. PS5 compilation, loading, saving and reloading remain unverified. Text flicker remains unresolved.

| Local artifact | SHA-256 |
| --- | --- |
| Full package | `7d4f30cdb234f4c01b5a5fb5cef49720c089c734cd66815fe05e9e8b94781189` |
| Increment from 065 | `dd657a0380ede3ba96d7446085102e405a9130d4bc1aa42b416a20da4bec520e` |
| Symbol ELF | `2e1ae5bdd586ef003b06f1d021ec7a19f053f869eb18ce55fff1a0967ff31e3b` |
