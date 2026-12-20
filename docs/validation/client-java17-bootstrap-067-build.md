# Java 17 Minecraft 1.20 probe 067

066 returned from VM creation and reached original Main initialization. C1 logged level 1 compilations through 8.82 seconds. The fault recorder captured SIGSEGV on a page boundary with a generated-code PC candidate. This is consistent with a polling-page fault but the exact instruction and cause of termination remain unconfirmed. No new OOM marker appeared.

Disassembly of 066 showed that HotSpot called FreeBSD procctl before checking for stack overflow or a safepoint poll. [Java 17 patch 0030](https://github.com/mateo-cogeanu/ps5-java25-homebrew/commit/c875871025f6a6b4449db8cd8e28b6def3b691e7) adopts the PS5 exclusion from Java 25 for the desktop stack-gap adjustment. The C1 configuration remains unchanged. The bounded compiler log now includes safepoint events.

The Java 17 target rebuild, host Java 17 and 25 signal triage fixtures, 1.20 host bootstrap and terrain calculation comparison passed. The linked handler retains stack overflow and poll stub handling without the procctl call. Signed integrity and eight incremental entries passed verification. Startup, world load and performance remain pending on PS5. No change targets the remaining text flicker.

| Local artifact | SHA-256 |
| --- | --- |
| Full package | `c518aab5a70e54e3e7f0f1e15562ba0b2795d92b4b1662687acf2b5c64ef1734` |
| Increment from 066 | `a5f47e90d3a130c6d4535edabf50c287d7e931eed6c740eafb8a8e2c33990d76` |
| Symbol ELF | `0035ab26281cc20bfc55e233ec91b32f864edd8446aeac115f7d5e838d39fcdb` |
