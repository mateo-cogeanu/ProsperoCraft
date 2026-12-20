# Java 17 Minecraft 1.20 probe 055

## PS5 result for 054

The retained 054 stages confirm ZipFS opened both vanilla roots and read the blit shader. VM creation returned successfully and the first display flip was submitted. The class initialization trace ends at `ehy`, which includes GL program creation and linking in the original 1.20 client. No new Minecraft crash report appeared and the native fault file matched 053 byte for byte. There was no recorded VM exit code. The exact failing call remains unknown.

## Local candidate

PPSA99878 version 01.000.055 retains [the 054 runtime](https://github.com/mateo-cogeanu/ps5-java25-homebrew/tree/e27bf23614e259bb2cc17db7b06e2c3711196df6/Development), LWJGL 3.3.1, the pinned graphics objects and the original game inputs. It applies the launcher's two cache partitions, direct context, synchronous flush and synchronous pipeline shader compilation before GPU initialization. The real Zink screen is prepared before VM creation. JNI resolution logging records newly resolved methods and cannot establish the exact instruction that crashed.

Java 17 and 21 SDK dry links, the Zink policy sanitizer test and 14 native host checks passed. The symbol ELF shows graphics initialization, Zink preparation and VM creation in order. All four incremental files match the signed full package and extracted update. Physical console result pending. Test rows 1 and 2, then check title screen, audio and shutdown.

| Local artifact | SHA-256 |
| --- | --- |
| Full package | `efb112b602a2e55d55b7789acf340242324e5575a837a5dd21fb165ab15585d6` |
| Increment from 054 | `59b2485b6eeefa60c4ac0d9ec36d0476fd8ae60ac74c12c5b19f826bfef6b429` |
| Symbol ELF | `a9ce6975d99b46adc81fb5af41efdfd141a5b72549d462d88fd97f8789e354ed` |
