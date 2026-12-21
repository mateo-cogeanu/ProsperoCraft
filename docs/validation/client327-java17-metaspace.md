# Build 327 • Java 17 early metadata reservation

PPSA99874 01.000.327 is a local hardware test. Full ZIP SHA-256 `a415e5793a033250fbf2533112a2a4ddb59b96e43b2f665152f236e84009094d`. Launcher graphics compatibility inputs, C2 tier 4, frame sampling, heap and rendering settings follow [326](client326-java17-profiling.md).

The maintainer reported a crash while creating a world. The retrieved Java 17 fatal error report from process 114 shows Worker-Main-5 failing to reserve another 16 MiB metaspace node in virtualSpaceNode.cpp. Five nodes held 80 MiB reserved and 79.19 MiB committed. The console log contains no raid save failure in this run. The separate VM trace was inaccessible over FTP, so the underlying mapping refusal is unconfirmed.

[Runtime 3b68dc7f736effd4c55fc119e5bdaaa557a4aa51](https://github.com/mateo-cogeanu/ps5-java25-homebrew/commit/3b68dc7f736effd4c55fc119e5bdaaa557a4aa51) requests eight root chunks for the initial Java 17 metadata node. If that reservation fails it retries with four, two and one. Later nodes retain the single-root policy. Commit remains on demand. A smaller initial reservation could still reproduce the late failure.

The target HotSpot and native audit passed. An extracted host test with simulated mapping limits checked the first reservation, each fallback, total failure and subsequent growth. Both workers retain the profiling lock and save path adapters. Signed package audit and 13 host parser checks passed. Applying the incremental files over 326 reproduced the full installation.

Pending PS5 testing includes startup, fresh world creation, gameplay, dimension saves, reload and clean exit.
