# ProsperoCraft 01.000.311 server instances candidate

The PS5 Servers tab and the paired browser can create, rename and select
named Vanilla server instances. A new instance has a fixed Minecraft version
and its own world, seed and settings. The selected instance is saved in the
launcher library and passed through the native host restart using a validated
ID. Existing version-based servers appear in the same picker and continue
using their original directories. The console hosts one instance at a time.

All 21 fast and 14 native host checks passed. The host checks cover two
instances of the same version, separate settings, old world preservation,
saved selection, refusal of settings sent for a stale instance, native picker
and keyboard entry, and input hit targets. Separate fixtures checked the
browser create, select and rename handlers and the native launch token
parser, including rejection of traversal and malformed IDs. The independent
signed package audit passed.

| Artifact | SHA-256 |
| --- | --- |
| PPSA99874 01.000.311 package | `d97f2723a5bfb1c8129f5e469cfb5b824fdad16c66ff82f4cca77ff1b44eaeb0` |
| Matching symbol ELF | `f17a5ec0761a601cce527fc8836375886d3b30a68f26804a1d04695b347a6218` |

Physical PS5 verification is pending. Create two instances on the same
Minecraft version, use a different seed for each, then start and stop each
one. Check the browser console with `seed` after pairing and confirm the
legacy world is still selectable.
