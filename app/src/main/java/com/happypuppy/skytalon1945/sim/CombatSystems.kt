package com.happypuppy.skytalon1945.sim

import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Pure-Kotlin combat resolution: Loop Roll i-frames, Dual Air/Ground collision,
 * Red Ace POW drops, Gold Bullion glint timing, Phase Shields, Megabombs, and Wingmen.
 * Zero android.* or com.badlogic.gdx.* imports.
 */
object CombatSystems {

    fun effectiveRollCooldown(rollCoolers: Int): Float =
        (SkyTalonConstants.BASE_ROLL_COOLDOWN -
            rollCoolers.coerceIn(0, SkyTalonConstants.MAX_ROLL_COOLERS) * SkyTalonConstants.ROLL_COOLER_REDUCTION)
            .coerceAtLeast(3.0f)

    fun triggerLoopRoll(
        player: PlayerState,
        mode: GameMode,
        events: MutableList<SimEvent>,
    ): Boolean {
        if (player.isRolling) return false
        if (mode == GameMode.CAMPAIGN) {
            if (player.rollCooldownTimer > 0f) return false
            player.rollTimer = SkyTalonConstants.LOOP_ROLL_DURATION
            player.rollCooldownTimer = effectiveRollCooldown(player.rollCoolers)
            events.add(SimEvent.LoopRollStarted)
            return true
        } else {
            if (player.arcadeRollCharges <= 0) return false
            player.arcadeRollCharges -= 1
            player.rollTimer = SkyTalonConstants.LOOP_ROLL_DURATION
            events.add(SimEvent.LoopRollStarted)
            return true
        }
    }

    fun triggerMegabomb(
        player: PlayerState,
        enemies: MutableList<EnemyEntity>,
        boss: BossEntity?,
        projectiles: MutableList<ProjectileEntity>,
        shockwaves: MutableList<ShockwaveFx>,
        popups: MutableList<FloatingTextFx>,
        events: MutableList<SimEvent>,
        onEnemyKilled: (EnemyEntity) -> Unit,
        onBossDamaged: (Float) -> Unit,
    ): Int {
        if (player.bombs <= 0) return 0
        player.bombs -= 1
        player.invulnTimer = maxOf(player.invulnTimer, SkyTalonConstants.MEGABOMB_IFRAMES)

        var bulletCancelPts = 0
        val iter = projectiles.iterator()
        while (iter.hasNext()) {
            val p = iter.next()
            if (!p.fromPlayer) {
                bulletCancelPts += SkyTalonConstants.MEGABOMB_BULLET_BONUS_PTS
                iter.remove()
            }
        }

        for (e in enemies) {
            if (!e.alive) continue
            e.hp -= SkyTalonConstants.MEGABOMB_DAMAGE
            e.hitFlashTimer = 0.14f
            if (player.aircraftId == AircraftId.F4U_CORSAIR_X && e.layer == CombatLayer.GROUND && e.hp > 0f) {
                e.stunTimer = maxOf(e.stunTimer, SkyTalonConstants.CORSAIR_EMP_STUN_SEC)
            }
            if (e.hp <= 0f) {
                e.alive = false
                onEnemyKilled(e)
            }
        }

        if (boss != null && !boss.isInvulnerable) {
            onBossDamaged(SkyTalonConstants.MEGABOMB_DAMAGE)
        }

        shockwaves.add(ShockwaveFx(player.x, player.y, player.aircraftId))
        val bombName = AircraftCatalog.specFor(player.aircraftId).megabombName
        popups.add(
            FloatingTextFx(
                x = SkyTalonLayout.WORLD_W * 0.5f,
                y = player.y + 42f,
                text = bombName,
                accentKind = FloatingAccent.WARN,
                duration = 1.0f,
            )
        )
        events.add(SimEvent.MegabombDetonated(player.aircraftId))
        return bulletCancelPts
    }

