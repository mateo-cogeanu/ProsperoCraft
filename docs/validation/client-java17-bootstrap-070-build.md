# Java 17 Minecraft 1.20 probe 070

The maintainer reports successful world entry on 069 with blinking text. The bootstrap log shows the split upload hook handled an 80-byte upload. That confirms the hook ran but does not identify a particular glyph batch or establish the cause.

070 replaces the probe's split upload with a fresh store and synchronized write mapping for nonempty dynamic array buffer uploads through 256 KiB. It copies the original bytes and unmaps before returning. Missing map functions leave the driver path intact. Failed mapping or unmapping triggers a complete driver upload. Qualifying geometry outside the GUI can also use this path, so check frame pacing in game. The standard client retains its existing behavior.

The mapped and standard paths passed host ASan and UBSan fixtures. Java 17 host client startup, linked symbol checks, signed integrity and four incremental entry comparisons passed. The class image matches 069. PS5 text stability, world reload and frame pacing are pending.

| Local artifact | SHA-256 |
| --- | --- |
| Full package | `de593410c4732361db3b7fb5accf0f5eb2ea09aa8ffbfa9dc0284b7b6c490f6e` |
| Increment from 069 | `81fb53b5426833ecd10d9311171ef04f99a66b88d746818d9f4cbd85e4ae5521` |
| Symbol ELF | `0e96bcb84721b9ae19b9783c092f22078d6f26f013710d36dccb360bd9ea47a4` |
