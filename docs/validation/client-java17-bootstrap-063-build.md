# Java 17 Minecraft 1.20 probe 063

062 stayed on the dirt screen with a moving pointer and menu music. The world folder contained an empty temporary level file. The startup trace reached FileOutputStream.open0 and Deflater.init at 136 seconds with no subsequent native deflate call observed. The new VM trace segment recorded one libjava request for OutOfMemoryError. The last young collection left 287 MiB occupied out of 647 MiB. This suggests native compressor allocation failure. No stack trace identifies the exact allocation.

[Runtime patch 0028](https://github.com/mateo-cogeanu/ps5-java25-homebrew/commit/6a88890bdb98b19e9923533c6dd34ca4bd7ac7d6) routes the Java 17 Deflater stream and zlib work buffers through the native scratch allocator used by Inflater. The Java heap settings, input, graphics and existing saves are unchanged.

The target build and 1.20 host bootstrap passed. The extracted JNI init/end routines passed sanitizer checks with real zlib, raw and wrapped round trips, invalid settings and allocation failure injection. The no-follow metadata regression passed. Target disassembly confirms allocator and release calls. Signed integrity and eight incremental entries passed verification. World load, save and reload still need PS5 testing. Text flicker remains unresolved.

| Local artifact | SHA-256 |
| --- | --- |
| Full package | `eea4ec5408283a2d26621758fd6a93271727274cfc6f511da94b55e9a3ace822` |
| Increment from 062 | `8b5ea86686ec13ce9c541ffee22865dc326f4d325bd4ef717558a3c7901ecaa6` |
| Symbol ELF | `fe095aa0ee2a2c8fa23b935a66ccf801bcb3086f818eef78bbf27a9e779cd136` |
