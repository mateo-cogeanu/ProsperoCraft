# Java 17 nested dimension saves after build 325

The retained Vanilla 1.20.1 console report from the build 324 investigation shows FileOutputStream.open0 failing with ENOENT on DIM1/data/raids_end.dat and DIM-1/data/raids.dat in the same server save. It does not record the result of the preceding directory creation. The two errors concern dimension raid state. They do not establish whether other world data was saved successfully.

Builds through 325 use a Java 17 File.mkdirs canonicalization fallback specific to /download0. The affected world was under /data/ProsperoCraft/library/instances. Both launcher worker groups already pass this root to the runtime for NIO.

[Runtime revision a027bb87683128612064185676f78529315d148c](https://github.com/mateo-cogeanu/ps5-java25-homebrew/commit/a027bb87683128612064185676f78529315d148c) extends Java 17 File canonicalization to registered roots when realpath returns EPERM. Rebuild both workers against that revision for the next candidate. Existing packages are unchanged.

The disposable JNI test reproduced failed parent creation under injected EPERM before the fix. Afterward it created both directory trees and wrote and read each file twice. Link and sibling-root checks passed, as did the ZipFS and registry tests. The rebuilt PS5 resident Java and NIO objects linked together with the file adapter resolved using the four launcher roots.

Hardware confirmation is pending. With a fresh test world, save, exit and reload. Check the console log after both saves and confirm both dimension files exist and contain readable data. The test does not recover previously unsaved state.
