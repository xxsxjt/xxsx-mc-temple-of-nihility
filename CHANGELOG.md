# Changelog

All notable changes to `xxsx-mc-temple-of-nihility` are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/).

## [0.5.0-rc.2] - 2026-12-25

### Core Fixes (P1 + P2), M4 Achromatic Spatial-Shear Post-Processing & CI Hardening
- **P1 Core Fixes (3 items, `Rc2P1FixesGuardTest`)**:
  - Updated `NihilityVaultItemHandler` to track global `NihilityVaultNetwork.contentVersion()` instead of local counters so automation caches stay synchronized across concurrent vault mutations.
  - Persisted and restored `NihilitySaint` Phase 2 sword-liberation and final-convergence flags outside `isRitualChallengeActive()` and after early challenge-clear paths.
  - Updated `BossSummonItem` to consume Void Power before `addFreshEntity(...)` with full rollback on spawn failure.
- **P2 Robustness & Hygiene Fixes (4 items, `Rc2P2FixesGuardTest`)**:
  - Switched `NihilityTerminalMenu.StackGroup.add` and `NihilityVaultNetwork.stats` stack count summation to `long` arithmetic before clamping to `Integer.MAX_VALUE` to eliminate 32-bit overflow.
  - Short-circuited `NihilityVaultNetwork.scanForAutomation` on `originVault.isBossLocked()` before executing network BFS.
  - Added `ServerStoppingEvent` static map cleanup for `GravityFieldManager` (`FIELDS`) and `NihilityRelicEffects` (`RIFT_FIELDS`, `DRUM_STATES`) with single registration in `TempleNihilityMod`.
  - Expanded `SpatialDistortionPolicyTest` `shellRgbForKind` / `ringRgbForKind` assertions to cover all 8 `KIND_*` constants.
- **M4 Achromatic Spatial-Shear Post-Processing (`SpatialPostEffectAssetsTest`)**:
  - Added GLSL 330 post shader `assets/templenihility/shaders/post/spatial_shear.fsh` (`#moj_import <minecraft:globals.glsl>`, `DistortionConfig` UBO, strictly achromatic radial edge lensing + 2–4px horizontal shear bands + Rec.709 desaturation + vignette, `alpha=1.0`, zero purple/neon) and three MC 26.1.2 `post_effect` presets (`spatial_shear_mild.json`, `spatial_shear_intense.json`, `spatial_collapse.json`).
  - Added pure-JDK `SpatialPostMode` (`AUTO`/`ON`/`OFF`) and `SpatialPostEffectPolicy`, plus dedicated-server-safe `ModConfig.CLIENT_SPEC` (`SPATIAL_POST_MODE`, `SPATIAL_POST_STRENGTH`, zero client imports).
  - Added `SpatialPostEffectRenderer` (Iris/Oculus detection, missing-resource/runtime-error auto-fallback to `GEOMETRY_FALLBACK`, strict `OFF` bypass) and wired `ModClientEvents`, `SpatialDistortionRenderer` (`OFF` disables 3D geometric distortion while preserving server physics), and `NihilityHudOverlay` (gates only the 2D peripheral refraction frame while keeping the `intensity >= 0.35` Law/Authority indicator unaffected by `OFF`).
- **CI Hardening & Verification Scope**:
  - Hardened `.github/workflows/ci.yml` with `concurrency` (`cancel-in-progress: true`), `timeout-minutes: 30`, and a post-summary JUnit assertion (`total > 0`, `failures == 0`, `errors == 0`).
  - Verified via GitHub Actions `./gradlew check build` (JUnit 5 suite + 6 Gradle `verify*` tasks); **in-game client visual rendering of M4 post-processing, shader-mod toggling, and F3+T reload remain unverified (实机视觉未验证)**.

## [0.5.0-rc.1] - 2026-12-18

### Release Candidate Hardening (CI, Dedicated Server Safety & Endgame Tool Parity)
- **GitHub Actions CI Gate (`.github/workflows/ci.yml`)**:
  - Added automated `push` / `pull_request` / `workflow_dispatch` CI workflow running `./gradlew check build --no-daemon` on Java 25 (Temurin), executing all 267 JUnit 5 tests and all 6 Gradle verification tasks (`verifyAdvancementDefinitions`, `verifyEndgameProgression`, `verifyExplorationDefinitions`, `verifyNoGameplayCommandRouting`, `verifyResourcesAndLanguages`, `verifyRitualDefinitions`), summarizing JAR checksums, and uploading the built JAR and test reports.
- **Dedicated Server JEI & Client Isolation (`NihilityJeiPlugin`, `TempleNihilityMod`, `ServerClientIsolationTest`)**:
  - Split client-only JEI categories (`NihilityRitualCategory`, `AltarStrippingJeiCategory`, `StasisTransmutationJeiCategory`) and GUI/recipe/screen handlers (`NihilityJeiClientCompat`) into `com.templenihility.client.compat.jei`.
  - Kept `@JeiPlugin` (`com.templenihility.compat.jei.NihilityJeiPlugin`) 100% free of compile-time `net.minecraft.client.*` and `com.templenihility.client.*` references, gating dispatch on `FMLEnvironment.getDist() == Dist.CLIENT` via reflective invocation, and decoupled `TempleNihilityMod` client bootstrap (`ModClientEvents`) similarly.
  - Added `ServerClientIsolationTest` scanning both source files and compiled `.class` JVM constant pools to guarantee zero unguarded client references in non-client server/common classes (excluding explicit client-only mixins).
- **Unified T3 Endgame Tool Progression (`nihility_shovel`, `nihility_hoe`)**:
  - Promoted `recipe/nihility_shovel.json` and `recipe/nihility_hoe.json` to Tier 3 endgame gating (requiring `abyssal_catalyst`, `nihility_singularity`, `netherite_ingot`, `nihility_core`, `nihility_crystal`, and matching diamond tools) alongside `nihility_pickaxe` and `nihility_axe`.
  - Extended `build.gradle` `verifyEndgameProgression` (`11 gated T3 recipes`) and `AntiCrudenessGateTest` to enforce the same endgame gates across all 11 `nihility_*` armor, weapon, and tool recipes.
- **Verification Scope**:
  - Local Gradle `./gradlew check build` + `267/267` JUnit 5 tests + 6 `verify*` tasks green; live Minecraft client & Dedicated Server gameplay verification remain pending user execution.

## [0.5.0-beta.23] - 2026-12-17

### Quality Convergence & Audit Remediation (2 P0 + 7 P1 + 4 P2 Resolved)
- **Void Vault Terminal Concurrency & Count Sync (`P0-01`, `P1-05`, `P2-04`)**:
  - Added global content mutation version tracking (`NihilityVaultNetwork.CONTENT_VERSION`) triggered from `NihilityVaultBlockEntity.setChanged()`, syncing `NihilityTerminalMenu` automatically before `quickMoveStack`/`clicked` and during `broadcastChanges()` to prevent stale-cache duplication when hoppers, AE2, Refined Storage, or concurrent players modify vaults.
  - Rewrote Shift+Click quick-move from vault storage slots to extract from storage first, move into player inventory, and roll back (or drop overflow) any unplaced remainder cleanly.
  - Added `VaultCountsPayload` syncing true >64 per-slot aggregate stack counts (`K`/`M`) and full 32-bit total item counts to the client screen (`screen.templenihility.aggregate_total` & header total).
  - Cached un-filtered vault item groups across `(topologyVersion, contentVersion)` so search typing, sorting, and scrolling skip redundant vault scanning.
