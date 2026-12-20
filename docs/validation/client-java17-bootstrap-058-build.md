# Java 17 Minecraft 1.20 probe 058

The maintainer reached the narrator prompt on 057 with working audio and frequent text flicker. This confirms progress beyond 056. The cause of the earlier exit remains unknown.

PPSA99878 version 01.000.058 keeps the 057 runtime, heap and audio path. The probe now enables the same OpenGL buffer adapter used in [build 300](client300-legacy-gui-upload-2026-11-23.json). It discards the previous store before nonempty dynamic vertex uploads up to 256 KiB. Only the Java 17 probe packager opts in. The shared LTS linker and pinned graphics inputs are unchanged.

A host ASan/UBSan fixture checked opt-out, repeated maximum-size uploads, unrelated lookups, oversized uploads, null data, different targets and static usage. Target disassembly shows the Zink resolver jumps to the adapter, which calls the original resolver and checks the SDL hint. Signed integrity, OpenAL paths, graphics startup order and all four incremental entries passed local checks. The Java class image matches 057. Narrator text, menu stability, audio and world loading need console testing.

| Local artifact | SHA-256 |
| --- | --- |
| Full package | `4e8dd20da899fcb7f275c651728fe71936aeda4932dd255deb7860dd85e53dda` |
| Increment from 057 | `b231c6e5fcd317f1cf6c1e2a66d94eeecab9ba2f9f0ddd428bcb4438f626a4ea` |
| Symbol ELF | `3c0adbd4fd6b8583e0d59d69dddc968681493aa45c37d15f7edb576fa28198d1` |
