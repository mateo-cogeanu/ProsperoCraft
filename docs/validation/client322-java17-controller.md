# Build 322 • Java 17 controller startup

PPSA99874 01.000.322 is a local hardware test. Full ZIP SHA-256 `efbb6a38b639c3e161d0988dd7f99ca6ac33f80bf5a6a3abce697e4ea65af0e3`. Uses the same runtime revision and storage adapter as [321](client321-java17-cache-paths.md).

The maintainer reached the Vanilla 1.20 narrator screen on 321 with blinking text and no controls. The live Java 17 log confirmed that SDL found the user but scePadOpen failed. After process replacement the Java 17 entry initialized user services but skipped scePadInit. The SDL port expects the bootstrap to initialize the controller service.

Both Java 17 workers now initialize the pad service, open and release the initial user handle before SDL, and log the results. The Java 17 vertex adapter also tries glFlush before the next array buffer upload after dynamic quads matching the full-bright 28-byte vertex layout. Other geometry can match this heuristic. Check frame pacing as well as blinking.

Host SDL controller, temporary input and handoff fixtures passed. Both worker ELFs show the expected initialization order. Sanitizer fixtures passed for mapped and standard uploads, including a check that index buffer writes do not trigger the flush. The signed package audit and 13 host parser checks passed. The 12 changed files over 321 reproduce all 1,051 installed files. Console pointer movement, clicks, text stability and world entry remain pending.
