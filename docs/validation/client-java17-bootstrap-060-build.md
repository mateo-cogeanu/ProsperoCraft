# Java 17 Minecraft 1.20 probe 060

The maintainer confirmed DualSense control on 059, continuing text flicker and a Demo_World access failure. The first 80-byte split upload ran. The demo directory contained a session lock. At 88136 ms the JVM resolved lstat0, followed two milliseconds later by initialization of the toast classes. The original access handler shows this toast on an IOException. No native errno was captured.

[Java 17 patch 0026](https://github.com/mateo-cogeanu/ps5-java25-homebrew/commit/45cbb4393ddedf5daa2b133aa9bcc0e3ed901a48) ports the Java 25 EPERM-only metadata fallback. The probe records no-follow directory checks without creating or changing saves. Minecraft still owns world locking and link validation. The logging configuration now uses a file URI because the previous game log was empty.

The graphics diagnostic requests glFinish before each swap. This can reduce throughput and is confined to this probe. Check the first swap marker, text stability and actual world creation on hardware.

Both Java versions passed the extracted no-follow JNI tests under sanitizers. The Java 17 target build, 1.20 host bootstrap, swap ordering fixture, signed integrity and ten incremental file comparisons passed. PS5 checks pending.

| Local artifact | SHA-256 |
| --- | --- |
| Full package | `f581fd240766b72afc6b057cbd5b512b95b6fcd8de9f1f77143b1b4e2438e521` |
| Increment from 059 | `4e72f5dcd20fa166d2d579f0cd240db054a50693bfdd6c0cbb18a4968343f794` |
| Symbol ELF | `ac7b0fcd4e551b42a8f74204954cc28cfab6a8a12a1e713fe6cd9563be873d76` |
