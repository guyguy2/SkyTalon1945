package com.happypuppy.skytalon1945.sim

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.hypot

class CampaignFairnessTest {

    @Test
    fun allTwelveCampaignMissionsExistWithCorrectSectorsAndThreeTransformingBosses() {
        assertEquals(12, MissionCatalog.CAMPAIGN_MISSIONS.size)
        for (i in 1..12) {
            val def = MissionCatalog.campaignMission(i)
            assertEquals(i, def.missionNumber)
            assertEquals(((i - 1) / 4) + 1, def.sector)
            assertTrue(def.waves.isNotEmpty())
        }
        assertEquals(BossKind.IRON_LEVIATHAN, MissionCatalog.campaignMission(4).bossKind)
        assertEquals(BossKind.VALKYRIE_RAIL_TRAIN, MissionCatalog.campaignMission(8).bossKind)
        assertEquals(BossKind.AETHER_FORTRESS, MissionCatalog.campaignMission(12).bossKind)
    }

    @Test
    fun everyBossFanAndRingPatternLeavesMinimum36UnitNavigableCorridor() {
        val cfg = BossAiSystem.DEFAULT_PATTERN_CONFIG
        val engagementDist = 200f

        val fanCorridor = BossAiSystem.minimumCorridorWidthAtDistance(
            stepDeg = cfg.fanStepDeg,
            distanceU = engagementDist,
            bulletRadius = cfg.bulletRadius,
        )
        assertTrue("Fan corridor $fanCorridor u < 36 u", fanCorridor >= SkyTalonConstants.MIN_BOSS_CORRIDOR_WIDTH)

        val ringStepDeg = 360f / cfg.ringCount
        val ringCorridor = BossAiSystem.minimumCorridorWidthAtDistance(
            stepDeg = ringStepDeg,
            distanceU = engagementDist,
            bulletRadius = cfg.bulletRadius,
        )
        assertTrue("Ring corridor $ringCorridor u < 36 u", ringCorridor >= SkyTalonConstants.MIN_BOSS_CORRIDOR_WIDTH)

        // Also assert actual velocity vectors preserve symmetry & count
        val fanVecs = BossAiSystem.computeFanPatternVelocities(-90f, cfg.fanCount, cfg.fanStepDeg, cfg.baseFanSpeed)
        assertEquals(cfg.fanCount, fanVecs.size)
        val ringVecs = BossAiSystem.computeRingPatternVelocities(cfg.ringCount, 0f, cfg.baseRingSpeed)
        assertEquals(cfg.ringCount, ringVecs.size)
    }

    @Test
    fun bossBulletSpeedsRespectRookieAndVeteranFairnessCaps() {
        val cfg = BossAiSystem.DEFAULT_PATTERN_CONFIG
        for (baseSpeed in listOf(cfg.baseFanSpeed, cfg.baseRingSpeed, 220f)) {
            val rookie = BossAiSystem.effectiveBossBulletSpeed(baseSpeed, Difficulty.ROOKIE, arcadeLoop = 1)
            val veteran = BossAiSystem.effectiveBossBulletSpeed(baseSpeed, Difficulty.VETERAN, arcadeLoop = 1)
            assertTrue("Rookie speed $rookie > 215", rookie <= SkyTalonConstants.MAX_ROOKIE_BULLET_SPEED)
            assertTrue("Veteran speed $veteran > 270", veteran <= SkyTalonConstants.MAX_VETERAN_BULLET_SPEED)
        }
    }

    @Test
    fun everyMissionGuaranteesFairCreditFloorFromMissionOneToEleven() {
        val m1Credits = MissionCatalog.campaignMission(1).guaranteedCreditPool()
        assertTrue("M1 credit pool $m1Credits < 1400", m1Credits >= 1400)

        for (m in 1..12) {
            val pool = MissionCatalog.campaignMission(m).guaranteedCreditPool()
            assertTrue("Mission $m pool $pool must be positive", pool > 0)
        }
        val m11Credits = MissionCatalog.campaignMission(11).guaranteedCreditPool()
        assertTrue("M11 credit pool $m11Credits < 5500", m11Credits >= 5500)
    }

    @Test
    fun everyGroundInstallationIsClearableWithBaseMainCannonOnly() {
        val groundKinds = EnemyKind.entries.filter { it.layer == CombatLayer.GROUND }
        assertTrue(groundKinds.isNotEmpty())
        val baseSpec = AircraftCatalog.specFor(AircraftId.P38_VALKYRIE)
        val groundDps = (baseSpec.baseBulletDamage * 2f / baseSpec.baseFireInterval) *
            SkyTalonConstants.MAIN_CANNON_GROUND_STRAFE_FACTOR

        for (g in groundKinds) {
            val dmgPerBullet = WeaponSystems.effectiveDamageForTarget(
                ProjectileKind.VULCAN,
                baseSpec.baseBulletDamage,
                g.layer,
            )
            assertTrue(dmgPerBullet > 0f)
            val ttkSeconds = g.baseHp / groundDps
            assertTrue("Ground target ${g.title} TTK $ttkSeconds too high", ttkSeconds <= 2.0f)
        }
    }

