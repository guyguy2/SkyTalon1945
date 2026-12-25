package com.happypuppy.skytalon1945.sim

import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Pure-Kotlin weapon firing, Wingman Charge Shot, and Megabomb systems.
 * Zero android.* or com.badlogic.gdx.* imports.
 */
object WeaponSystems {

    fun effectiveDamageForTarget(
        projKind: ProjectileKind,
        baseDamage: Float,
        targetLayer: CombatLayer,
    ): Float {
        if (targetLayer == CombatLayer.GROUND && projKind == ProjectileKind.VULCAN) {
            return baseDamage * SkyTalonConstants.MAIN_CANNON_GROUND_STRAFE_FACTOR
        }
        return baseDamage
    }

    fun canProjectileHitLayer(projLayer: CombatLayer, targetLayer: CombatLayer): Boolean =
        projLayer == CombatLayer.DUAL || projLayer == targetLayer

    fun cycleSelectableWeapon(player: PlayerState): SelectableWeaponId? {
        if (player.unlockedSelectable.isEmpty()) {
            player.activeSelectableWeapon = null
            return null
        }
        val list = player.unlockedSelectable.toList()
        val curIdx = list.indexOf(player.activeSelectableWeapon)
        val next = list[(curIdx + 1) % list.size]
        player.activeSelectableWeapon = next
        return next
    }