- **Complete Mining & Vanilla Item Tags (`P0-02`, `P1-06`, `P2-01`)**:
  - Added `stasis_anchor_block` and `saint_halo_trophy` to `mineable/pickaxe.json` and `needs_diamond_tool.json` so both drop properly with Diamond+ tools.
  - Added `nihility_brick_stairs`, `nihility_brick_slab`, `nihility_brick_wall`, and `stillness_lantern` to `needs_stone_tool.json`.
  - Created `data/minecraft/tags/item/shovels.json` (`nihility_shovel`) and `hoes.json` (`nihility_hoe`).
- **Nihility Saint Combat State Hygiene (`P1-01`, `P1-02`)**:
  - Unified `NihilitySaint.resetTransientCombatState()` to clear Final Convergence, Phase 2 grace/stagger timers, wing shields/feathers, astrolabe lances, sword guard/deployment, and missing zones on ritual challenge start, finish, clear, and Phase 2 out-of-combat reset.
  - Gated both Final Convergence ticks and Phase 2 `SPATIAL_SHEAR_INTERVAL_TICKS` hostile cut emission on `combatActive`.
- **Atomic Boss Summoning & Accurate Bilingual Copy (`P1-03`, `P1-04`, `P1-07`, `P2-02`, `P2-03`)**:
  - Reordered `BossSummonItem.use(...)` to validate entity creation and `addFreshEntity(...)` success before deducting Void Power and inventory offerings.
  - Replaced hardcoded summoning tooltip numbers (`30`/`50`) with dynamic `BossProgressionPolicy.summonCost(...)` values (`25`/`12` VP for Envoy's Edict, `40`/`20` VP for Covenant of the Saint), corrected Codex page 24 & JEI descriptions (including Tier 5 Saint barter option for Zero Pendulum), aligned legacy item names, and fixed typos (`均可可持续`).
  - Removed unused `GRAND_ENVOY_SPAWN_CHANCE` and `SAINT_SPAWN_CHANCE` config options from `ModConfig`.
- **Permanent JUnit Regression Guards**:
  - Expanded `VaultTransferPlannerTest`, `SaintPhase2PolicyTest`, and `AntiCrudenessGateTest` (`264` total tests passing).

## [0.5.0-beta.22] - 2026-12-13

### Final Texture Unification — Zero 16×16 Holdouts Across Entire Mod
- **All 10 Final Low-Res Block Textures Upgraded to 32×32 HD**: Rebuilt `abyssal_basalt`, `stillness_obsidian`, `void_rift_stone`, `stasis_anchor_block` (active & inactive), `stillness_obelisk` (active & inactive), `stillness_lantern` (2× HD lantern + silver chain), and `saint_halo_trophy` (side & top) to match the mod's high-craft gothic obsidian & platinum standard.
- **All 6 Final Low-Res Item Icons Upgraded to 32×32 HD**: Rebuilt `abyssal_catalyst` (platinum-caged dark-crystal catalyst orb) and all 5 mob/boss spawn eggs (`Follower`, `Believer`, `Envoy`, `Grand Envoy`, `Saint`) as sculpted tier-progressed Pure-Nihility obsidian eggs.
- **Permanent 32×32 Minimum Resolution Guard**: Added `VisualAssetsIntegrityTest` regression check enforcing zero legacy `16×16` item or block textures across the entire mod.

## [0.5.0-beta.21] - 2026-12-13

### Complete Visual Art Overhaul — Mobs, Bosses, 3D Tools/Artifacts, Blocks & All Relics
- **All 5 Temple Mobs & Bosses Overhauled (`256×128` 2× HD Gothic Cathedral Textures)**: Replaced legacy wireframe-stripe mob sheets for `Follower`, `Believer`, `Envoy`, `Grand Envoy`, and `Saint` with 5 distinct, tier-progressed high-craft obsidian & platinum textures (weathered acolyte cowl -> shrouded monastic veil -> cathedral herald mask -> crowned inquisitor astrolabe vestments -> transcendent mirror-void Saint with Split-Eclipse visage and radiant zero-core sternum).
- **11 Additional Sculpted 3D Handheld Models (19 Total 3D Held Items!)**: Upgraded all 5 tools (`Ashen/Rift/Nihility Pickaxe`, `Nihility Shovel`, `Nihility Scythe-Hoe`) and 6 signature castable/utility artifacts (`Stasis Lens`, `Zero Pendulum`, `Nihility Lantern`, `Purifying Bell`, `War Horn`, `Zeroing Seal`) to bespoke multi-element 3D JSON models paired with crisp 2D icons via MC 26.1.2 `display_context` selectors.
- **39 Relic, Charm, Curio & Boss-Drop Icons Redesigned**: Replaced every legacy 1px-wireframe or low-res item sprite (mantles, cloaks, crown, gauntlet, belts, rings, amulets, all 7 charms/wards, hourglass, lantern, magnet, sentinel eye, soul anchor, star compass, terminal, seals, edict, saint covenant, fractured crystal saint heart, astrolabe core, event-horizon singularity, broken halo shard, and void-forged alloy) with shaded Pure-Nihility gothic pixel art (preserving 8-frame platinum shimmer on all `.mcmeta` items).
- **Outlier Temple Block Polish**: Upgraded `chaos_prism_block` (obsidian refraction prism casing) and `nihility_bricks` (+ slab/stairs/wall) to deeply carved seamless volcanic obsidian masonry.

## [0.5.0-beta.20] - 2026-12-13

### Visual Art & 3D Equipment Overhaul
- **Worn Armor Redesign (`128×64` 2× HD Gothic Obsidian Sets)**: Rebuilt all 3 worn armor tiers (`Stillstone`, `Shade`, `Nihility`) from scratch with sculpted layered silhouettes, gothic angled-V visor helms (eliminating stubby corner ears, blocky cyan eyes, exposed lower-face gaps, and horizontal arm zebra-striping), smooth directional obsidian-to-platinum bevel shading, and cohesive monastic pauldrons, cuirass emblems, hip tassets, and knee-cop greaves.
- **Sculpted 3D In-Hand Weapons**: Upgraded all 8 combat weapons (`Ashen Sword/Axe`, `Rift Blade/Axe`, `Blade of Zero`, `Boundary Greatsword`, `Nihility Axe`, `Nihility Dagger`) to bespoke multi-element 3D handheld JSON models (split dual-rail blades with floating alabaster void cores, winged cathedral crossguards, gothic crescent halberd-axe with rear crow-beak, assassin ring-pommel dirk, and razor-tapered points) paired with crisp 2D inventory icons via MC 26.1.2 `display_context` item selectors.
- **High-Craft Inventory Icons**: Redrew all 12 armor icons (`stillstone_*`, `shade_*`, `nihility_*`), all 8 weapon icons, and all 5 tool icons (`ashen_pickaxe`, `rift_pickaxe`, `nihility_pickaxe/shovel/hoe`) in a strictly achromatic Pure-Nihility metallic style with smooth 8-frame platinum shimmer animation on Tier 3 Nihility gear.
- **Automated Visual Model Regression Guards**: Added `VisualAssetsIntegrityTest` checks validating all `128×64` worn armor sheets and all 8 3D weapon JSON models (bounds, rotation angles, display-context selectors, and texture references).

## [0.5.0-beta.19] - 2026-12-12

### Combat Mastery & Endgame Boss Choreography
- **Zero-Point Fracture ("零界崩裂")**: Landing heavy spatial strikes (**Zero Slash**, **Boundary Greatsword Cleave**, **Nihility Axe Shatter**, **Zeroing Seal**, or **Collapse Sigil**) onto a `TIME_STASIS` dome holding frozen Spatial Cuts now prematurely shatters the entire dome — amplifying banked stasis damage by `1.25×`, snapping all frozen cuts shut at `1.45×` closure damage, and refunding `+8` Existence Scale with dual shockwave VFX.
- **Weapon-Class Signature Synergies**:
  - **Nihility Dagger ("折影断斩" / Phantom Blink)**: Blinking through any active Spatial Cut during **Missing Step** immediately refunds `40%` cooldown, restores `+4` VP, and carves an intersecting bonus Spatial Cut.
  - **Nihility Axe ("断界牵砸" / Spatial Drag-Slam)**: **Shatter Cleave** physically slams struck enemies toward your nearest active Spatial Cut within `10m` to trigger instant velocity-scaled Spatial Shear.
- **Boss Choreography Escalation**:
  - **T4 Grand Envoy Phase 2 ("秩序收束")**: Below `50%` HP, Aegis Shield barrages weave an X-shaped hostile Spatial Cut Lattice around the target; **Spatial Parrying** a lattice cut shatters 1 Ritual Shield charge directly.
  - **T5 Nihility Saint Final Act ("终末归零")**: At `<= 25%` HP, Saint triggers a 5-second **Zero-Point Convergence** and forces an **Arena Resonance Node** to crystallize nearby; shattering the node interrupts the cast and exposes Saint to `4s` of `+35%` **Staggered Vulnerability**.
- **3 New Combat Mastery Advancements**: Added **Blade Against Void (`spatial_parry`)**, **Existential Collapse (`existential_collapse`)**, and **Zero-Point Fracture (`zero_fracture`)**, fully integrated with `verifyAdvancementDefinitions`, bilingual lang files (837 keys, 100% parity), and the updated 30-page 《虚无圣典》.

## [0.5.0-beta.18] - 2026-12-12

### Comprehensive Polish, Tool Progression & Full Boss-Spell Interop
- **Universal Boss Spell (`VoidSpellEntity`) Deflection & Relic Interop**:
  - **Blade of Zero (Zero Slash)** now physically severs T5 Saint Wing Feathers & T4 Grand Envoy Crystal Bolts mid-wave (`+4` VP + deflect VFX/SFX).
  - **Time Stasis Bat-Deflect (`VoidStasisManager`)**: Swinging a Nihility weapon inside a Time Stasis field now redirects frozen Boss Wing Feathers & Crystal Bolts back along your look vector, damaging hostile targets (including their original Boss caster) for `1.35×` deflected damage.
  - **Barrier Core, Sentinel Eye & Disorder Skew Charm** now all genuinely intercept/deflect Boss Wing Feathers & Crystal Bolts instead of only vanilla `Projectile`s.
- **Tier 3 Nihility Tool Progression Completed**:
  - **Nihility Pickaxe**: Upgraded to restore `+5` VP + `6s Haste II` on ore/Nihility/Stillness blocks (`50%` chance `+2` VP on regular blocks) with crisp fracture micro-VFX (true upgrade over Tier 2 Rift Pickaxe).
  - **Nihility Shovel**: `40%` chance `+2` VP + `3s Haste I` on digging blocks.
  - **Nihility Hoe**: Restores `+2` VP on tilling and performs instant **3×3 Harvest & Auto-Replant** when right-clicking mature crops (`+1` VP per harvested crop).
- **Complete Bespoke Pure-Nihility Audio Consistency**: Replaced remaining jarring vanilla placeholder sounds (`WITHER_SHOOT`, `WITHER_BREAK_BLOCK`, `GENERIC_EXPLODE`, `BEACON_ACTIVATE`, `BEACON_POWER_SELECT`, `RESPAWN_ANCHOR_DEPLETE`, `ENDERMAN_AMBIENT`, `BREEZE_WIND_CHARGE_BURST`) across creatures, spells, and combat VFX with the mod's synthesized Pure-Nihility OGG palette.
- **Client Dimension-Transfer & Stale-Sync Hygiene**: Added 3.5-second stale-sync auto-expiry to `ClientSpatialCutState` and automatic dimension-change resets in `ModClientEvents` so Spatial Cuts, Stasis Zones, Line VFX, and Boss Music never linger across Nether/End portal transitions.

## [0.5.0-beta.17] - 2026-12-12

### Critical Live Gameplay & Consistency Fixes
- **Boss & Guardian Spell Severing / Stasis Freeze (`VoidSpellEntity`)**: Fixed a major gap where `SpatialSeveringManager` and `VoidStasisManager` only matched vanilla `Projectile` subclasses, completely ignoring modded `VoidSpellEntity` projectiles. Player 3D Spatial Cuts now physically slice T5 Saint Wing Feathers and T4 Grand Envoy Crystal Bolts out of midair (`+3` Existence Scale + `SPATIAL_SHEAR` feedback), while `TIME_STASIS` and `ORDER_VISCOSITY` domains genuinely freeze and rebound them without desyncing tethered boss armaments.
- **Rift Snare Coordinate & Duration Desync Fixed + Spatial Cut Synergy**: Fixed `RIFT_SNARE` rendering its visual sphere at `4.0m / 50t` while the actual pulling `RiftField` spawned at `7.0m / 120t`. Both now lock to the exact same `6.5m / 120t` anchor and carve a persistent central vertical 3D Spatial Cut so dragged enemies are physically sheared across the cut.
- **T3–T5 Spatial Cut & Shield Counterplay**:
  - **T3 Nihility Envoy**: `performRiftBackstab` now carves a 44-tick hostile 3D Spatial Cut along its blink path, introducing **Cut-vs-Cut Spatial Parry** naturally in mid-game before T5 Saint.
  - **T4 Grand Envoy**: Triggering **Cross-Sever Collapse** or **4-Stack Existential Collapse** on a shielded Grand Envoy directly shatters 1 Ritual Shield charge.
  - **T5 Nihility Saint**: **Erasure Line** now leaves a `10m / 60t` hostile 3D Spatial Cut fissure down its beam corridor for active zoning and immediate Spatial Parry counterplay.
- **Tier 1 Weapon Onboarding (`AshenSword` / `AshenAxe`)**: Added real `2s` Armor Shatter (`-40%` armor) on `AshenAxe` vs armored targets and crisp achromatic `KIND_ZERO_EXECUTE` / `KIND_AXE_SHATTER` micro-VFX on both Tier 1 weapons.
- **Pure-Nihility Achromatic Tooltip Purge & Global Regression Guard**: Eliminated all 14 remaining `ChatFormatting.DARK_AQUA` / `AQUA` tooltip color leaks across items, functional blocks, Waystones, and JEI info panels, and expanded `AchromaticHygieneTest` to forbid `DARK_AQUA` and `AQUA` globally across `src/main/java/com/templenihility`.
- **In-Game Guidebook (`《虚无圣典》`) Synchronized & Expanded**: Fixed outdated `beta.14` Existence Scale numbers on Page 22 and added Pages 28–29 covering Spatial Severing, 4-Stack Existential Collapse, Forced Detonation, Cut-vs-Cut Spatial Parry, Grand Envoy Shield Shattering, and the 4 Domain Laws (825 bilingual lang keys, 100% parity).

## [0.5.0-beta.16] - 2026-12-12

### Critical Live Bug Fixes
- **4-Stack Existential Collapse Unblocked**: Fixed `PlayerWeaponActions.applyExistenceReductionStacks` still clamping stacks to `3`, which previously made 4-stack **Existential Collapse** unreachable; now reaches full `4` stacks, strips target absorption, triggers rupture pulse SFX, and fires the `EXISTENTIAL_COLLAPSE` combat toast.
- **Nihility Believer Packet Flood Eliminated**: Fixed `NihilityBeliever` broadcasting 12 `KIND_ZERO_EXECUTE` line packets every single tick (240 packets/sec) during its ground sigil telegraph; replaced with 1 pulsing `KIND_SPATIAL_SEAL_RING` every 6 ticks plus a single crisp detonation burst.

### Combat Loop, Boss Counterplay & HUD Upgrades
- **3rd-Hit Melee Combo Spatial Cut**: Every 3rd normal melee hit with Rift/Nihility weapons now automatically carves a compact 3D Spatial Cut (`2.6m`, `36t`), weaving Spatial Severing naturally into basic combat without needing to spam active skills.
- **Forced Detonation ("收网")**: Activating **Nihility Zeroing Seal** or **Collapse Sigil** now forcibly snaps shut all of your active Spatial Cuts within range at `1.25×` closure damage while refunding `+4` Void Power per cut.
- **Hostile Boss Spatial Cuts & Cut-vs-Cut Spatial Parry**: Phase 2 **Nihility Saint** sword-liberation slashes now leave real **hostile 3D Spatial Cut planes** in the arena (rendered with wider obsidian negative-space cores and serrated edge teeth). Slicing across a hostile Boss cut with your own Spatial Cut executes a **Spatial Parry** — shattering the Boss cut, refunding `+12` Void Power, and recoiling `10.0` conceptual feedback damage onto the Boss. Player cuts also shatter nearby Boss Arena Resonance Nodes on contact.
- **Live Spatial Cut & Target Erasure HUD**: Added an achromatic 12px tactical strip directly above the Existence Scale showing active Spatial Cut count (`切面 ×N` / `交叉 ×N` when crossed) alongside 4 square pips tracking your struck target's live Existential Erasure stacks (`1–4`), plus dedicated combat micro-toasts for Spatial Shear, Cross Collapse, Existential Collapse, and Spatial Parry.
- **Volumetric 4-Domain Archetype Visuals**: Upgraded `SpatialDistortionRenderer` with dual-pass volumetric `debugQuads` signatures so `TIME_STASIS` (suspended crystal octahedron), `EXISTENCE_ERASURE` (rising vertical stripping curtains), `COLLAPSE` (pulsing obsidian inner octahedron), and `ORDER_VISCOSITY` (outer deflection barrier panels) are immediately distinguishable on sight.

## [0.5.0-beta.15] - 2026-12-12

### Core Mechanics & Combat Overhaul
- **True 3D Spatial Severing System**: Spatial slashes (Rift Blade, Rift Axe, Nihility Axe, Blade of Zero, Boundary Greatsword, Dagger Backstab) now carve persistent 3D shear planes into world space (`SpatialSeveringManager` + `SpatialCutSyncPayload`). Crossing or getting knocked/dragged through a cut triggers velocity- and drag-scaled Spatial Shear damage; enemy projectiles are physically sliced apart (+3 Existence Scale); intersecting cuts detonate via angle-weighted **Cross-Sever Collapse**; cuts inside `TIME_STASIS` freeze at peak tension and snap shut together upon thaw.
- **Dual-Pass Volumetric VFX**: Upgraded `NihilityLineVfxRenderer` to combine translucent volumetric quads (`RenderTypes.debugQuads()`) with crisp variable-width outlines (`RenderTypes.linesTranslucent()` + `setLineWidth`), giving spatial cut planes, crescent/cleave slashes, beams, and floating octahedral Arena/Pillar monolith crystals unmistakable 3D volume.
- **Existence Scale & 4-Stack Existential Erasure**: Tightened VP caps (Energy Mark +40, Conduit Mark +80; flat T1–T3 armor regen), widened Zero Equilibrium to `[-10, +10]` (+22% dmg, 35% armor bypass), capped Negative Existence at `+45%` dmg + `+30%` wider Spatial Cuts, and unlocked true 4-stack **Existential Collapse** (-8% armor / +6% vuln / -25% healing per stack, 4th stack strips absorption and triggers conceptual rupture).
- **Real Domain Laws**: `EXISTENCE_ERASURE` domains visibly siphon enemy absorption with pale energy tethers; `ORDER_VISCOSITY` domains rebound non-owner projectiles off the outer wall unless severed by an active Spatial Cut.
- **Honest Curios & T1–T5 Balance**: Replaced multiplicative Curios damage stacking with an additive `+65%` cap and de-bloated flat/base Curio attributes. **Void Rift Ring** extends Spatial Cuts by +40% and physically yanks struck enemies across your nearest active cut; **Disorder Skew Charm** genuinely deflects incoming hits/projectiles (22%, 4s CD) into volumetric spatial ricochets; smoothed T1–T5 creature HP/ATK progression and synchronized all 33 bilingual tooltips.
- **Kinesthetics & Audio Fixes**: Physically anchored 3rd-person shoulder pivots during torso twists, moved melee combo tracking to perspective-independent `clientTick` (fixing F5 combos), and continuously suppressed vanilla BGM during Boss encounters.

## [0.5.0-beta.14] - 2026-12-11

### Fixed
- **MC 26.1.2 3D Line VFX Render Crash (`Missing elements in vertex: LineWidth`)**: Fixed `NihilityLineVfxRenderer.seg(...)` to emit the mandatory `setLineWidth(float)` vertex attribute required by MC 26.1.2's `RenderTypes.linesTranslucent()` (`POSITION_COLOR_NORMAL_LINE_WIDTH`), assigning intentional calligraphic line weights (`2.8F` negative-space ink, `2.4F` bleached-white core, `1.6F` silver-ash filigree).
- **Static Regression Guard & Third-Party Mod Hardening**: Added `LineVertexFormatGuardTest` to automatically verify every `RenderTypes.lines*()` vertex emitter declares `.setLineWidth(...)`, and hardened `NihilityPlayerAnimator` against non-finite render states from third-party preview screens.

## [0.5.0-beta.13] - 2026-12-11

### Apex Polish Overhaul — Custom Pure-Nihility Audio, Full-Body Player Choreography & Interactive Sanctuary/Arena Mechanics
- **Bespoke Pure-Nihility Audio Suite & Procedural Boss Music**:
  - Synthesized 15 studio-grade OGG Vorbis assets (12 positional 3D Mono SFX covering Void Thrust, Dagger Phase-Blink, Greatsword Boundary Cleave, Axe Shatter, Stasis Lock/Deflect/Thaw, Existence Erasure, Ritual Resonance, Boss Beam Charge/Fire, and Sanctuary Chime + 3 Stereo streaming loopable tracks for T4 Grand Envoy, T5 Nihility Saint, and Temple Sanctuary Ambience).
  - Added dynamic crossfading `NihilityBossMusicHandler` with smooth Phase 2 Saint harmonic tension escalation and automatic vanilla music ducking; exempted `MUSIC` from spatial distortion damping so boss scores remain crystal-clear inside domains.
  - Replaced generic vanilla placeholder sounds across weapons, stasis, rewind, transmutation, rituals, and T1–T5 creatures with the dedicated pure-Nihility acoustic palette.
- **True Full-Body 6-Bone Player Skeletal Animation & First-Person Combat Feel**:
  - Added `PlayerModelNihilityMixin` + `PlayerSkeletalPosePolicy` + `NihilityPlayerAnimator` driving smoothly damped torso twist, head follow-through, two-handed arm choreography, and combat lunge leg split/crouch dip across every Nihility weapon class, active skill, Blade of Zero iaido charge, and 3-hit melee combo, with full left-handed mirroring.
  - Added bounded first-person camera combat weight (roll kick, pitch recoil, and dash FOV expansion) via NeoForge camera & FOV events and removed stray ambient billboard particles when holding Nihility weapons.
- **Interactive Nihility Temple Architecture & Boss Arena Environmental Counterplay**:
  - Right-clicking Chiseled Nihility Stone or Nihility Pillars resonates the temple architecture, projects 3D geometric guide rays toward nearby Altars, Stasis Anchors, Vaults, or Chests, and links 3 pillars within 30s to awaken a 2-minute **Sanctuary Resonance Surge** (`+1` Authority Tier inside domains & passive Void Power regeneration).
  - During active T4 Grand Envoy and T5 Saint encounters, **Spatial Resonance Nodes** periodically crystallize along the arena perimeter; shattering a node fires a blazing Spatial Feedback Beam into the boss, stripping Grand Envoy ritual shield charges, dealing conceptual feedback damage + stagger, and restoring `+25` Void Power.

## [0.5.0-beta.12] - 2026-12-10
### Release-Baseline Whole-Mod Overhaul (VFX, Stasis Counterplay, Choreography & Equipment Polish)
- **Universal Pure-Nihility 3D Geometric VFX**: Migrated ALL 60 methods in `NihilityVisualEffects`, all `VoidSpellEntity` trails/impacts/orbital beams, all active artifacts/rituals/altars/prisms, and all T1–T5 creature abilities onto the crisp achromatic 3D `NihilityLineVfxRenderer` (18 distinct pure-Nihility geometric motifs in bleached paper-white, cold silver-ash, and negative-space ink; zero legacy feather/particle clouds).
- **Visual Stasis, Stacked Banked Cuts, Active Deflection & Authority Tier HUD**:
  - Entities frozen in `TIME_STASIS` now render crisp 3D bleached corner-bracket **Stasis Lock Boxes** and persistent stacked 3D **Banked Fracture Cuts** suspended across targets until explosive thaw release.
  - **Active Time-Stasis Deflection**: Swinging any Nihility melee weapon or axe skill near frozen enemy projectiles redirects them along your 3D sightline at `1.45×` speed, flips ownership, restores Void Power, and fires them back the instant stasis thaws.
  - **Existence Erasure Resonance**: Striking targets inside `EXISTENCE_ERASURE` fields grants `+15%` conceptual damage and stacks Existence Reduction.
  - **Domain Law & Authority Tier HUD**: Top-left monochrome domain banner now displays both the active Domain Law (`时间静止 / 存在擦除 / 秩序粘滞`) and live `权能 T# / 域阶 T#` comparison, alongside a compact `T#` Authority badge on the Existence Scale bar.
- **Articulated Creature Choreography & Unified 1st/3rd-Person Player Poses**:
  - Added expressive **hit-recoil torso/head/wing flinch**, **graceful death collapse**, **breathing/arm-following pauldrons**, and **articulated Follower halberd wrist rotation** to `NihilityCreatureModel`, all exponentially damped with zero frame snapping.
  - Replaced jarring third-person `THROW_TRIDENT` / `BOW_AND_ARROW` weapon poses with authentic two-handed sword/greatsword/axe/dagger/artifact martial stances, added sprint forward-cant inertia, and added custom levitating idle + ritual cast animations for all active Nihility artifacts.
- **Full Weapon & Active Artifact Line Polish**:
  - Upgraded `NihilityAxe` & `RiftAxe` with dedicated 3D vertical shatter + ground fissure spokes (`axeShatter`) and stasis projectile deflection; verified zero server-side player velocity yank bugs across all 30 Curios.

## [0.5.0-beta.11] - 2026-12-10

### Fixed
- **Cloak / Abyss Mantle Jump-Yank Bug**: Removed server-side `setDeltaMovement` + `hurtMarked = true` velocity overwrites in `CuriosCompat.cloak()` and `abyssMantle()` that snapped horizontal sprint velocity to zero on normal double-jumps; fall-damping now runs smoothly client-side only past real fall height (`>= 1.8 / 2.2` blocks) while the server safely handles `resetFallDistance()`.

### Changed
- **Deep Multi-Type / Multi-Tier Stasis & Domain Engine (`VoidStasisPolicy`, `VoidStasisManager`)**:
  - Split spatial fields into distinct mechanical laws: **Time Stasis** (`TIME_STASIS`: genuine internal timeline freeze — zombies do not burn in sunlight, fire/lava/poison/wither/drown/suffocate ticks halt, potion durations/air supply/TNT & Creeper fuses freeze, item stasis transmutation preserved + **Stasis Damage Banking** that records 3D fracture cuts and releases accumulated damage & impulse all at once on thaw), **Existence Erasure** (`EXISTENCE_ERASURE`: strips beneficial buffs, stacks Existence Reduction, pulls inward), and **Order Viscosity** (`ORDER_VISCOSITY`: locks projectiles/blocks/TNT with tier-scaled drag).
  - Unified `0..5` Authority Tier hierarchy covering vanilla mobs (`T0`), `T1..T5` Nihility creatures, AND Survival players (scaled by gear/phase/relics + caster affinity): higher-tier domains genuinely suppress lower-tier Nihility creatures (e.g. T3 Anchor freezes T1 Believer & T2 Follower), equal tier applies heavy viscosity, higher tier is immune.
- **Weapon Combat Rework (`NihilityDagger`, `NihilitySword`, `PlayerWeaponActions`)**:
  - **Rift Dagger (`MISSING_STEP`)**: Small-cone 3D crosshair auto-lock (`9.5m`) blinks safely directly **behind the target's back**, aligns camera yaw/pitch to the target's spine, and automatically executes an empowered `1.45×` Backstab strike + Missing Mark; with no locked target, performs a true 3D look-direction blink dash (supports upward/downward pitch).
  - **Blade of Zero (`NihilitySword`)**: Quick right-click (`< 8 ticks`) launches a **3D look-direction Piercing Thrust (`ZERO_THRUST`, `7.0m`, supports vertical pitch)** piercing every enemy in line (`1.15×` + 2 Existence Reduction stacks); held right-click (`>= 8 ticks`) unleashes upgraded 3D crescent **Zero Slash** waves.
- **Pure-Nihility 3D Geometric Line VFX & Feather-Free Particles (`NihilityLineVfxRenderer`, `LineVfxPayload`)**:
  - Replaced legacy feather-shaped particle PNGs (`void_slash.png`, `nihility_shard.png`, `abyss_ember.png`, etc.) with 7 crisp 32×32 strictly achromatic geometric textures.
  - Added synced world-space 3D `RenderTypes.linesTranslucent()` line geometry for dagger dashes/backstabs, sword thrusts/crescents, greatsword cleaves, rift slashes, stasis fracture cuts/thaw releases, and boss summon rituals; shifted spatial field palettes from dark cosmic Void toward bleached paper-white / cold-ash pure **Nihility**.
- **100× Animation Fluidity Overhaul (`AnimationCurvePolicy`, `NihilityCreatureModel`, `NihilityWeaponAnimation`)**:
  - **Creatures & Bosses**: Per-entity frame-rate-independent exponential pose interpolation across all 23 articulated bones eliminates stance/guard/wing snapping; replaced flat sine swings with a 4-phase martial envelope (anticipation -> `easeOutExpo` strike -> hit-hold -> follow-through), velocity-driven body bank, cloth cape/skirt trailing inertia, and staggered 3-pair seraphic wing cascades.
  - **First-Person Weapons**: Added spring-damper camera sway, weapon-weighted figure-8 walk gait bob, airborne vertical lag, organic idle breath, 3-hit alternating sword/dagger combos, and dedicated `ZERO_THRUST` & upgraded `MISSING_STEP` choreography.
- **Altar-Linked Boss Summon Rework (`BossSummonItem`, `BossProgressionPolicy`)**:
  - Reusable ritual seals (`envoy_edict` & `saint_covenant`, `stacksTo(1)`) consume crystals/shards/catalyst + Void Power strictly below guaranteed Boss drop yields, with **Zeroing Altar Resonance Discount** (halves Void Power & `-1` shard within 6 blocks of a built Zeroing Altar).

## [0.5.0-beta.10] - 2026-12-09
### Added
- **World-Space Stasis Transmutation (`停滞凝变`)**: Toss items directly into any active Void Stasis field (`Void Stasis Anchor` or `Void Stasis Lens`) to freeze them mid-air and craft in world-space across two distinct modes:
  - **Auto-Condense (`AUTO_COMPLETE`)**: 5 renewable single/paired conversions (deepslate -> nihility stone, crying obsidian -> dust, amethyst -> shard, echo shard -> crystal, glass + dust -> nihility glass) condense automatically after 2.5-4s suspended in stasis.
  - **Thaw-Snap Fusion (`RELEASE_SNAP`)**: 5 multi-item mid-air fusions (Void-Etched Frame, Zero-State Imprint, Nihility Core, Resonance Core, Stasis Lens) weave silver refractive filaments toward their 3D centroid while charging, chime when primed, and snap-forge the exact tick the field thaws (when Stasis Lens expires or when redstone/right-click toggles a Stasis Anchor off — enabling automated redstone Stasis Workshops!). Freezing any mob or projectile inside the same field doubles Zero-State Imprint charge speed.
  - **Anti-Dupe & Chain Protection**: Output stacks receive a 40-tick immunity tag against immediate re-consumption, respect item max stack sizes, and re-verify exact live ingredient counts right before consuming.
- **JEI Stasis Transmutation Category & Guide Book Page 27**: Added `StasisTransmutationJeiCategory` with `Void Stasis Anchor` & `Void Stasis Lens` recipe catalysts, bilingual mode/duration/bonus indicators, JEI station info pages, updated tooltips, and Guide Book Page 27 (`停滞凝变与空间工坊`).
- **Unit & Regression Tests**: Added `StasisTransmutationPolicyTest` (5 test suites covering all 10 recipes, multi-item priority, batch caps, frozen-entity 2× speed bonus, and deterministic zone keys) and extended `AntiCrudenessGateTest` through Guide Page 27 and JEI category width/catalyst checks.

## [0.5.0-beta.9] - 2026-12-09
### Fixed
- **Void Vault Jade Inspection & Multiblock Linking**: Replaced per-slot O(N²) BFS rescans in `NihilityVaultItemHandler` with a per-tick topology-cached compact slot view (all occupied stacks across the connected multiblock + up to 4 open insertion slots), eliminating Jade's slow "Reading items XX%" progress bar; fixed asymmetric owner adoption when scanning from a newly placed unowned vault adjacent to an owned multiblock.
- **Void Vault Translucent Crystalline Appearance**: Restored `.noOcclusion()` on `NIHILITY_VAULT`, enabled `"force_translucent": true` across all 20 vault block models, and regenerated all 31 vault textures with crisp opaque obsidian-silver bevel frames and genuinely translucent smoked-quartz glass chambers that merge seamlessly across connected vaults.
- **Periodic Block-Center Teleport & Abyss Slam Guard**: Fixed `VoidPhaseEvents.ensureSafeExitPosition` so exiting Void Phase (`INTO_NIHILITY`, e.g., from Eclipse Amulet / Aegis Charm) checks a deflated bounding box, preserves the player's exact `(X, Z)` with pure vertical nudges before searching neighbors, and respects crouching pose; guarded `Abyss Mantle` crouch-slam so creative flight / Void Phase descent never falsely primes a slam.
- **Abyss Mantle & Curio Tooltips**: Documented the exact **20s cooldown** on Abyss Mantle's <=50% HP 35% rewind and **4s cooldown** on aerial crouch-slam, plus all knockback-resistance modifiers across bilingual tooltips.

### Changed
- **Retired Avaritia-Style Mineral-Block Piling & "Singularity" Naming**: Replaced Compressed Matter Matrix / Nihility Singularity / Void-Forged Alloy with Temple-native **Fourfold Law Vessel (四律拓胚)**, **Zero-State Imprint (零界残印)**, and **Void-Etched Frame (蚀空承材)**; replaced `diamond_block` Curio filler with thematic vanilla survival artifacts.
- **Signature Stasis Imprinting (`静滞捕影`) & Dual Altar Stripping**: Right-click a Fourfold Law Vessel inside any active Stasis Field holding >=1 frozen entity/projectile (`40 VP`) to capture a Zero-State Imprint directly, or Sneak + Right-Click a Tier III Zeroing Altar for a 4-stage world stripping ritual (`60 VP`, saving `20 VP` vs `80 VP` GUI).
- **Armor & Curio Knockback Resistance**: Added tiered knockback resistance across all 3 armor tiers (T1 `0.05`/pc -> 20%, T2 `0.10`/pc -> 40%, T3 `0.175`/pc -> 70%) and 6 endgame Curios (Soul Anchor `+35%`, Aegis Charm `+30%`, Disorder Diadem `+25%`, Abyss Mantle `+20%`, Negative Mass Charm `+20%` now registered, Gauntlet `+15%`).
- **8 Distinct 3D Spatial Distortion Architectures**: Expanded `SpatialDistortionRenderer` from monotonous gray spheres to 8 distinct 3D geometries — Clockwork Prism Cage, Hexagonal Optical Aperture, Ascending 4-Pillar Stripping Spire, Obsidian Eclipse with 6 Jagged Inward Cracks, Ivory-Gold 3-Axis Armillary Orrery with 8-Sector Ground Grid, Diamond Geodesic Barrier (wired to Grand Envoy shield), Non-Spherical Missing-Chunk Cutout Cubes (wired to Saint Missing Zones), and Non-Spherical 18m Shrinking Sky-Pillar Terminus Cylinder (wired to Saint Void Terminus, non-freezing).

## [0.5.0-beta.8] - 2026-12-09

### Fixed (Playtest Bugfixes: Explosion Crash, Stasis Projectile Rotation & Survival Stasis)
- **Fixed Explosion Damage Server Crash (`LivingEntityDeadAccessor` + `EntityDamageSafety`)**:
  - Root cause: vanilla `Creeper.explodeCreeper()` sets `this.dead = true` before invoking `ServerExplosion.hurtEntities()` while health is still positive (`isAlive() == true`); secondary damage reflection (`CuriosCompat` Abyss Mantle, `NihilityGrandEnvoy` shield reflect) or death-save AoE (`CuriosCompat.knockbackNearby` / Chaos Blood Ring splash) calling `hurtServer()` on that exploding Creeper tripped NeoForge's `LivingEntity.actuallyHurt` `Preconditions.checkArgument(!this.dead)` crash.
  - Added `LivingEntityDeadAccessor` + `EntityDamageSafety` / `EntityDamageSafetyPolicy` guarding all reflection, splash, and AoE `hurtServer()` calls, blocking explosion/thorns reflection loops, and clamping Soul Shield remaining damage cleanly.
- **Fixed Stasis Field Frozen Trident / Arrow Rotation Glitch (`AbstractArrowStasisMixin` + `ThrownTridentStasisMixin` + `VoidStasisManager`)**:
  - Root cause: zeroing projectile velocity caused vanilla `AbstractArrow.tick()` to compute `Mth.atan2(0, 0) == 0` every tick on both server and client, visually rotating frozen tridents/arrows toward due South until thawing back to their original flight vector.
  - Preserved exact `(yRot, xRot)` in `FrozenRecord` and paused frozen `AbstractArrow` / `ThrownTrident` ticking (including Loyalty pull) on both server (`VoidStasisManager.isEntityFrozen`) and client (`ClientStasisZoneState.isPointInStasis`) so frozen projectiles stay visually aligned with their true trajectory.
- **Fixed Stasis Field Survival Player Immunity Loophole (`VoidStasisPolicy` + `VoidStasisManager`)**:
  - Survival & Adventure players inside Void Stasis fields now experience unmistakable spatial stasis drag (reduced movement speed, jump strength, attack/mining speed, lowered timeless gravity, entry velocity damping, and ambient Slowness) without unfair soft-locking.
  - Creative, Spectator, and Full Void Phase players remain exempt; Tier 3 4-piece Nihility Armor grants 50% spatial stasis adaptation.

### Added (Sustainable Non-Structure Material Transmutation Loop — Zero Bloat Items)
- **4 Renewable Zeroing Altar Transmutation Rituals** (`recipe/ritual/*.json`):
  - Tier 0 (`6 VP`): `8 × Deepslate` → `8 × Nihility Stone` (renewable temple stone, bricks, pillars & smelted dust).
  - Tier I (`10 VP`): `2 × Crying Obsidian` → `4 × Nihility Dust`.
  - Tier II (`18 VP`): `8 × Amethyst Shard` → `2 × Nihility Shard`.
  - Tier II (`24 VP`): `2 × Echo Shard` → `1 × Nihility Crystal`.
  - Combined with repeatable `Envoy's Edict` (T4 Grand Envoy) and `Covenant of the Saint` (T5 Nihility Saint) summoning, discovering 1 temple now unlocks a complete sustainable progression loop.
- **Code + JEI + Guidebook Triple-Sync**: Added `Nihility Altar` renewable transmutation JEI info card and synced Guidebook pages 3, 8, and 9 (`zh_cn.json` / `en_us.json`) with exact ritual ratios and transmutation paths.

## [0.5.0-beta.7] - 2026-12-08

### Added & Refined (Custom Achromatic Soundscape & JEI Layout Polish — Zero Content Bloat)
- **Custom Achromatic Soundscape (`ModSounds`, `sounds.json`, 6 mono 44.1kHz OGG assets + bilingual subtitles)**:
  - Replaced vanilla amethyst/beacon/sweep placeholders across signature gameplay moments with dedicated resonant slate, glass, vacuum, and spatial-shear audio: `altar_ritual_chime`, `altar_stripping_complete`, `prism_pulse`, `boss_domain_shift`, `void_slash`, and `void_collapse` (74 KB total).
  - Wired into Zeroing Altar rituals & 4-stage stripping, Energy Prism ambient pulses, T4 Grand Envoy Domain activation, T5 Living Saint Phase-2 Spatial Collapse / Twin Greatblade slashes / Terminus, Boss summoning & death, and Collapse Sigil / Stasis Lens / Zero Pendulum activations.
- **JEI Bilingual Layout & Copy Polish**:
  - Widened `AltarStrippingJeiCategory` (`146×62` → `168×66`) with horizontally centered hint & stage rows and tightened stage text so neither Chinese nor English overflows.
  - Widened `NihilityRitualCategory` (`118×54` → `148×56`) with right-aligned energy cost so `Tier` and `Energy` never collide or clip.
  - Corrected stale `altar_button_tip` tooltip copy from "chat" to "above the hotbar" (`ActionBar`).
- **Regression Guards**: Extended `AntiCrudenessGateTest` to lock all 6 custom OGG assets, `sounds.json`, bilingual subtitles, and JEI panel widths (`200/200` JUnit tests).

## [0.5.0-beta.6] - 2026-12-08

### Fixed (Critical Startup Bug Caught in Live MC 26.1.2 Client/Server Audit)
- **Fixed `ModBlocks` Dynamic Light Registration Crash**: Restored plain `NIHILITY_CRYSTAL_BLOCK` to constant light `10` and moved `NihilityEnergyPrismBlock.CHARGE_LEVEL` dynamic light binding onto `NIHILITY_ENERGY_PRISM`, eliminating the `IllegalArgumentException: Cannot get property charge_level` NeoForge 26.1.2 registry startup crash present in `beta.4`/`beta.5`.

### Refined (Visual Polish & Live Client Audit — Zero Feature Bloat)
- **Energy Prism In-World 3D Renderer (`NihilityEnergyPrismBlockEntityRenderer`)**: Added synced `getUpdateTag`/`getUpdatePacket` client updates to `NihilityEnergyPrismBlockEntity` and a 3D hovering, slowly precessing crystal core with twin counter-orbiting void shard motes whose elevation and spin speed respond live to open-face harvesting (`0..6`) and 4-tier `CHARGE_LEVEL` (`0..3`).
- **T4 Grand Envoy & T5 Living Saint Sculpted Silhouette Polish**:
  - Upgraded T4 Grand Envoy's 4 orbiting stasis slabs with upper ceremonial crests and lower anchor tips, added a counter-rotating T4-exclusive `envoy_order_ring` astrolabe command frame, and wired halo spin speed dynamically to Domain & Ritual Shield states.
  - Upgraded T5 Living Saint's `crown_spire` into a 3-tiered sheared void crown and enabled subtle `outer_collapse_ring` foreshadowing at Astrolabe Charge >= 4 before full Phase-2 Sword Liberation.
- **Anti-Crudeness Regression Guards**: Extended `AntiCrudenessGateTest` to lock Energy Prism 3D BER sync/registration and T4/T5 distinct sculpted Boss geometry.

## [0.5.0-beta.5] - 2026-12-08

### Added
- **Avaritia-Inspired Dual-Axis Material Compression & Economy Balance**:
  - Added `Void-Forged Alloy` (`void_forged_alloy`, fused from full Iron, Gold, Copper, and Lapis blocks + Obsidian + Nihility Shards) to anchor Void Energy stations and high-impact percentage Curios to real foundational mining/smelting investment.
  - Added `Compressed Matter Matrix` (`compressed_matter_matrix`, compressing 8 distinct full Vanilla mineral blocks — Iron, Gold, Copper, Diamond, Emerald, Lapis, Quartz, Amethyst — around 1 Nihility Crystal Block) and upgraded Tier III `Nihility Singularity` ritual to compress `4 Compressed Matter Matrices` (`120 VP`), eliminating both effortless temple-chest cheesing and tedious 24-crystal-block temple grinding.
- **In-World 3D Altar BlockEntityRenderer (`NihilityAltarBlockEntityRenderer`)**:
  - Synced `NihilityAltarBlockEntity` (`getUpdateTag` / `getUpdatePacket`) and registered a dedicated MC 26.1.2 `BlockEntityRenderer` so placed catalysts/outputs and active 4-stage stripping cores visibly levitate and spin above the Zeroing Altar in 3D world space.
- **Triple-Sync & Permanent Balance Regression Gates**:
  - Added JEI info pages for `void_forged_alloy` & `compressed_matter_matrix`, added *Codex of Nihility* Page 26 (Material Balance & Compression), and expanded `AntiCrudenessGateTest` with automated assertions locking Singularity mineral compression, high-impact Curio foundational gates, chest loot hygiene, and Altar BER registration.

### Changed
- **Rebalanced Percentage-Scaling Curios & De-Bloated Temple Chests**:
  - Upgraded recipes for all 10 high-impact percentage Curios (`nihility_ring`, `nihility_siphon_ring`, `nihility_gauntlet`, `nihility_rift_ring`, `nihility_aegis_charm`, `nihility_crown`, `nihility_abyss_mantle`, `nihility_soul_anchor`, `nihility_eclipse_amulet`, `nihility_negative_mass_charm`) plus `nihility_energy_prism` & `nihility_energy_cell` to demand real foundational materials (`void_forged_alloy`, `diamond_block`, `netherite_ingot`, `nether_star`, `totem_of_undying`).
  - Stripped progression-skipping freebies (`rift_blade`, `temple_seal`, `nihility_terminal`, `netherite_scrap`, `enchanted_golden_apple`) from all ordinary temple chest loot tables so temple exploration rewards expedition progress without short-circuiting crafting or mining.

## [0.5.0-beta.4] - 2026-12-08

### Added
- **Interactive Void Energy Console GUI & 4-Tier World Charge Visuals**:
  - Added `NihilityEnergyMenu` + achromatic Vanilla+ `NihilityEnergyScreen` (`textures/gui/container/nihility_energy.png`) for both `NihilityEnergyCellBlock` and `NihilityEnergyPrismBlock`, replacing crude right-click text-only readouts with live dual Void Energy gauges, open-face harvest telemetry, server-authoritative `Absorb +50` / `Store +50` transfer buttons, and persisted `Auto-Charge Nearby` toggle.
  - Added `CHARGE_LEVEL` (`0..3`) blockstate with 4 progressive achromatic world textures (`nihility_energy_cell_{0..3}` / `nihility_energy_prism_{0..3}`), dynamic charge-scaled light levels (`4..13` / `6..12`), and charge-scaled ambient particles.
- **JEI & In-Game Guidebook Triple-Sync**:
  - Added dedicated `AltarStrippingJeiCategory` (`templenihility:altar_stripping`) documenting the 4-stage world-space Altar Stripping Ritual (`Nihility Core` + Sneak-Right-Click Altar -> `Zero Pendulum`) plus 10 new JEI item info pages covering all T4/T5 boss loop items (`envoy_edict`, `order_astrolabe_core`, `saint_covenant`, `saint_heart`, `terminus_halo_shard`, `collapse_sigil`, `saint_halo_trophy`), `zero_pendulum`, and both Void Energy stations.
  - Extended bilingual *Codex of Nihility* (`NihilityGuideClient`) through Pages 24–25 (Boss Summoning/Drops & Void Energy Console / 0-Deadlock Altar Start) and corrected starter dust counts (`4`).
- **Permanent Anti-Crudeness Gradle Regression Gate (`AntiCrudenessGateTest` + `VoidEnergyUiPolicyTest`)**:
  - Automated JUnit 5 gates enforcing zero crafting-table bypasses of altar/stripping rituals, zero raw redstone/glowstone/blaze shortcuts, mathematical 0-deadlock survival reachability from starter resources, real GUI opening on all functional station blocks (0 `sendSystemMessage`), and 100% JEI + bilingual (`en_us`/`zh_cn`) guidebook parity (`192/192` tests green).

### Changed
- **Eliminated Crafting Table Bypasses & Shortcuts (0-Deadlock Starter Chain)**:
  - Removed 6 wooden-table bypass recipes (`nihility_shard_from_dust`, `nihility_rune`, `temple_seal`, `nihility_core`, `nihility_resonance_core`, `zero_pendulum`) so core progression flows strictly through `NihilityAltar` rituals and the 4-stage world stripping ritual.
  - Re-anchored `nihility_altar` (Tier 0 starter) to `chiseled_nihility_stone + nihility_dust + amethyst_block + obsidian` and `nihility_rune_bricks` to `nihility_bricks + nihility_shard` for guaranteed 0-deadlock survival onboarding.
  - Replaced raw `minecraft:redstone` / `minecraft:glowstone_dust` shortcuts in `nihility_lamp`, `nihility_lantern`, `nihility_soul_flask`, and `nihility_stasis_watch` with Void-authentic materials.
- **Zero Chat Spam on Vaults**: Migrated remaining `NihilityVaultBlock` upgrade/error notices from `sendSystemMessage` to `sendOverlayMessage`.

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
