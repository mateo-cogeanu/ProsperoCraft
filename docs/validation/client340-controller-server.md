# Build 340 controller shortcuts and server restart

PPSA99874 01.000.340 local test candidate. ZIP SHA-256 `048682fdf7312bcd0c2ae122ad1905d47680ced3be7c071f5b5ae032af00f239`. Dependency and runtime pins, Java 17 workers and graphics inputs follow [339](client339-hold-progress.md). Rebuilt the native SDL input path and launcher.

Settings → Controller keybinds offers seven menu keyboard shortcuts and separate left and right touchpad click actions during gameplay. Existing profiles keep the default shortcuts and unassigned split clicks. A single contact selects the side, and release sends the action unless a chord took priority. This targets the built-in SDL controls. Controlify and the Java 17 workers are unchanged.

The paired browser manager offers Restart server after a successful Save and stop. Restart checks the selected instance and EULA and uses normal server preparation. Pair again after relaunch.

The 21 default and 14 native host checks passed. Additional tests covered the controller picker, persistence and reset, simulated input, the Java 17 catalog and dialog cancellation. The packaged launcher passed browser script syntax and offline restart guards for status, instance identity, duplicate requests and consent. The fixture blocks downloads after preparation begins. The package audit passed. All 1,058 files matched after overlaying the 22 changed files on 339.

Physical PS5 verification is pending. Check both touchpad halves, chord priority, keyboard shortcuts, save and stop followed by restart of the same world, pairing and shader rendering. No console logs or hardware results yet.
