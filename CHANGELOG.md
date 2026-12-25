# Changelog

## 2.0.8

- **Minecraft 26.4.1 Support**: Updated the `26.4` profiles to `26.4.1` (`Fabric` & `NeoForge`, Java 25, Fabric Loader `0.20.1`, NeoForge `26.4.1.5-beta`).

## 2.0.7

- **Third-Party `MixinDataFixTypes` Cache Coverage & Runtime Short-Circuit**: Runs the full `DataFixTypes.STRUCTURE.update` pipeline once offline for all valid structure templates (including current `DataVersion` templates) so third-party custom data fixers (such as mods injecting into `DataFixTypes.update` without writing a mod version tag) are captured into `overlay/` (`C`) when modified or verified as zero-write passthrough (`P`) when unchanged.
- **Zero-Redundant Runtime DFU**: Scopes `StructureTemplateManager.loadFromResource` (`1.20.1` / `1.21.1`) and `ResourceManagerTemplateSource.load` (`26.x`) via a thread-safe `StructureDfuSkipScope` and skips redundant `DataFixTypes.STRUCTURE.updateToCurrentVersion` calls for verified overlay-backed structures (`DataVersion >= currentDataVersion`), while keeping `world/generated/`, `.snbt`, direct `readStructure(CompoundTag)` calls, and `enabled = false` on 100% vanilla DFU paths.
- **Manifest v3 (`manifest.v3`)**: Upgraded cache manifest to `manifest.v3` (`#v3`) with automatic retirement of legacy `manifest.v2`, ensuring a clean one-time verification rebuild when upgrading from `2.0.6`.

## 2.0.6

- **Minecraft 26.4 Support**: Added Minecraft `26.4` (`Fabric` & `NeoForge`, Java 25, Fabric Loader `0.20.1`, NeoForge `26.4.0.21-beta`) to `profiles.json`, expanding the release matrix to 12 targets.
- **26.4 API Compatibility**: Migrated 26.x permission checks to `source.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER)` and introduced a thin `VersionedConfigScreen` bridge for Minecraft `26.4`'s 1-arg `Screen.extractRenderState(GuiGraphicsExtractor)` signature.
- **Build & Packaging Guardrails**: Replaced hardcoded MC version string checks in `fabric/build.gradle` and `neoforge/build.gradle` with a generic `mcAtLeast(major, minor)` comparator, and added permanent refmap declaration checks across `ArchitectureContractTest` and `scripts/build-matrix.py`.

## 2.0.5

- **Chat Ready Notice Enabled by Default (`notifyInChat = true`)**: Changed the default value of `notifyInChat` from `false` to `true` across `structure_dfu_cache.toml`, missing-key fallback, and the in-game Config & Health Dashboard screen (`1.20.1`, `1.21.1`, `26.x`). Joining operators and singleplayer hosts now immediately see a single concise cache summary in chat once per prepare cycle; modpack authors who prefer silent chat can set `notifyInChat = false`.

## 2.0.4

- **Optional Chat Ready Notice (`notifyInChat`)**: Added `notifyInChat = false` (off by default so chat stays completely quiet) across `structure_dfu_cache.toml`, the in-game Config & Health Dashboard screen (`1.20.1`, `1.21.1`, `26.x`), and all 4 languages (`en_us`, `zh_cn`, `zh_tw`, `ja_jp`). When enabled, sends a single concise cache summary in chat once per prepare cycle to joining operators or the singleplayer host.

## 2.0.3

- **1.20.1 Forge `pack.mcmeta` Fix**: Added `pack.mcmeta` (`pack_format: 15`) exclusively to the `1.20.1` Forge JAR to eliminate the `ResourcePackInfo` startup warning, with strict per-target JAR assertions in `scripts/build-matrix.py`.
- **Minecraft 26.3 Support**: Added `26.3` (`Fabric` & `NeoForge`, Java 25) to `profiles.json`, expanding the release matrix to 10 targets.

## 2.0.2

- **Corrupt Manifest Self-Healing**: Hardened `CacheManifest` against non-UTF-8 or binary-corrupted `manifest.v2` files by safely catching `MalformedInputException` / `IOException` and automatically rebuilding the cache instead of crashing startup.
- **Verification & Build Tooling**: Added local 3-gate verification (`./scripts/verify.sh` with optional `--container` Docker runner) covering all 8 matrix JARs, property tests, `ArchitectureContractTest`, and packaged-JAR NeoForge 1.21.1 `GameTestServer` E2E tests.

## 2.0.1

- Fixed a startup/world-load crash on NeoForge `1.21.1+` when computing `PackFingerprint` for Jar-in-Jar nested mods whose `IModFile.getFilePath()` returns a virtual `UnionPath` (`toRealPath()` returning `null` and cross-filesystem `ProviderMismatchException` / attribute stat errors).
- Hardened `PackFingerprint` path normalization, relativization, and file metadata stat collection against non-default `FileSystem` providers.

## 2.0.0

### Core v2 Engine
- Single `overlay/data/<ns>/<path>` layer and streaming `manifest.v2` line format.
- Added sub-5ms warm-boot fast-path mounting by validating line 1 of `manifest.v2` against `PackFingerprint` (zero structure file reads or NBT decoding).
- Only materializes structures with `DataVersion < targetDataVersion`; records current-version, non-template, corrupt, and oversized (`>32 MiB` decoded / `>64 MiB` compressed) NBT as `P` (passthrough) with zero disk writes.
- Added adaptive `1–4` worker concurrency (single-threaded streaming on `<=6.8G` heaps), `prepare.lock` process locking, and orphan file pruning.

### Cross-Platform 8-Target Matrix
- Decoupled `PackFingerprint` and runtime metadata from NeoForge via `PlatformBridge` (`FabricLoader` / Forge `ModList` / NeoForge `ModList`) and `McCompat` (`v120` plural `structures/`, `v121` singular `structure/`, `v26` `Identifier` + `WorldVersion` record).
- Expanded to 8 zero-dependency single-JAR targets:
  - `1.20.1`: Fabric, Forge
  - `1.21.1`: Fabric, NeoForge
  - `26.1.2`: Fabric, NeoForge
  - `26.2`: Fabric, NeoForge

### Configuration, Health Dashboard, Commands & Polish
- Added zero-dependency commented `config/structure_dfu_cache.toml` (`enabled`, `maxWorkers`, `verboseLogging`).
- Added native Config & Live Health Dashboard screen (Mod Menu compile-only stub on Fabric + native Forge/NeoForge extension points) displaying live/on-disk stats and a one-click **Clear Cache** action.
- Added Brigadier OP diagnostic commands `/structuredfucache status` and `/structuredfucache clear` (permission level 2, zero Fabric API dependency).
- Added 4-language localization (`en_us`, `zh_cn`, `zh_tw`, `ja_jp`) and removed hardcoded overlay pack names.
- Replaced artwork with an original `64x64` pixel-art rounded stone badge icon (`512x512` nearest-neighbor).

## 1.2.0 / 1.1.0

- Earlier multi-loader content-addressed cache releases.

## 1.0.1

- Verified persisted cache blobs against SHA-256 before reuse and added failure isolation coverage.

## 1.0.0

- Initial persistent structure DFU cache release.
