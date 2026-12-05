package com.happypuppy.skytalon1945.sim

import kotlin.math.pow

/**
 * Pure-Kotlin simulation models, constants, PRNG, and WCAG contrast verifier.
 * Zero android.* or com.badlogic.gdx.* imports permitted in sim/.
 */

enum class GameMode(val label: String) {
    CAMPAIGN("CAMPAIGN"),
    ARCADE_1945("ARCADE 1945"),
}

enum class GamePhase {
    INTRO,
    READY,
    AIRCRAFT_SELECT,
    PLAYING,
    PAUSED,
    MISSION_DEBRIEF,
    HANGAR_SHOP,
    VICTORY,
    GAME_OVER,
}

enum class MissionSubPhase {
    CARRIER_LAUNCH,
    COMBAT,
    BOSS_INTRO,
    VICTORY_FLYOVER,
}

enum class Difficulty(
    val label: String,
    val bulletSpeedScale: Float,
    val enemyHpScale: Float,
    val creditMultiplier: Float,
    val eliteWeaponDamageRisk: Boolean,
) {
    ROOKIE("ROOKIE", 0.85f, 0.90f, 0.95f, false),
    VETERAN("VETERAN", 1.00f, 1.00f, 1.00f, false),
    ELITE("ELITE", 1.16f, 1.18f, 1.40f, true),
}

enum class AircraftId(val callsign: String) {
    P38_VALKYRIE("P-38 VALKYRIE"),
    F4U_CORSAIR_X("F4U CORSAIR-X"),
    J7W_TEMPEST("J7W TEMPEST"),
}

enum class CombatLayer {
    AIR,
    GROUND,
    DUAL,
}

enum class MusicMode(val label: String) {
    ARCADE_16BIT("16-Bit Arcade"),
    AMIGA_PAULA("Amiga Paula"),
    OFF("Off"),
}

enum class ControlScheme(val label: String) {
    TOUCH_DRAG("TOUCH DRAG"),
    VIRTUAL_STICK("VIRTUAL STICK"),
}

enum class AlwaysWeaponId(val title: String, val layer: CombatLayer, val maxTier: Int) {
    TWIN_AUTOCANNON("TWIN AUTOCANNON", CombatLayer.DUAL, 4),
    WING_MICRO_MISSILES("WING MICRO-MISSILES", CombatLayer.AIR, 3),
    DUAL_PLASMA_BOLTS("DUAL PLASMA BOLTS", CombatLayer.DUAL, 3),
}

enum class SelectableWeaponId(
    val title: String,
    val shortCode: String,
    val layer: CombatLayer,
    val cost: Int,
) {
    GROUND_ROCKETS("DUMB-FIRE GROUND ROCKETS", "ROCKETS", CombatLayer.GROUND, 1500),
    HOMING_AIR_MISSILES("HOMING AIR MISSILES", "HOMING", CombatLayer.AIR, 2200),
    AUTO_TRACK_TURRET("AUTO-TRACK ROTARY TURRET", "TURRET", CombatLayer.DUAL, 3200),
    TWIN_RAIL_LASER("TWIN RAIL LASER", "RAIL", CombatLayer.DUAL, 4800),
}

enum class EnemyKind(
    val title: String,
    val layer: CombatLayer,
    val baseHp: Float,
    val scoreValue: Int,
    val creditValue: Int,
    val width: Float,
    val height: Float,
    val isMidBoss: Boolean = false,
) {
    SCOUT("SCOUT", CombatLayer.AIR, 18f, 120, 45, 38f, 38f),
    RED_ACE("RED ACE", CombatLayer.AIR, 22f, 200, 70, 40f, 40f),
    INTERCEPTOR("INTERCEPTOR", CombatLayer.AIR, 32f, 240, 85, 44f, 44f),
    HEAVY_BOMBER("HEAVY BOMBER", CombatLayer.AIR, 95f, 520, 190, 76f, 68f),
    GUNSHIP("GUNSHIP", CombatLayer.AIR, 68f, 380, 140, 64f, 58f),
    STEALTH("STEALTH FIGHTER", CombatLayer.AIR, 46f, 340, 125, 48f, 44f),
    MIDBOSS_CLIPPER("SKY CLIPPER", CombatLayer.AIR, 360f, 1800, 520, 96f, 84f, isMidBoss = true),
    MIDBOSS_BLIMP("ARMORED BLIMP", CombatLayer.AIR, 480f, 2200, 680, 108f, 88f, isMidBoss = true),
    MIDBOSS_CRUISER("TWIN-HULL CRUISER", CombatLayer.AIR, 600f, 2800, 860, 114f, 92f, isMidBoss = true),

    GROUND_FLAK_TURRET("FLAK TURRET", CombatLayer.GROUND, 28f, 160, 75, 42f, 42f),
    GROUND_RADAR_DOME("RADAR DOME", CombatLayer.GROUND, 32f, 180, 90, 44f, 44f),
    GROUND_FUEL_SILO("FUEL SILO", CombatLayer.GROUND, 36f, 210, 110, 44f, 44f),
    GROUND_GUNBOAT("GUNBOAT", CombatLayer.GROUND, 64f, 320, 155, 62f, 68f),
    GROUND_RAIL_CAR("ARMORED RAIL CAR", CombatLayer.GROUND, 56f, 290, 140, 54f, 62f),
    GROUND_DEPOT("SUPPLY DEPOT", CombatLayer.GROUND, 44f, 260, 130, 56f, 56f),
}

