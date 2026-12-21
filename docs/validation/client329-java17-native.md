# Build 329 • Java 17 native allocation fallback

PPSA99874 01.000.329 is a local hardware test. Full ZIP SHA-256 `9409cac4c975957169e551dc3e516a5628387dac7e3772f80b26f84c54dafecb`. Launcher graphics compatibility inputs, C2 tier 4 and heap settings follow [328](client328-java17-compiler.md).

The maintainer reported a crash during world creation. The retrieved Java 17 fatal error from process 129 identifies the 328 compiler flags and a failed 32,744-byte ChunkPool allocation in C2 while compiling dlf.a after 54.15 seconds. The code cache had over 36 MiB free and metaspace had reserved 128 MiB. The report does not establish the underlying mmap errno. The earlier process 124 used the older 144 MiB code cache settings.

[Runtime 937df899842c424650ac0c7e5fdf24a6a83b23f5](https://github.com/mateo-cogeanu/ps5-java25-homebrew/commit/937df899842c424650ac0c7e5fdf24a6a83b23f5) adapts the Java 25 native direct memory fallback to Java 17. After malloc fails and anonymous mapping returns ENOMEM, the allocator can request direct memory on demand. A shared ledger bounds this to 128 MiB and 4,096 live slots. Other mapping errors propagate.

The target HotSpot and native audit passed. A host kernel simulation exercised the reported allocation size, failed mapping rollback, failed growth with data preservation, denial and budget checks, and 1,600 allocations and releases across eight threads with sanitizers. Both worker ELFs contain the direct allocation and release code. The signed package audit and 13 host parser checks passed. Applying the incremental files over 328 reproduced the full installation.

Hardware validation of the fallback, fresh world generation, gameplay, save and reload remains pending.