    fun applyPlayerDamage(
        rawDamage: Float,
        player: PlayerState,
        difficulty: Difficulty,
        mode: GameMode,
        popups: MutableList<FloatingTextFx>,
        events: MutableList<SimEvent>,
    ): Boolean {
        if (player.isInvulnerable || rawDamage <= 0f) return false

        // 1. Phase Shields absorb full hit first
        if (player.phaseShields > 0) {
            player.phaseShields -= 1
            player.invulnTimer = SkyTalonConstants.SHIELD_ABSORB_IFRAMES
            player.hitFlashTimer = 0.18f
            popups.add(
                FloatingTextFx(
                    x = player.x,
                    y = player.y + 24f,
                    text = if (player.phaseShields == 0) "SHIELD BREAK!" else "SHIELD ABSORB",
                    accentKind = FloatingAccent.PRIMARY,
                )
            )
            events.add(if (player.phaseShields == 0) SimEvent.ShieldBroken else SimEvent.ShieldAbsorbed)
            return false
        }

        // 2. Hull Armor absorbs damage
        player.armor -= rawDamage
        player.hitFlashTimer = 0.22f
        player.invulnTimer = 0.36f
        events.add(SimEvent.HullHit)

        // Heavy-hit weapon/overclock consequence:
        // Rookie & Veteran protect Hangar weapons (only drop temporary POW overclock).
        // Elite carries authentic Raptor risk of damaging active Selectable weapon on heavy hits.
        if (rawDamage >= 25f) {
            if (player.powOverclock > 0) {
                player.powOverclock -= 1
            } else if (
                mode == GameMode.CAMPAIGN &&
                difficulty.eliteWeaponDamageRisk &&
                player.armor > 0f &&
                player.armor <= player.maxArmor * 0.35f &&
                player.activeSelectableWeapon != null
            ) {
                val damaged = player.activeSelectableWeapon!!
                player.unlockedSelectable.remove(damaged)
                player.activeSelectableWeapon = player.unlockedSelectable.firstOrNull()
                popups.add(
                    FloatingTextFx(
                        x = player.x,
                        y = player.y + 34f,
                        text = "${damaged.shortCode} DAMAGED!",
                        accentKind = FloatingAccent.DANGER,
                    )
                )
                events.add(SimEvent.EliteWeaponDamaged)
            }
        }

        if (player.armor > 0f && player.armor <= player.maxArmor * 0.25f) {
            events.add(SimEvent.ArmorLowWarn)
        }

        // 3. Flank Wingman sacrifice rescue on lethal hit
        if (player.armor <= 0f && player.wingmen > 0) {
            player.wingmen -= 1
            player.armor = 25f
            player.invulnTimer = SkyTalonConstants.WINGMAN_RESCUE_IFRAMES
            popups.add(
                FloatingTextFx(
                    x = player.x,
                    y = player.y + 28f,
                    text = "WINGMAN SAVE!",
                    accentKind = FloatingAccent.SUCCESS,
                    duration = 1.15f,
                )
            )
            events.add(SimEvent.WingmanSacrificed)
            return false
        }

        if (player.armor <= 0f) {
            player.armor = 0f
            return true // Player destroyed -> GAME_OVER
        }
        return false
    }