enum class BossKind(
    val sector: Int,
    val phase1Name: String,
    val phase2Name: String,
    val baseHp: Float,
    val scoreValue: Int,
    val creditValue: Int,
    val width: Float,
    val height: Float,
) {
    IRON_LEVIATHAN(
        sector = 1,
        phase1Name = "IRON LEVIATHAN",
        phase2Name = "SEA-MECH KRAKEN",
        baseHp = 1250f,
        scoreValue = 6500,
        creditValue = 1200,
        width = 188f,
        height = 148f,
    ),
    VALKYRIE_RAIL_TRAIN(
        sector = 2,
        phase1Name = "VALKYRIE RAIL-TRAIN",
        phase2Name = "GOLIATH CENTURION MECH",
        baseHp = 1850f,
        scoreValue = 9500,
        creditValue = 1750,
        width = 188f,
        height = 152f,
    ),
    AETHER_FORTRESS(
        sector = 3,
        phase1Name = "AETHER FORTRESS",
        phase2Name = "SOLARIS OVERLORD CORE",
        baseHp = 2550f,
        scoreValue = 14000,
        creditValue = 2500,
        width = 196f,
        height = 160f,
    ),
}

enum class PickupKind {
    POW_CAPSULE,
    GOLD_BULLION,
    PHASE_SHIELD,
    MEGABOMB,
    HULL_REPAIR,
}

enum class PowCycleKind(val label: String) {
    WEAPON_UP("WEAP +1"),
    WINGMAN("WINGMAN"),
    SHIELD_REPAIR("SHIELD +1"),
    BOMB_PLUS("BOMB +1"),
    BONUS_CREDITS("BONUS +CR"),
}

enum class ProjectileKind {
    VULCAN,
    PLASMA,
    MICRO_MISSILE,
    GROUND_ROCKET,
    HOMING_MISSILE,
    TURRET_SLUG,
    RAIL_LASER,
    CHARGE_BEAM,
    CHARGE_LANCE,
    CHARGE_SWARM,
    ENEMY_ORB,
    ENEMY_FLAK,
    ENEMY_RING,
    ENEMY_BEAM_TICK,
}

enum class EnemyMotionPattern {
    STRAIGHT_DOWN,
    SINE_WEAVE,
    RED_ACE_SWEEP,
    HOVER_STRAFE,
    GROUND_SCROLL,
    GUNBOAT_WAKE,
}

data class PlayerState(
    var x: Float = SkyTalonLayout.WORLD_W * 0.5f,
    var y: Float = 240f,
    var aircraftId: AircraftId = AircraftId.P38_VALKYRIE,
    var armor: Float = 100f,
    var maxArmor: Float = 100f,
    var phaseShields: Int = 1,
    var bombs: Int = 2,
    var wingmen: Int = 0,
    var rollCoolers: Int = 0,
    var powOverclock: Int = 0,
    var rollTimer: Float = 0f,
    var rollCooldownTimer: Float = 0f,
    var arcadeRollCharges: Int = 3,
    var invulnTimer: Float = 0f,
    var chargeMeter: Float = 0f, // 0f..100f
    var activeBeamTimer: Float = 0f,
    var mainGunCooldown: Float = 0f,
    var microMissileCooldown: Float = 0f,
    var plasmaCooldown: Float = 0f,
    var selectableCooldown: Float = 0f,
    var hitFlashTimer: Float = 0f,
    var activeSelectableWeapon: SelectableWeaponId? = null,
    val unlockedSelectable: MutableSet<SelectableWeaponId> = linkedSetOf(),
    val alwaysTiers: MutableMap<AlwaysWeaponId, Int> = linkedMapOf(
        AlwaysWeaponId.TWIN_AUTOCANNON to 1,
        AlwaysWeaponId.WING_MICRO_MISSILES to 0,
        AlwaysWeaponId.DUAL_PLASMA_BOLTS to 0,
    ),
) {
    val isRolling: Boolean get() = rollTimer > 0f
    val isInvulnerable: Boolean get() = isRolling || invulnTimer > 0f
}

