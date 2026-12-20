# Java 17 Minecraft 1.20 probe 059

The maintainer reported blinking narrator text and no controls on 058. The live bootstrap log showed the legacy hint and successful flip submissions. Java continued collecting memory past 150 seconds. The SDL fallback requires explicit opt-in after the preview releases its controller. The probe omitted that setting.

PPSA99878 version 01.000.059 enables the Vanilla SDL controls before GLFW startup. Release the launch button, move the menu pointer with the right stick and click with Cross. The Java 17 package also tests an empty allocation and a full-range glBufferSubData write for small dynamic vertex uploads. The resolver logs setup and the first matching upload, and leaves the original function in place if glBufferSubData is missing. Other packages retain the existing upload behavior.

Host sanitizer checks passed for the original and split paths including repeated uploads, size limits, data pointers and fallback. Temporary input, input handoff and SDL pad platform tests passed with simulated hardware. The signed package passed integrity checks. Disassembly confirmed the hints precede Zink screen preparation. All four incremental files match the full archive. Console input, text stability and world loading remain pending.

| Local artifact | SHA-256 |
| --- | --- |
| Full package | `b3d991bcca87c554a7cd4f49a77dce5ec9a3b49f9f03c43e00e3eebc3fb10ba0` |
| Increment from 058 | `fedf4a2a1658d5b01cc0a20672b7121e8a7a4ecb8a5f80e01b0b963eca875eeb` |
| Symbol ELF | `89acef900172b913e944aadc9fd16a43ad1faafffa40d36346d590ad42fb73d8` |
