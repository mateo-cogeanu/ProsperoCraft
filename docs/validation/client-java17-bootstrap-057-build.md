# Java 17 Minecraft 1.20 probe 057

## Console result for 056

The direct heap trace confirms 1 GiB. VM creation returned successfully, and the worker joined with the expected JNI result. The last timestamp in the startup log was 165 ms at worker lambda initialization. The bootstrap log reached the basics checkpoint, but the stage log was empty. The native fault file matched 055 byte for byte. The actual exit time and cause remain unknown.

## Local candidate

PPSA99878 version 01.000.057 keeps the [056 runtime](https://github.com/mateo-cogeanu/ps5-java25-homebrew/tree/a17f371fb20d767de8a918b2439e8a5eabe88125/Development), 64 MiB initial heap, 1 GiB direct heap maximum, interpreter, Serial GC and Zink preparation. The worker lambda class address changed from 0x100003800 in 055 to 0x80003800 in 056. This is a clue only. The Java 17 probe disables compressed class pointers to test whether that layout matters. Thread logging and native checkpoints bracket worker launch, join and the first stage write. Java 21 heap options and production defaults are unchanged.

The target build and signed integrity checks passed. The host Java 17 VM accepted the options. The 1.20 host consumer and all 14 native checks passed. All six incremental files matched the full package and their extracted copies. PS5 startup, loading, title screen and shutdown remain unverified.

| Local artifact | SHA-256 |
| --- | --- |
| Full package | `2c261048a8b5535d3311893b0b2b12e8285575fc334eb1953fdf6d0ba2bd6d0f` |
| Increment from 056 | `fc03e45ed44d454030ed8d2659414b9c9c78e0d515088442fe913424d80f7ef2` |
| Symbol ELF | `ce5f135879f8b11b88a3f02700447e895c7832cfdf917604f4f0ce02a24edd4b` |
