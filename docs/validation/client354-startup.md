# Build 354 · Startup isolation after 353 shutdown

PPSA99874 01.000.354, private test ZIP SHA-256 `2efccc7b272f1d0ee6894de21304e95801dd18d0d57516fdbf9e8dd6a55183a7`. Inherits the runtime, Fabric and graphics inputs from [353](client353-java17-fabric.md), with the original [352](client352-callbacks.md) native frontend.

The maintainer reported a console power-off before seeing any ProsperoCraft screen after the 352 → 353 FTP overlay. Do not retry 353. Reconstructing the overlay locally reproduced the full ZIP contents. FTP was unavailable, so no remote bytes or crash logs were verified. The startup path presents the native frontend before starting the Java launcher. The Java 17 process and its heap are selected only after a game launch. No specific cause for the shutdown has been established.

354 restores the 352 native settings layout and 68-character Java 17 handoff. The package audit requires an exact match to the original 352 native ELF and signed executable. The native footer and native startup logs identify 352. The installed application metadata and Java launcher identify 354. Use a full folder and verify the transferred files before launch. A native version string alone cannot distinguish the two builds.

- Launcher eboot.bin SHA-256 `4e8613d3cf88d97eda98e545b8bc07aebd4f57e2619944928244c32688c05791`
- Java 17 worker 331 SHA-256 `48ab4f3f604e1505fadc7d993e20996169ac27174807e282359dbd5be42543dc`
- Java 17 worker 332 SHA-256 `b9ce501cc2f62d01037fa2a164ba822d6d56ee6775b0155542633104906f560a`

For a Java 17 instance, Instance settings offers the regular settings or Java 17 memory. The shared preset is written as one digit before launch. Only regular, single-byte files containing 2–8 are accepted. Missing or invalid input selects the previous 2 GiB worker fallback. The launcher default remains 4 GiB.

All 21 default and 14 native checks passed. Additional checks covered the settings menu and preset transfer, native preset bounds and fallback, all 13 Vanilla handoffs, the three Fabric profiles, package audit, and byte comparison of all 1,066 extracted files. PS5 startup, games, shader behavior and resolution of the reported shutdown remain unconfirmed. No release authorization.
