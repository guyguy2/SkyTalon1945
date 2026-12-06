package com.happypuppy.skytalon1945.sim

import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Pure-Kotlin AI & mathematical corridor-safe bullet patterns for all 3 Transforming Sector Bosses.
 * Zero android.* or com.badlogic.gdx.* imports.
 */
data class BossBulletPatternConfig(
    val fanCount: Int,
    val fanStepDeg: Float,
    val ringCount: Int,
    val bulletRadius: Float,
    val baseFanSpeed: Float,
    val baseRingSpeed: Float,
)

object BossAiSystem {

    val DEFAULT_PATTERN_CONFIG = BossBulletPatternConfig(
        fanCount = 5,
        fanStepDeg = 18f, // at r=200 u, 2*200*sin(9 deg)-12 = 50.5 u (>= 36 u safe corridor)
        ringCount = 10,   // 36 deg spacing -> at r=180 u, 2*180*sin(18 deg)-12 = 99.2 u (>= 36 u)
        bulletRadius = 6f,
        baseFanSpeed = 195f,
        baseRingSpeed = 180f,
    )

    fun spawnBoss(
        kind: BossKind,
        difficulty: Difficulty,
        arcadeLoop: Int,
        arenaTop: Float = SkyTalonLayout.ARENA_TOP,
    ): BossEntity {
        val loopScale = 1f + 0.25f * (arcadeLoop - 1).coerceAtLeast(0)
        val totalHp = kind.baseHp * difficulty.enemyHpScale * loopScale
        return BossEntity(
            kind = kind,
            x = SkyTalonLayout.WORLD_W * 0.5f,
            y = arenaTop + 120f,
            targetY = arenaTop - 125f,
            vx = 72f,
            hp = totalHp,
            maxHp = totalHp,
            phase = 1,
            hasTransformed = false,
            transformTimer = 0f,
            patternTimer = 0.85f,
        )
    }

    /**
     * Pure deterministic fan bullet generator used both in gameplay and CampaignFairnessTest.
     */
    fun computeFanPatternVelocities(
        centerAngleDeg: Float,
        bulletCount: Int,
        stepDeg: Float,
        speed: Float,
    ): List<Pair<Float, Float>> {
        val out = ArrayList<Pair<Float, Float>>(bulletCount)
        val half = (bulletCount - 1) * 0.5f
        for (i in 0 until bulletCount) {
            val deg = centerAngleDeg + (i - half) * stepDeg
            val rad = deg * (PI / 180.0)
            out.add((cos(rad) * speed).toFloat() to (sin(rad) * speed).toFloat())
        }
        return out
    }

    /**
     * Pure deterministic radial ring bullet generator used both in gameplay and CampaignFairnessTest.
     */
    fun computeRingPatternVelocities(
        bulletCount: Int,
        offsetDeg: Float,
        speed: Float,
    ): List<Pair<Float, Float>> {
        val out = ArrayList<Pair<Float, Float>>(bulletCount)
        val step = 360f / bulletCount.coerceAtLeast(1)
        for (i in 0 until bulletCount) {
            val rad = (offsetDeg + i * step) * (PI / 180.0)
            out.add((cos(rad) * speed).toFloat() to (sin(rad) * speed).toFloat())
        }
        return out
    }

    /**
     * Computes minimum geometric corridor clearance (in virtual units) between adjacent bullets
     * at a reference radial engagement distance `distanceU` from the boss emitter.
     */
    fun minimumCorridorWidthAtDistance(
        stepDeg: Float,
        distanceU: Float,
        bulletRadius: Float,
    ): Float {
        val halfStepRad = (stepDeg * 0.5f) * (PI / 180.0)
        val centerToCenter = 2.0 * distanceU * sin(halfStepRad)
        return (centerToCenter - 2.0 * bulletRadius).toFloat()
    }

