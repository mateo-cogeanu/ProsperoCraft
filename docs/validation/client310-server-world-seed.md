# ProsperoCraft 01.000.310 server world seed candidate

The browser server settings accept an optional numeric or text seed for a new
Vanilla server world. A blank value lets Minecraft choose the seed. The browser
loads settings for the selected Minecraft version and includes that version
when saving. An existing world directory locks its seed while other server
settings remain editable. This candidate also includes browser upload retry
from the local 309 candidate.

The host suite passed all 21 checks. The browser server test covers signed
64-bit seed strings, UTF-8 text, blank values, malformed input, existing
world preservation and version separation. A browser handler fixture
verified that a locked seed is omitted from the settings request.
The signed package and independent package audit passed.

| Artifact | SHA-256 |
| --- | --- |
| PPSA99874 01.000.310 package | `bcc6a173602f0eaaa1e372a893d5ab151a4b557f08adf8d1284823f2224ac9f7` |
| Matching symbol ELF | `a4fed7b602aee7e8ddfdef8fa21e27a7198ca53c2d09cd8a9b2a2f357cbe719f` |

Physical PS5 verification is pending. Select a Vanilla server version without
an existing world, save a numeric seed in the browser, start and re-pair with
the server page. Use the browser console's `seed` command to check the generated
world, then verify the seed field is locked after stopping the server.
