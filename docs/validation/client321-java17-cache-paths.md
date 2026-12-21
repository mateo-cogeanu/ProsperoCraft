# Build 321 • Java 17 launcher archive paths

PPSA99874 01.000.321 is a local hardware test. Full ZIP SHA-256 `dede87bb3220da825e0d67507f519e93ce1ef073651e1158a955eb11db7b8459`.

The maintainer downloaded Vanilla 1.20 on 320 and reported that Play closed the game. The retained PS5 Java 17 stage report shows successful management checks and receipt of the launch classpath. HelloLts.mountClient then threw FileSystemException at UnixPath.toRealPath before mounting the original client JAR. The native bootstrap recorded -1708. The log did not capture the underlying errno.

The [LTS runtime change](https://github.com/mateo-cogeanu/ps5-java25-homebrew/commit/134b7c34edd4163b96c627f1ef4f9fb2edbc7458) allows the Java 17 workers to use the descriptor-based path walk for the cache and instance directories under both library locations. The packaged demo already had this behavior for its bundled JARs. Each path component must open without following links. The launcher retains build 320 download recovery. No save or cache data is migrated.

The host JNI fixture exercised the original 1.20 client JAR with native realpath denied. ZipFS mounted, resolved the asset marker through a jar URI, closed and reopened. Link, missing-file and out-of-scope checks passed. Both worker ELFs contain the four selected roots and call lts_nio_realpath from the NIO JNI entry. Signed package checks passed. Applying the 12 changed files to 320 reproduced all 1,051 installed files. The 13 host parser checks and both LWJGL linkage checks passed. Console launch and gameplay remain pending.