    fun updateEnemies(
        dt: Float,
        terrainSpeed: Float,
        difficulty: Difficulty,
        arcadeLoop: Int,
        enemies: MutableList<EnemyEntity>,
        player: PlayerState,
        projectiles: MutableList<ProjectileEntity>,
        arenaTop: Float = SkyTalonLayout.ARENA_TOP,
        arenaBottom: Float = SkyTalonLayout.ARENA_BOTTOM,
    ) {
        val bulletScale = difficulty.bulletSpeedScale * (1f + 0.08f * (arcadeLoop - 1).coerceAtLeast(0))
        val speedCap = BossAiSystem.bulletSpeedCapFor(difficulty)

        for (e in enemies) {
            if (!e.alive) continue
            e.age += dt
            if (e.hitFlashTimer > 0f) e.hitFlashTimer = (e.hitFlashTimer - dt).coerceAtLeast(0f)
            if (e.stunTimer > 0f) {
                e.stunTimer = (e.stunTimer - dt).coerceAtLeast(0f)
            }

            when (e.motion) {
                EnemyMotionPattern.GROUND_SCROLL -> {
                    e.y -= terrainSpeed * dt
                }
                EnemyMotionPattern.GUNBOAT_WAKE -> {
                    e.y -= (terrainSpeed + 18f) * dt
                    e.x = (e.baseX + sin(e.age * 1.4f) * 26f).coerceIn(48f, SkyTalonLayout.WORLD_W - 48f)
                }
                EnemyMotionPattern.STRAIGHT_DOWN -> {
                    e.x += e.vx * dt
                    e.y += e.vy * dt
                }
                EnemyMotionPattern.SINE_WEAVE -> {
                    e.y += e.vy * dt
                    e.x = (e.baseX + sin(e.age * 3.1f) * 52f).coerceIn(36f, SkyTalonLayout.WORLD_W - 36f)
                }
                EnemyMotionPattern.RED_ACE_SWEEP -> {
                    e.y += e.vy * dt
                    e.x = (e.baseX + sin(e.age * 2.6f) * 76f).coerceIn(34f, SkyTalonLayout.WORLD_W - 34f)
                }
                EnemyMotionPattern.HOVER_STRAFE -> {
                    val targetY = if (e.kind.isMidBoss) arenaTop - 135f else arenaTop - 210f
                    if (e.y > targetY) {
                        e.y -= 105f * dt
                    } else {
                        e.x += e.vx * dt
                        val pad = e.kind.width * 0.5f + 24f
                        if (e.x < pad) {
                            e.x = pad
                            e.vx = kotlin.math.abs(e.vx)
                        } else if (e.x > SkyTalonLayout.WORLD_W - pad) {
                            e.x = SkyTalonLayout.WORLD_W - pad
                            e.vx = -kotlin.math.abs(e.vx)
                        }
                    }
                }
            }

            if (e.y < arenaBottom - 90f) {
                e.alive = false
                continue
            }

            if (e.stunTimer > 0f || e.y > arenaTop - 20f || e.y < arenaBottom + 30f) {
                continue
            }

            e.fireTimer -= dt
            if (e.fireTimer <= 0f) {
                fireEnemyWeapon(e, player, bulletScale, speedCap, projectiles)
            }
        }
    }