    fun bulletSpeedCapFor(difficulty: Difficulty): Float = when (difficulty) {
        Difficulty.ROOKIE -> SkyTalonConstants.MAX_ROOKIE_BULLET_SPEED
        Difficulty.VETERAN -> SkyTalonConstants.MAX_VETERAN_BULLET_SPEED
        Difficulty.ELITE -> 310f
    }

    fun effectiveBossBulletSpeed(baseSpeed: Float, difficulty: Difficulty, arcadeLoop: Int): Float {
        val loopBonus = 1f + 0.08f * (arcadeLoop - 1).coerceAtLeast(0)
        val raw = baseSpeed * difficulty.bulletSpeedScale * loopBonus
        return raw.coerceAtMost(bulletSpeedCapFor(difficulty))
    }

    fun checkAndTriggerTransformation(
        boss: BossEntity,
        projectiles: MutableList<ProjectileEntity>,
        events: MutableList<SimEvent>,
        popups: MutableList<FloatingTextFx>,
    ): Boolean {
        if (boss.hasTransformed || boss.hp > boss.maxHp * 0.5f || boss.hp <= 0f) {
            return false
        }
        boss.hasTransformed = true
        boss.phase = 2
        boss.transformTimer = SkyTalonConstants.BOSS_TRANSFORM_DURATION
        boss.telegraphTimer = 0f
        boss.beamActiveTimer = 0f
        boss.patternTimer = 0.9f
        boss.patternIndex = 0
        // Clear active enemy bullets on dramatic transformation
        for (i in projectiles.indices) {
            val proj = projectiles[i]
            if (!proj.fromPlayer) proj.alive = false
        }
        // Citadel Phase 2 (Solaris Overlord Core) deploys 4 destructible shield orbs
        if (boss.kind == BossKind.AETHER_FORTRESS) {
            boss.shieldOrbs.clear()
            for (i in 0 until 4) {
                boss.shieldOrbs.add(
                    BossShieldOrb(
                        angleRad = (i * PI * 0.5).toFloat(),
                        hp = 90f,
                        maxHp = 90f,
                    )
                )
            }
        }
        popups.add(
            FloatingTextFx(
                x = boss.x,
                y = boss.y - 38f,
                text = "PHASE 2: ${boss.kind.phase2Name}!",
                accentKind = FloatingAccent.WARN,
                duration = 1.4f,
            )
        )
        events.add(SimEvent.BossTransformStarted(boss.kind))
        return true
    }

