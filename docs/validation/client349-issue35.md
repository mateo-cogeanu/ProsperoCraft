# Build 349 · Issue 35 startup trial

PPSA99874 01.000.349 private diagnostic build. Full ZIP SHA-256 `47e1efc7860367530a9cc54f1e197c7a927c64605680d9e1159706d3717cae01`. Runtime, drivers, audio warmup, publisher inputs and SDL pins follow [348](client348-controlify.md).

The [reporter's startup traces](https://github.com/mateo-cogeanu/ProsperoCraft/issues/35#issuecomment-8257413332) show two Fabric and two Vanilla 1.21.11 launches reaching GLFW initialization and exiting with status -1 on firmware 14.42. A failed reservation was followed by successful direct metaspace allocation. Thread creation retries also occur in working sessions. Neither observation establishes the cause.

Only 1.21.11 requests a three-worker Minecraft background cap on both loaders to test lower concurrent stack demand. Heap size, processor count and distance settings are unchanged. PS5_STARTUP_SAMPLE records estimated thread group count and Java heap use at entry, shutdown and return when reached.

After a failed launch reopen the same instance's browser manager before starting any other game. Pair on port 8092, expand Crash diagnostics and download minecraft.log. The paired route matches the console-selected instance and last session marker across the three rolling log files. It limits the tail to approximately 512K characters, skips oversized lines and filters common sensitive lines. Review for personal information before sharing. Missing markers, clean exits and failures that replaced the marker with a reason code can leave no export. Collect the startup log separately on port 8765. Save files after each attempt.

All 21 default and 14 native checks passed after rerunning the default suite following a launcher fixture timeout. The signed package audit and reconstruction of all 1,060 files with the 15-file update passed. Twelve packaged launcher cases checked worker selection and audio warmup. Paired HTTP tests exercised rotation, filtering, incorrect instance, missing session and unauthenticated access. Physical PS5 launch, log export, gameplay and shaders on this build remain unverified.
