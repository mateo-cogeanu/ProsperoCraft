# Build 350 · World imports and callback diagnostics

PPSA99874 01.000.350 private test candidate. Package SHA-256 `653d14698d0d3d52fdfbc6e2edac5a4cb59c3c82f4565992c741a07765ae43a5`. Runtime, drivers, publisher inputs and audio follow [349](client349-issue35.md). The LWJGL 3.3.3 native group uses the same pinned inputs and 512-page reserve with a rebuilt diagnostic adapter.

## Issue 38

The pairing code rotates independently of accepted uploads. A long upload could exhaust its time budget during extraction or leave an expired session for the subsequent refresh. The launcher shows BUSY during mutation. Successful PUT responses refresh the paired session and browser cookie for 15 minutes. Idle polling cannot extend access. World extraction gets a separate size-based deadline and the browser allows for both phases. Limits remain 16 GiB each for ZIP and unpacked data.

A socket test advances the clock during a world upload, crosses the original deadline during extraction, checks immediate listing and verifies idle expiry. A separate local test against the packaged launcher with a 64 MiB heap sent a 2,148,532,536-byte ZIP containing synthetic Java level data and a 2,049 MiB stored payload. HTTP 200, extracted payload length and save listing passed. PS5 import and actual playability remain pending.

## Issue 35

The reporter's 349 logs show libffi callback preparation errors in Vanilla and Fabric 1.21.11 and Vanilla 1.21.1. The three-worker test did not prevent the failure. Build 350 restores 348 worker counts and records up to eight preparation failures with stage, status and errno. Only the protection stage directly reports a system call failure. Retrieve Previous native stderr after reopening and look for PS5_LIBFFI prepare failed. This is diagnostic only.

All 21 default and 14 native checks passed. The x86-64 libffi reserve test with sanitizers passed 3,200 concurrent callback lifetimes and negative controls. Six packaged worker cases, menu checks, package audit and reconstruction of all 1,060 files from both 348 and 349 passed. No PS5 or shader acceptance yet.