    fun updateAutoFire(
        dt: Float,
        player: PlayerState,
        enemies: List<EnemyEntity>,
        boss: BossEntity?,
        projectiles: MutableList<ProjectileEntity>,
        beams: MutableList<BeamFx>,
        events: MutableList<SimEvent>,
        arenaTop: Float = SkyTalonLayout.ARENA_TOP,
        onEnemyLaserHit: () -> Unit = {},
        onBossLaserHit: (Float) -> Unit = {},
    ) {
        val spec = AircraftCatalog.specFor(player.aircraftId)
        val autocannonTier = (player.alwaysTiers[AlwaysWeaponId.TWIN_AUTOCANNON] ?: 1) +
            player.powOverclock.coerceAtMost(2)
        val microTier = player.alwaysTiers[AlwaysWeaponId.WING_MICRO_MISSILES] ?: 0
        val plasmaTier = player.alwaysTiers[AlwaysWeaponId.DUAL_PLASMA_BOLTS] ?: 0

        // Passive charge buildup while combat weapons run
        if (player.chargeMeter < SkyTalonConstants.CHARGE_SUPER_MAX) {
            val prev = player.chargeMeter
            player.chargeMeter = (player.chargeMeter + SkyTalonConstants.CHARGE_PASSIVE_PER_SEC * dt)
                .coerceAtMost(SkyTalonConstants.CHARGE_SUPER_MAX)
            if (prev < SkyTalonConstants.CHARGE_SUPER_MAX &&
                player.chargeMeter >= SkyTalonConstants.CHARGE_SUPER_MAX
            ) {
                events.add(SimEvent.ChargeReady)
            }
        }

        // 1. Always-Equipped: Twin Autocannon (or Corsair Flak / Tempest Rapid Needles)
        player.mainGunCooldown -= dt
        if (player.mainGunCooldown <= 0f) {
            val rofFactor = 1f / (1f + 0.08f * (autocannonTier - 1))
            player.mainGunCooldown = spec.baseFireInterval * rofFactor
            fireMainCannon(player, spec, autocannonTier, projectiles)
            fireWingmenSupport(player, spec, projectiles)
            events.add(SimEvent.WeaponFired(ProjectileKind.VULCAN))
        }

        // 2. Always-Equipped: Wing Micro-Missiles (AIR)
        if (microTier > 0) {
            player.microMissileCooldown -= dt
            if (player.microMissileCooldown <= 0f) {
                player.microMissileCooldown = (0.58f - 0.07f * (microTier - 1)).coerceAtLeast(0.36f)
                val dmg = 16f + 4f * (microTier - 1)
                val count = if (microTier >= 3) 4 else 2
                for (i in 0 until count) {
                    val side = if (i % 2 == 0) -1f else 1f
                    val spread = if (i >= 2) 26f else 16f
                    projectiles.add(
                        ProjectileEntity(
                            kind = ProjectileKind.MICRO_MISSILE,
                            fromPlayer = true,
                            targetLayer = CombatLayer.AIR,
                            x = player.x + side * spread,
                            y = player.y + 12f,
                            vx = side * (if (i >= 2) 55f else 22f),
                            vy = 540f,
                            damage = dmg,
                            radius = 6f,
                            homingTurnRate = 3.2f,
                            speed = 540f,
                            maxAge = 2.1f,
                        )
                    )
                }
                events.add(SimEvent.WeaponFired(ProjectileKind.MICRO_MISSILE))
            }
        }

        // 3. Always-Equipped: Dual Plasma Bolts (DUAL)
        if (plasmaTier > 0) {
            player.plasmaCooldown -= dt
            if (player.plasmaCooldown <= 0f) {
                player.plasmaCooldown = (0.42f - 0.05f * (plasmaTier - 1)).coerceAtLeast(0.28f)
                val dmg = 20f + 5f * (plasmaTier - 1)
                val offsets = if (plasmaTier >= 3) floatArrayOf(-18f, 0f, 18f) else floatArrayOf(-14f, 14f)
                for (ox in offsets) {
                    projectiles.add(
                        ProjectileEntity(
                            kind = ProjectileKind.PLASMA,
                            fromPlayer = true,
                            targetLayer = CombatLayer.DUAL,
                            x = player.x + ox,
                            y = player.y + 18f,
                            vx = ox * 0.4f,
                            vy = 620f,
                            damage = dmg,
                            radius = 7f,
                            speed = 620f,
                            maxAge = 1.8f,
                        )
                    )
                }
                events.add(SimEvent.WeaponFired(ProjectileKind.PLASMA))
            }
        }

        // 4. Selectable Heavy Ordnance (player toggles active weapon via WEAP)
        val activeSel = player.activeSelectableWeapon
        if (activeSel != null && activeSel in player.unlockedSelectable) {
            player.selectableCooldown -= dt
            if (player.selectableCooldown <= 0f) {
                when (activeSel) {
                    SelectableWeaponId.GROUND_ROCKETS -> {
                        player.selectableCooldown = 0.56f
                        for (side in floatArrayOf(-16f, 16f)) {
                            projectiles.add(
                                ProjectileEntity(
                                    kind = ProjectileKind.GROUND_ROCKET,
                                    fromPlayer = true,
                                    targetLayer = CombatLayer.GROUND,
                                    x = player.x + side,
                                    y = player.y + 10f,
                                    vx = side * 0.6f,
                                    vy = 430f,
                                    damage = 42f,
                                    radius = 8f,
                                    splashRadius = 44f,
                                    speed = 430f,
                                    maxAge = 2.4f,
                                )
                            )
                        }
                        events.add(SimEvent.WeaponFired(ProjectileKind.GROUND_ROCKET))
                    }
                    SelectableWeaponId.HOMING_AIR_MISSILES -> {
                        player.selectableCooldown = 0.52f
                        for (side in floatArrayOf(-20f, 20f)) {
                            projectiles.add(
                                ProjectileEntity(
                                    kind = ProjectileKind.HOMING_MISSILE,
                                    fromPlayer = true,
                                    targetLayer = CombatLayer.AIR,
                                    x = player.x + side,
                                    y = player.y + 10f,
                                    vx = side * 2.4f,
                                    vy = 480f,
                                    damage = 38f,
                                    radius = 7f,
                                    homingTurnRate = 6.2f,
                                    speed = 520f,
                                    maxAge = 2.6f,
                                )
                            )
                        }
                        events.add(SimEvent.WeaponFired(ProjectileKind.HOMING_MISSILE))
                    }
                    SelectableWeaponId.AUTO_TRACK_TURRET -> {
                        player.selectableCooldown = 0.22f
                        val target = findNearestTargetInCone(player.x, player.y, enemies, boss, 65f)
                        val vx: Float
                        val vy: Float
                        if (target != null) {
                            val dx = target.first - player.x
                            val dy = target.second - player.y
                            val dist = hypot(dx, dy).coerceAtLeast(1f)
                            vx = (dx / dist) * 640f
                            vy = (dy / dist) * 640f
                        } else {
                            vx = 0f
                            vy = 640f
                        }
                        projectiles.add(
                            ProjectileEntity(
                                kind = ProjectileKind.TURRET_SLUG,
                                fromPlayer = true,
                                targetLayer = CombatLayer.DUAL,
                                x = player.x,
                                y = player.y + 16f,
                                vx = vx,
                                vy = vy,
                                damage = 19f,
                                radius = 6f,
                                speed = 640f,
                                maxAge = 1.6f,
                            )
                        )
                        events.add(SimEvent.WeaponFired(ProjectileKind.TURRET_SLUG))
                    }
                    SelectableWeaponId.TWIN_RAIL_LASER -> {
                        player.selectableCooldown = 0.38f
                        val beamXs = floatArrayOf(player.x - 13f, player.x + 13f)
                        for (bx in beamXs) {
                            beams.add(
                                BeamFx(
                                    x = bx,
                                    yStart = player.y + 18f,
                                    yEnd = arenaTop,
                                    width = 6f,
                                    isEnemy = false,
                                    duration = 0.14f,
                                )
                            )
                            applyInstantBeamDamage(
                                beamX = bx,
                                halfWidth = 14f,
                                yMin = player.y + 16f,
                                yMax = arenaTop,
                                damage = 34f,
                                enemies = enemies,
                                boss = boss,
                                onEnemyHit = onEnemyLaserHit,
                                onBossHit = onBossLaserHit,
                            )
                        }
                        events.add(SimEvent.WeaponFired(ProjectileKind.RAIL_LASER))
                    }
                }
            }
        }
    }

