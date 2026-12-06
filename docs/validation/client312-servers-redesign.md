# ProsperoCraft 01.000.312 Servers redesign candidate

PPSA99874 shows a persistent instance list beside the selected server on PS5.
Controller focus can move through the list without changing the saved selection.
Press X to select a server, Right to reach its main action, or Up from the first
instance to create one. While hosting, the selected server shows the join
address and player count. The browser address, pairing code and QR code stay
together in the details panel.

The paired browser uses the same instance and detail layout, stacked on narrow
screens. Creation opens a short form. Settings, rename and the online console
are disclosed on demand. The 311 instance records and directories are reused,
including saved seeds and existing version-based worlds.

The 21 fast and 14 native host checks passed. The browser HTTP fixture was
rerun after the final layout adjustments. Host Vulkan previews were inspected
for offline and running states. Chromium fixtures at desktop and 390 px widths
checked instance switching, creation, start and stop states and layout overflow.
These fixtures use mock server state and do not run Minecraft. The signed
artifact passed the independent package audit.

| Artifact | SHA-256 |
| --- | --- |
| PPSA99874 01.000.312 package | `54575047d7042a4081eeca5d6a2865796fdcccbf3ba7b55f235deba62bfb37af` |
| Matching symbol ELF | `7c2665cf31cc6b9bd3016b1d8976c8796bc27d9d183d374eba5b0d64d7fe9192` |

Physical PS5 verification is pending, including controller navigation, QR
pairing, first start with EULA consent, joining from the LAN and saving on stop.
