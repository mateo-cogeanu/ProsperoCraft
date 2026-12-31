# Build 347 · Terrain workers and legacy text trial

PPSA99874 01.000.347 private test candidate. Package SHA-256 `8f2f5b627bfc00fd555373d5f1d3c48136569f96a1274235a2a93f1d4da0df68`. Runtime, OpenAL warmup, publisher inputs and graphics libraries follow [346](client346-fabric-audio.md).

On firmware 14.42 the maintainer reported that both Fabric versions worked with audio on 346. Chunk generation felt slow and 1.21.1 text flickered. Retained logs show both warmups completed, 1.21.1 requested the legacy upload policy and exited cleanly. The 1.21.1 spawn preparation interval was 5,096 ms. The longest recorded safepoint was about 3.4 ms. This sample provides no sustained chunk throughput or 1.21.11 timing.

Both clients bound worker count by available processors minus one. Java 25 reports seven processors in this trial, which may affect other pools. The Minecraft background worker cap stays at five except for Fabric 1.21.1 and 1.21.11, which request six. No distance settings change.

For 1.21 and 1.21.1 the Zink adapter now uses the existing mapped upload path for small dynamic full-bright quads. It submits previous glyph work before buffer reuse and falls back to original data on failed map or unmap. The vertex layout check is a heuristic. PS5_GUI stages report resolver installation, first use and fallback.

All 21 default and 14 native checks passed. Ten packaged launcher cases verified worker properties. Menu checks, package audit and reconstruction of all 1,060 files from the 11-file update passed. The simulated GL driver test passed with address and undefined behavior sanitizers. Run with `clang -std=c11 -fsanitize=address,undefined -Iclient/ports/zink tests/zink/legacy_upload.c -o build/verify347 && build/verify347`. Physical startup, audio, glyph stability, chunk speed and shaders remain pending.