    fun updateBoss(
        dt: Float,
        boss: BossEntity,
        player: PlayerState,
        difficulty: Difficulty,
        arcadeLoop: Int,
        projectiles: MutableList<ProjectileEntity>,
        beams: MutableList<BeamFx>,
        events: MutableList<SimEvent>,
        popups: MutableList<FloatingTextFx>,
        onPlayerDamaged: (Float) -> Unit,
    ) {
        if (boss.hitFlashTimer > 0f) {
            boss.hitFlashTimer = (boss.hitFlashTimer - dt).coerceAtLeast(0f)
        }

        // Entry descent into upper combat zone
        if (!boss.enteredArena) {
            boss.y -= 130f * dt
            if (boss.y <= boss.targetY) {
                boss.y = boss.targetY
                boss.enteredArena = true
            }
            return
        }

        // Transformation pause (invulnerable while morphing)
        if (boss.transformTimer > 0f) {
            boss.transformTimer = (boss.transformTimer - dt).coerceAtLeast(0f)
            return
        }

        // Check mid-battle 50% HP transform trigger
        if (checkAndTriggerTransformation(boss, projectiles, events, popups)) {
            return
        }

        // Horizontal patrol
        val margin = boss.kind.width * 0.5f + 22f
        val patrolSpeed = if (boss.phase == 2) boss.vx * 1.25f else boss.vx
        boss.x += patrolSpeed * dt
        if (boss.x < margin) {
            boss.x = margin
            boss.vx = kotlin.math.abs(boss.vx)
        } else if (boss.x > SkyTalonLayout.WORLD_W - margin) {
            boss.x = SkyTalonLayout.WORLD_W - margin
            boss.vx = -kotlin.math.abs(boss.vx)
        }

        // Rotate destructible Solaris shield orbs if present
        for (orb in boss.shieldOrbs) {
            if (orb.alive) {
                orb.angleRad += 1.65f * dt
            }
        }

        // Telegraphed central rail/sweep beam handling (Phase 2 Rail-Train & Citadel)
        if (boss.telegraphTimer > 0f) {
            boss.telegraphTimer = (boss.telegraphTimer - dt).coerceAtLeast(0f)
            beams.add(
                BeamFx(
                    x = boss.beamCenterX,
                    yStart = SkyTalonLayout.ARENA_BOTTOM,
                    yEnd = boss.y - 36f,
                    width = 16f,
                    isEnemy = true,
                    isTelegraph = true,
                    duration = 0.06f,
                )
            )
            if (boss.telegraphTimer <= 0f) {
                boss.beamActiveTimer = 0.55f
            }
        } else if (boss.beamActiveTimer > 0f) {
            boss.beamActiveTimer = (boss.beamActiveTimer - dt).coerceAtLeast(0f)
            beams.add(
                BeamFx(
                    x = boss.beamCenterX,
                    yStart = SkyTalonLayout.ARENA_BOTTOM,
                    yEnd = boss.y - 32f,
                    width = 24f,
                    isEnemy = true,
                    isTelegraph = false,
                    duration = 0.06f,
                )
            )
            if (kotlin.math.abs(player.x - boss.beamCenterX) <= 18f && player.y < boss.y) {
                onPlayerDamaged(26f)
            }
        }

        boss.patternTimer -= dt
        if (boss.patternTimer <= 0f) {
            fireBossPattern(boss, player, difficulty, arcadeLoop, projectiles)
        }
    }

