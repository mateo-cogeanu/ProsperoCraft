# Build 331 • Vanilla Java 17 test matrix

PPSA99874 01.000.331 is a local PS5 test candidate. ZIP SHA-256 `7f6c5558cc869db9a6bb4fee5fe502fd21a26bf1ae513e52857d54fed7838a9d`. Both signed Java 17 workers, runtime 937df899842c424650ac0c7e5fdf24a6a83b23f5 and the launcher graphics source pin 3271cb7c9460369b6a5affc0415d441eb42c7b40 follow [330](client330-java17-availability.md). The signed package audit passed. Six changed files applied over build 330 reproduced all 1,054 installed files.

The Vanilla picker enables 1.18 through 1.18.2, 1.19 through 1.19.4 and 1.20 through 1.20.4. Fabric, NeoForge and Forge stay unavailable for these versions. The packaged menu checks covered all 13 rows, including switching from a Fabric draft and rejecting blocked loader selections.

On the host, the packaged installer used current Mojang metadata with cached publisher files and downloaded missing assets in an isolated cache. Each version passed installation, receipt verification and offline refresh. The packaged Java 17 receiver consumed launch data from each refreshed receipt, mounted the client through ZipFS, checked the built-in resource roots and blit shader, checked the LWJGL revision and reached the original argument parser's missing-credentials gate.

The offline fixture in tools/test_java17_instances.py also passed all 13 releases and resolved both LWJGL binding groups. No PS5 native graphics initialization or world loading was exercised on the host.

On PS5, test 1.20.2 first for the switch to LWJGL 3.3.2 and 1.18 for the older library overrides. Use a fresh world for each version, save, return to title, reload and quit. Console results for build 331 are pending.
