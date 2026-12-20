# Java 17 Minecraft 1.20 probe 064

063 stopped before the loading screen at about 50 seconds, after the first flip. The startup log never reached Deflater initialization. Two interleaved signal 10 records have the same external address. The first two captured image offsets, adjusted by the JVM text start of 0x10, resolve to 0x833454 and 0x83336c in the 063 symbol ELF. These are return sites immediately after calls through relocation 0x312c330 for pthread_mutex_lock in PlatformEvent::unpark and timed park. The capture is a stack scan. It does not establish a failed initialization or a complete backtrace.

[Java 17 patch 0029](https://github.com/mateo-cogeanu/ps5-java25-homebrew/commit/2ef64729d20ec051a0991fb7b23eafae11ef2a18) gives each long-lived PlatformEvent a mutex and relative condition from the existing reserves. Native initialization remains available when the reserve runs out. Product builds trace and stop on initialization failure before using an invalid lock. The 063 compression change remains enabled.

The Java 17 target rebuild and 1.20 host bootstrap passed. The extracted event methods passed host sanitizer tests for timeout, a saved permit, 2000 cross-thread handoffs with native initialization refused after priming, and failure handling without reserves. The compressor and no-follow metadata regressions passed. Menu loading, world creation, save and reload still need PS5 testing. No change targets the remaining text flicker.

Signed integrity and all eight incremental file comparisons passed. The linked binary contains the event diagnostics and Deflater allocator callbacks.

| Local artifact | SHA-256 |
| --- | --- |
| Full package | `811099af2420ab725c7a34ca59b7343c2b31ea2b2b2b48b676e3fb3110feebc2` |
| Increment from 063 | `5974748535d3d84d7b1847146c684c5d3022695e671bf64d0bbc51c909f4a2a3` |
| Symbol ELF | `7cc070b8661c2a06dddb9e48003009037c639b2fa5b5e1c0df98e4df4d74bfee` |
