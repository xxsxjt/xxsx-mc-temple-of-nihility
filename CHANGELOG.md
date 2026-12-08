# Changelog

All notable changes to `xxsx-mc-temple-of-nihility` are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/).

## [0.5.0-beta.3] - 2026-12-07

### Added
- **Repeatable Survival Boss Loop (T4 -> T5 -> Endgame)**:
  - Craftable `Envoy's Edict` (`envoy_edict`) to summon T4 Nihility Grand Envoy; drops unique `Order Astrolabe Core` (`order_astrolabe_core`, replacing misplaced `saint_heart` on T4).
  - Craftable `Covenant of the Saint` (`saint_covenant`) forged from `order_astrolabe_core` to summon T5 Nihility Saint; drops `saint_heart` (1-2) and unique `Terminus Halo Shard` (`terminus_halo_shard`).
  - Two real endgame uses for `terminus_halo_shard`: active shrinking-dome relic `Collapse Sigil` (`collapse_sigil`, 22 Void Power with native Negative Existence overdraft amplification to `14.0F`) and placeable base sanctuary monument `Saint's Halo Trophy` (`saint_halo_trophy`, 4.8m dome pulsing `+4` Void Power / debt relief + Resistance I every 2s).
  - Two new progression advancements (`boss_summoning` and `terminus_dominion`); `abyssal_catalyst` recipe output upgraded to `count: 2` while retaining all 4 gated endgame ingredients.
- **Dynamic Shrinking 3D Spatial Horizons**: `VoidStasisPolicy.interpolateRadius` + `VoidStasisManager.addDynamicTimedZone` with 2-tick smooth sync, driving T5 Saint's 1:1 shrinking `12.0m -> 2.0m` Void Terminus dome and `Collapse Sigil`'s `7.5m -> 3.0m` collapse dome.

### Fixed
- **T5 Phase 2 Transition Grace**: Added 45-tick (`2.25s`) grace window after entering Phase 2 so the Phase 2 collapse overlay message is never overwritten by Void Terminus.
- **Spatial Relic Alignment & Visual Clarity**: Added dedicated `KIND_BARRIER` (`REFRACTIVE BARRIER` / `折射屏障 · 静域`) for Barrier Core, anchored Gravity Sigil's 3D dome 1:1 onto its raycast forward gravity center for the full 8s duration, unified Stasis Watch to `8.0m / 6s` across logic/dome/tooltips, added near-camera particle fade (`<= 0.90m`) to eliminate face-blocking rings, and raised top-left domain tag daylight contrast.
- **Zero Chat Spam**: Converted gameplay status notices in Altar, Energy Cell/Prism, Vault events, and Curios triggers from chat to action-bar overlays.

## [Unreleased]

### Added
- Standardized bilingual documentation (`README.md` + `README.zh-CN.md`) and repository governance files (`NOTICE.md`, `CONTRIBUTING.md`, `SECURITY.md`, `CHANGELOG.md`).
- Baseline summary: Temple of Nihility (虚无圣殿) — Minecraft 26.1.2 / 26.2 NeoForge content mod.