    private fun fireEnemyWeapon(
        e: EnemyEntity,
        player: PlayerState,
        bulletScale: Float,
        speedCap: Float,
        projectiles: MutableList<ProjectileEntity>,
    ) {
        val aimedRad = atan2((player.y - e.y).toDouble(), (player.x - e.x).toDouble())
        val spd = (175f * bulletScale).coerceAtMost(speedCap)

        when (e.kind) {
            EnemyKind.SCOUT, EnemyKind.RED_ACE -> {
                e.fireTimer = 1.65f
                spawnEnemyBullet(projectiles, ProjectileKind.ENEMY_ORB, e.x, e.y - 16f, (cos(aimedRad) * spd).toFloat(), (sin(aimedRad) * spd).toFloat(), 20f)
            }
            EnemyKind.INTERCEPTOR, EnemyKind.STEALTH -> {
                e.fireTimer = 1.35f
                for (off in floatArrayOf(-0.22f, 0.22f)) {
                    val a = aimedRad + off
                    spawnEnemyBullet(projectiles, ProjectileKind.ENEMY_ORB, e.x, e.y - 16f, (cos(a) * spd).toFloat(), (sin(a) * spd).toFloat(), 22f)
                }
            }
            EnemyKind.HEAVY_BOMBER, EnemyKind.GUNSHIP -> {
                e.fireTimer = 1.45f
                for (off in floatArrayOf(-0.28f, 0f, 0.28f)) {
                    val a = aimedRad + off
                    spawnEnemyBullet(projectiles, ProjectileKind.ENEMY_FLAK, e.x, e.y - 22f, (cos(a) * spd).toFloat(), (sin(a) * spd).toFloat(), 24f)
                }
            }
            EnemyKind.MIDBOSS_CLIPPER, EnemyKind.MIDBOSS_BLIMP, EnemyKind.MIDBOSS_CRUISER -> {
                e.fireTimer = 1.10f
                val deg = (aimedRad * 180.0 / PI).toFloat()
                for ((vx, vy) in BossAiSystem.computeFanPatternVelocities(deg, 5, 18f, spd)) {
                    spawnEnemyBullet(projectiles, ProjectileKind.ENEMY_FLAK, e.x, e.y - 28f, vx, vy, 24f)
                }
            }
            EnemyKind.GROUND_FLAK_TURRET, EnemyKind.GROUND_GUNBOAT, EnemyKind.GROUND_RAIL_CAR -> {
                e.fireTimer = 1.70f
                val flakSpd = (160f * bulletScale).coerceAtMost(speedCap)
                spawnEnemyBullet(projectiles, ProjectileKind.ENEMY_FLAK, e.x, e.y + 8f, (cos(aimedRad) * flakSpd).toFloat(), (sin(aimedRad) * flakSpd).toFloat(), 20f)
            }
            EnemyKind.GROUND_RADAR_DOME, EnemyKind.GROUND_FUEL_SILO, EnemyKind.GROUND_DEPOT -> {
                e.fireTimer = 2.60f
            }
        }
    }

