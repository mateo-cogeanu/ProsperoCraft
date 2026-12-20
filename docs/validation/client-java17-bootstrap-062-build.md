# Java 17 Minecraft 1.20 probe 062

061 reached the menu and began loading Demo_World. The directory now contains datapacks and session.lock. The last logged JVM events at 106781 ms were File$TempDirectory initialization and UnixFileSystem.getNameMax0 resolution. Minecraft 1.20 uses File.createTempFile for temporary level metadata. The last GC reported 288 MiB occupied out of 650 MiB. No new fault or crash report identifies the failing instruction. The filename query is a hypothesis.

[Java 17 patch 0027](https://github.com/mateo-cogeanu/ps5-java25-homebrew/commit/7faae170c1518bdc0db14a761bddb8f777287baa) uses the JDK fallback NAME_MAX on PS5. The 061 frame wait ran without clearing the reported blinking and is removed. Controls and no-follow metadata support remain enabled. Text flicker is unresolved.

The Java 17 target build, extracted JNI filename checks under sanitizers, no-follow tests and host 1.20 bootstrap passed. Target disassembly shows getNameMax0 returns 255 without a pathconf call. The signed integrity checks and all twelve update file comparisons passed. PS5 world creation, play, save and reload remain pending.

| Local artifact | SHA-256 |
| --- | --- |
| Full package | `f0b086bb600215d3f225804452f3d4109c2684aa5672d2802ea849eb06a653eb` |
| Increment from 061 | `498425673e0740098682ee508bb5da057a0385d75ba842e0be5cecf16d4ce742` |
| Symbol ELF | `9bfdc927aa703cbb126d0227b19058ff1769403df6d230cae6c4a45c6fb0dccc` |