    private fun fireMainCannon(
        player: PlayerState,
        spec: AircraftSpec,
        tier: Int,
        projectiles: MutableList<ProjectileEntity>,
    ) {
        val dmg = spec.baseBulletDamage + (tier - 1) * 2.1f
        when (player.aircraftId) {
            AircraftId.P38_VALKYRIE -> {
                // Focused Twin Nose -> Quad Spread
                projectiles.add(playerBullet(ProjectileKind.VULCAN, player.x - 7f, player.y + 20f, 0f, 700f, dmg))
                projectiles.add(playerBullet(ProjectileKind.VULCAN, player.x + 7f, player.y + 20f, 0f, 700f, dmg))
                if (tier >= 2) {
                    projectiles.add(playerBullet(ProjectileKind.VULCAN, player.x - 15f, player.y + 14f, -65f, 690f, dmg * 0.85f))
                    projectiles.add(playerBullet(ProjectileKind.VULCAN, player.x + 15f, player.y + 14f, 65f, 690f, dmg * 0.85f))
                }
                if (tier >= 4) {
                    projectiles.add(playerBullet(ProjectileKind.VULCAN, player.x - 20f, player.y + 10f, -135f, 675f, dmg * 0.8f))
                    projectiles.add(playerBullet(ProjectileKind.VULCAN, player.x + 20f, player.y + 10f, 135f, 675f, dmg * 0.8f))
                }
            }
            AircraftId.F4U_CORSAIR_X -> {
                // Wide 3-to-5-Way Heavy Flak
                projectiles.add(playerBullet(ProjectileKind.VULCAN, player.x, player.y + 20f, 0f, 660f, dmg))
                projectiles.add(playerBullet(ProjectileKind.VULCAN, player.x - 12f, player.y + 15f, -110f, 650f, dmg * 0.9f))
                projectiles.add(playerBullet(ProjectileKind.VULCAN, player.x + 12f, player.y + 15f, 110f, 650f, dmg * 0.9f))
                if (tier >= 3) {
                    projectiles.add(playerBullet(ProjectileKind.VULCAN, player.x - 18f, player.y + 10f, -210f, 625f, dmg * 0.8f))
                    projectiles.add(playerBullet(ProjectileKind.VULCAN, player.x + 18f, player.y + 10f, 210f, 625f, dmg * 0.8f))
                }
            }
            AircraftId.J7W_TEMPEST -> {
                // High-RoF Twin Rapid Needles
                projectiles.add(playerBullet(ProjectileKind.VULCAN, player.x - 6f, player.y + 22f, -18f, 760f, dmg))
                projectiles.add(playerBullet(ProjectileKind.VULCAN, player.x + 6f, player.y + 22f, 18f, 760f, dmg))
                if (tier >= 2) {
                    projectiles.add(playerBullet(ProjectileKind.VULCAN, player.x, player.y + 24f, 0f, 780f, dmg * 0.85f))
                }
                if (tier >= 4) {
                    projectiles.add(playerBullet(ProjectileKind.VULCAN, player.x - 14f, player.y + 16f, -90f, 740f, dmg * 0.75f))
                    projectiles.add(playerBullet(ProjectileKind.VULCAN, player.x + 14f, player.y + 16f, 90f, 740f, dmg * 0.75f))
                }
            }
        }
    }

