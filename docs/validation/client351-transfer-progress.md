# Build 351 · Browser and console transfer progress

PPSA99874 01.000.351 private test candidate. Package SHA-256 `082caca088cb95d120257791ad8dcfdeb8e399fffdea9bae570fbe12f3f3f76c`. Runtime, drivers, publisher inputs and callback diagnostics follow [350](client350-imports.md).

The launcher shows the filename, phase, bytes, smoothed rate and estimated time for each phase. World extraction counts decompressed bytes written, excluding skipped files. The paired browser requests newline-delimited progress on its existing PUT. Ordinary uploads and older clients retain their original JSON response. A streamed response begins before installation completes, so only a final result record means success. The server renews session validity on successful installation. The browser cookie lifetime allows for extraction.

The 21 default and 14 native checks passed. An initial large-file test found a suppressed final byte count when the preceding event also rounded to 99 percent. After correcting that condition, the socket suite and large-file test passed again. The packaged manager with a 64 MiB JVM heap accepted a synthetic 2,148,532,536-byte ZIP and emitted 22 extraction updates through 2,148,532,283 bytes. The extracted payload length and installed list matched. Tests covered a damaged archive, split and coalesced browser events, speed and time formatting, menu and package audits and reconstruction of all 1,064 files from 348, 349 and 350.

Physical PS5 layout and transfer behavior, browser buffering on actual devices, gameplay and shaders remain pending.
