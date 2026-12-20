# Sky Talon 1945 - 16-Bit Vertical Shmup Spiritual Successor Design & Implementation Plan

## 1. Historical Research Summary (Raptor, 1942/1943, Strikers 1945 & Amiga 16-Bit Heritage)

### 1.1 *Raptor: Call of the Shadows* (PC/MS-DOS, Cygnus Studios / Apogee Software, April 1994)
Created by Cygnus Studios (lead programmer Scott Host alongside Paul Radek, with Matt Murphy's driving rock/metal and atmospheric MIDI score), *Raptor: Call of the Shadows* set the benchmark for 1990s PC vertical shoot-em-ups in 256-color VGA Mode 13h (`320 x 200`) with smooth parallax cloud layers and dynamic aircraft ground shadows:
- **3-Sector / 27-Wave Campaign:** Divided into **Bravo Sector** (9 waves, the famous shareware colony defense campaign), **Tango Sector** (9 waves across jungle and outer outposts), and **Outer Regions** (9 waves in deep-space/alien fortresses), selectable across **Rookie**, **Veteran**, and **Elite** difficulties altering enemy aggression, bullet speed, and credit payouts.
- **Dual-Layer Air + Ground Combat:** Distinct `AIR` targets (enemy fighters, interceptors, gunships, bosses) and `GROUND` installations (flak turrets, radar domes, silos, gunboats, armored vehicles, buildings) award cash bounties and reveal hidden credit/weapon crates.
- **Mercenary Weapons Shop Economy:** Between missions, players spend earned credits in a deep hangar shop split between **Always-Equipped** weapons (starting MG21C Reaver Twin Machine Guns, Plasma Cannon, Micro-Missiles that fire continuously) and **Selectable** ordnance (Auto-Track Mini-Gun, Dumb-Fire Ground Rockets, Air-to-Air Homing Missiles, Twin Lasers, Ion Scanner) toggled mid-flight.
- **Layered Defenses & Megabombs:** Standard **Energy Modules** restore core hull integrity, stackable SA17 Ares **Phase Shields** (up to 5 charges) absorb heavy incoming hits before hull takes damage, and CBU-80 Guillotine **Megabombs** (up to 5) unleash simultaneous dual-layer devastation across both air and ground targets.
- **Modernizing Weapon-Loss Frustration:** Authentic *Raptor* stripped purchased weapons when hull integrity dropped heavily (prompting players to buy duplicate weapon buffers or abuse Save/Exit grinding). **Sky Talon 1945** preserves the tactical weight without unfair frustration: on Rookie and Veteran, heavy hits only drop temporary in-mission `POW` overclock tiers, while authentic equipment-damage risk is offered as an opt-in **`ELITE`** difficulty modifier awarding `+40%` credit payouts.

### 1.2 *1942* & *1943: The Battle of Midway* (Capcom Arcade 1984/1987 & Commodore Amiga Vertical Shmup Lineage)
- ***1942* (Capcom Arcade, 1984):** Designed by Yoshiki Okamoto as Capcom's fourth arcade title and first global hit. Set in the Pacific Theater aboard a carrier-launched P-38 Lightning advancing across **32 stages** (Midway, Marshall, Rabaul, Leyte, Saipan, Iwo Jima, Okinawa, Tokyo), *1942* defined three enduring staples:
  1. **Loop-the-Loop (Barrel Roll):** Dedicated secondary evasive flip granting brief complete invulnerability to enemy bullets and kamikaze rams.
  2. **Red Ace Formations & `POW` Drops:** Wiping out entire crimson 5-plane fighter formations spawns a `POW` icon cycling through upgraded quad cannons, screen clears, bonus points, and companion support.
  3. **Flank Wingmen (Side Fighters):** Two smaller escort fighters dock onto the player's wingtips, widening shot coverage and absorbing stray hits.
- ***1943: The Battle of Midway* (Capcom Arcade, 1987 / Commodore Amiga, 1988):** Replaced sudden 1-hit deaths with a regenerating/pickup energy-fuel meter, selectable timed special weapons, multi-turret naval dreadnought bosses, and emergency screen-wide lightning/tsunami specials. Probe Software and GO! (U.S. Gold) delivered the official 16-bit Commodore Amiga port in 1988.
- **Commodore Amiga 16-Bit Vertical Shmup Craft:** While *1942* itself never saw a standalone commercial Amiga retail release, Amiga developers perfected the 16-bit vertical military shooter across Probe's *1943* (1988), Innerprise's *Battle Squadron* (1989), Random Access's *SWIV* (1991), and Core Design's Amiga AGA/CD32 landmark ***Banshee*** (1994, Jacob Andersen, Soren Hannibal, Martin Iveson) - renowned for chunky specular-shaded 16-bit metallic aircraft and war machines, multi-phase mechanical bosses, aerial loop rolls, and punchy Paula sampled combat audio.

### 1.3 *Strikers 1945* (Psikyo Arcade, 1995)
Psikyo's 1995 arcade hit fused WWII-inspired fighters against a retro-sci-fi C.A.N.Y. mechanized syndicate with razor-sharp arcade pacing:
- **6 Distinct Playable Aircraft Archetypes:** P-38 Lightning, P-51 Mustang, Supermarine Spitfire, Bf 109, A6M Zero, and J7W Shinden, differing in flight speed, primary spread, **Wingman Charge Shot (Super Shot)**, and unique **Smart Bomb** pattern.
- **Charge Shot (Super Shot):** Collecting wingman/option power-ups enables holding fire (or triggering a dedicated Super button on touch) to unleash high-damage piercing beams, plasma slugs, or homing barrages from your wingmen.
- **Transforming Multi-Phase Bosses:** End-stage battleships, heavy bombers, armored rail-trains, and sky fortresses violently **transform** mid-battle at 50% HP into futuristic robotic mechs, walkers, and armored battle cores throwing fast, readable Psikyo bullet fans and rotating rings.
- **Glinting Gold Bullion Bars:** Ground bunkers and supply depots drop gold bars that rhythmically flash bright white. Collecting a bar right on its peak white glint awards maximum points (`2,000` pts vs `500` pts off-glint), creating a thrilling forward-push risk-reward loop.

### 1.4 Synthesis & Mobile Touch UX Solutions
**Sky Talon 1945** fuses *Raptor*'s dual-layer Air + Ground mercenary campaign, Mercenary Hangar Shop, Phase Shields, and Megabombs with *1942*'s carrier launches, Loop Rolls, Red Ace `POW` formations, and Flank Wingmen, plus *Strikers 1945*'s selectable aircraft archetypes, Wingman Charge Shots, Transforming Bosses, and Gold Bullion glint timing, all rendered in cohesive 16-bit Amiga AGA / DOS VGA pixel art.

| Mobile UX Friction Point | Root Cause on Smartphones | Sky Talon 1945 Solution |
|---|---|---|
| **Thumb Occlusion of Fighter & Bullets** | Touching directly on the plane covers incoming Psikyo-style bullet fans and the player hitbox. | **`1:1` Relative Drag + `+48 u` Upward Offset Clearance:** Dragging anywhere in the playfield or lower deck steers smoothly with zero finger-on-ship overlap, paired with a crisp glowing `12 x 14 u` core cockpit hurtbox indicator. |
| **Multi-Button Trigger Conflicts** | Trying to hold-charge Super Shot while triggering Loop Roll, Megabomb, or Weapon Cycle on small glass screens drops inputs. | **Dedicated Pointer-Isolated `>= 56 u` Action Deck (`y = 0..148 u`):** Auto-fire is always active; independent multi-touch buttons (`ROLL`, `BOMB`, `SUPER`) plus a `WEAP` cycle pill track separate `pointerId` values and support Left/Right-Handed swap in Settings. |
| **Small-Screen Bullet & Ground Readability** | Bright ground terrain blends with enemy bullets and flak turrets on 6-inch OLEDs. | **High-Contrast Layer Separation:** Sector backdrops are attenuated (`0.72x` brightness), aircraft cast `(+14 u, -18 u)` offset drop shadows, and enemy bullets use luminous cyan/amber/crimson cores with dark `2 px` outlines. |
| **Punishing 1-Hit Deaths & Weapon Loss** | Arcade 1-hit deaths and *Raptor*'s shop-weapon loss feel overly punitive on mobile sessions. | **Layered Armor + Phase Shields:** Default `CAMPAIGN` uses Armor HP + stackable Phase Shields (up to 5) and protects purchased Hangar gear (Rookie/Veteran); classic weapon-damage stakes stay optional via `ELITE` difficulty (`+40%` credits). |
| **Android Edge Back-Gesture Conflicts** | Swiping near screen edges during horizontal dodges triggers system back navigation. | **`>= 20 u` Safe Edge Insets + Relative Touch:** Relative drag works comfortably in the center screen without reaching bezel edges. |
| **Interruptions Mid-Boss-Fight** | Incoming calls, `HOME`, or `BACK` cause instant deaths upon resuming. | **Auto-Pause + Safe Resume:** Android `onPause()` and `BACK` immediately pause `PLAYING -> PAUSED`, silence the prop-engine loop, and show the clean Option A Resume modal. |

---

## 2. Project Identity, Recommended Decisions & Toolchain

- **Title:** Sky Talon 1945
- **Repository Directory:** `/Users/guy/dev/android/games/sky-talon-1945/`
- **Package ID:** `com.happypuppy.skytalon1945`
- **Engine & Language:** libGDX `1.14.2` (Kotlin, JVM `17` target)
- **Recommended Design & UX Decisions:**
  1. **Play-Safe Original IP & Arcade Military Tone (`E10+`):** Uses original studio naming (**Sky Talon 1945**, fictional *Iron Syndicate* dieselpunk war machines, clean explosions with zero blood/gore and zero real-world hate insignia or Capcom/Psikyo/Apogee trademarks).
  2. **Portrait Orientation (`sensorPortrait`) & `ExtendViewport(540f, 960f)`:** Native vertical shmup sightlines (`Y-up` virtual world units) with cover-aspect vertical-scrolling backdrops so ultra-tall `20:9` phones like `Pixel_10` fill edge-to-edge without black pillarboxes.
  3. **Dual Play Modes on the Title Screen:**
     - **`CAMPAIGN` (Default):** 3 Sectors x 4 handcrafted missions = **12 full missions** featuring carrier launches/landings, Air + Ground combat, between-mission **Mercenary Hangar Shop**, 3 selectable aircraft (`P-38 VALKYRIE`, `F4U CORSAIR-X`, `J7W TEMPEST`), Armor + stackable Phase Shields (up to 5), Always-Equipped + Selectable weapons, Megabombs (up to 5), Loop Rolls, Wingman Charge Shots, Gold Bullion glint chains, and 3 multi-phase Transforming Sector Bosses. Supports a persistent Campaign Save Slot (`CONTINUE` / `NEW SORTIE`) and `ROOKIE`, `VETERAN`, and `ELITE` difficulties.
     - **`ARCADE 1945` (Coin-Op Gauntlet):** Instant shop-free arcade mode where Red Ace formations drop cycling `POW` capsules (Weapon Power, Wingmen, Bomb, Shield Repair, Score), Loop Rolls operate on `3` mission charges (+1 every `15,000` pts), Gold Bullion glints multiply score, and Sectors loop endlessly with Loop 2 bullet escalation and a separate Arcade High Score.
  4. **Audio Modes (`16-Bit Arcade`, `Amiga Paula`, `Off`):** `16-Bit Arcade` (default: high-energy rock-chiptune sortie/boss soundtrack + crisp SFX), `Amiga Paula` (MOD-inspired Title & Hangar themes with SFX-forward combat), or `Off`.
  5. **Pure-Kotlin Deterministic `60 Hz` Simulation (`sim/`):** Zero `android.*` or `com.badlogic.gdx.*` imports inside `sim/`, enabling sub-second JVM unit testing and automated pattern/economy fairness proofs.
- **Build & Google Play Compliance:**
  - Gradle `9.9.2`, Android Gradle Plugin `9.5.2` (built-in Kotlin; do not apply `org.jetbrains.kotlin.android`), Gradle daemon pinned to JDK 21 via `gradle/gradle-daemon-jvm.properties`, Java 21 test toolchain, Kotlin JVM `17` target.
  - `minSdk = 26`, `compileSdk = 36`, `targetSdk = 36` (enforced via `androidComponents` release variant policy gate).
  - `abiFilters += listOf("arm64-v8a", "x86_64")`.
  - Extract `natives-arm64-v8a` and `natives-x86_64` `.so` files into git-ignored `app/src/main/jniLibs/` via `:app:copyAndroidNatives`, with `packaging.jniLibs.useLegacyPackaging = false` for 16 KB ELF page alignment.
  - Release build: `isMinifyEnabled = true`, `isShrinkResources = true`, explicit `app/proguard-rules.pro` keeping `com.badlogic.gdx.**` and native methods, `ndk.debugSymbolLevel = "SYMBOL_TABLE"`.
  - Zero `INTERNET` permission in `AndroidManifest.xml` (100% offline-first, no ads, no telemetry).
  - Dependencies: `androidx.core:core-splashscreen:1.2.0`, `com.badlogicgames.gdx:gdx:1.14.2`, `com.badlogicgames.gdx:gdx-backend-android:1.14.2`, `junit:junit:4.13.2`.
  - Workspace compliance: MIT `LICENSE` (`Copyright (c) 2026 guyguy2`), `AGENTS.md`, `CLAUDE.md -> AGENTS.md` symlink, and shared skills synced via:
    ```bash
    bash /Users/guy/dev/android/android-hub/scripts/sync-skills.sh --repo /Users/guy/dev/android/games/sky-talon-1945
    ```
- **Reference Templates:**
  - `/Users/guy/dev/android/games/galaxy-swarm/` (portrait `540x960` shooter, Space Outpost Shop, Dual Audio modes, Option A HUD)
  - `/Users/guy/dev/android/games/carrier-fury/` (Gradle `9.9.2` / AGP `9.5.2` / JDK 21 / `libGDX 1.14.2` / R8 / splash / carrier launch)
  - `/Users/guy/dev/android/games/root-beer-rush/` (16-bit `#FF00FF` sprite alpha-cut + normalized `.wav` audio scripts)
  - `/Users/guy/dev/android/games/common_ui/STANDARDS.md`, `/Users/guy/dev/android/games/common_ui/ASSET_PIPELINE.md`, `/Users/guy/dev/android/games/common_ui/libgdx/LIBGDX_GUIDE.md`
- **Canonical Emulator:** `Pixel_10` on `-s emulator-5564` (never bare `adb`, use `-read-only` for parallel instances, never install test builds on physical phones).

---

## 3. Gameplay Mechanics, Pure-Kotlin Simulation (`sim/`), Hangar Shop & 12-Mission Campaign

All simulation rules, aircraft specs, weapon trajectories, dual-layer collision, Hangar Shop math, transforming boss patterns, Gold Bullion glint cycles, and save serialization live in 100% pure Kotlin under `app/src/main/java/com/happypuppy/skytalon1945/sim/` with zero `android.*` or `com.badlogic.gdx.*` imports.

### 3.1 Portrait `540 x 960` Y-Up World Geometry (`SkyTalonLayout.kt`)
Using libGDX Y-up virtual coordinates (`x = 0..540`, `y = 0..960`):

| Y Range (u) | Height | Zone | Contents & Behavior |
|---|---|---|---|
| `892..960` | `68 u` | **Top Option A HUD Bar** | Score (`tabular`), Credits / HI, Sector-Mission pill (`S1-M2`), Phase Shield pips (`0..5`) + Armor bar, and `>= 48 u` Pause button (respects top display cutout inset). |
| `856..892` | `36 u` | **Boss Health & Phase Banner** | Slides down only during Mid-Boss / Sector Boss encounters; shows boss callsign, HP bar, and `50%` Transformation marker notch. |
| `148..856` | `708 u` | **Air + Ground Combat Arena** | Player flight bounds `x in [28..512]`, `y in [176..804]`. Ground layer scrolls downward (`72..108 u/s`), cloud wisps at `1.45x`, aerial waves & bosses maneuver overhead. |
| `0..148` | `148 u` | **Bottom Action & Telemetry Deck** | Left side (or Right when swapped): Charge Shot meter (`0..100%`), Loop Roll readiness ring, and tap-to-cycle `WEAP` badge (`>= 52 u` tall). Opposite side: three pointer-isolated `>= 56 x 56 u` action buttons (`ROLL`, `BOMB`, `SUPER`) with `>= 8 u` spacing and `>= 20 u` edge margin. |

### 3.2 Fixed-Timestep Engine & Determinism (`SkyTalonEngine.kt`)
- **Fixed Step:** `STEP = 1f / 60f` (`60 Hz`), `rawDt` clamped `<= 0.05f`, max `4` substeps per render frame.
- **Deterministic PRNG:** Pure-Kotlin `SplitMix64` drives enemy drop rolls, wave jitter, Gold Bullion spawns, and turret target selection for reproducible runs and unit tests.
- **Carrier Sortie Pacing:** Each mission begins with a `1.5 s` **Carrier Takeoff** (`CARRIER_LAUNCH` sub-phase: plane accelerates up the carrier deck into flight altitude while invincible) and concludes on boss/wave clear with a `1.8 s` **Victory Flyover** before transitioning to `MISSION_DEBRIEF`.

### 3.3 Three Selectable Aircraft Archetypes (`AircraftCatalog.kt`)

| Aircraft ID | Speed | Base Armor | Core Hurtbox | Main Cannon Pattern | Wingman Charge Shot (`SUPER`) | Megabomb (`BOMB`) |
|---|---|---|---|---|---|---|
| **`P-38 VALKYRIE`** (Balanced) | `310 u/s` | `100 HP` | `12 x 14 u` | Focused Twin Nose -> Quad Spread | **Twin-Lock Laser Beam:** Sustained `1.1 s` piercing cyan beam fired simultaneously from fuselage + Wingmen (`+35%` DPS/wingman). | **Carpet Airstrike:** Allied heavy bomber flyover dropping staggered dual-layer explosions across air & ground. |
| **`F4U CORSAIR-X`** (Heavy Striker) | `275 u/s` | `125 HP` | `12 x 14 u` | Wide 3-to-5-Way Heavy Flak | **Piercing Plasma Lance:** Massive high-damage amber rail slug punching straight through armored turrets and boss shields. | **Orbital EMP Nova:** Expanding radial cyan shockwave canceling all bullets and stunning surviving ground turrets `2.2 s`. |
| **`J7W TEMPEST`** (Agile Interceptor) | `350 u/s` | `85 HP` | `12 x 14 u` | High-RoF Twin Rapid Needles | **Swarm Homing Salvo:** Fires `8` (up to `14` with Wingmen) rapid heat-seeking micro-missiles locking both air & ground targets. | **Phoenix Firestorm:** Sweeping upward crimson-gold flame wall vaporizing enemy bullets and scorching every layer. |

### 3.4 Core Combat Systems (`CombatSystems.kt`, `WeaponSystems.kt`)
1. **Loop-the-Loop Roll (*1942*):** Triggering `ROLL` performs a `0.85 s` barrel loop (`100%` invulnerable to enemy projectiles and mid-air collisions, cancels immediate contact danger).
   - `CAMPAIGN`: `4.5 s` cooldown (reducible by `-0.75 s` per Hangar Thruster Cooler up to `3.0 s`).
   - `ARCADE 1945`: `3` charges per mission, `+1` charge awarded every `15,000` pts (capped at `5`).
2. **Dual `AIR` + `GROUND` Layering (*Raptor*):**
   - `AIR` enemies (`Scout`, `Red Ace`, `Interceptor`, `Heavy Bomber`, `Gunship`, `Stealth`, `Mid-Boss Clipper`, `Aerial Bosses`) collide with the player's `12 x 14 u` core hurtbox, cast offset ground shadows, and take full damage from `AIR` and `DUAL` weapons.
   - `GROUND` targets (`Flak Turret`, `Radar Dome`, `Fuel Silo`, `Gunboat`, `Rail Car`, `Supply Depot`) scroll downward at `terrainSpeed`, never collide with airborne fighters, fire upward flak/spreads, and take full damage from `GROUND` and `DUAL` weapons (plus `70%` strafing damage from default Main Cannon so players are never soft-locked without rockets).
3. **Flank Wingmen (*1942* + *1945*):** Up to `2` companion fighters fly at `(player.x +/- 34 u, player.y - 6 u)`, firing flanking rounds, scaling **Charge Shot** power by `+35%` each, and sacrificing themselves to absorb `1` lethal hit when Armor would drop to `<= 0` (granting `1.1 s` invulnerability grace).
4. **Red Ace Formations & `POW` Capsules (*1942*):** Crimson 5-plane squadrons enter on sweeping sine/Bezier paths; eliminating all 5 in a squad spawns a glowing `POW` capsule cycling every `1.8 s` through `WEAPON +1` (temporary overclock / permanent in Arcade), `WINGMAN`, `SHIELD REPAIR`, `BOMB +1`, and `BONUS CREDITS`.
5. **Glinting Gold Bullion Bars (*Strikers 1945*):** Destroying `Supply Depots`, `Fuel Silos`, `Gunboats`, and mid-bosses drops `Gold Bullion Bars` that drift slowly downward while cycling a bright white specular flash every `1.10 s` (`0.28 s` peak glint window). Collecting on peak glint awards `+2,000` pts + `+350` credits + increments the **Glint Chain**; off-glint awards `+500` pts + `+100` credits.
6. **Charge Shot Meter (*Strikers 1945*):** Charges automatically from dealing weapon hits (`+4%` per hit) and passive `1.6 s` accumulator while firing up to `100%` (`SUPER READY`). Tapping `SUPER` unleashes the aircraft's Wingman-amplified Super Shot.
7. **Armor, Stackable Phase Shields & Megabombs (*Raptor*):**
   - Incoming damage strikes **Phase Shields** first (`1` Phase Shield charge absorbs `1` full hit + triggers `0.9 s` i-frames, stackable up to `5`).
   - Remaining hits subtract from **Armor HP** (`20..35` damage per bullet/collision). Reaching `<= 25%` Armor triggers `armor_low_warn.wav`.
   - **Megabombs** (stackable up to `5`) clear 100% of active enemy bullets into `+25` pt sparks, trigger `1.2 s` i-frames, and deal `180` heavy damage to every `AIR` and `GROUND` target on screen.

### 3.5 Mercenary Hangar Shop Economy (`HangarShop.kt` - Campaign Mode)
Between missions, players visit the **Mercenary Hangar Shop** (with `60%` credit sell-back on owned Selectable ordnance and persistent loadout carry-over across missions):

| Item | Category | Layer | Cost (Credits) | Max / Effect |
|---|---|---|---|---|
| **Twin Autocannon** | `ALWAYS_EQUIPPED` | `DUAL` | `0 / 1,200 / 2,800 / 5,200` | Tiers 1-4; scales bullet streams, RoF, and `70%` ground strafe output. |
| **Wing Micro-Missiles** | `ALWAYS_EQUIPPED` | `AIR` | `1,800 / 3,400 / 5,600` | Tiers 1-3; twin forward air-intercept salvos firing automatically. |
| **Dual Plasma Bolts** | `ALWAYS_EQUIPPED` | `DUAL` | `2,400 / 4,200 / 6,800` | Tiers 1-3; high-velocity cyan plasma bolts hitting air & ground. |
| **Dumb-Fire Ground Rockets** | `SELECTABLE` | `GROUND` | `1,500` | Twin heavy rockets with `44 u` splash radius devastating bunkers, depots & ships. |
| **Homing Air Missiles** | `SELECTABLE` | `AIR` | `2,200` | Active tracking missiles curving smoothly into aerial fighters & bosses. |
| **Auto-Track Rotary Turret** | `SELECTABLE` | `DUAL` | `3,200` | Dorsal auto-aiming gatling locking onto the nearest target within `65 deg` cone. |
| **Twin Rail Laser** | `SELECTABLE` | `DUAL` | `4,800` | Instant piercing twin beams cutting through multiple enemies and boss armor. |
| **Hull Repair (`+35 HP`)** | `DEFENSE` | `-` | `600` | Restores `35` Armor HP up to aircraft maximum (`85 / 100 / 125`). |
| **Phase Shield Charge** | `DEFENSE` | `-` | `1,400` | Adds `+1` Phase Shield barrier (max `5` charges). |
| **CBU Megabomb** | `ORDNANCE` | `DUAL` | `1,200` | Adds `+1` Megabomb (max `5`). |
| **Flank Wingman Drone** | `DEFENSE` | `DUAL` | `1,600` | Equips `+1` Wingman escort (max `2`). |
| **Roll Thruster Cooler** | `DEFENSE` | `-` | `2,000` | Reduces Loop Roll cooldown by `-0.75 s` (max `2` upgrades -> `3.0 s` CD). |

### 3.6 3-Sector / 12-Mission Campaign & 3 Transforming Bosses (`MissionCatalog.kt`, `BossAiSystem.kt`)

| Sector | Missions | Backdrop & Setting | Key Enemies & Ground Targets | End-of-Sector Transforming Boss |
|---|---|---|---|---|
| **Sector 1: Coral Archipelago** | `M1 - M4` | `bg_sector_pacific` (Ocean reefs, atoll airfields, carrier task force) | `Scout`, `Red Ace`, `Heavy Bomber`, `Flak Turret`, `Gunboat`, `Radar Dome`, Mid-Boss `Sky Clipper` (`M2`) | **`IRON LEVIATHAN` (`M4`):** Phase 1 armored naval dreadnought carrier with 4 deck flak turrets + interceptor bays; transforms at `50%` HP into Phase 2 **`SEA-MECH KRAKEN`** spider-walker firing sweeping Psikyo fan spreads & rotating ring bursts. |
| **Sector 2: Iron Foundry Canyon** | `M5 - M8` | `bg_sector_foundry` (Industrial rust canyon, rail bridges, slag smelters) | `Interceptor`, `Gunship`, `Red Ace`, `Rail Car`, `Fuel Silo`, `Supply Depot`, Mid-Boss `Armored Blimp` (`M6`) | **`VALKYRIE RAIL-TRAIN` (`M8`):** Phase 1 segmented siege locomotive firing broadside rail mortars; transforms at `50%` HP into Phase 2 **`GOLIATH CENTURION MECH`** rising vertically with twin shoulder missile pods and telegraphed central rail laser. |
| **Sector 3: Stratospheric Citadel** | `M9 - M12` | `bg_sector_citadel` (Twilight cloud sea, floating iron sky fortress) | `Stealth Fighter`, `Gunship`, `Heavy Bomber`, `Flak Turret`, `Radar Dome`, `Supply Depot`, Mid-Boss `Twin-Hull Cruiser` (`M10`) | **`AETHER FORTRESS` (`M12`):** Phase 1 massive twin-wing flying superbomber; sheds outer wings at `50%` HP to transform into Phase 2 **`SOLARIS OVERLORD CORE`**, a rotating retro-sci-fi gyro-core firing alternating spiral curtains, destructible shield orbs, and telegraphed sweep beams. |

- **Mathematical Campaign & Bullet Fairness Invariants (`CampaignFairnessTest.kt`):**
  1. Every boss fan/ring bullet pattern leaves a guaranteed navigable corridor `>= 36 u` wide (`>= 3.0x` the `12 u` core cockpit hurtbox), and enemy projectile speeds are capped `<= 215 u/s` (`ROOKIE`) / `<= 270 u/s` (`VETERAN`).
  2. Every mission guarantees sufficient enemy & ground bounty credits (`>= 1,400` cr in Mission 1 scaling to `>= 5,500` cr in Mission 11) so players can consistently maintain Armor/Shields and progress Hangar upgrades without farming exploits.
  3. Every ground installation (`Flak Turret`, `Supply Depot`, `Gunboat`, `Rail Car`) takes `>= 70%` damage from base Main Cannon strafing so zero objectives or Gold Bullion drops can ever become unreachable.

### 3.7 Canonical `GamePhase` State Machine & Persistence (`SkyTalonSaveCodec.kt`)

```text
INTRO ---> READY (TITLE) ---> AIRCRAFT_SELECT ---> PLAYING <---> PAUSED (BACK / onPause)
                                                     |  ^            |
                                                     v  |            v
                                           MISSION_DEBRIEF       (RESTART / MENU)
                                                     |
                                                     v
                                           HANGAR_SHOP ---> PLAYING (Next Mission)
                                                     |
                                                     v
                                            VICTORY / GAME_OVER
```

- **Corruption-Safe Persistence (`SkyTalonSaveCodec.kt`):** Persists `campaignHighScore`, `arcadeHighScore`, `bestCampaignMission`, `activeCampaignSlot` (sector, mission, aircraftId, difficulty, credits, armor, phaseShields, bombs, wingmen, rollCoolers, alwaysEquippedTiers, unlockedSelectableWeapons, activeSelectableWeapon), `soundEnabled`, `musicMode` (`ARCADE_16BIT`, `AMIGA_PAULA`, `OFF`), `hapticsEnabled`, `controlScheme` (`TOUCH_DRAG`, `VIRTUAL_STICK`), `leftHandedDeck`, and `reducedMotion`, falling back cleanly to safe defaults on corrupt or missing save data.

---

## 4. 16-Bit Art Direction, Sprite & Backdrop Pipeline, and Normalized Audio

Follow `/Users/guy/dev/android/games/common_ui/ASSET_PIPELINE.md` strictly for cohesive, license-safe visual and audio assets.

### 4.1 Visual Asset Direction & Processing (`scripts/process_sprites.py`)
- **Unified Style Prefix (`image-generator` subagents):**
  > `1990s 16-bit Amiga AGA and DOS VGA top-down vertical shoot-em-up pixel art, chunky metallic specular highlights, crisp dark outlines, vibrant saturated retro shading, clean readable silhouettes, strictly NO text, NO letters, NO numbers, NO watermarks, NO UI chrome.`
- **Chroma-Key Rules:** All foreground sprites generated `1:1` on flat solid `#FF00FF` magenta with generous margins, zero baked ground shadow (drawn dynamically in engine), canonical facing (`UP` for player fighters, Wingmen, and missiles; `DOWN` for enemy planes and transforming bosses), and **strictly zero pink or magenta colors anywhere on any sprite** (`Red Ace` planes use deep crimson `#DC2626` + gold striping; plasma/laser ordnance uses cyan `#22D3EE`, emerald `#34D399`, or amber `#F59E0B` so chroma-key never punches holes in sprites).
- **Post-Processing & Contact-Sheet QA:**
  - `scripts/process_sprites.py` runs via `uv run --no-project --with pillow --with numpy`: corner-seeded 4-neighbor BFS flood-fill alpha-cut, enclosed interior cutout pass (critical for twin-boom P-38 tail gaps, boss mech limbs, radar dishes, and explosion rings), 2px magenta edge despill, tight-crop + resize, and dark checkerboard (`#1C1412` / `#2C201C`) contact-sheet output for visual QA prior to Phase 3.

### 4.2 Complete Visual Asset Manifest (`app/src/main/assets/`)

- **4 Portrait Backdrops (`sprites/bg_*.png`, `576 x 1024`, `0.72x` attenuated brightness + subtle vignette, seamless vertical tiling + cover aspect):**
  1. `bg_sector_pacific.png` (Deep cobalt Pacific sea, coral reefs, small sandy atolls)
  2. `bg_sector_foundry.png` (Rust-red canyon floor, steel railway bridges, foundry slag rivers)
  3. `bg_sector_citadel.png` (Twilight stratospheric cloud banks, iron sky-fortress catwalks, glowing cyan conduits)
  4. `bg_carrier_deck.png` (Detailed aircraft carrier flight deck with painted runway stripes for launch/touchdown)
- **38 Alpha-Cut Sprites (`sprites/`):**
  - **Playable Aircraft & Wingmen (`7`):** `player_valkyrie.png` (`52px`), `player_valkyrie_roll.png` (`52px`), `player_corsair.png` (`52px`), `player_corsair_roll.png` (`52px`), `player_tempest.png` (`52px`), `player_tempest_roll.png` (`52px`), `ally_wingman.png` (`30px`)
  - **Aerial Enemies (`7`):** `enemy_scout.png` (`38px`), `enemy_red_ace.png` (`40px`), `enemy_interceptor.png` (`44px`), `enemy_heavy_bomber.png` (`76px`), `enemy_gunship.png` (`64px`), `enemy_stealth.png` (`48px`), `enemy_midboss_clipper.png` (`96px`)
  - **Ground & Naval Targets (`6`):** `ground_flak_turret.png` (`42px`), `ground_radar_dome.png` (`44px`), `ground_fuel_silo.png` (`44px`), `ground_gunboat.png` (`68px`), `ground_rail_car.png` (`62px`), `ground_depot.png` (`56px`)
  - **3 Transforming Sector Bosses - Phase 1 + Phase 2 (`6`):** `boss_leviathan_p1.png` (`188px` w), `boss_leviathan_p2.png` (`176px` w), `boss_railtrain_p1.png` (`188px` w), `boss_railtrain_p2.png` (`176px` w), `boss_citadel_p1.png` (`196px` w), `boss_citadel_p2.png` (`180px` w)
  - **Pickups & Ordnance (`7`):** `pickup_pow.png` (`32px`), `pickup_gold_bar.png` (`30px`), `pickup_gold_glint.png` (`34px`), `pickup_shield.png` (`30px`), `pickup_bomb.png` (`30px`), `pickup_repair.png` (`30px`), `prop_missile.png` (`24px`)
  - **Explosions & FX (`5`):** `fx_explosion_1.png` (`48px`), `fx_explosion_2.png` (`60px`), `fx_explosion_3.png` (`68px`), `fx_shield_bubble.png` (`64px`), `fx_cloud_wisp.png` (`140px`)
- **Branding, Fonts & System Splash:**
  - `fonts/arcade_ui.fnt` + `fonts/arcade_ui.png` (tabular monospace numerals + Option A HUD/Shop glyph set)
  - `images/happy_puppy_logo.png` (copied from `/Users/guy/dev/android/common/puppy_logo_w_word.png` for `INTRO` & `ABOUT`)
  - `res/drawable-xxxhdpi/splash_branding_happy_puppy.webp` (`800x320`) + `values/styles.xml` `#0B1020` Android 12+ system splash + adaptive vector fighter emblem launcher icon (`res/mipmap-anydpi-v26/`).

### 4.3 Strict Painter's Order (`SkyTalonWorldRenderer.kt`)
Batch passes cleanly with zero per-frame allocations and `GameUiPrimitives.beginBlendedShapes()` (`GL_BLEND` re-enabled after `SpriteBatch.end()`):
1. **Sector Backdrop Pass (`SpriteBatch`):** Seamless vertical-scrolling cover-aspect terrain (`bg_sector_*`) plus `bg_carrier_deck` during takeoff/landing phases.
2. **Ground Layer Pass (`SpriteBatch`):** Ground turrets, radar domes, silos, gunboats, rail cars, depots, and scorch craters scrolling with terrain.
3. **Dynamic Aircraft Ground Shadows (`SpriteBatch`):** Offset `(+14 u, -18 u)` dark silhouettes (`32%` alpha black) cast beneath aerial enemies, Wingmen, and Player for immediate *Raptor*/*1942* altitude separation.
4. **Parallax Cloud Wisps (`SpriteBatch`):** Translucent (`38%` alpha) foreground/midground cloud drifts at `1.45x` scroll speed.
5. **Aerial Entities, Pickups & Player (`SpriteBatch`):** Aerial enemies, Transforming Bosses (with transformation flash pulse), `POW` & Gold Bullion glinting pickups, Wingmen, and Player aircraft + Phase Shield bubble + bright core hurtbox pip.
6. **Projectiles & Vector FX Pass (`ShapeRenderer`):** Player cannons/plasma/rail lasers, Charge Shot beams, high-contrast dark-rimmed enemy bullet orbs/fans, Megabomb shockwaves, boss beam telegraphs, and pooled explosion sparks/debris.
7. **Text, HUD & Modals (`SpriteBatch` + `ShapeRenderer`):** Floating `+2000 GLINT!` / `+1 UP!` popups, Option A Top HUD bar, Boss HP/Phase bar, Bottom Action Deck, Hangar Shop, and Modal Overlays.

### 4.4 Audio Manifest (`scripts/generate_sfx.py`)
Synthesize all audio as `22050 Hz` 16-bit mono PCM `.wav` files (zero licensing risk, instant `SoundPool` load, audited with `ffmpeg -af volumedetect`):
- **24 Peak-Normalized SFX (`-0.7 dB` peak, `>= 45 ms` per-sound cooldown, max 8 concurrent streams):**
  - Weapons: `gun_vulcan.wav`, `gun_plasma.wav`, `gun_rail_laser.wav`, `missile_launch.wav`, `rocket_fire.wav`, `charge_ready.wav`, `charge_fire.wav`
  - Defense & Alerts: `loop_roll.wav`, `megabomb_boom.wav`, `shield_absorb.wav`, `shield_break.wav`, `hull_hit.wav`, `armor_low_warn.wav`
  - Impacts & Bosses: `enemy_hit_metal.wav`, `explosion_small.wav`, `explosion_ground.wav`, `explosion_boss_stage.wav`, `boss_transform_siren.wav`
  - Economy & UI: `pow_pickup.wav`, `gold_glint_max.wav`, `gold_pickup.wav`, `shop_buy.wav`, `carrier_launch.wav`, `ui_click.wav`
- **1 Mechanical Loop (`-4.5 dB` peak, stopped cleanly on `PAUSED`, `HANGAR_SHOP`, `GAME_OVER`, and `onPause()`):** `prop_engine_loop.wav`
- **4 Peak-Normalized Original Music Tracks (`-6.0 dB` peak):**
  1. `music/title_hangar_theme.wav` (Amiga MOD-inspired heroic brass/bass briefing & Hangar Shop groove)
  2. `music/sector_rock_theme.wav` (*Raptor*-inspired driving 16-bit synth-rock sortie anthem)
  3. `music/arcade_sky_theme.wav` (*1942*/*1945*-inspired high-tempo aerial march)
  4. `music/boss_transform_theme.wav` (Intense pounding 16-bit metallic boss & transformation theme)

