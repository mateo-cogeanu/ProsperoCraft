# Java 17 Minecraft 1.20 probe 054

## Console result for 053

The PS5 run reached the first display flip, advanced beyond the previous OpenAL fault and exited with status -1. The native fault file matched 052 byte for byte. Minecraft's own crash report identified a missing built-in blit shader during renderer initialization. The pinned original JAR contains the requested JSON. Class initialization reached the ZipFS provider and FileSystemNotFoundException without initializing ZipFileSystem. The failed operation within mount setup is unconfirmed.

## Candidate

PPSA99878 version 01.000.054 uses the [LTS NIO change](https://github.com/mateo-cogeanu/ps5-java25-homebrew/tree/e27bf23614e259bb2cc17db7b06e2c3711196df6/Development), the same Java 17 class image as 053, LWJGL 3.3.1 and the existing graphics pins. Only packaged extra paths in the LTS NIO group use the checked path walk. The probe opens the original JAR by URI, checks both resource roots and reads the blit shader before Main. It retains the mount through the call to Main.

All 19 host clients passed the new resource test and argument gate. Java 17 with LWJGL 3.3.1 and Java 21 with 3.3.3 passed SDK dry links. The 054 symbol ELF retained the OpenAL checks and its NIO realpath entry calls the new adapter. All nine update files matched the full package and extracted copies.

| Local artifact | SHA-256 |
| --- | --- |
| Full package | `da523a503c3638b9150e54d91f9631de091f5eedf5f5d82ac9052db618052d8f` |
| Increment from 053 | `ba040dd8de5bf8a86ae3b95977af6f0e61d9cf8c919904de0af4ad8053652bd0` |
| Symbol ELF | `0525534de7f00bb6ca7468a85a6e32c97003f69c71496d24d295c301e4223f02` |

PS5 validation pending. Check rows 1 and 2, the resource verification stage, title screen, audio and shutdown. Retrieve any new Minecraft crash report alongside the probe logs.