    private fun spawnEnemyBullet(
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
                radius = 5.5f,
                speed = hypot(vx, vy),
                maxAge = 5.0f,
            )
        )
    }

    fun updatePickups(
        dt: Float,
        pickups: MutableList<PickupEntity>,
        player: PlayerState,
        mode: GameMode,
        difficulty: Difficulty,
        glintChain: Int,
        popups: MutableList<FloatingTextFx>,
        events: MutableList<SimEvent>,
        arenaBottom: Float = SkyTalonLayout.ARENA_BOTTOM,
        onGrantReward: (scoreAdd: Int, creditAdd: Int, newChain: Int) -> Unit,
    ) {
        var chain = glintChain
        for (pk in pickups) {
            if (!pk.alive) continue
            pk.age += dt
            pk.y += pk.vy * dt
            if (pk.kind == PickupKind.GOLD_BULLION) {
                pk.glintTimer += dt
            } else if (pk.kind == PickupKind.POW_CAPSULE) {
                pk.powCycleTimer += dt
                if (pk.powCycleTimer >= SkyTalonConstants.POW_CYCLE_SECONDS) {
                    pk.powCycleTimer -= SkyTalonConstants.POW_CYCLE_SECONDS
                    pk.powCycleIndex = (pk.powCycleIndex + 1) % PowCycleKind.entries.size
                }
            }
            if (pk.y < arenaBottom - 40f) {
                pk.alive = false
                continue
            }

            if (hypot(pk.x - player.x, pk.y - player.y) <= 28f) {
                pk.alive = false
                when (pk.kind) {
                    PickupKind.GOLD_BULLION -> {
                        val peak = pk.isPeakGlint
                        val rawPts = if (peak) SkyTalonConstants.GOLD_GLINT_MAX_PTS else SkyTalonConstants.GOLD_OFF_GLINT_PTS
                        val rawCr = if (peak) SkyTalonConstants.GOLD_GLINT_MAX_CR else SkyTalonConstants.GOLD_OFF_GLINT_CR
                        val scaledCr = (rawCr * difficulty.creditMultiplier).toInt()
                        chain = if (peak) chain + 1 else 0
                        onGrantReward(rawPts, scaledCr, chain)
                        popups.add(
                            FloatingTextFx(
                                x = pk.x,
                                y = pk.y + 18f,
                                text = if (peak) "+$rawPts GLINT!" else "+$rawPts",
                                accentKind = if (peak) FloatingAccent.WARN else FloatingAccent.PRIMARY,
                            )
                        )
                        events.add(SimEvent.GoldCollected(peak, chain))
                    }
                    PickupKind.POW_CAPSULE -> {
                        val powKind = pk.currentPowKind
                        when (powKind) {
                            PowCycleKind.WEAPON_UP -> {
                                if (mode == GameMode.ARCADE_1945) {
                                    val cur = player.alwaysTiers[AlwaysWeaponId.TWIN_AUTOCANNON] ?: 1
                                    if (cur < AlwaysWeaponId.TWIN_AUTOCANNON.maxTier) {
                                        player.alwaysTiers[AlwaysWeaponId.TWIN_AUTOCANNON] = cur + 1
                                    } else {
                                        player.powOverclock = (player.powOverclock + 1).coerceAtMost(2)
                                    }
                                    val micro = player.alwaysTiers[AlwaysWeaponId.WING_MICRO_MISSILES] ?: 0
                                    if (micro < AlwaysWeaponId.WING_MICRO_MISSILES.maxTier && cur >= 2) {
                                        player.alwaysTiers[AlwaysWeaponId.WING_MICRO_MISSILES] = micro + 1
                                    }
                                } else {
                                    player.powOverclock = (player.powOverclock + 1).coerceAtMost(2)
                                }
                            }
                            PowCycleKind.WINGMAN -> {
                                player.wingmen = (player.wingmen + 1).coerceAtMost(SkyTalonConstants.MAX_WINGMEN)
                            }
                            PowCycleKind.SHIELD_REPAIR -> {
                                if (player.phaseShields < SkyTalonConstants.MAX_PHASE_SHIELDS) {
                                    player.phaseShields += 1
                                } else {
                                    player.armor = (player.armor + 35f).coerceAtMost(player.maxArmor)
                                }
                            }
                            PowCycleKind.BOMB_PLUS -> {
                                player.bombs = (player.bombs + 1).coerceAtMost(SkyTalonConstants.MAX_MEGABOMBS)
                            }
                            PowCycleKind.BONUS_CREDITS -> {
                                onGrantReward(1200, (300 * difficulty.creditMultiplier).toInt(), chain)
                            }
                        }
                        popups.add(
                            FloatingTextFx(
                                x = pk.x,
                                y = pk.y + 18f,
                                text = "POW: ${powKind.label}",
                                accentKind = FloatingAccent.SUCCESS,
                            )
                        )
                        events.add(SimEvent.PowCollected(powKind))
                    }
                    PickupKind.PHASE_SHIELD -> {
                        player.phaseShields = (player.phaseShields + 1).coerceAtMost(SkyTalonConstants.MAX_PHASE_SHIELDS)
                        popups.add(FloatingTextFx(pk.x, pk.y + 16f, "SHIELD +1", FloatingAccent.PRIMARY))
                        events.add(SimEvent.PowCollected(PowCycleKind.SHIELD_REPAIR))
                    }
                    PickupKind.MEGABOMB -> {
                        player.bombs = (player.bombs + 1).coerceAtMost(SkyTalonConstants.MAX_MEGABOMBS)
                        popups.add(FloatingTextFx(pk.x, pk.y + 16f, "BOMB +1", FloatingAccent.WARN))
                        events.add(SimEvent.PowCollected(PowCycleKind.BOMB_PLUS))
                    }
                    PickupKind.HULL_REPAIR -> {
                        player.armor = (player.armor + 35f).coerceAtMost(player.maxArmor)
                        popups.add(FloatingTextFx(pk.x, pk.y + 16f, "HULL +35", FloatingAccent.SUCCESS))
                        events.add(SimEvent.PowCollected(PowCycleKind.SHIELD_REPAIR))
                    }
                }
            }
        }
    }
}
