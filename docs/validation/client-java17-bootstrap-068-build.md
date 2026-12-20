# Java 17 Minecraft 1.20 probe 068

The maintainer reached gameplay on 067. The integrated server recorded one player in Demo World, then exited with status -1 at about 148 seconds. Its tick-loop report identified Commons IO FileUtils.requireCanWrite rejecting the existing player stats JSON. The file was present with 171 bytes. Earlier saves of raid data also failed because the Nether and End data directories were missing. The native errno behind the Java write check was not captured.

[Runtime patch 0031](https://github.com/mateo-cogeanu/ps5-java25-homebrew/commit/0291e0130dfca75ab8e7537ed4b3498753a0ec1a) handles EPERM on a Java 17 write check by verifying an actual non-creating, non-truncating write open and regular file metadata. Native open failures still fail. The save path fallback checks existing path components without following links when realpath is unavailable under download0, allowing File.mkdirs to locate existing parents. No saved data was edited. C1, five workers and the heap policy are unchanged.

A disposable Java 17 host VM with injected pathname failures exercised the patched JNI code and Commons IO 2.11.0. Tests covered repeated stats writes, preserving contents during a write check, missing files, EACCES, links and both dimension directory trees. The target VM rebuild, host client bootstrap, no-follow, event and compression tests passed. Console autosave, save and reload remain pending. No change targets text flicker.

Signed integrity and all twelve update entry checks passed.

| Local artifact | SHA-256 |
| --- | --- |
| Full package | `74f240abe755d3cb7f690cebee3cb5acf4d757f9148fdbd87f9d12b8517dcdea` |
| Increment from 067 | `d1a00d5823eadd4345ccc71f829c1d8d8fe986f2f84a21949a7ac87be04fd1f9` |
| Symbol ELF | `969d2c943feedef430101a56db5bff39ccfac57bf857b3a71b57da0b83dc4105` |
