# Feature Map — Structure DFU Cache 2.0.8

## Architecture Overview

| Layer | Path | Responsibility |
| --- | --- | --- |
| Shared Core | `common/src/main/java` | `StructureCacheBootstrap`, `StructureCacheBuilder`, `StructureDfuSkipScope`, `CacheManifest`, `PackFingerprint`, `CacheStats`, `StructureKey`, `StructureDfuCacheConfig`, `SimpleToml`, `StructureDfuCacheCommand`, `CommandsMixin` |
| MC `1.20.1` Adapter | `common/src/v120/` | `McCompat` (`structures/` plural dir, `ResourceLocation`, `NbtAccounter(long)`), `StructureOverlayResourceManager`, `StructureDfuCacheConfigScreen` |
| MC `1.21.1` Adapter | `common/src/v121/` | `McCompat` (`structure/` singular dir, `ResourceLocation`, `NbtAccounter.create`), `StructureOverlayResourceManager`, `StructureDfuCacheConfigScreen` |
| MC `26.1.2` / `26.2` / `26.3` / `26.4.1` Adapter | `common/src/v26/` (+ `v26_1`/`v26_3`, `v26_pre4`/`v26_4`) | `McCompat` (`Identifier`, `WorldVersion.dataVersion().version()`, `Permissions.COMMANDS_GAMEMASTER`), `StructureOverlayResourceManager`, `StructureDfuCacheConfigScreen` + `VersionedConfigScreen` |
| Fabric Loader | `fabric/` | `StructureDfuCacheFabric` (`FabricPlatformBridge`), `StructureDfuCacheModMenu`, compile-only `modmenuStub` |
| Forge Loader (`1.20.1`) | `forge/` | `StructureDfuCacheForge` (`ForgePlatformBridge`, `ConfigScreenHandler.ConfigScreenFactory`) |
| NeoForge Loader (`1.21.1` / `26.x`) | `neoforge/` | `StructureDfuCacheNeoForge` (`NeoForgePlatformBridge`), `StructureDfuCacheNeoForgeClient` (`IConfigScreenFactory`) |

## Mixin Surface (Minimal & Safe)

| Mixin | Target | Injection Point | Purpose |
| --- | --- | --- | --- |
| `StructureTemplateManagerMixin` | `StructureTemplateManager` | `<init>`, `onResourceManagerReload` at `RETURN`; `loadFromResource` at `HEAD`/`RETURN` + `readStructure(CompoundTag)` `@Redirect` (`1.20.1` / `1.21.1`) | Wraps `this.resourceManager` with `StructureOverlayResourceManager` and skips redundant `DataFixTypes.STRUCTURE.updateToCurrentVersion` (including third-party `MixinDataFixTypes`) for verified resource loads |
| `ResourceManagerTemplateSourceMixin` + `TemplateSourceMixin` (`26.x`) | `ResourceManagerTemplateSource`, `TemplateSource` | `load(Identifier)` at `HEAD`/`RETURN`, `readStructure(CompoundTag)` `@Redirect` | Scopes overlay-backed resource loads and skips redundant `DataFixTypes.STRUCTURE.updateToCurrentVersion` on Minecraft `26.x` |
| `CommandsMixin` | `Commands` | `<init>` at `RETURN` | Registers `/structuredfucache status` and `/structuredfucache clear` on all loaders with zero Fabric API dependency |
| `PlayerListMixin` | `PlayerList` | `placeNewPlayer` at `RETURN` | Sends optional OP/singleplayer host ready notice once per prepare cycle |

## Configuration (`config/structure_dfu_cache.toml`)

| Key | Type | Default | Range / Behavior |
| --- | --- | --- | --- |
| `enabled` | `boolean` | `true` | Master switch; `false` returns the vanilla `ResourceManager` directly |
| `maxWorkers` | `int` | `0` | `0` = adaptive `1..4` based on JVM heap; `1..8` = explicit cap |
| `verboseLogging` | `boolean` | `false` | Logs worker count and extra diagnostics at `INFO` level |

## Cache Layout (`cache/structure_dfu_cache/`)

