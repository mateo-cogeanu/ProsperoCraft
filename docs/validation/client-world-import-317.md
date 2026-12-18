# World import test 01.000.317

Local PS5 test only. Use the existing PPSA99874 install and Java 25 runtime. No change to playable versions or loaders.

To reproduce the source selection, export commit `3271cb7` with git archive. Apply the 317 version changes to `client/launcher/java/ProsperoLauncher.java`, `client/startup/ClientStartup25.java`, `tools/package_client_121.py` and `tools/audit_client_121.py` from this commit. Package with the same Java 25 inputs as 316. The audit’s checkout HEAD refers to the enclosing repository, which also contains experimental LTS work. The isolated source export excludes that work.

The signed package passed the package audit. All 932 extracted files matched the ZIP. Runtime, graphics, LWJGL overlay and native group hashes matched 316. All 21 fast host checks passed.

ZIP SHA-256 `cccdfbdf2d5d9852455be4be60867392c4808a23cae6ebbaaec02b3aef0f93a6`.

Pending on PS5, import a backed-up [Java world](../client-local-management-170.md#bringing-a-pc-save-to-singleplayer) and verify terrain, inventory, saving and reloading. Repeat the upload to confirm the existing save stays intact.
