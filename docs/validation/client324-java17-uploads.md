# Build 324 • Java 17 vertex uploads

PPSA99874 01.000.324 is a local hardware test. Full ZIP SHA-256 `9d4f799c93dbecc7859baadb302b02e6a27bab810cbc1061dd5345a5e7ad83ff`. Retains the [323 heap change](client323-java17-heap.md) and its runtime and dependency pins. Build 323 has no console result.

The maintainer reported in-game lag on Vanilla 1.20 with build 322. Late render samples included native draw calls and buffer uploads. These samples do not measure frame times or establish a single cause.

The Java 17 graphics adapter previously discarded, allocated, mapped, copied and unmapped every small dynamic vertex buffer. It now sends unrelated uploads directly to the driver. The existing full-bright quad heuristic still selects the mapped path and flushes before the next vertex store replacement. Some non-text quads may also match. No graphics preferences change.

Mapped and standard adapter tests passed with address and undefined behavior sanitizers. Both worker ELF checks, the signed package audit and 13 host parser checks passed. Applying the incremental files over 322 reproduces the full installation.

Pending PS5 testing includes movement and camera pacing in an existing world, new spawn generation, text stability, controls, save and reload.