---

## 5. Mobile Touch Controls, Option A Dark-First UI & Accessibility

### 5.1 Multi-Touch & Control Presets (`SkyTalonInputController.kt`)
- **Viewport Unprojection & Pointer Isolation:** All touch pointers unprojected via `ExtendViewport(540f, 960f)` tracking distinct `pointerId` values so steering never conflicts with `ROLL`, `BOMB`, `SUPER`, or `WEAP`.
- **2 Control Presets (Persisted in Settings):**
  1. **`TOUCH DRAG` (Default):** Smooth `1:1` relative finger drag anywhere above the bottom buttons (with optional `+48 u` clearance feel) and automatic main/always-equipped firing; zero finger occlusion of the aircraft.
  2. **`VIRTUAL STICK`:** Crisp left/right-handable floating or anchored analog thumb pad (`110 u` diameter, `12%` deadzone) paired with the Action Deck buttons.
- **Action Deck (`y = 0..148 u`, Left/Right-Handed Swappable):**
  - `ROLL`, `BOMB`, and `SUPER` buttons (`>= 56 x 56 u`, `>= 8 u` spacing, `>= 20 u` inset from screen edges).
  - Tap-to-cycle `WEAP` badge (`>= 52 u` tall) cycling unlocked Selectable Heavy Ordnance.