- `manifest.v3`: Line 1 header `#v3\t<targetDataVersion>\t<mcVersion>\t<loaderId>\t<packFingerprint>`, followed by `<ns:path>\t<sourceSha256>\t<C|P>` entries. Every valid structure template (including current `DataVersion`) runs through `DataFixTypes.STRUCTURE.update` once offline so third-party `MixinDataFixTypes` fixers are captured before runtime reads skip redundant DFU work.
- `overlay/data/<namespace>/<structure|structures>/<path>.nbt`: Upgraded or mod-DFU-modified `C` structures written with `Deflater.BEST_SPEED` GZIP via atomic temp-file replacement; unchanged verified structures remain zero-write `P`.
- `prepare.lock`: Cross-process `FileChannel.tryLock()` preventing concurrent cache mutation.
- Automatic retirement of `1.x` and `manifest.v2` legacy artifacts (`blobs/`, `sources/`, `generations/`, `index.json`, `manifest.v2`).

## Verification Matrix

All three hard verification gates are wired directly into local `./gradlew check`, `scripts/build-matrix.py`, `.githooks/pre-push`, and `scripts/verify.sh [--container]`:

- **Developer Setup & Full Verification**:
  - Enable local `pre-push` hook: `./scripts/setup-hooks.sh`
  - Run full verification natively or in reproducible container (`Dockerfile.verify` + `xvfb-run`): `./scripts/verify.sh [--container]`

- **Gate 1 — Packaged-JAR Real Runtime Black-Box E2E (`:neoforge:runGameTestServer` + `StructureDfuCacheConfigScreenTest`)**:
  - Boots a headless Minecraft `1.21.1` NeoForge `GameTestServer` with `loadedMods = []`, loading only the final packaged `structure_dfu_cache-neoforge-*.jar`, a real Jar-in-Jar nested fixture (`jij_e2e_host` -> `jij_e2e_nested`), and the black-box `structure_dfu_cache_e2e` harness (`StructureDfuCacheE2eMod`).
  - Verifies old `DataVersion` structures and current-version structures modified by third-party `MixinDataFixTypes` are materialized into `overlay/` (`C`), unchanged current-version structures take zero-write `P` passthrough, runtime loads from the mounted overlay execute `0` redundant `DataFixTypes.STRUCTURE.update` calls while `world/generated/` and direct `readStructure` calls still run the full DFU pipeline, warm `onResourceManagerReload` hits `manifest.v3` fast-path in `< 50ms`, and Brigadier `/structuredfucache status` / `/structuredfucache clear` enforce permission level `2`.
  - `StructureDfuCacheConfigScreenTest` validates headless `StructureDfuCacheConfigScreen` construction, widget layout (`init()`), live on-disk `CacheStats` inspection, and `onClose()` with zero exceptions.
  - Command: `./gradlew :neoforge:runGameTestServer -Pminecraft_version=1.21.1 -Ploader=neoforge --no-configuration-cache`
- **Gate 2 — Property Invariant Fuzzing (`StructureDfuCachePropertyTest`, >= 1,200 fixed-seed iterations)**:
  - Fixed-seed randomized bombardment covering `manifest.v3` corruption/truncation/invalid UTF-8/version jumps (400 iterations + full Bootstrap recovery), orphan overlay pruning & incremental rebuilds (250 iterations), corrupt/truncated GZIP & `>32 MiB` decoded NBT bombs (150+ iterations), and heterogeneous `FileSystem` / `UnionPath` inputs (400 iterations).
  - Command: `./gradlew :neoforge:test --tests "*StructureDfuCachePropertyTest*" -Pminecraft_version=1.21.1 -Ploader=neoforge --no-configuration-cache`
- **Gate 3 — Bytecode & Packaged Artifact Guardrails (`ArchitectureContractTest`)**:
  - Scans the freshly built packaged `.jar` constant pool to enforce Dedicated Server isolation (zero `net/minecraft/client/` or client-only references in non-client classes), Mixin bidirectional closure (`structure_dfu_cache.mixins.json` <-> `@Mixin` classes) + mandatory `"refmap"` declaration whenever `*.refmap.json` is packaged, and clean artifact hygiene (zero `rinlib`, zero `modmenu` stubs, `< 150 KB`, required `icon.png` + 4 `lang/*.json`).
  - Command: `./gradlew :neoforge:test --tests "*ArchitectureContractTest*" -Pminecraft_version=1.21.1 -Ploader=neoforge --no-configuration-cache`
- **Full Local Gate Entry Points**:
  - Single-target full verification: `./gradlew :neoforge:check -Pminecraft_version=1.21.1 -Ploader=neoforge --no-configuration-cache`
  - Full 12-target release matrix & audit: `python3 scripts/build-matrix.py`
