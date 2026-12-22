# Build 333 • Java 17 startup libraries

PPSA99874 01.000.333 is a local PS5 test candidate. ZIP SHA-256 `43f3778ca6c2f4d4c9a86bbe62b4a7c9360a509246d65982d9893a13ce6ae5d5`. Both Java 17 workers, runtime and graphics pins match [331](client331-java17-vanilla.md).

The maintainer reported 1.20.2 working on build 331 and 1.18 returning to the launcher. The retained stage report for 1.18 reached Minecraft Main after native initialization. It recorded NoClassDefFoundError at Log4j Interpolator line 112 with a ClassNotFoundException cause. The console log did not name the missing class.

Restricting host Java 17 to the modules present in the packaged image reproduced that stack at the same line with javax.naming.Context missing. Candidate 332 used the complete publisher 1.20.1 logging set and progressed to a separate missing java.sql.Time in Gson 2.8.8 on the host. Candidate 333 also uses the publisher 1.20.1 Gson pin for 1.18 through 1.19.2. JNDI remains unavailable. No game JAR modifications or new runtime modules are required.

The packaged 333 installer refreshed six of thirteen build 331 receipts on Play in a populated host cache. The other seven classpaths remained unchanged. Missing libraries require online access. All thirteen refreshed receipts passed verification, offline reuse, worker handoff, resource mounting, logging provider initialization and original argument parsing under the restricted module set. Both LWJGL linkage checks, launcher menu checks and package audit passed. Eight changed files over build 331 reproduce all 1,054 installed files.

Exact build 333 PS5 startup, world creation, save and reload remain pending.