- **Hardware Keyboard Support:** `WASD` / Arrow keys for 8-way flight, `Space` / `Z` for Loop Roll, `X` for Megabomb, `Shift` / `C` for Charge Shot, `Tab` for Weapon Cycle, `P` / `Esc` / Android `BACK` for Pause/Resume.

### 5.2 HappyPuppyApps Option A Dark-First UI & Modals (`SkyTalonHudAndModals.kt`, `HangarShopOverlay.kt`)
Follow `/Users/guy/dev/android/games/common_ui/STANDARDS.md`:
- **Shared Palette Tokens:** `bg_canvas = #0B1020`, `surface_hud = #11182C` (`95%` alpha), `surface_card_elevated = #18223D`, `border_subtle = #2B3A5C`, `scrim_modal = #070B16` (`72%` alpha), `text_primary = #F8FAFC`, `text_secondary = #94A3B8`, `accent_primary = #22D3EE`, `accent_warn = #F59E0B`, `accent_danger = #FB7185`, `accent_success = #34D399`.
- **Automated WCAG Contrast Check (`SaveCodecAndThemeTest.kt`):** Asserts `>= 4.5:1` text contrast and `>= 3.0:1` UI accent contrast across all surface/accent combinations.
- **Screens & Modals (`>= 48 u` touch targets, `<= 420 u` card width, tabular monospace HUD digits):**
  - **System Splash & Studio Intro (`StartupSplashController.kt`):** Android 12+ `#0B1020` system splash (`splash_branding_happy_puppy.webp` + adaptive fighter icon), handing over seamlessly to `~1.1 s` tap-to-skip Happy Puppy Presents + Sky Talon 1945 intro.
  - **Title Screen (`READY`):** Primary **`CAMPAIGN`** CTA (`CONTINUE S#-M#` when a campaign save exists, or `NEW SORTIE`), secondary **`ARCADE 1945`** CTA, separate persisted Campaign/Arcade High Scores, plus **`HOW TO PLAY`**, **`SETTINGS`**, and **`ABOUT`**.
  - **Aircraft Select & Difficulty Modal (`AIRCRAFT_SELECT`):** Choose `P-38 VALKYRIE`, `F4U CORSAIR-X`, or `J7W TEMPEST` (displaying Speed, Armor, Charge Shot, and Megabomb stats) and difficulty (`ROOKIE`, `VETERAN`, `ELITE +40% CR`).
  - **Mission Debrief & Mercenary Hangar Shop (`MISSION_DEBRIEF`, `HANGAR_SHOP`):** Shows Air/Ground kill ratio, Gold Bullion Glint chain bonus, total credits earned, and launches the tabbed Hangar Shop (`ALWAYS-ON`, `ORDNANCE`, `DEFENSE`) with one-tap Upgrade / Buy / Equip / Sell (`60%` refund) and **`LAUNCH NEXT MISSION`**.
  - **Pause, Victory & Game Over Modals (`PAUSED`, `VICTORY`, `GAME_OVER`):** Clean Option A summary cards with `RESUME`, `RESTART MISSION`, `SETTINGS`, `MAIN MENU`, and `NEW BEST!` callout.
  - **Settings Modal (Every Toggle Wired):** Audio & Feedback (Sound Effects `On/Off`, Music Mode `16-Bit Arcade` / `Amiga Paula` / `Off`, Haptics `On/Off`), Controls (Preset `TOUCH DRAG` / `VIRTUAL STICK`, Action Deck `Right-Handed` / `Left-Handed`), Accessibility (Reduced Motion `Off/On` OR'd with system `ANIMATOR_DURATION_SCALE == 0`), Data & About (Reset Progress confirmation modal with safe **`Cancel`** default + **About Sky Talon 1945** with dynamic `versionName (versionCode)`, `"Offline-first - No data collected"` trust pill, Privacy Policy link, Rate on Play link).

---

## 6. Target Repository & Package Tree

```text
/Users/guy/dev/android/games/sky-talon-1945/
├── AGENTS.md
├── CLAUDE.md -> AGENTS.md
├── LICENSE                                  # MIT License (Copyright (c) 2026 guyguy2)
├── README.md
├── DESIGN_PLAN.md                           # This research & implementation plan
├── build.gradle.kts
├── settings.gradle.kts
├── gradle.properties
├── gradle/
│   ├── libs.versions.toml
│   └── gradle-daemon-jvm.properties         # Toolchain pinned to JDK 21
├── screenshots/                             # Verified Pixel_10 emulator captures
├── scripts/
│   ├── process_sprites.py                   # Alpha-cut, interior cutout, 2px despill, contact sheet
│   └── generate_sfx.py                      # 24 SFX + 1 loop + 4 music WAVs + volumedetect audit
└── app/
    ├── build.gradle.kts                     # libGDX 1.14.2, targetSdk = 36, copyAndroidNatives, R8
    ├── proguard-rules.pro
    └── src/
        ├── main/
        │   ├── AndroidManifest.xml          # sensorPortrait, exported launcher, zero INTERNET perm
        │   ├── assets/
        │   │   ├── fonts/                   # arcade_ui.fnt + arcade_ui.png
        │   │   ├── images/                  # happy_puppy_logo.png
        │   │   ├── music/                   # title_hangar, sector_rock, arcade_sky, boss_transform
        │   │   ├── sfx/                     # 24 normalized WAV effects + prop_engine_loop.wav
        │   │   └── sprites/                 # 4 backdrops + 38 alpha-cut sprites
        │   ├── res/                         # Adaptive launcher icon + #0B1020 splash theme + strings.xml
        │   └── java/com/happypuppy/skytalon1945/
        │       ├── AndroidLauncher.kt       # Splash hold, edge-to-edge dark bars, ANIMATOR_DURATION_SCALE
        │       ├── SkyTalonGdxGame.kt       # Thin ApplicationAdapter, ExtendViewport(540, 960), lifecycle
        │       ├── sim/                     # 100% PURE KOTLIN (zero android.* / com.badlogic.gdx.* imports)
        │       │   ├── SkyTalonModels.kt    # GameMode, GamePhase, Difficulty, AircraftId, Layer, SimEvent
        │       │   ├── SkyTalonLayout.kt    # Exact 540x960 HUD/Boss/Arena/Deck bounds & hitboxes
        │       │   ├── AircraftCatalog.kt   # P-38 Valkyrie, F4U Corsair-X, J7W Tempest specs
        │       │   ├── MissionCatalog.kt    # 3 Sectors x 4 Missions + Arcade Loop wave schedules
        │       │   ├── HangarShop.kt        # Always-equipped, Selectable, Defense catalog, buy/sell math
        │       │   ├── WeaponSystems.kt     # Always-on + Selectable weapons + Wingman Charge Shots + Bombs
        │       │   ├── BossAiSystem.kt      # 3 transforming bosses (P1 -> 50% HP -> P2) & bullet fans
        │       │   ├── CombatSystems.kt     # Loop Roll, Wingmen, Red Ace POWs, Gold Bullion glint, Shields
        │       │   ├── SkyTalonEngine.kt    # 60 Hz deterministic accumulator, takeoff/debrief, Arcade Loop 2
        │       │   └── SkyTalonSaveCodec.kt # Corruption-safe campaign slot, high scores & settings codec
        │       ├── render/
        │       │   ├── SkyTalonSprites.kt   # Texture loader & centralized dispose()
        │       │   ├── SectorBackdropRenderer.kt # Seamless scrolling cover-aspect sector + carrier deck
        │       │   └── SkyTalonWorldRenderer.kt  # Painter's order, ground shadows, beams, GL_BLEND hygiene
        │       ├── input/
        │       │   └── SkyTalonInputController.kt # Pointer-isolated drag/stick, Roll/Bomb/Super/Weap, keys
        │       ├── audio/
        │       │   └── SkyTalonAudioController.kt # Cooldown SFX, prop loop, Dual Audio modes, haptics
        │       ├── ui/
        │       │   ├── GameUiPrimitives.kt  # Option A dark-first HUD bar, modal cards, buttons, hit-testing
        │       │   ├── StartupSplashController.kt # Tap-to-skip Happy Puppy intro controller
        │       │   ├── HangarShopOverlay.kt # Tabbed Mercenary Hangar Shop modal & sell-back confirm
        │       │   └── SkyTalonHudAndModals.kt # HUD, Boss Bar, Title, Select, Debrief, Pause, Settings, About
        │       └── data/
        │           └── GameRepository.kt    # Local Preferences wrapper backed by SkyTalonSaveCodec
        └── test/java/com/happypuppy/skytalon1945/sim/
            ├── AircraftAndMovementTest.kt   # 3 aircraft stats, bounds clamping, Loop Roll i-frames
            ├── WeaponAndLayerCombatTest.kt  # Air vs Ground layering, selectable cycling, Charge Shot, Bomb
            ├── HangarShopEconomyTest.kt     # Purchase, tier cap, 60% sell-back, Elite weapon-loss rule
            ├── BossTransformAndGoldGlintTest.kt # 50% HP transform phases, Red Ace POW, Gold glint timing
            ├── CampaignFairnessTest.kt      # Proves >= 36 u bullet gaps, credit floor, ground clearability
            └── SaveCodecAndThemeTest.kt     # Campaign slot round-trip, corrupt fallback, WCAG >= 4.5:1
```

---

## 7. Phased Implementation & Verification Plan

### Phase 1: Repository Scaffold, Pure-Kotlin Simulation & Fairness Proofs
1. Scaffold `/Users/guy/dev/android/games/sky-talon-1945/` with Gradle `9.9.2` / AGP `9.5.2` / libGDX `1.14.2` config (`targetSdk = 36`, `copyAndroidNatives`, `useLegacyPackaging = false`, `proguard-rules.pro`, `gradle-daemon-jvm.properties` JDK 21), `AGENTS.md`, `CLAUDE.md -> AGENTS.md`, MIT `LICENSE`, and sync shared skills via `sync-skills.sh`.
2. Implement all `sim/` modules (`SkyTalonModels.kt`, `SkyTalonLayout.kt`, `AircraftCatalog.kt`, `MissionCatalog.kt`, `HangarShop.kt`, `WeaponSystems.kt`, `BossAiSystem.kt`, `CombatSystems.kt`, `SkyTalonEngine.kt`, `SkyTalonSaveCodec.kt`) with zero Android or libGDX imports.
3. Write `>= 50` deterministic JVM unit tests across the 6 test suites, including `CampaignFairnessTest.kt` proving boss pattern corridor safety (`>= 36 u`), mission credit floors, and ground target clearability across all 12 missions.

### Phase 2: Custom 16-Bit Art, Contact-Sheet QA & Normalized Audio
1. Launch parallel `image-generator` subagents using the unified 16-bit Amiga AGA / DOS VGA shmup pixel-art prefix to generate all `4` portrait backdrops and `38` foreground sprites on flat `#FF00FF` magenta (strictly zero pink/magenta on subjects).
2. Run `scripts/process_sprites.py` via `uv` for corner BFS alpha-cut, enclosed interior cutout pass, 2px despill, tight-crop/resize, and dark checkerboard contact-sheet rendering; inspect the contact sheet visually and regenerate any asset with uncut pockets or fringe halos.
3. Copy `/Users/guy/dev/android/common/puppy_logo_w_word.png` to `assets/images/happy_puppy_logo.png` and wire `arcade_ui.fnt/.png` plus adaptive vector fighter emblem launcher icon and `#0B1020` system splash resources.
4. Run `scripts/generate_sfx.py` to synthesize all `24` SFX (`-0.7 dB` peak), `1` loop (`prop_engine_loop.wav` at `-4.5 dB` peak), and `4` music tracks (`-6.0 dB` peak), and verify every WAV file with `ffmpeg -af volumedetect`.

### Phase 3: Rendering, Mobile Touch Controls, Audio & Option A UI
1. Implement `SkyTalonSprites.kt`, `SectorBackdropRenderer.kt`, and `SkyTalonWorldRenderer.kt` (painter's order, carrier deck launch/landing, dynamic offset aircraft ground shadows, Charge Shot beams, transforming boss flashes, `GL_BLEND` hygiene, zero per-frame allocations).
2. Implement `SkyTalonInputController.kt` (pointer-isolated `TOUCH DRAG` / `VIRTUAL STICK`, `ROLL`/`BOMB`/`SUPER`/`WEAP`, Left/Right-Handed deck swap, hardware keyboard hotkeys) and `SkyTalonAudioController.kt` (cooldown SFX, clean prop loop stop on pause/shop/game over, `16-Bit Arcade` / `Amiga Paula` / `Off` music modes, haptics, `reducedMotion`).
3. Implement `GameUiPrimitives.kt`, `StartupSplashController.kt`, `HangarShopOverlay.kt`, `SkyTalonHudAndModals.kt`, `GameRepository.kt`, `SkyTalonGdxGame.kt`, and `AndroidLauncher.kt`.

### Phase 4: Full Verification Gate, `Pixel_10` Smoke Test & Local Commit
1. Run full Gradle verification:
   ```bash
   JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" \
     ./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleRelease
   ```
2. Verify `16 KB` ELF page alignment (`align 2**14` or `2**16`) on all `lib/arm64-v8a/*.so` and `x86_64` entries inside `app-release.apk` via `llvm-objdump -p`.
3. Install and smoke-test `app-release.apk` on `Pixel_10` (`-s emulator-5564`):
   - Measure cold start via `am start -W`.
   - Exercise Title, Aircraft Select (`P-38` / `F4U` / `J7W`), Campaign gameplay (Carrier Launch, Loop Roll, Charge Shot, Megabomb, Gold Bullion glint, `WEAP` cycling), Sector Boss Phase 1 -> Phase 2 transformation, Mercenary Hangar Shop upgrades & sell-back, `ARCADE 1945` mode, Pause/Resume + `HOME` auto-pause, Settings (`Amiga Paula` audio, Left-Handed deck, Control preset), How To Play, and About screen.
   - Confirm clean `logcat` (zero crashes/ANRs/OpenGL errors) and capture verified screenshots into `screenshots/`.
4. Write `README.md` with screenshot gallery, *Raptor* / *1942* / *1945* heritage summary, architecture tree, and `[MIT](LICENSE)` link, then initialize local git and commit verified changes cleanly on `main` (never push to remote or publish to Google Play without explicit approval).
