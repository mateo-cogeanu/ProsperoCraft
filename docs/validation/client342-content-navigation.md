# Build 342 · Launcher navigation

PPSA99874 01.000.342 private test candidate. Package SHA-256 `3c7013d22d0d116791a38fb3ee20f3f46be888683c7574f07130e2d1707a0acf`. Runtime, Java 17 workers, graphics, SDL and LWJGL 3.3.3 inputs follow [341](client341-content-touchpad.md).

The launcher adapts tab navigation, controls and Lucide artwork from [Shadow1363's MCVR v1.20](https://github.com/Shadow1363/MCVR/tree/924164227d1eca5d91ea0aacaa1a4d37a63b83e8). See [MCVR attribution](../../notices/MCVR.txt) and [Lucide credits](../../notices/Lucide-LICENSE.txt). The package audit compares the included license with the repository copy. No MCVR runtime, storage root, title ID or palette is imported.

Browse and Installed use actions 40 and 41. Tile actions keep IDs 4 through 35. The Java and native interface remains at 135 fields. Within a launcher session the content screen remembers view, search, filter, offset and focus by instance and category. Square opens details. Installed Fabric metadata is read from the bounded top-level manifest on a worker. Missing metadata leaves the filename and local state available. Approval lists, alternate version selection, modpacks, world management and VR are separate work.

The first internal candidate cleared the detail text. After correcting that field assignment, 21 default checks and 14 native checks passed. Additional coverage included all 16 icon targets, uninstallation of the intended fixture file, details and focus restoration, controller persistence, Java 17 catalog, restart guards and host Vulkan rendering. The preview fixture was updated from 131 to 135 fields. The final package audit passed. Applying the 15-file update to the exact 341 extraction reproduced all 1,060 files.

Physical console testing is pending. Check navigation on controller and mouse, theme contrast, details for installed and remote items, queue actions, uninstall cancellation, returning to two different instances, controller shortcuts and server restart. Verify gameplay and shader rendering before release.