data class EnemyEntity(
    val id: Int,
    val kind: EnemyKind,
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var hp: Float,
    val maxHp: Float,
    val motion: EnemyMotionPattern,
    var age: Float = 0f,
    var fireTimer: Float = 0.8f,
    var stunTimer: Float = 0f,
    var hitFlashTimer: Float = 0f,
    val squadId: Int = 0,
    val dropsGold: Boolean = false,
    val baseX: Float = x,
    var alive: Boolean = true,
) {
    val layer: CombatLayer get() = kind.layer
}

data class BossShieldOrb(
    var angleRad: Float,
    var hp: Float,
    var maxHp: Float,
    var alive: Boolean = true,
)

data class BossEntity(
    val kind: BossKind,
    var x: Float = SkyTalonLayout.WORLD_W * 0.5f,
    var y: Float = SkyTalonLayout.ARENA_TOP + 120f,
    var targetY: Float = SkyTalonLayout.ARENA_TOP - 110f,
    var vx: Float = 68f,
    var hp: Float = kind.baseHp,
    var maxHp: Float = kind.baseHp,
    var phase: Int = 1,
    var hasTransformed: Boolean = false,
    var transformTimer: Float = 0f,
    var patternTimer: Float = 1.1f,
    var patternIndex: Int = 0,
    var telegraphTimer: Float = 0f,
    var beamActiveTimer: Float = 0f,
    var beamCenterX: Float = SkyTalonLayout.WORLD_W * 0.5f,
    var hitFlashTimer: Float = 0f,
    var enteredArena: Boolean = false,
    val shieldOrbs: MutableList<BossShieldOrb> = mutableListOf(),
) {
    val hpFraction: Float get() = if (maxHp > 0f) (hp / maxHp).coerceIn(0f, 1f) else 0f
    val isInvulnerable: Boolean get() = !enteredArena || transformTimer > 0f
}

data class ProjectileEntity(
    val kind: ProjectileKind,
    val fromPlayer: Boolean,
    val targetLayer: CombatLayer,
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var damage: Float,
    var radius: Float,
    var splashRadius: Float = 0f,
    var piercing: Boolean = false,
    var homingTurnRate: Float = 0f,
    var speed: Float = 0f,
    var age: Float = 0f,
    var maxAge: Float = 4.0f,
    var alive: Boolean = true,
)

data class PickupEntity(
    val kind: PickupKind,
    var x: Float,
    var y: Float,
    var vy: Float = -58f,
    var glintTimer: Float = 0f,
    var powCycleIndex: Int = 0,
    var powCycleTimer: Float = 0f,
    var age: Float = 0f,
    var alive: Boolean = true,
) {
    val isPeakGlint: Boolean
        get() {
            if (kind != PickupKind.GOLD_BULLION) return false
            val cyclePos = glintTimer % SkyTalonConstants.GOLD_GLINT_PERIOD
            return cyclePos <= SkyTalonConstants.GOLD_GLINT_WINDOW
        }

    val currentPowKind: PowCycleKind
        get() = PowCycleKind.entries[powCycleIndex % PowCycleKind.entries.size]
}

data class ExplosionFx(
    var x: Float,
    var y: Float,
    var radius: Float,
    var age: Float = 0f,
    var duration: Float = 0.42f,
    val isGround: Boolean = false,
    val isLarge: Boolean = false,
) {
    val progress: Float get() = (age / duration).coerceIn(0f, 1f)
    val alive: Boolean get() = age < duration
}

data class FloatingTextFx(
    var x: Float,
    var y: Float,
    val text: String,
    val accentKind: FloatingAccent,
    var age: Float = 0f,
    var duration: Float = 0.95f,
) {
    val alive: Boolean get() = age < duration
}

enum class FloatingAccent {
    PRIMARY,
    WARN,
    SUCCESS,
    DANGER,
}

data class CloudWisp(
    var x: Float,
    var y: Float,
    var speedScale: Float,
    var size: Float,
)

