# Java 17 Minecraft 1.20 probe 061

060 returned -1708 before the title screen. All three no-follow metadata checks reported directories, including Demo_World. During Main initialization Log4j ConfigurationSource.fromUri reached Source.normalize, then File.getCanonicalFile and UnixFileSystem.canonicalize0 threw IOException. Java wrapped the failure in IllegalArgumentException and ExceptionInInitializerError. DestroyJavaVM returned successfully. The game never reached world loading or the frame synchronization test.

061 restores the plain configuration path used by 059. The packaged class bytecode confirms Path.toString directly after resolveSibling. This avoids the new URI path but does not guarantee game log output. The libnio binary matches 060 exactly. Controller settings, diagnostic frame synchronization and the read-only directory checks remain enabled.

The Java 17 target build, 1.20 host bootstrap, signed package checks and six incremental file comparisons passed. Hardware testing is pending for the menu, blinking and demo world creation.

| Local artifact | SHA-256 |
| --- | --- |
| Full package | `69d27302367c057fb3bef20ed31dbb9d3c58db43c5a0eec7c19c4f4e3b8e3e00` |
| Increment from 060 | `dac2798c6e164598cdb2cd7a300ace98eb3054813fe63c923d57801a1bd28dc2` |
| Symbol ELF | `82c612310cc77923a20b71d21d828209832344f0eb3d9ebe7593f44fdb4e4010` |
