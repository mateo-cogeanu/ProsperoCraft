# Build 337 • Java 17 entry class preflight

PPSA99874 01.000.337 local PS5 test. ZIP SHA-256 `8e378f428c523edd4df1dfcbc5661d6a7d7dd537954b40e15f807487b33d83c4`. Runtime [bc5c1e2](https://github.com/mateo-cogeanu/ps5-java25-homebrew/commit/bc5c1e21ce8285e96a4ef160f38726cc50150d06), graphics and publisher inputs follow [336](client336-java17-parallel.md).

The reported 1.18 launch failure on 336 occurred after Parallel GC selection and successful JNI VM creation. Check 2 returned -1717 before the entry class reached JNI. The installed HelloLts.class matched the packaged 26,969 bytes. The old check combined open, read and EOF failures. The underlying cause remains unknown.

Both launcher workers now read the entry class into the existing bounded buffer during module image preflight and retain it across VM creation. Open and content failures have separate diagnostic markers. JNI still defines the class. Standalone diagnostics retain their original read timing. Both worker ELFs contain the preflight marker and the four-thread Parallel GC flags.

The extracted reader passed a host sanitizer check with the packaged class, missing file, short header, invalid magic and oversized input. All 13 host launch and catalog cases, both linkage groups and package audit passed. Twelve updated files over 336 reproduce all 1,056 files.

PS5 startup, terrain generation, GC pauses and save/reload remain pending. Test 1.18 first, then 1.20.2 for the second worker.
