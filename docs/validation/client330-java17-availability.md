# Build 330 • Vanilla 1.20.1 availability

PPSA99874 01.000.330 has ZIP SHA-256 `3d075484a0f536e0f4eaf02574593202582c969cc4c29a122798335b8c390e4f`. Runtime revision and graphics compatibility inputs follow [329](client329-java17-native.md). Both Java 17 worker executables are byte-identical to 329.

Vanilla 1.20.1 is the only launchable Java 17 selection. Other Java 17 releases stay in the catalog as Coming soon. The loader picker previews Fabric, NeoForge and Forge without permitting their selection. The existing switch to Vanilla when choosing a Java 17 release is reflected in the version list.

The packaged launcher passed host checks of all 13 Java 17 catalog rows, loader choices, blocked selections and launch rules, including a previous Fabric draft. The 1.21, 1.21.11 and 26.3 Vanilla and Fabric checks passed. All 13 parser fixtures and both linkage checks passed. The signed package audit passed. The ten changed files over build 329 reproduce all 1,054 installed files.

The maintainer confirmed world creation, save and reload on Vanilla 1.20.1 and shader rendering on a supported instance on physical PS5. The shader pack and profile were unspecified. Final label review and ProsperoStore approval remain pending.

The launcher and both workers reproduced their exact symbol ELFs with the original inputs and through the replacement OpenAL path. The source kit uses the launcher LWJGL 3.3.3 files from commit 3271cb7c9460369b6a5affc0415d441eb42c7b40 and Java 17 runtime 937df899842c424650ac0c7e5fdf24a6a83b23f5.