data class ShockwaveFx(
    val x: Float,
    val y: Float,
    val aircraftId: AircraftId,
    var age: Float = 0f,
    val duration: Float = 0.72f,
) {
    val progress: Float get() = (age / duration).coerceIn(0f, 1f)
    val alive: Boolean get() = age < duration
}

data class BeamFx(
    val x: Float,
    val yStart: Float,
    val yEnd: Float,
    val width: Float,
    val isEnemy: Boolean,
    val isTelegraph: Boolean = false,
    var age: Float = 0f,
    val duration: Float = 0.14f,
) {
    val alive: Boolean get() = age < duration
}

data class SimInput(
    val moveDx: Float = 0f,
    val moveDy: Float = 0f,
    val useRelativeDelta: Boolean = false,
    val triggerRoll: Boolean = false,
    val triggerBomb: Boolean = false,
    val triggerSuper: Boolean = false,
    val cycleWeapon: Boolean = false,
)

sealed interface SimEvent {
    data class WeaponFired(val kind: ProjectileKind) : SimEvent
    data object ChargeReady : SimEvent
    data class ChargeFired(val aircraftId: AircraftId) : SimEvent
    data object LoopRollStarted : SimEvent
    data class MegabombDetonated(val aircraftId: AircraftId) : SimEvent
    data object ShieldAbsorbed : SimEvent
    data object ShieldBroken : SimEvent
    data object HullHit : SimEvent
    data object ArmorLowWarn : SimEvent
    data object WingmanSacrificed : SimEvent
    data object EnemyHitMetal : SimEvent
    data class EnemyDestroyed(val isGround: Boolean, val isLarge: Boolean) : SimEvent
    data class BossTransformStarted(val bossKind: BossKind) : SimEvent
    data class BossDefeated(val bossKind: BossKind) : SimEvent
    data class PowCollected(val powKind: PowCycleKind) : SimEvent
    data class GoldCollected(val peakGlint: Boolean, val chain: Int) : SimEvent
    data object CarrierLaunch : SimEvent
    data object ShopPurchased : SimEvent
    data object EliteWeaponDamaged : SimEvent
}

data class GameSettings(
    val soundEnabled: Boolean = true,
    val musicMode: MusicMode = MusicMode.ARCADE_16BIT,
    val hapticsEnabled: Boolean = true,
    val controlScheme: ControlScheme = ControlScheme.TOUCH_DRAG,
    val leftHandedDeck: Boolean = false,
    val reducedMotion: Boolean = false,
)

data class CampaignSlot(
    val sector: Int = 1,
    val mission: Int = 1,
    val aircraftId: AircraftId = AircraftId.P38_VALKYRIE,
    val difficulty: Difficulty = Difficulty.VETERAN,
    val score: Int = 0,
    val credits: Int = 600,
    val armor: Float = 100f,
    val phaseShields: Int = 1,
    val bombs: Int = 2,
    val wingmen: Int = 0,
    val rollCoolers: Int = 0,
    val alwaysTiers: Map<AlwaysWeaponId, Int> = mapOf(
        AlwaysWeaponId.TWIN_AUTOCANNON to 1,
        AlwaysWeaponId.WING_MICRO_MISSILES to 0,
        AlwaysWeaponId.DUAL_PLASMA_BOLTS to 0,
    ),
    val unlockedSelectable: Set<SelectableWeaponId> = emptySet(),
    val activeSelectableWeapon: SelectableWeaponId? = null,
)

data class SavedState(
    val campaignHighScore: Int = 0,
    val arcadeHighScore: Int = 0,
    val bestCampaignMission: Int = 0,
    val activeCampaignSlot: CampaignSlot? = null,
    val settings: GameSettings = GameSettings(),
)

data class MissionDebriefStats(
    val sector: Int = 1,
    val mission: Int = 1,
    val missionName: String = "",
    val airKills: Int = 0,
    val groundKills: Int = 0,
    val goldBarsCollected: Int = 0,
    val goldGlintMaxCount: Int = 0,
    val maxGlintChain: Int = 0,
    val creditsEarned: Int = 0,
    val missionBonusCredits: Int = 0,
    val scoreEarned: Int = 0,
    val hullBonusCredits: Int = 0,
)

object SkyTalonConstants {
    const val FIXED_STEP = 1f / 60f
    const val MAX_FRAME_DT = 0.05f
    const val MAX_SUBSTEPS = 4

    const val CARRIER_LAUNCH_DURATION = 1.5f
    const val VICTORY_FLYOVER_DURATION = 1.8f

