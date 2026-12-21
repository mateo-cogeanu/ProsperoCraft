# Build 320 download recovery

PPSA99874 01.000.320 is a local PS5 test. ZIP size 197,212,714 bytes, SHA-256 `9a9fd986576f8618f2750e7ce45642fe788aafd1bc3f2aec440af43711d20f9c`. Built using the [319 runtime and binding inputs](client319-java17-instances.md) with the same signed Java 17 workers. The package audit passed. The nine changed files over 319 reproduce all 1,051 installed files byte for byte.

Build 319 displayed only the host name for an injected UnknownHostException. Live PS5 logs were unavailable, so the precise console failure remains unconfirmed. Both Download and Download and Play use the same installer.

The installer tries launchermeta.mojang.com for transient piston-meta failures. Repeated DNS failure allows time for the packaged Java 25 negative cache to expire. Retries are bounded and cancellable. The installer checks cached version metadata against the catalog SHA-1 even on a full download and saves checked metadata before requesting assets. Full repair still hashes all files. A bad catalog cannot replace a locally usable catalog in the malformed-response test.

On the Mac, a simulated DNS failure for piston-meta with real network access for the alternate host returned the catalog and all 13 Java 17 release metadata files with matching hashes. Failure on both hosts produced a DNS message. The launcher instance suite passed, including failover for the asset index, damaged metadata, interrupted installation, truncated payload progress and cancellation. The packaged Java 17 handoff and original client parser tests passed for all 13 versions. Hardware download, process replacement and gameplay are pending.