    @Test
    fun arcadeModeEscalatesToLoopTwoAndIncreasesEnemyScaling() {
        val loop1Boss = BossAiSystem.spawnBoss(BossKind.IRON_LEVIATHAN, Difficulty.VETERAN, arcadeLoop = 1)
        val loop2Boss = BossAiSystem.spawnBoss(BossKind.IRON_LEVIATHAN, Difficulty.VETERAN, arcadeLoop = 2)
        assertTrue(loop2Boss.maxHp > loop1Boss.maxHp)

        val stage4 = MissionCatalog.arcadeStage(4)
        assertEquals(1, stage4.sector)
        assertTrue(stage4.code.contains("L2"))
    }

    @Test
    fun deterministicSplitMix64ReproducesIdenticalSimulationRuns() {
        fun runSample(): Triple<Float, Int, Int> {
            val e = SkyTalonEngine(seed = 1234567L)
            e.startNewGame(GameMode.CAMPAIGN, AircraftId.P38_VALKYRIE, Difficulty.VETERAN)
            repeat(300) { idx ->
                val dx = if (idx % 60 < 30) 0.5f else -0.5f
                e.update(SkyTalonConstants.FIXED_STEP, SimInput(moveDx = dx))
            }
            return Triple(e.player.x, e.score, e.credits)
        }

        val first = runSample()
        val second = runSample()
        assertEquals(first, second)
    }

    @Test
    fun armorLowWarningEmittedAtOrBelowTwentyFivePercent() {
        val player = PlayerState(armor = 40f, maxArmor = 100f, phaseShields = 0)
        val events = mutableListOf<SimEvent>()
        CombatSystems.applyPlayerDamage(20f, player, Difficulty.VETERAN, GameMode.CAMPAIGN, mutableListOf(), events)
        assertEquals(20f, player.armor, 0.01f)
        assertTrue(events.contains(SimEvent.ArmorLowWarn))
    }

    @Test
    fun allBossProjectilesGeneratedStayNormalizedToRequestedSpeed() {
        val speed = 195f
        val fan = BossAiSystem.computeFanPatternVelocities(-90f, 5, 18f, speed)
        for ((vx, vy) in fan) {
            assertEquals(speed, hypot(vx, vy), 0.1f)
        }
        val ring = BossAiSystem.computeRingPatternVelocities(10, 12f, speed)
        for ((vx, vy) in ring) {
            assertEquals(speed, hypot(vx, vy), 0.1f)
        }
    }

    @Test
    fun tallScreenVisibleArenaTopAllowsEnemiesAbove856ToFireAndCloudsToWrapAboveTop() {
        val engine = SkyTalonEngine()
        engine.startNewGame(GameMode.CAMPAIGN, AircraftId.P38_VALKYRIE, Difficulty.VETERAN)
        engine.visibleArenaTop = 1088f
        repeat(100) { engine.update(SkyTalonConstants.FIXED_STEP) }
        engine.enemies.clear()
        engine.projectiles.clear()
        engine.player.mainGunCooldown = 10f

        val scout = EnemyEntity(
            id = 8801,
            kind = EnemyKind.SCOUT,
            x = 270f,
            y = 1000f,
            vx = 0f,
            vy = 0f,
            hp = 200f,
            maxHp = 200f,
            motion = EnemyMotionPattern.STRAIGHT_DOWN,
            fireTimer = 0.01f,
        )
        engine.enemies.add(scout)
        engine.update(SkyTalonConstants.FIXED_STEP)
        assertTrue(
            "Enemy at y=1000 on 20:9 screen (visibleArenaTop=1088) must fire above hardcoded 856f",
            engine.projectiles.any { !it.fromPlayer && it.y > 856f },
        )

        // Cloud wrapping must wrap above visibleArenaTop (1088f), not mid-sky at 856f
        val cloud = engine.clouds.first()
        cloud.y = SkyTalonLayout.ARENA_BOTTOM - cloud.size - 10f
        engine.update(SkyTalonConstants.FIXED_STEP)
        assertTrue(
            "Wrapped cloud y=${cloud.y} must appear above visibleArenaTop (1088f)",
            cloud.y >= 1088f,
        )

        // Victory flyover must NOT snap a player flying above 804u downward on tall screens
        engine.player.y = 950f
        engine.subPhase = MissionSubPhase.VICTORY_FLYOVER
        engine.subPhaseTimer = 1.0f
        engine.update(SkyTalonConstants.FIXED_STEP)
        assertTrue(
            "VICTORY_FLYOVER must keep player ascending above 950u on 20:9, not snap to 804u (got ${engine.player.y})",
            engine.player.y >= 950f,
        )
    }
}