    private fun fireWingmenSupport(
        player: PlayerState,
        spec: AircraftSpec,
        projectiles: MutableList<ProjectileEntity>,
    ) {
        if (player.wingmen <= 0) return
        val dmg = spec.baseBulletDamage * 0.55f
        if (player.wingmen >= 1) {
            projectiles.add(
                playerBullet(
                    ProjectileKind.VULCAN,
                    player.x - SkyTalonLayout.WINGMAN_OFFSET_X,
                    player.y + SkyTalonLayout.WINGMAN_OFFSET_Y + 12f,
                    0f,
                    690f,
                    dmg,
                )
            )
        }
        if (player.wingmen >= 2) {
            projectiles.add(
                playerBullet(
                    ProjectileKind.VULCAN,
                    player.x + SkyTalonLayout.WINGMAN_OFFSET_X,
                    player.y + SkyTalonLayout.WINGMAN_OFFSET_Y + 12f,
                    0f,
                    690f,
                    dmg,
                )
            )
        }
    }

    private fun playerBullet(
        kind: ProjectileKind,
        x: Float,
        y: Float,
        vx: Float,
        vy: Float,
        damage: Float,
    ): ProjectileEntity = ProjectileEntity(
        kind = kind,
        fromPlayer = true,
        targetLayer = CombatLayer.DUAL,
        x = x,
        y = y,
        vx = vx,
        vy = vy,
        damage = damage,
        radius = 5f,
        speed = hypot(vx, vy),
        maxAge = 1.6f,
    )

    fun chargeMultiplier(wingmenCount: Int): Float =
        1f + 0.35f * wingmenCount.coerceIn(0, SkyTalonConstants.MAX_WINGMEN)

