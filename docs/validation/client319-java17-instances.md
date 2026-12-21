# Build 319 • Vanilla Java 17 instance test

PPSA99874 01.000.319 is a local hardware candidate. Package SHA-256 is `ab8d20426bfd9d84cc2b14fa6f272d0bc933f180ea410ea987052c38a892d9d9` (197,207,306 bytes). The two signed executables share a single Java 17 image and add 167,049,639 installed bytes. The base app retains its 8 MiB growth check against 204. The audit separately caps these additional files at 160 MiB and checks every recorded worker file. All 1,049 extracted files matched the ZIP.

The maintainer reached a world in the separate 069 demo. Blinking was reported. No console result is recorded for the 070 mapped vertex uploads retained here. The initial local 318 integration checked five clients, then 319 added the eight earlier releases. Neither main launcher build has PS5 confirmation.

| Vanilla releases | Runtime | Native binding |
| --- | --- | --- |
| 1.18, 1.18.1, 1.18.2 | 17 | 3.3.1 compatibility trial |
| 1.19 through 1.19.4, 1.20 and 1.20.1 | 17 | 3.3.1 |
| 1.20.2 through 1.20.4 | 17 | 3.3.2 |

The Java 25 launcher provisions original clients and their libraries through the instance installer. For 1.18.x it substitutes the seven 1.19 publisher LWJGL 3.3.1 modules for 3.2.2 and uses the 1.18.2 logging set. No game JAR is patched or bundled. A sealed one-use request carries the verified classpath, account arguments, paths and resolution through process replacement. Its random key travels in the process launch arguments. The worker consumes the request, checks the binding, loads Vanilla and requests a fresh launcher on exit. Existing 1.21 and 26.x routes remain on Java 25. No older Fabric or Forge route is enabled.

## Reproduction and limits

Use runtime source `d3dd1466fc47c3b3043f3b64f4ca9a0e9ee87eeb` and the existing 070 native inputs. Run package_java17_bootstrap.py with --launcher-worker, without --game-assets, once for --version 1.20 with the Java 17 3.3.1 binding and once for 1.20.2 with Java 17 3.3.2. The intermediate staging directories are not installable titles. For package_client_121.py and audit_client_121.py use 319 and the 317 launcher inputs, including the Java 25 LWJGL 3.3.3 source tree from `3271cb7c9460369b6a5affc0415d441eb42c7b40` in an isolated source copy so the Java 21 work remains separate.

Run tools/test_java17_instances.py with --app pointing to the extracted title, --java17-home, --java25-home and --cache containing verified publisher metadata, original clients and libraries. On the host, all 13 transfers rejected modified packets and reached the original missing-arguments check without signing in. The two groups resolved 298 and 285 LWJGL method descriptors respectively and seven fields each. Existing launcher routes and Vanilla-only selection passed. These checks do not execute PS5 graphics or process replacement.

Start with a fresh 1.20 Vanilla instance. Check download, Play, world creation, save, reopen, Quit Game and return to the library. Then test 1.20.4 and 1.18.2 before the remaining versions. Use disposable worlds. Earlier launcher builds do not recognize the new version IDs. Preserve a library backup before testing or downgrading. Java 21, mods and Forge remain separate work.
