# Java 17 Minecraft 1.20 probe 056

## Console result for 055

The user saw the Minecraft loading screen. The 055 report confirms Zink screen preparation and at least eight successful flip submissions. Repeated full collections left 183 to 185 MiB occupied out of 185 MiB usable. The current VM trace ends in HotSpot resource exhaustion with Java heap space. A new signal 10 was recorded as well. Its relationship to the exhaustion remains unconfirmed.

## Local candidate

PPSA99878 version 01.000.056 retains the 055 graphics policy, Java 17 interpreter, Serial GC, original game files and LWJGL 3.3.1. The [runtime change](https://github.com/mateo-cogeanu/ps5-java25-homebrew/tree/a17f371fb20d767de8a918b2439e8a5eabe88125/Development) allows a single uncompressed Serial heap to use PS5 direct memory. This test requests a 64 MiB initial logical heap and a 1 GiB maximum. Direct backing reserves and zeroes the entire GiB up front. Ordinary reservation remains the fallback if allocation fails. Java 21 and launcher defaults are unchanged.

The target VM build and audit passed. Host sanitizer tests using mock kernel calls checked exact release, rollback, zeroing and allocation refusal. Disassembly confirms the heap constructor calls the new allocator. The eight incremental files matched the full package and extracted copies. PS5 checks pending include actual direct reservation, GC behavior, title screen, audio and shutdown.

| Local artifact | SHA-256 |
| --- | --- |
| Full package | `1d66dec07169327375158035b2af36de6bac4f2ce78d6e66fd778695d07f6d14` |
| Increment from 055 | `5a036695fcc1fb6638fc4d7c9f4040ff269964e63d612d7de1908dee057b2aff` |
| Symbol ELF | `a443b603998963dcb4ba683470a72106fab8053604211a0ac52da2ef1c9f2c7c` |
