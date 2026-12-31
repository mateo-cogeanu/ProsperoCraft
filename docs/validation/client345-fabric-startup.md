# Build 345 · Fabric startup trial on firmware 14.42

PPSA99874 01.000.345 private test candidate. Package SHA-256 `ac65ff8e1acd50784f69c9e159fd33918f1b0342ee40b21f0a6658352a125752`. Runtime, renderer, Java 17 workers and publisher inputs follow [344](client344-labels.md).

On 342 the maintainer reported that 1.21.11 and 1.21.1 Vanilla reached gameplay while both default Fabric instances crashed on firmware 14.42. Both retained Fabric launch sections reached GLFW and Zink context setup with Loader 0.20.1. Ten small native library name allocations returned ENOMEM across those two sections. Every recorded fallback succeeded. The 1.21.1 report reached resource reload and OpenAL context creation. No conclusive fatal site was captured. The observations support testing lower concurrency and do not establish firmware causality or a failing mod.

The two Fabric versions now request at most three shared background workers before Knot starts. This also affects terrain generation for the session. Both publisher clients read max.bg.threads when sizing their worker pools. The 1.21.1 Fabric launch also skips the optional frame timing daemon. The existing GUI vertex upload workaround for 1.21 and 1.21.1 had stopped activating after build 317. The Zink path now selects it by game version for both loaders.

All 21 default and 14 native host checks passed. Separate packaged launcher checks exercised both loaders on 1.21, 1.21.1, 1.21.10, 1.21.11 and 26.4.1 in isolated JVMs. Only the two target combinations changed from five workers to three. Menu checks, package audit and reconstruction of all 1,060 files using the 12 changed files from 344 passed. Physical 345 launch, world load, text rendering and shaders remain unverified.
