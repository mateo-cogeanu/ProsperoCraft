# Java 17 Minecraft 1.20 probe 053

Local PS5 test only, PPSA99878 version 01.000.053. Uses the [LTS runtime](https://github.com/mateo-cogeanu/ps5-java25-homebrew/tree/5ee51b910f6856a25eedaaef807c487e250711c4/Development), LWJGL 3.3.1, the graphics pins in `client/java17_bootstrap/graphics-pins.json` and the [OpenAL correction](client-java17-bootstrap-052-build.md#ps5-result-and-follow-up-2026-12-18).

| Artifact | SHA-256 |
| --- | --- |
| Full local package | `ce15cb78c7758ef03a588b72d2dcc4b9c1a814fae0010df4a415866f8524c787` |
| Increment from 052 | `36707099f1bda2a11f8e1c5f6922152848c3a4a36b669e517f0df2f6352d7474` |
| Symbol ELF | `70ba2661f7a46b612cb42c8cce9ec20881b9f397df49df097662c1cc7d32522f` |
| Class image | `79789f0a48be410def84605f3ff1189b51ab0e3580c7f1b9735b8ca41c82472f` |

The 1.20 Java 17 host parser and shutdown check passed. The packaged symbol ELF passed the OpenAL configuration path check. Comparing the complete 052 and 053 archives found 12 changed or added files, verified against the extracted incremental update. Install all 12 to include the new bootstrap class and asset index identifier.

PS5 result pending. Confirm 053 on screen, then run row 1 and row 2. Check title screen, audio and shutdown. On a crash reopen to the probe menu once and retain the current run's reports including `java17-startup-053-<pid>.log`.