    fun triggerChargeShot(
        player: PlayerState,
        enemies: List<EnemyEntity>,
        boss: BossEntity?,
        projectiles: MutableList<ProjectileEntity>,
        beams: MutableList<BeamFx>,
        events: MutableList<SimEvent>,
        arenaTop: Float = SkyTalonLayout.ARENA_TOP,
        onBossHit: (Float) -> Unit = {},
    ): Boolean {
        if (player.chargeMeter < SkyTalonConstants.CHARGE_SUPER_MAX) return false
        player.chargeMeter = 0f
        val mult = chargeMultiplier(player.wingmen)

        when (player.aircraftId) {
            AircraftId.P38_VALKYRIE -> {
                // Sustained 1.1 s Twin-Lock Laser Beam (initial activation + continuous beam timer)
                player.activeBeamTimer = 1.10f
                fireValkyrieChargeBeams(player, 42f * mult, enemies, boss, beams, onBossHit, arenaTop)
            }
            AircraftId.F4U_CORSAIR_X -> {
                // Massive Piercing Plasma Lance
                projectiles.add(
                    ProjectileEntity(
                        kind = ProjectileKind.CHARGE_LANCE,
                        fromPlayer = true,
                        targetLayer = CombatLayer.DUAL,
                        x = player.x,
                        y = player.y + 24f,
                        vx = 0f,
                        vy = 760f,
                        damage = 165f * mult,
                        radius = 18f,
                        piercing = true,
                        speed = 760f,
                        maxAge = 1.8f,
                    )
                )
            }
            AircraftId.J7W_TEMPEST -> {
                // Swarm Homing Salvo: 8 base, +3 per wingman -> up to 14 missiles
                val count = 8 + player.wingmen * 3
                for (i in 0 until count) {
                    val spread = ((i.toFloat() / (count - 1).coerceAtLeast(1)) - 0.5f) * 2.0f
                    val angle = (PI / 2.0).toFloat() + spread * 0.95f
                    val spd = 560f
                    projectiles.add(
                        ProjectileEntity(
                            kind = ProjectileKind.CHARGE_SWARM,
                            fromPlayer = true,
                            targetLayer = CombatLayer.DUAL,
                            x = player.x + spread * 24f,
                            y = player.y + 16f,
                            vx = cos(angle) * spd,
                            vy = sin(angle) * spd,
                            damage = 28f * mult,
                            radius = 7f,
                            homingTurnRate = 8.0f,
                            speed = spd,
                            maxAge = 2.8f,
                        )
                    )
                }
            }
        }
        events.add(SimEvent.ChargeFired(player.aircraftId))
        return true
    }

    fun updateActiveValkyrieBeam(
        dt: Float,
        player: PlayerState,
        enemies: List<EnemyEntity>,
        boss: BossEntity?,
        beams: MutableList<BeamFx>,
        arenaTop: Float = SkyTalonLayout.ARENA_TOP,
        onBossHit: (Float) -> Unit = {},
    ) {
        if (player.activeBeamTimer <= 0f) return
        player.activeBeamTimer = (player.activeBeamTimer - dt).coerceAtLeast(0f)
        val mult = chargeMultiplier(player.wingmen)
        val dps = 210f * mult
        fireValkyrieChargeBeams(player, dps * dt, enemies, boss, beams, onBossHit, arenaTop)
    }

    private fun fireValkyrieChargeBeams(
        player: PlayerState,
        tickDamage: Float,
        enemies: List<EnemyEntity>,
        boss: BossEntity?,
        beams: MutableList<BeamFx>,
        onBossHit: (Float) -> Unit,
        arenaTop: Float = SkyTalonLayout.ARENA_TOP,
    ) {
        val xs = mutableListOf(player.x)
        if (player.wingmen >= 1) xs.add(player.x - SkyTalonLayout.WINGMAN_OFFSET_X)
        if (player.wingmen >= 2) xs.add(player.x + SkyTalonLayout.WINGMAN_OFFSET_X)
        for (bx in xs) {
            beams.add(
                BeamFx(
                    x = bx,
                    yStart = player.y + 18f,
                    yEnd = arenaTop,
                    width = 11f,
                    isEnemy = false,
                    duration = 0.06f,
                )
            )
            applyInstantBeamDamage(
                beamX = bx,
                halfWidth = 18f,
                yMin = player.y + 14f,
                yMax = arenaTop,
                damage = tickDamage,
                enemies = enemies,
                boss = boss,
                onBossHit = onBossHit,
            )
        }
    }

