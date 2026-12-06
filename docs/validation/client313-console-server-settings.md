# ProsperoCraft 01.000.313 console server settings candidate

With a stopped server selected, choose **Settings** beside **Start server**.
The PS5 editor covers the instance name, server list name, world seed, game
mode, difficulty, player limit, whitelist, PvP, view and simulation distances.
Circle returns to the selected server. Confirmed edits are saved for the next
server start. The world seed stays locked once the world directory exists.

The PS5 and browser use the same validated settings writer. The browser stays
paired while the PS5 editor is open and temporarily disables edits. It sends
only the settings changed in its own form. The live browser response now
includes the active server name, its ID and the saved instance list.

All 21 fast and 14 native host checks passed. The host fixtures exercised
console input, a 128-character seed, the existing-world seed lock, numeric and
gameplay options, isolated instance settings and the paired HTTP response.
A Chromium fixture checked the browser editing lock and that saving a
browser edit preserves a different setting edited on PS5. The native Vulkan
preview was visually inspected. The signed package passed the independent
audit.

| Artifact | SHA-256 |
| --- | --- |
| PPSA99874 01.000.313 package | `1668a93840396185790f339970733cc15eed889023c3f60f820ef596879e178f` |
| Matching symbol ELF | `011565b554bea5951b7a6431c1b6c1f21a533be5bae81fc482ff7ad7c994149a` |

Exact-build physical PS5 verification is pending, including settings entry,
pairing and starting a server with the saved settings.
