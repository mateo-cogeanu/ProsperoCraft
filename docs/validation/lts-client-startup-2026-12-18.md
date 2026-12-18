# Vanilla LTS startup checks, 2026-12-18

The test uses the [matching runtime sources](https://github.com/mateo-cogeanu/ps5-java25-homebrew/tree/5ee51b910f6856a25eedaaef807c487e250711c4/Development). It leaves the released launcher and build 317 on Java 25.

| Vanilla version | JVM | LWJGL | Host bootstrap | PS5 game components |
| --- | --- | --- | --- | --- |
| 1.20 and 1.20.1 | 17 | 3.3.1 | 2 passed | SDK dry link passed |
| 1.20.2 through 1.20.4 | 17 | 3.3.2 | 3 passed | SDK dry link passed |
| 1.20.5 and 1.20.6 | 21 | 3.3.3 | 2 passed | SDK dry link passed |
| 1.21 through 1.21.11 | 21 | 3.3.3 | 12 passed | Same 3.3.3 group |

## What ran

Each host run creates a JVM via JNI with the ten modules used by the target class image. It loads the consumer probe, checks worker JNI and management calls, reads the staged classpath, verifies the original LWJGL version and loads the matching bootstrap class without initializing PS5 graphics. It initializes the default cipher and TLS context. The original game entry point receives no arguments. The test requires the missing access token and version error, followed by clean VM destruction. There is no login or gameplay. The host JDK supplies the class implementations for this check.

The Java 17 1.20 staging check reproduced the 47 original JARs and classpath manifest from 052 byte for byte with the original binding inputs. The new probe also reads a separate pinned asset index ID. The 1.20 package retains its historical Netty classifier selection. Other versions use the portable library selection.

The target check compiles the consumer startup entry with matching JNI headers and combines it with the VM, core libraries, management, LWJGL, graphics and OpenAL in a relocatable object per binding. It verifies the JNI bridge, selected graphics and audio symbols, scoped allocators and class-image scratch allocation pair. A relocatable object still has external references. For each of the three combinations, a second step linked an unsigned ELF with the SDK, compiler TLS adapter, fault reporting, renderer and runtime startup objects. The symbol check found the VM entry, matching JNI bridge, OpenAL allocation and release, and thread wrappers. All three links passed. No title was packaged or run. Before adding the startup entry, each of the two Java 17 groups reproduced its own hash on a second run. The Java 21 image reader no longer imports the global array allocation and release operators.

## Reproduction

Use the verified cache and matching target binding directories described in the [1.20 plan](../client-1.20-plan.md). The host test uses no network. Use a single version with `--version 1.20.5` or omit the option to cover all 19.

```sh
python3 tools/test_lts_client_bootstrap.py --runtime-workspace "$RUNTIME" \
  --llvm-home "$LLVM_HOME" --java17-home "$JDK17" --java21-home "$JDK21" \
  --cache-dir "$CACHE" --lwjgl331 "$BINDING331" --lwjgl332 "$BINDING332" --lwjgl333 "$BINDING333"
```

For each matching binding, use `tools/prepare_lts_native.py` with the matching class image, 512 callback slots, the original libffi core and one `--graphics-input NAME=PATH` per entry in `client/java17_bootstrap/graphics-pins.json`. Use a fresh work directory. For the SDK dry link, also supply `--link-layout` with the original 052 `probe.ld` and use the runtime workspace with baked renderer fonts. The tool writes `game-groups.json` with image and object hashes, external references from the intermediate object and the final dry-link hash if requested.

## Pending hardware work

The [052 console result](client-java17-bootstrap-052-build.md#ps5-result-and-follow-up-2026-12-18) identified another allocation failure in OpenAL path normalization. The scoped fix still needs a hardware run. The Java 21 class-image change addresses a separate allocation path. The existing installable demo still targets Java 17 and Minecraft 1.20. The new source selects startup paths by JNI generation and restricts the exception trace extension to the Java 17 VM that exports it. A Java 21 title still needs dedicated packaging, matching game assets, diagnostics and hardware testing. Do not mark any new version playable from these checks.

## Offline demo asset staging

The local packager now selects the Java major and the publisher metadata validator from the locked version. For example, with the verified 1.20.5 cache and asset tree, use a fresh output directory.

```sh
python3 tools/package_java17_bootstrap.py --prepare-only --offline --version 1.20.5 \
  --java-home "$JDK21" --binding "$BINDING333" --cache-dir "$CACHE" \
  --game-assets "$ASSETS" --work-dir "$FRESH_OUTPUT"
```

Rechecking the staged trees against the publisher hashes passed for 1.20 on Java 17 (index 5, 3,575 unique objects) and 1.20.5 on Java 21 (index 16, 3,862). Crossed index IDs were rejected in both directions. The original 1.20 package command still accepts `--lwjgl331-build`. Other versions require `--prepare-only` and cannot overwrite the 052 probe through this command.