    private fun applyInstantBeamDamage(
        beamX: Float,
        halfWidth: Float,
        yMin: Float,
        yMax: Float,
        damage: Float,
        enemies: List<EnemyEntity>,
        boss: BossEntity?,
        onEnemyHit: () -> Unit = {},
        onBossHit: (Float) -> Unit = {},
    ) {
        for (e in enemies) {
            if (!e.alive || e.y < yMin || e.y > yMax) continue
            val hitRange = halfWidth + e.kind.width * 0.45f
            if (kotlin.math.abs(e.x - beamX) <= hitRange) {
                e.hp -= damage
                e.hitFlashTimer = 0.08f
                onEnemyHit()
            }
        }
        if (boss != null && !boss.isInvulnerable && boss.y >= yMin) {
            if (kotlin.math.abs(boss.x - beamX) <= halfWidth + boss.kind.width * 0.45f) {
                onBossHit(damage)
            }
        }
    }

    fun findNearestTargetInCone(
        px: Float,
        py: Float,
        enemies: List<EnemyEntity>,
        boss: BossEntity?,
        coneHalfAngleDeg: Float,
    ): Pair<Float, Float>? {
        var bestDist = Float.MAX_VALUE
        var bestPos: Pair<Float, Float>? = null
        val maxAngleRad = coneHalfAngleDeg * (PI / 180.0)

        for (e in enemies) {
            if (!e.alive || e.y <= py) continue
            val dx = e.x - px
            val dy = e.y - py
            val angleFromUp = kotlin.math.abs(atan2(dx.toDouble(), dy.toDouble()))
            if (angleFromUp <= maxAngleRad) {
                val d = hypot(dx, dy)
                if (d < bestDist) {
                    bestDist = d
                    bestPos = e.x to e.y
                }
            }
        }
        if (boss != null && !boss.isInvulnerable && boss.y > py) {
            val dx = boss.x - px
            val dy = boss.y - py
            val angleFromUp = kotlin.math.abs(atan2(dx.toDouble(), dy.toDouble()))
            if (angleFromUp <= maxAngleRad) {
                val d = hypot(dx, dy)
                if (d < bestDist) {
                    bestPos = boss.x to boss.y
                }
            }
        }
        return bestPos
    }

    fun updateHomingProjectiles(
        dt: Float,
        projectiles: MutableList<ProjectileEntity>,
        enemies: List<EnemyEntity>,
        boss: BossEntity?,
    ) {
        for (p in projectiles) {
            if (!p.alive || !p.fromPlayer || p.homingTurnRate <= 0f) continue
            val target = findHomingTarget(p, enemies, boss) ?: continue
            val desiredAngle = atan2((target.second - p.y).toDouble(), (target.first - p.x).toDouble())
            val currentAngle = atan2(p.vy.toDouble(), p.vx.toDouble())
            var diff = desiredAngle - currentAngle
            while (diff > PI) diff -= 2.0 * PI
            while (diff < -PI) diff += 2.0 * PI
            val maxTurn = p.homingTurnRate * dt
            val newAngle = currentAngle + diff.coerceIn(-maxTurn.toDouble(), maxTurn.toDouble())
            val spd = if (p.speed > 0f) p.speed else hypot(p.vx, p.vy)
            p.vx = (cos(newAngle) * spd).toFloat()
            p.vy = (sin(newAngle) * spd).toFloat()
        }
    }

    private fun findHomingTarget(
        p: ProjectileEntity,
        enemies: List<EnemyEntity>,
        boss: BossEntity?,
    ): Pair<Float, Float>? {
        var bestDist = Float.MAX_VALUE
        var best: Pair<Float, Float>? = null
        for (e in enemies) {
            if (!e.alive || !canProjectileHitLayer(p.targetLayer, e.layer)) continue
            val d = hypot(e.x - p.x, e.y - p.y)
            if (d < bestDist) {
                bestDist = d
                best = e.x to e.y
            }
        }
        if (boss != null && !boss.isInvulnerable && canProjectileHitLayer(p.targetLayer, CombatLayer.AIR)) {
            val d = hypot(boss.x - p.x, boss.y - p.y)
            if (d < bestDist) {
                best = boss.x to boss.y
            }
        }
        return best
    }
}
