package com.happypuppy.skytalon1945.sim

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WeaponAndLayerCombatTest {

    @Test
    fun groundTargetsDoNotCollideWithAirbornePlayer() {
        val engine = SkyTalonEngine()
        engine.startNewGame(GameMode.CAMPAIGN, AircraftId.P38_VALKYRIE, Difficulty.VETERAN)
        repeat(100) { engine.update(SkyTalonConstants.FIXED_STEP) }
        engine.player.phaseShields = 0
        val startArmor = engine.player.armor

        engine.enemies.add(
            EnemyEntity(
                id = 9001,
                kind = EnemyKind.GROUND_FLAK_TURRET,
                x = engine.player.x,
                y = engine.player.y,
                vx = 0f,
                vy = 0f,
                hp = 500f,
                maxHp = 500f,
                motion = EnemyMotionPattern.GROUND_SCROLL,
            )
        )
        engine.update(SkyTalonConstants.FIXED_STEP)
        assertEquals(startArmor, engine.player.armor, 0.01f)
    }

    @Test
    fun airEnemiesCollideWithPlayerHurtboxAndDealDamage() {
        val engine = SkyTalonEngine()
        engine.startNewGame(GameMode.CAMPAIGN, AircraftId.P38_VALKYRIE, Difficulty.VETERAN)
        repeat(120) { engine.update(SkyTalonConstants.FIXED_STEP) }
        engine.player.phaseShields = 0
        engine.player.invulnTimer = 0f
        val startArmor = engine.player.armor

        engine.enemies.add(
            EnemyEntity(
                id = 9002,
                kind = EnemyKind.SCOUT,
                x = engine.player.x,
                y = engine.player.y,
                vx = 0f,
                vy = 0f,
                hp = 200f,
                maxHp = 200f,
                motion = EnemyMotionPattern.STRAIGHT_DOWN,
            )
        )
        engine.update(SkyTalonConstants.FIXED_STEP)
        assertTrue(engine.player.armor < startArmor)
    }

    @Test
    fun weaponLayerFilteringEnforcesAirGroundAndDualRules() {
        assertTrue(WeaponSystems.canProjectileHitLayer(CombatLayer.AIR, CombatLayer.AIR))
        assertFalse(WeaponSystems.canProjectileHitLayer(CombatLayer.AIR, CombatLayer.GROUND))
        assertTrue(WeaponSystems.canProjectileHitLayer(CombatLayer.GROUND, CombatLayer.GROUND))
        assertFalse(WeaponSystems.canProjectileHitLayer(CombatLayer.GROUND, CombatLayer.AIR))
        assertTrue(WeaponSystems.canProjectileHitLayer(CombatLayer.DUAL, CombatLayer.AIR))
        assertTrue(WeaponSystems.canProjectileHitLayer(CombatLayer.DUAL, CombatLayer.GROUND))
    }

    @Test
    fun mainCannonDealsSeventyPercentStrafeDamageToGroundTargets() {
        val airDmg = WeaponSystems.effectiveDamageForTarget(ProjectileKind.VULCAN, 100f, CombatLayer.AIR)
        val groundDmg = WeaponSystems.effectiveDamageForTarget(ProjectileKind.VULCAN, 100f, CombatLayer.GROUND)
        assertEquals(100f, airDmg, 0.01f)
        assertEquals(70f, groundDmg, 0.01f)
    }

    @Test
    fun cyclingSelectableWeaponsLoopsAcrossUnlockedInventory() {
        val player = PlayerState()
        assertNull(WeaponSystems.cycleSelectableWeapon(player))

        player.unlockedSelectable.add(SelectableWeaponId.GROUND_ROCKETS)
        player.unlockedSelectable.add(SelectableWeaponId.TWIN_RAIL_LASER)
        player.activeSelectableWeapon = SelectableWeaponId.GROUND_ROCKETS

        assertEquals(SelectableWeaponId.TWIN_RAIL_LASER, WeaponSystems.cycleSelectableWeapon(player))
        assertEquals(SelectableWeaponId.GROUND_ROCKETS, WeaponSystems.cycleSelectableWeapon(player))
    }

    @Test
    fun groundRocketsDealSplashDamageToNearbyGroundTargets() {
        val engine = SkyTalonEngine()
        engine.startNewGame(GameMode.CAMPAIGN, AircraftId.P38_VALKYRIE, Difficulty.VETERAN)
        repeat(100) { engine.update(SkyTalonConstants.FIXED_STEP) }

        val targetA = EnemyEntity(1, EnemyKind.GROUND_DEPOT, 270f, 500f, 0f, 0f, 100f, 100f, EnemyMotionPattern.GROUND_SCROLL)
        val targetB = EnemyEntity(2, EnemyKind.GROUND_FLAK_TURRET, 300f, 500f, 0f, 0f, 100f, 100f, EnemyMotionPattern.GROUND_SCROLL)
        engine.enemies.add(targetA)
        engine.enemies.add(targetB)

        engine.projectiles.add(
            ProjectileEntity(
                kind = ProjectileKind.GROUND_ROCKET,
                fromPlayer = true,
                targetLayer = CombatLayer.GROUND,
                x = 270f,
                y = 498f,
                vx = 0f,
                vy = 430f,
                damage = 40f,
                radius = 8f,
                splashRadius = 44f,
            )
        )
        engine.update(SkyTalonConstants.FIXED_STEP)
        assertTrue(targetA.hp < 100f)
        assertTrue(targetB.hp < 100f)
    }

    @Test
    fun homingMissilesCurveTowardAerialTargets() {
        val missile = ProjectileEntity(
            kind = ProjectileKind.HOMING_MISSILE,
            fromPlayer = true,
            targetLayer = CombatLayer.AIR,
            x = 200f,
            y = 300f,
            vx = 0f,
            vy = 500f,
            damage = 38f,
            radius = 7f,
            homingTurnRate = 6.0f,
            speed = 500f,
        )
        val target = EnemyEntity(1, EnemyKind.INTERCEPTOR, 320f, 500f, 0f, 0f, 40f, 40f, EnemyMotionPattern.STRAIGHT_DOWN)
        val list = mutableListOf(missile)
        WeaponSystems.updateHomingProjectiles(0.1f, list, listOf(target), null)
        assertTrue(missile.vx > 0f)
    }

    @Test
    fun wingmanChargeShotScalesPowerAndSpawnsAircraftSpecificSupers() {
        assertEquals(1.0f, WeaponSystems.chargeMultiplier(0), 0.001f)
        assertEquals(1.35f, WeaponSystems.chargeMultiplier(1), 0.001f)
        assertEquals(1.70f, WeaponSystems.chargeMultiplier(2), 0.001f)

        // J7W Tempest fires 8 + 3*wingmen = 14 homing swarm missiles at 2 wingmen
        val tempest = PlayerState(aircraftId = AircraftId.J7W_TEMPEST, wingmen = 2, chargeMeter = 100f)
        val projs = mutableListOf<ProjectileEntity>()
        val beams = mutableListOf<BeamFx>()
        val events = mutableListOf<SimEvent>()
        assertTrue(WeaponSystems.triggerChargeShot(tempest, emptyList(), null, projs, beams, events))
        assertEquals(14, projs.count { it.kind == ProjectileKind.CHARGE_SWARM })
        assertEquals(0f, tempest.chargeMeter, 0.01f)

        // F4U Corsair fires Piercing Plasma Lance
        val corsair = PlayerState(aircraftId = AircraftId.F4U_CORSAIR_X, wingmen = 1, chargeMeter = 100f)
        projs.clear()
        assertTrue(WeaponSystems.triggerChargeShot(corsair, emptyList(), null, projs, beams, events))
        assertTrue(projs.any { it.kind == ProjectileKind.CHARGE_LANCE && it.piercing })

        // P-38 Valkyrie fires Twin-Lock Laser Beams from ship + wingmen
        val valkyrie = PlayerState(aircraftId = AircraftId.P38_VALKYRIE, wingmen = 2, chargeMeter = 100f)
        beams.clear()
        assertTrue(WeaponSystems.triggerChargeShot(valkyrie, emptyList(), null, projs, beams, events))
        assertEquals(3, beams.size)
        assertTrue(valkyrie.activeBeamTimer > 1.0f)
    }

    @Test
    fun megabombCancelsEnemyBulletsForBonusPointsAndDealsDualLayerDamage() {
        val engine = SkyTalonEngine()
        engine.startNewGame(GameMode.CAMPAIGN, AircraftId.F4U_CORSAIR_X, Difficulty.VETERAN)
        repeat(100) { engine.update(SkyTalonConstants.FIXED_STEP) }

        repeat(4) {
            engine.projectiles.add(
                ProjectileEntity(ProjectileKind.ENEMY_ORB, false, CombatLayer.AIR, 250f, 400f, 0f, -100f, 20f, 5f)
            )
        }
        val groundTurret = EnemyEntity(10, EnemyKind.GROUND_FLAK_TURRET, 270f, 500f, 0f, 0f, 250f, 250f, EnemyMotionPattern.GROUND_SCROLL)
        val airScout = EnemyEntity(11, EnemyKind.SCOUT, 270f, 520f, 0f, 0f, 20f, 20f, EnemyMotionPattern.STRAIGHT_DOWN)
        engine.enemies.add(groundTurret)
        engine.enemies.add(airScout)

        val bombsBefore = engine.player.bombs
        engine.update(SkyTalonConstants.FIXED_STEP, SimInput(triggerBomb = true))

        assertEquals(bombsBefore - 1, engine.player.bombs)
        assertTrue(engine.projectiles.none { !it.fromPlayer })
        assertTrue(engine.player.invulnTimer >= 1.1f)
        assertFalse(airScout.alive)
        assertTrue(groundTurret.hp < 250f)
        // Corsair Orbital EMP Nova stuns surviving ground turrets for 2.2s
        assertTrue(groundTurret.stunTimer >= 2.0f)
        // 4 bullets * 25 pts + 120 scout pts = 220
        assertTrue(engine.score >= 220)
    }

    @Test
    fun twinRailLaserHitsBothAirAndGroundTargetsInLine() {
        val player = PlayerState(
            x = 270f,
            y = 240f,
            unlockedSelectable = linkedSetOf(SelectableWeaponId.TWIN_RAIL_LASER),
            activeSelectableWeapon = SelectableWeaponId.TWIN_RAIL_LASER,
            selectableCooldown = 0f,
        )
        val air = EnemyEntity(1, EnemyKind.INTERCEPTOR, 257f, 450f, 0f, 0f, 60f, 60f, EnemyMotionPattern.STRAIGHT_DOWN)
        val ground = EnemyEntity(2, EnemyKind.GROUND_DEPOT, 283f, 600f, 0f, 0f, 60f, 60f, EnemyMotionPattern.GROUND_SCROLL)
        val beams = mutableListOf<BeamFx>()
        WeaponSystems.updateAutoFire(
            dt = 0.016f,
            player = player,
            enemies = listOf(air, ground),
            boss = null,
            projectiles = mutableListOf(),
            beams = beams,
            events = mutableListOf(),
        )
        assertTrue(air.hp < 60f)
        assertTrue(ground.hp < 60f)
        assertEquals(2, beams.size)
    }

    @Test
    fun instantBeamsDoNotMultiplyBossDamageWhenAirEnemiesShareBossColumn() {
        val engine = SkyTalonEngine()
        engine.startNewGame(GameMode.CAMPAIGN, AircraftId.P38_VALKYRIE, Difficulty.VETERAN)
        repeat(100) { engine.update(SkyTalonConstants.FIXED_STEP) }
        engine.visibleArenaTop = 1088f
        engine.enemies.clear()
        engine.projectiles.clear()
        engine.beams.clear()
        engine.player.x = 270f
        engine.player.y = 240f
        engine.player.wingmen = 0
        engine.player.mainGunCooldown = 10f
        engine.player.chargeMeter = SkyTalonConstants.CHARGE_SUPER_MAX

        val boss = BossAiSystem.spawnBoss(BossKind.IRON_LEVIATHAN, Difficulty.VETERAN, arcadeLoop = 1, arenaTop = 1088f)
        boss.enteredArena = true
        boss.x = 270f
        boss.y = 960f
        boss.hp = 1000f
        boss.maxHp = 1000f
        engine.boss = boss

        // Place 3 air enemies vertically aligned in the boss's X column
        for (i in 1..3) {
            engine.enemies.add(
                EnemyEntity(
                    id = 700 + i,
                    kind = EnemyKind.HEAVY_BOMBER,
                    x = 270f,
                    y = 420f + i * 110f,
                    vx = 0f,
                    vy = 0f,
                    hp = 500f,
                    maxHp = 500f,
                    motion = EnemyMotionPattern.STRAIGHT_DOWN,
                )
            )
        }

        // Trigger Valkyrie Charge Beam (42f initial + 210f * FIXED_STEP active tick = 45.5f total)
        engine.update(SkyTalonConstants.FIXED_STEP, SimInput(triggerSuper = true))
        val expectedValkyrieDmg = 42f + 210f * SkyTalonConstants.FIXED_STEP
        assertEquals(
            "Valkyrie Charge Beam must hit boss once, not multiply per air enemy in column",
            1000f - expectedValkyrieDmg,
            boss.hp,
            0.25f,
        )
        assertTrue(
            "Initial Valkyrie Charge Beam must reach tall visibleArenaTop (1088f)",
            engine.beams.any { it.yEnd >= 1087f },
        )

        // Now test Twin Rail Laser (2 beams at x +- 13 -> 2 * 34f = 68f total, NOT multiplied by 3 air enemies)
        engine.player.activeBeamTimer = 0f
        engine.player.unlockedSelectable.add(SelectableWeaponId.TWIN_RAIL_LASER)
        engine.player.activeSelectableWeapon = SelectableWeaponId.TWIN_RAIL_LASER
        engine.player.selectableCooldown = 0f
        val hpBeforeRail = boss.hp
        engine.update(SkyTalonConstants.FIXED_STEP)
        assertEquals(
            "Twin Rail Laser must hit boss exactly twice (once per beam), not multiply per overlapping air enemy",
            hpBeforeRail - 68f,
            boss.hp,
            0.25f,
        )
    }
}
