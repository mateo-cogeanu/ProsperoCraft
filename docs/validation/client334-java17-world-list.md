# Build 334 • Java 17 Singleplayer world list

PPSA99874 01.000.334 is a local PS5 test candidate. ZIP SHA-256 `3a09bccb7d3a557586f4bde97352780f40c5df8655206004d1a07d659a9f905f`. Launcher graphics and dependency pins follow [333](client333-java17-startup.md).

On 333 the maintainer reached the Vanilla 1.18 main menu and reported a crash on Singleplayer. The console report shows a mouseClicked failure caused by a null array at djn.b line 138. In the original 1.18 client, that instruction reads the length of the result of File.listFiles() on the saves directory. The report does not identify the native errno. A prior authentication DNS error did not stop the menu from loading.

[Java 17 runtime c789113](https://github.com/mateo-cogeanu/ps5-java25-homebrew/commit/c789113564deb0c6820513087e4447e5d168c3fb) routes java.io directory listing through the PS5 directory reader used by NIO. Failed reads still return null instead of exposing an incomplete or fabricated empty list. Both signed worker builds contain the new implementation. No world data changes are required.

An isolated host JVM exercised the patched JNI body with a host directory adapter, including empty directories, 351 names, Unicode, symlinks, repeated enumeration and injected errors. The test emitted JNI checking warnings, including registration of the isolated test method. Target native audit, signed package audit, all 13 host launch checks, both linkage groups and launcher menu checks passed. The 19-file update over build 333 reproduced all 1,055 installed files.

Pending on PS5 are the 1.18 world picker, creation, save, return to Singleplayer and reload, plus regression checks on newer Java 17 versions.
