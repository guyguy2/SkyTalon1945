# Sky Talon 1945 - AGENTS.md

Repo-specific contract for **Sky Talon 1945**. Workspace rules in [../AGENTS.md](../AGENTS.md) also apply.

## Identity
- **Package ID:** `com.happypuppy.skytalon1945`
- **Stack:** libGDX `1.14.2` (Kotlin, JVM 17); Gradle `9.9.2` / AGP `9.5.2`; `minSdk = 26`, `compileSdk = 36`, `targetSdk = 36`; `sensorPortrait` (`ExtendViewport(540f, 960f)`, Y-up); zero `INTERNET` permission

## Architecture & Invariants
- `sim/` (`SkyTalonModels`, `SkyTalonLayout`, `AircraftCatalog`, `MissionCatalog`, `HangarShop`, `WeaponSystems`, `BossAiSystem`, `CombatSystems`, `SkyTalonEngine`, `SkyTalonSaveCodec`) MUST have zero `android.*` or `com.badlogic.gdx.*` imports so JVM tests run deterministically.
- `render/` (`SkyTalonSprites`, `SectorBackdropRenderer`, `SkyTalonWorldRenderer`), `input/` (`SkyTalonInputController`), `audio/` (`SkyTalonAudioController` - prop loop lifecycle & 3 music modes), `ui/` (`GameUiPrimitives`, `StartupSplashController`, `HangarShopOverlay`, `SkyTalonHudAndModals`), and `data/` (`GameRepository`).
- Preserve `CAMPAIGN` (12 missions, Mercenary Hangar Shop, persistent save slot) vs `ARCADE 1945` (shop-free `POW` drops, Loop Roll charges, Loop 2 escalation) rulesets and pointer-isolated touch-drag / virtual-stick + `ROLL`/`BOMB`/`SUPER`/`WEAP` inputs.

## Build & Verify
```bash
JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" \
  ./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleRelease
```
Target `Pixel_10` strictly with `-s emulator-5564` (never bare `adb`, never physical phones).

## Agent Execution
Follow [../AGENTS.md](../AGENTS.md) (`games/AGENTS.md`) Section 6 for subagents, Rex panes, one-at-a-time prompting, and UI icon-over-text rules.
