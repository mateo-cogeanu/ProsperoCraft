# Minecraft 1.20 Java 17 VideoOut handoff test 049

Build 048 got past the ACO allocator failure on PS5. Minecraft reached Zink
swapchain creation at 1920×1080 with two images requested. The first
VideoOut open returned `0x80290009` while the probe menu held the display.
After the menu released it and Java started, the swapchain path retried and
the system returned `0x802900ff`. Swapchain initialization returned `-3`
and Minecraft requested JVM exit with status `-1`. The native fault report
matched build 047 byte for byte, and no new Minecraft crash report appeared.
The underlying reason for the second PS5 service refusal is unconfirmed.

Build 049 releases the probe menu's display at row 2. It initializes the GPU
constructors and opens VideoOut with the existing Mesa WSI owner before GLFW
or JVM startup. Mesa retains a successful handle for the game. If the first
open fails, the probe allows the existing delayed retry and reports a
repeat failure before launching Java. A nonzero VM exit also requests a PS5
notification with the exit status. The linked binary confirms the
VideoOut and GLFW calls precede JVM creation.

The signed package passed the target native ELF and runtime image audits.
The four incremental ZIP entries match the full package byte for byte.
The publisher assets match build 048. All 21 fast and 14 native host
checks passed.

| Local artifact | SHA-256 |
| --- | --- |
| PPSA99878/01.000.049 full package | `472be7dd341ebec6872453d08d5d658375a6deb65480e8d349e90c96e1c5d389` |
| Update from 048 | `db0eaceec15992b3431ff17bb9f89150fb7a1b9d705070088f05d7345272fad2` |
| Matching symbol ELF | `41984a127c47d831410c48dd1034da05f89421fb8dbd3f0ed21212c007463d50` |

Physical PS5 verification is pending. Start row 1 and then row 2. The probe
launches Minecraft automatically if VideoOut and the JVM start successfully.
