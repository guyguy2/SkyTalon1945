# Sky Talon 1945

A 16-bit vertical shoot-em-up for Android built with **libGDX 1.14.2 (Kotlin)**, synthesizing classic mechanics from *Raptor: Call of the Shadows* (1994 PC/DOS), *1942* / *1943* (1984/1987 Arcade & 1988 Amiga), and *Strikers 1945* (1995 Psikyo Arcade) with cohesive Amiga AGA / DOS VGA pixel art and peak-normalized 16-bit audio.

## Screenshots

| Title Screen | Aircraft Select | Campaign Sortie | Arcade Boss Encounter |
|---|---|---|---|
| ![Title](screenshots/01_title.png) | ![Aircraft Select](screenshots/02_aircraft_select.png) | ![Campaign Gameplay](screenshots/03_campaign_gameplay.png) | ![Arcade Boss](screenshots/04_arcade_boss_transform.png) |

| Mercenary Hangar Shop | Pause / Auto-Pause | Settings | About |
|---|---|---|---|
| ![Hangar Shop](screenshots/05_hangar_shop.png) | ![Paused](screenshots/06_paused.png) | ![Settings](screenshots/07_settings.png) | ![About](screenshots/08_about.png) |

## Heritage & Core Gameplay

- **Dual Game Modes:**
  - **`CAMPAIGN` (12 Missions / 3 Sectors):** Carrier launches and flyovers, Air + Ground dual-layer combat, between-mission **Mercenary Hangar Shop** with 60% sell-back, persistent Campaign Save Slot (`CONTINUE S#-M#`), and `ROOKIE`, `VETERAN`, and `ELITE (+40% CR)` difficulties.
  - **`ARCADE 1945`:** Shop-free coin-op gauntlet with Red Ace cycling `POW` capsules, Loop Roll charges (+1 every `15,000` pts), and endless Loop 2+ escalation.
- **3 Selectable Aircraft:**
  - **`P-38 VALKYRIE`:** Balanced speed (`310 u/s`), `100` Armor, Twin-Lock Laser Beam (`SUPER`), Carpet Airstrike (`BOMB`).
  - **`F4U CORSAIR-X`:** Heavy Striker (`275 u/s`), `125` Armor, Piercing Plasma Lance (`SUPER`), Orbital EMP Nova (`BOMB`, stuns ground turrets).
  - **`J7W TEMPEST`:** Agile Interceptor (`350 u/s`), `85` Armor, Swarm Homing Salvo (`SUPER`), Phoenix Firestorm (`BOMB`).
- **Tactical Combat Systems:**
  - **Loop-the-Loop Roll (`ROLL`):** `0.85 s` invulnerability frames to dodge dense bullet curtains.
  - **Dual `AIR` + `GROUND` Layers:** Ground turrets, silos, radar domes, gunboats, and rail cars scroll with terrain while aerial fighters cast `(+14 u, -18 u)` offset drop shadows; base cannons deal `70%` strafing damage to ground targets so objectives are always clearable.
  - **Flank Wingmen & Charge Shots (`SUPER`):** Up to 2 escort wingmen amplify Super Shots (`+35%` each) and sacrifice themselves to absorb lethal hits.
  - **Gold Bullion Glint Timing:** Collect bullion bars on peak white flash for `+2,000` pts and `+350` credits (+ Glint Chain) vs `+500` pts off-glint.
  - **3 Transforming Sector Bosses:** `IRON LEVIATHAN -> SEA-MECH KRAKEN`, `VALKYRIE RAIL-TRAIN -> GOLIATH CENTURION MECH`, and `AETHER FORTRESS -> SOLARIS OVERLORD CORE` transforming mid-battle at `50%` HP.
- **Mobile Touch & Audio:**
  - Pointer-isolated `TOUCH DRAG` and `VIRTUAL STICK` steering, `>= 56 u` `ROLL` / `BOMB` / `SUPER` + `WEAP` cycle deck, Left/Right-Handed deck swap, and hardware keyboard controls.
  - `24` peak-normalized SFX (`-0.7 dB`), `1` prop-engine loop (`-4.5 dB`), and `4` original BGM tracks (`-6.0 dB`) with `16-Bit Arcade`, `Amiga Paula`, and `Off` music modes.

## Project Structure

```text
sky-talon-1945/
├── AGENTS.md
├── LICENSE                                  # MIT License
├── README.md
├── DESIGN_PLAN.md
├── scripts/
│   ├── process_sprites.py                   # Alpha-cut, interior cutout, 2px despill, contact sheet
│   └── generate_sfx.py                      # 24 SFX + 1 loop + 4 music WAV synthesizer
└── app/src/
    ├── main/java/com/happypuppy/skytalon1945/
    │   ├── AndroidLauncher.kt               # Splash hold, edge-to-edge bars, system Reduced Motion
    │   ├── SkyTalonGdxGame.kt               # ExtendViewport(540, 960), lifecycle, auto-pause
    │   ├── sim/                             # 100% pure Kotlin (zero android.* / gdx.* imports)
    │   ├── render/                          # 7-pass painter's order, scrolling sectors, ground shadows
    │   ├── input/                           # Pointer-isolated drag/stick, action deck, keyboard
    │   ├── audio/                           # Cooldown SFX, prop loop, 3 music modes, haptics
    │   ├── ui/                              # Option A dark-first HUD, Hangar Shop, modals
    │   └── data/                            # Local Preferences repository backed by save codec
    └── test/java/com/happypuppy/skytalon1945/sim/
        ├── AircraftAndMovementTest.kt
        ├── WeaponAndLayerCombatTest.kt
        ├── HangarShopEconomyTest.kt
        ├── BossTransformAndGoldGlintTest.kt
        ├── CampaignFairnessTest.kt
        └── SaveCodecAndThemeTest.kt
```

## Build & Verify

```bash
JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" \
  ./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleRelease
```

Target `Pixel_10` strictly with `-s emulator-5564`:

```bash
adb -s emulator-5564 install -r app/build/outputs/apk/release/app-release.apk
adb -s emulator-5564 shell am start -W -n com.happypuppy.skytalon1945/.AndroidLauncher
```

## License

Licensed under the [MIT](LICENSE) License.
