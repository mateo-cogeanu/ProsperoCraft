# Java 17 Minecraft 1.20 probe 069

On 068 the integrated server exited before world entry. MinecraftServer.j called ImageIO.read(File) for an existing world icon. Toolkit initialization failed with UnsatisfiedLinkError because the Java 17 system library path lacked awt. This run ended before the stats write fix could be evaluated.

The [runtime change](https://github.com/mateo-cogeanu/ps5-java25-homebrew/commit/d3dd1466fc47c3b3043f3b64f4ca9a0e9ee87eeb) builds the headless raster, Disposer and LCMS libraries from pinned OpenJDK 17 sources. The probe opts into both resident libraries and packages the matching files. No save or icon is replaced. C1, five workers and the 068 save checks remain enabled.

Host tests exercised a 64 by 64 PNG file read and PNG stream write, pixel comparisons against stock Java, ICC conversion and invalid input on Java 17 and 25. The 1.20 host client bootstrap and Java 17 file tests passed. All 15 observed native raster entry points were found in the target registry and ELF. Signed integrity and all 16 incremental file comparisons passed.

PS5 world entry, autosave, exit and reload remain pending. This change does not address GUI flicker.

| Local artifact | SHA-256 |
| --- | --- |
| Full package | `3767ce2b3e5ae431bd423dab9d69423d93884dbed8c95fb1ceab03f1a02b429f` |
| Increment from 068 | `26234d694d9d9beadab3954e5a286723488e84dcf37f8af20e6a44ea413fe6d5` |
| Symbol ELF | `27d60954a05067f7a0fd787a5fe266c4c05ff9f462a3355bf21c9578e29a7d4f` |
