package com.happypuppy.skytalon1945.sim

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BossTransformAndGoldGlintTest {

    @Test
    fun allThreeSectorBossesTransformAtFiftyPercentHp() {
        for (kind in BossKind.entries) {
            val boss = BossAiSystem.spawnBoss(kind, Difficulty.VETERAN, arcadeLoop = 1)
            boss.enteredArena = true
            assertEquals(1, boss.phase)
            assertFalse(boss.hasTransformed)

            val projectiles = mutableListOf(
                ProjectileEntity(ProjectileKind.ENEMY_ORB, false, CombatLayer.AIR, 200f, 500f, 0f, -100f, 20f, 5f)
            )
            val events = mutableListOf<SimEvent>()
            val popups = mutableListOf<FloatingTextFx>()

            boss.hp = boss.maxHp * 0.50f
            val triggered = BossAiSystem.checkAndTriggerTransformation(boss, projectiles, events, popups)
            assertTrue(triggered)
            assertEquals(2, boss.phase)
            assertTrue(boss.hasTransformed)
            assertTrue(boss.isInvulnerable)
            assertTrue(projectiles.none { !it.fromPlayer && it.alive })
            assertTrue(events.any { it == SimEvent.BossTransformStarted(kind) })
            if (kind == BossKind.AETHER_FORTRESS) {
                assertEquals(4, boss.shieldOrbs.size)
            }
        }
    }

    @Test
    fun wipingFivePlaneRedAceSquadronSpawnsCyclingPowCapsule() {
        val engine = SkyTalonEngine()
        engine.startNewGame(GameMode.CAMPAIGN, AircraftId.P38_VALKYRIE, Difficulty.VETERAN)
        repeat(95) { engine.update(SkyTalonConstants.FIXED_STEP) }

        // Mission 1 has a 5-plane RED_ACE wave at t = 4.2 s (squadId = 101)
        repeat(260) { engine.update(SkyTalonConstants.FIXED_STEP) }
        val squad = engine.enemies.filter { it.squadId == 101 }
        assertTrue(squad.isNotEmpty())

        // Bomb remaining Red Aces -> guarantees POW capsule spawn
        engine.player.bombs = 1
        engine.update(SkyTalonConstants.FIXED_STEP, SimInput(triggerBomb = true))
        assertTrue(engine.pickups.any { it.kind == PickupKind.POW_CAPSULE })
    }

    @Test
    fun powCapsuleCyclesThroughAllFiveRewardKindsEveryOnePointEightSeconds() {
        val capsule = PickupEntity(PickupKind.POW_CAPSULE, 270f, 700f)
        val seen = mutableSetOf<PowCycleKind>()
        val list = mutableListOf(capsule)
        val player = PlayerState(x = 50f, y = 200f) // keep away from pickup

        repeat(6) {
            seen.add(capsule.currentPowKind)
            CombatSystems.updatePickups(
                dt = 1.81f,
                pickups = list,
                player = player,
                mode = GameMode.ARCADE_1945,
                difficulty = Difficulty.VETERAN,
                glintChain = 0,
                popups = mutableListOf(),
                events = mutableListOf(),
                onGrantReward = { _, _, _ -> },
            )
            capsule.y = 700f
            capsule.alive = true
        }
        assertEquals(5, seen.size)
    }

    @Test
    fun goldBullionPeakGlintAwards2000PtsAnd350CreditsVs500OffGlint() {
        val player = PlayerState(x = 270f, y = 300f)
        var lastScore = 0
        var lastCr = 0
        var lastChain = 0

        // Peak glint (0.05 s inside [0..0.28 s] window)
        val peakBar = PickupEntity(PickupKind.GOLD_BULLION, 270f, 300f, glintTimer = 0.05f)
        assertTrue(peakBar.isPeakGlint)
        CombatSystems.updatePickups(
            dt = 0.01f,
            pickups = mutableListOf(peakBar),
            player = player,
            mode = GameMode.CAMPAIGN,
            difficulty = Difficulty.VETERAN,
            glintChain = 0,
            popups = mutableListOf(),
            events = mutableListOf(),
        ) { s, cr, ch ->
            lastScore = s
            lastCr = cr
            lastChain = ch
        }
        assertEquals(2000, lastScore)
        assertEquals(350, lastCr)
        assertEquals(1, lastChain)

        // Off-glint (0.60 s outside [0..0.28 s] window)
        val offBar = PickupEntity(PickupKind.GOLD_BULLION, 270f, 300f, glintTimer = 0.60f)
        assertFalse(offBar.isPeakGlint)
        CombatSystems.updatePickups(
            dt = 0.01f,
            pickups = mutableListOf(offBar),
            player = player,
            mode = GameMode.CAMPAIGN,
            difficulty = Difficulty.VETERAN,
            glintChain = lastChain,
            popups = mutableListOf(),
            events = mutableListOf(),
        ) { s, cr, ch ->
            lastScore = s
            lastCr = cr
            lastChain = ch
        }
        assertEquals(500, lastScore)
        assertEquals(100, lastCr)
        assertEquals(0, lastChain)
    }

    @Test
    fun wingmanSacrificeRescuesPlayerFromLethalHit() {
        val player = PlayerState(armor = 15f, maxArmor = 100f, phaseShields = 0, wingmen = 1)
        val events = mutableListOf<SimEvent>()
        val dead = CombatSystems.applyPlayerDamage(30f, player, Difficulty.VETERAN, GameMode.CAMPAIGN, mutableListOf(), events)
        assertFalse(dead)
        assertEquals(0, player.wingmen)
        assertEquals(25f, player.armor, 0.01f)
        assertTrue(player.isInvulnerable)
        assertTrue(events.contains(SimEvent.WingmanSacrificed))
    }

    @Test
    fun lethalHitWithNoShieldsAndNoWingmenTriggersGameOver() {
        val engine = SkyTalonEngine()
        engine.startNewGame(GameMode.CAMPAIGN, AircraftId.J7W_TEMPEST, Difficulty.VETERAN)
        repeat(120) { engine.update(SkyTalonConstants.FIXED_STEP) }
        engine.player.phaseShields = 0
        engine.player.wingmen = 0
        engine.player.invulnTimer = 0f
        engine.player.armor = 10f

        engine.projectiles.add(
            ProjectileEntity(ProjectileKind.ENEMY_ORB, false, CombatLayer.AIR, engine.player.x, engine.player.y, 0f, -100f, 25f, 6f)
        )
        engine.update(SkyTalonConstants.FIXED_STEP)
        assertEquals(GamePhase.GAME_OVER, engine.phase)
    }

    @Test
    fun defeatingSectorBossTransitionsThroughVictoryFlyoverToDebrief() {
        val engine = SkyTalonEngine()
        engine.startNewGame(GameMode.CAMPAIGN, AircraftId.P38_VALKYRIE, Difficulty.VETERAN)
        engine.currentMission = 4
        engine.startMissionSortie()
        repeat(95) { engine.update(SkyTalonConstants.FIXED_STEP) }
        engine.player.invulnTimer = 20f

        // Advance past bossSpawnTime (11.5s) + entry descent (~2s)
        val def = engine.currentMissionDef()
        repeat(820) { engine.update(SkyTalonConstants.FIXED_STEP) }
        engine.enemies.clear()
        val b = engine.boss!!
        b.enteredArena = true
        b.transformTimer = 0f
        b.hp = 1f
        engine.player.bombs = 1
        engine.update(SkyTalonConstants.FIXED_STEP, SimInput(triggerBomb = true))

        assertEquals(MissionSubPhase.VICTORY_FLYOVER, engine.subPhase)
        repeat(120) { engine.update(SkyTalonConstants.FIXED_STEP) }
        assertEquals(GamePhase.MISSION_DEBRIEF, engine.phase)
        assertEquals(def.missionNumber, engine.lastDebrief.mission)
        assertTrue("Boss Gold Bullion drop must be collected during VICTORY_FLYOVER", engine.lastDebrief.goldBarsCollected >= 1)
    }

    @Test
    fun clearingMissionTwelveCompletesCampaignWithVictoryPhase() {
        val engine = SkyTalonEngine()
        engine.startNewGame(GameMode.CAMPAIGN, AircraftId.P38_VALKYRIE, Difficulty.VETERAN)
        engine.currentMission = 12
        engine.startMissionSortie()
        repeat(95) { engine.update(SkyTalonConstants.FIXED_STEP) }
        engine.player.invulnTimer = 20f
        repeat(860) { engine.update(SkyTalonConstants.FIXED_STEP) }
        engine.enemies.clear()
        val b = engine.boss!!
        b.enteredArena = true
        b.transformTimer = 0f
        b.hp = 1f
        engine.player.bombs = 1
        engine.update(SkyTalonConstants.FIXED_STEP, SimInput(triggerBomb = true))

        repeat(120) { engine.update(SkyTalonConstants.FIXED_STEP) }
        assertEquals(GamePhase.VICTORY, engine.phase)
    }

    @Test
    fun arcadeModePowUpgradesMainAutocannonPermanentlyForRun() {
        val player = PlayerState()
        assertEquals(1, player.alwaysTiers[AlwaysWeaponId.TWIN_AUTOCANNON])
        val capsule = PickupEntity(PickupKind.POW_CAPSULE, player.x, player.y, powCycleIndex = 0)
        assertEquals(PowCycleKind.WEAPON_UP, capsule.currentPowKind)
        CombatSystems.updatePickups(
            dt = 0.01f,
            pickups = mutableListOf(capsule),
            player = player,
            mode = GameMode.ARCADE_1945,
            difficulty = Difficulty.VETERAN,
            glintChain = 0,
            popups = mutableListOf(),
            events = mutableListOf(),
            onGrantReward = { _, _, _ -> },
        )
        assertEquals(2, player.alwaysTiers[AlwaysWeaponId.TWIN_AUTOCANNON])
    }

    @Test
    fun playerProjectileCrossingBossFiftyPercentHpWithActiveEnemyBulletsDoesNotThrowCme() {
        val engine = SkyTalonEngine()
        engine.startNewGame(GameMode.CAMPAIGN, AircraftId.P38_VALKYRIE, Difficulty.VETERAN)
        engine.currentMission = 4
        engine.startMissionSortie()
        repeat(95) { engine.update(SkyTalonConstants.FIXED_STEP) }
        engine.player.invulnTimer = 20f
        repeat(820) { engine.update(SkyTalonConstants.FIXED_STEP) }

        engine.enemies.clear()
        engine.projectiles.clear()
        engine.player.mainGunCooldown = 10f

        val b = engine.boss!!
        b.enteredArena = true
        b.hasTransformed = false
        b.phase = 1
        b.transformTimer = 0f
        b.hp = b.maxHp * 0.50f + 5f

        engine.projectiles.add(
            ProjectileEntity(ProjectileKind.ENEMY_ORB, false, CombatLayer.AIR, 100f, 500f, 0f, -100f, 20f, 6f)
        )
        engine.projectiles.add(
            ProjectileEntity(ProjectileKind.VULCAN, true, CombatLayer.DUAL, b.x, b.y, 0f, 0f, 25f, 6f)
        )

        engine.update(SkyTalonConstants.FIXED_STEP)

        assertTrue(engine.boss != null)
        assertEquals(2, engine.boss!!.phase)
        assertTrue(engine.boss!!.hasTransformed)
        assertTrue(engine.boss!!.isInvulnerable)
        assertTrue(engine.projectiles.none { !it.fromPlayer })
    }

    @Test
    fun playerProjectileDefeatingBossWithActiveEnemyBulletsDoesNotThrowCme() {
        val engine = SkyTalonEngine()
        engine.startNewGame(GameMode.CAMPAIGN, AircraftId.P38_VALKYRIE, Difficulty.VETERAN)
        engine.currentMission = 4
        engine.startMissionSortie()
        repeat(95) { engine.update(SkyTalonConstants.FIXED_STEP) }
        engine.player.invulnTimer = 20f
        repeat(820) { engine.update(SkyTalonConstants.FIXED_STEP) }

        engine.enemies.clear()
        engine.projectiles.clear()
        engine.player.mainGunCooldown = 10f

        val b = engine.boss!!
        b.enteredArena = true
        b.hasTransformed = true
        b.phase = 2
        b.transformTimer = 0f
        b.hp = 10f
        engine.drainEvents(mutableListOf())

        engine.projectiles.add(
            ProjectileEntity(ProjectileKind.ENEMY_ORB, false, CombatLayer.AIR, 100f, 500f, 0f, -100f, 20f, 6f)
        )
        engine.projectiles.add(
            ProjectileEntity(ProjectileKind.VULCAN, true, CombatLayer.DUAL, b.x, b.y, 0f, 0f, 25f, 6f)
        )

        engine.update(SkyTalonConstants.FIXED_STEP)

        val events = mutableListOf<SimEvent>()
        engine.drainEvents(events)

        assertTrue(engine.boss == null)
        assertTrue(engine.projectiles.none { !it.fromPlayer })
        assertTrue(events.contains(SimEvent.BossDefeated(BossKind.IRON_LEVIATHAN)))
    }

    @Test
    fun multiplePlayerProjectilesOnBossKillingFrameDoNotHitDeadBoss() {
        val engine = SkyTalonEngine()
        engine.startNewGame(GameMode.CAMPAIGN, AircraftId.P38_VALKYRIE, Difficulty.VETERAN)
        engine.currentMission = 12
        engine.startMissionSortie()
        repeat(95) { engine.update(SkyTalonConstants.FIXED_STEP) }
        engine.player.invulnTimer = 20f
        repeat(860) { engine.update(SkyTalonConstants.FIXED_STEP) }

        engine.enemies.clear()
        engine.projectiles.clear()

        val b = engine.boss!!
        b.enteredArena = true
        b.hasTransformed = true
        b.phase = 2
        b.transformTimer = 0f
        b.hp = 10f
        b.shieldOrbs.clear()
        b.shieldOrbs.add(BossShieldOrb(angleRad = 0f, hp = 90f, maxHp = 90f))

        engine.player.chargeMeter = 0f
        engine.player.mainGunCooldown = 10f

        engine.projectiles.add(
            ProjectileEntity(ProjectileKind.VULCAN, true, CombatLayer.DUAL, b.x, b.y, 0f, 0f, 25f, 6f)
        )
        engine.projectiles.add(
            ProjectileEntity(ProjectileKind.VULCAN, true, CombatLayer.DUAL, b.x, b.y, 0f, 0f, 25f, 6f)
        )
        engine.projectiles.add(
            ProjectileEntity(ProjectileKind.VULCAN, true, CombatLayer.DUAL, b.x + 86f, b.y, 0f, 0f, 25f, 6f)
        )
        engine.projectiles.add(
            ProjectileEntity(ProjectileKind.ENEMY_ORB, false, CombatLayer.AIR, 100f, 500f, 0f, -100f, 20f, 6f)
        )

        engine.update(SkyTalonConstants.FIXED_STEP)

        assertTrue(engine.boss == null)
        assertTrue(engine.projectiles.none { !it.fromPlayer })
        assertEquals(2, engine.projectiles.count { it.fromPlayer })
        assertTrue(engine.player.chargeMeter < SkyTalonConstants.CHARGE_PER_HIT * 1.5f)
    }
}