    const val LOOP_ROLL_DURATION = 0.85f
    const val BASE_ROLL_COOLDOWN = 4.5f
    const val ROLL_COOLER_REDUCTION = 0.75f
    const val MAX_ROLL_COOLERS = 2

    const val MAX_PHASE_SHIELDS = 5
    const val MAX_MEGABOMBS = 5
    const val MAX_WINGMEN = 2

    const val SHIELD_ABSORB_IFRAMES = 0.90f
    const val WINGMAN_RESCUE_IFRAMES = 1.10f
    const val MEGABOMB_IFRAMES = 1.20f
    const val MEGABOMB_DAMAGE = 180f
    const val MEGABOMB_BULLET_BONUS_PTS = 25
    const val CORSAIR_EMP_STUN_SEC = 2.20f

    const val MAIN_CANNON_GROUND_STRAFE_FACTOR = 0.70f
    const val CHARGE_PER_HIT = 4.0f
    const val CHARGE_PASSIVE_PER_SEC = 20.0f // supplemental steady buildup while firing
    const val CHARGE_SUPER_MAX = 100f

    const val POW_CYCLE_SECONDS = 1.80f
    const val GOLD_GLINT_PERIOD = 1.10f
    const val GOLD_GLINT_WINDOW = 0.28f
    const val GOLD_GLINT_MAX_PTS = 2000
    const val GOLD_GLINT_MAX_CR = 350
    const val GOLD_OFF_GLINT_PTS = 500
    const val GOLD_OFF_GLINT_CR = 100

    const val ARCADE_ROLL_SCORE_STEP = 15000
    const val ARCADE_MAX_ROLL_CHARGES = 5
    const val ARCADE_INITIAL_ROLL_CHARGES = 3

    const val BOSS_TRANSFORM_DURATION = 1.10f
    const val MIN_BOSS_CORRIDOR_WIDTH = 36f
    const val MAX_ROOKIE_BULLET_SPEED = 215f
    const val MAX_VETERAN_BULLET_SPEED = 270f
}

/**
 * Deterministic 64-bit SplitMix64 PRNG for pure-Kotlin reproducible runs.
 */
class SplitMix64(seed: Long = 0x517A1045L) {
    private var state: Long = seed

    fun nextLong(): Long {
        state += -0x61c8864680b583ebL
        var z = state
        z = (z xor (z ushr 30)) * -0x40a7b892e31b1a47L
        z = (z xor (z ushr 27)) * -0x6b2fb644ecceee15L
        return z xor (z ushr 31)
    }

    fun nextFloat(): Float = ((nextLong() ushr 40).toInt() and 0xFFFFFF) / 16777216f

    fun nextRange(min: Float, max: Float): Float = min + (max - min) * nextFloat()

    fun nextInt(bound: Int): Int {
        if (bound <= 1) return 0
        return ((nextLong() ushr 33) % bound.toLong()).toInt()
    }
}

/**
 * Pure-Kotlin WCAG contrast verification for HappyPuppyApps Option A palette tokens.
 */
object ThemeContrastSpec {
    const val BG_CANVAS_HEX = 0x0B1020
    const val SURFACE_HUD_HEX = 0x11182C
    const val SURFACE_CARD_ELEVATED_HEX = 0x18223D
    const val BORDER_SUBTLE_HEX = 0x2B3A5C
    const val TEXT_PRIMARY_HEX = 0xF8FAFC
    const val TEXT_SECONDARY_HEX = 0x94A3B8
    const val ACCENT_PRIMARY_HEX = 0x22D3EE
    const val ACCENT_WARN_HEX = 0xF59E0B
    const val ACCENT_DANGER_HEX = 0xFB7185
    const val ACCENT_SUCCESS_HEX = 0x34D399

    private fun linearChannel(channelByte: Int): Double {
        val srgb = channelByte / 255.0
        return if (srgb <= 0.03928) srgb / 12.92 else ((srgb + 0.055) / 1.055).pow(2.4)
    }

    fun relativeLuminance(rgbHex: Int): Double {
        val r = (rgbHex shr 16) and 0xFF
        val g = (rgbHex shr 8) and 0xFF
        val b = rgbHex and 0xFF
        return 0.2126 * linearChannel(r) + 0.7152 * linearChannel(g) + 0.0722 * linearChannel(b)
    }

    fun contrastRatio(fgHex: Int, bgHex: Int): Double {
        val l1 = relativeLuminance(fgHex)
        val l2 = relativeLuminance(bgHex)
        val lighter = maxOf(l1, l2)
        val darker = minOf(l1, l2)
        return (lighter + 0.05) / (darker + 0.05)
    }
}