    private fun fireBossPattern(
        boss: BossEntity,
        player: PlayerState,
        difficulty: Difficulty,
        arcadeLoop: Int,
        projectiles: MutableList<ProjectileEntity>,
    ) {
        val cfg = DEFAULT_PATTERN_CONFIG
        val fanSpeed = effectiveBossBulletSpeed(cfg.baseFanSpeed, difficulty, arcadeLoop)
        val ringSpeed = effectiveBossBulletSpeed(cfg.baseRingSpeed, difficulty, arcadeLoop)
        val aimedSpeed = effectiveBossBulletSpeed(220f, difficulty, arcadeLoop)

        val aimDeg = (atan2((player.y - boss.y).toDouble(), (player.x - boss.x).toDouble()) * (180.0 / PI)).toFloat()
        boss.patternIndex++

        when (boss.kind) {
            BossKind.IRON_LEVIATHAN -> {
                if (boss.phase == 1) {
                    // 4 deck flak turrets alternating twin aimed bursts + 5-way fan
                    boss.patternTimer = 1.05f
                    val turretOffsets = floatArrayOf(-58f, -24f, 24f, 58f)
                    val tx = boss.x + turretOffsets[boss.patternIndex % turretOffsets.size]
                    val velocities = computeFanPatternVelocities(-90f, 5, 18f, fanSpeed)
                    for ((vx, vy) in velocities) {
                        spawnBossBullet(projectiles, ProjectileKind.ENEMY_FLAK, tx, boss.y - 34f, vx, vy, 22f)
                    }
                } else {
                    // Sea-Mech Kraken: sweeping Psikyo fans + rotating 10-way rings
                    boss.patternTimer = 0.85f
                    if (boss.patternIndex % 2 == 0) {
                        val offset = (boss.patternIndex * 18f) % 36f
                        for ((vx, vy) in computeRingPatternVelocities(cfg.ringCount, offset, ringSpeed)) {
                            spawnBossBullet(projectiles, ProjectileKind.ENEMY_RING, boss.x, boss.y - 24f, vx, vy, 24f)
                        }
                    } else {
                        val sweep = aimDeg + ((boss.patternIndex % 3) - 1) * 12f
                        for ((vx, vy) in computeFanPatternVelocities(sweep, 5, 18f, fanSpeed)) {
                            spawnBossBullet(projectiles, ProjectileKind.ENEMY_ORB, boss.x, boss.y - 32f, vx, vy, 24f)
                        }
                    }
                }
            }
            BossKind.VALKYRIE_RAIL_TRAIN -> {
                if (boss.phase == 1) {
                    // Broadside rail mortars
                    boss.patternTimer = 0.95f
                    for (side in floatArrayOf(-56f, 56f)) {
                        for ((vx, vy) in computeFanPatternVelocities(-90f + (if (side < 0f) -8f else 8f), 3, 20f, fanSpeed)) {
                            spawnBossBullet(projectiles, ProjectileKind.ENEMY_FLAK, boss.x + side, boss.y - 34f, vx, vy, 24f)
                        }
                    }
                } else {
                    // Goliath Centurion Mech: shoulder missile fans + telegraphed central rail laser
                    boss.patternTimer = 0.90f
                    if (boss.patternIndex % 4 == 0 && boss.telegraphTimer <= 0f && boss.beamActiveTimer <= 0f) {
                        boss.beamCenterX = player.x.coerceIn(70f, SkyTalonLayout.WORLD_W - 70f)
                        boss.telegraphTimer = 0.85f
                    }
                    val count = if (difficulty == Difficulty.ROOKIE) 4 else 5
                    for ((vx, vy) in computeFanPatternVelocities(aimDeg, count, 18f, aimedSpeed)) {
                        spawnBossBullet(projectiles, ProjectileKind.ENEMY_ORB, boss.x - 42f, boss.y - 22f, vx, vy, 25f)
                        spawnBossBullet(projectiles, ProjectileKind.ENEMY_ORB, boss.x + 42f, boss.y - 22f, vx, vy, 25f)
                    }
                }
            }
            BossKind.AETHER_FORTRESS -> {
                if (boss.phase == 1) {
                    // Twin-wing flying superbomber
                    boss.patternTimer = 0.88f
                    for (wingX in floatArrayOf(-64f, 64f)) {
                        for ((vx, vy) in computeFanPatternVelocities(aimDeg, 3, 18f, fanSpeed)) {
                            spawnBossBullet(projectiles, ProjectileKind.ENEMY_ORB, boss.x + wingX, boss.y - 30f, vx, vy, 25f)
                        }
                    }
                } else {
                    // Solaris Overlord Core: alternating spiral rings + telegraphed sweep beam
                    boss.patternTimer = 0.78f
                    val spiralOffset = (boss.patternIndex * 14f) % 360f
                    for ((vx, vy) in computeRingPatternVelocities(10, spiralOffset, ringSpeed)) {
                        spawnBossBullet(projectiles, ProjectileKind.ENEMY_RING, boss.x, boss.y - 16f, vx, vy, 26f)
                    }
                    if (boss.patternIndex % 5 == 0 && boss.telegraphTimer <= 0f && boss.beamActiveTimer <= 0f) {
                        boss.beamCenterX = boss.x
                        boss.telegraphTimer = 0.90f
                    }
                }
            }
        }
    }

    private fun spawnBossBullet(
        projectiles: MutableList<ProjectileEntity>,
        kind: ProjectileKind,
        x: Float,
        y: Float,
        vx: Float,
        vy: Float,
        damage: Float,
    ) {
        projectiles.add(
            ProjectileEntity(
                kind = kind,
                fromPlayer = false,
                targetLayer = CombatLayer.AIR,
                x = x,
                y = y,
                vx = vx,
                vy = vy,
                damage = damage,
                radius = DEFAULT_PATTERN_CONFIG.bulletRadius,
                speed = hypot(vx, vy),
                maxAge = 5.5f,
            )
        )
    }
}
