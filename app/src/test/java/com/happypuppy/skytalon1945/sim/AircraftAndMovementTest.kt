package com.happypuppy.skytalon1945.sim

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AircraftAndMovementTest {

    @Test
    fun threeSelectableAircraftHaveDistinctSpeedAndArmorSpecs() {
        val valkyrie = AircraftCatalog.specFor(AircraftId.P38_VALKYRIE)
        val corsair = AircraftCatalog.specFor(AircraftId.F4U_CORSAIR_X)
        val tempest = AircraftCatalog.specFor(AircraftId.J7W_TEMPEST)

        assertEquals(310f, valkyrie.speed, 0.01f)
        assertEquals(100f, valkyrie.baseArmor, 0.01f)

        assertEquals(275f, corsair.speed, 0.01f)
        assertEquals(125f, corsair.baseArmor, 0.01f)

        assertEquals(350f, tempest.speed, 0.01f)
        assertEquals(85f, tempest.baseArmor, 0.01f)
        assertTrue(tempest.speed > valkyrie.speed && valkyrie.speed > corsair.speed)
    }

    @Test
    fun relativeDragAndVirtualStickClampPlayerWithinArenaBounds() {
        val engine = SkyTalonEngine(initialPhase = GamePhase.PLAYING)
        engine.startNewGame(GameMode.CAMPAIGN, AircraftId.P38_VALKYRIE, Difficulty.VETERAN)
        // Advance past carrier launch (1.5 s)
        repeat(100) { engine.update(SkyTalonConstants.FIXED_STEP) }
        assertEquals(MissionSubPhase.COMBAT, engine.subPhase)

        engine.update(SkyTalonConstants.FIXED_STEP, SimInput(moveDx = -2000f, moveDy = -2000f, useRelativeDelta = true))
        assertEquals(SkyTalonLayout.PLAYER_MIN_X, engine.player.x, 0.01f)
        assertEquals(SkyTalonLayout.PLAYER_MIN_Y, engine.player.y, 0.01f)

        engine.update(SkyTalonConstants.FIXED_STEP, SimInput(moveDx = 2000f, moveDy = 2000f, useRelativeDelta = true))
        assertEquals(SkyTalonLayout.PLAYER_MAX_X, engine.player.x, 0.01f)
        assertEquals(SkyTalonLayout.PLAYER_MAX_Y, engine.player.y, 0.01f)
    }

    @Test
    fun carrierTakeoffGrantsInvulnerabilityAndAdvancesToCombat() {
        val engine = SkyTalonEngine()
        engine.startNewGame(GameMode.CAMPAIGN, AircraftId.F4U_CORSAIR_X, Difficulty.VETERAN)
        assertEquals(MissionSubPhase.CARRIER_LAUNCH, engine.subPhase)
        assertTrue(engine.player.isInvulnerable)

        repeat(95) { engine.update(SkyTalonConstants.FIXED_STEP) }
        assertEquals(MissionSubPhase.COMBAT, engine.subPhase)
    }

    @Test
    fun loopRollGrantsFullInvulnerabilityForPoint85Seconds() {
        val engine = SkyTalonEngine()
        engine.startNewGame(GameMode.CAMPAIGN, AircraftId.P38_VALKYRIE, Difficulty.VETERAN)
        repeat(100) { engine.update(SkyTalonConstants.FIXED_STEP) }
        engine.player.phaseShields = 0

        engine.update(SkyTalonConstants.FIXED_STEP, SimInput(triggerRoll = true))
        assertTrue(engine.player.isRolling)
        assertTrue(engine.player.isInvulnerable)

        val beforeArmor = engine.player.armor
        val events = mutableListOf<SimEvent>()
        val dead = CombatSystems.applyPlayerDamage(
            rawDamage = 40f,
            player = engine.player,
            difficulty = Difficulty.VETERAN,
            mode = GameMode.CAMPAIGN,
            popups = engine.popups,
            events = events,
        )
        assertFalse(dead)
        assertEquals(beforeArmor, engine.player.armor, 0.01f)

        // Advance past 0.85 s roll duration
        repeat(55) { engine.update(SkyTalonConstants.FIXED_STEP) }
        assertFalse(engine.player.isRolling)
    }

    @Test
    fun campaignRollCoolersReduceCooldownDownToThreeSeconds() {
        assertEquals(4.5f, CombatSystems.effectiveRollCooldown(0), 0.01f)
        assertEquals(3.75f, CombatSystems.effectiveRollCooldown(1), 0.01f)
        assertEquals(3.0f, CombatSystems.effectiveRollCooldown(2), 0.01f)
        assertEquals(3.0f, CombatSystems.effectiveRollCooldown(5), 0.01f)
    }

    @Test
    fun arcadeModeUsesRollChargesAndAwardsBonusChargeEvery15kPoints() {
        val engine = SkyTalonEngine()
        engine.startNewGame(GameMode.ARCADE_1945, AircraftId.J7W_TEMPEST, Difficulty.VETERAN)
        repeat(100) { engine.update(SkyTalonConstants.FIXED_STEP) }

        assertEquals(3, engine.player.arcadeRollCharges)
        assertTrue(CombatSystems.triggerLoopRoll(engine.player, GameMode.ARCADE_1945, mutableListOf()))
        assertEquals(2, engine.player.arcadeRollCharges)

        // Clear roll state and collect enough peak Gold Bullion bars to pass 15,000 pts
        engine.player.rollTimer = 0f
        engine.player.arcadeRollCharges = 1
        repeat(8) {
            engine.pickups.add(
                PickupEntity(
                    kind = PickupKind.GOLD_BULLION,
                    x = engine.player.x,
                    y = engine.player.y,
                    glintTimer = 0.05f,
                )
            )
            engine.update(SkyTalonConstants.FIXED_STEP)
        }
        assertTrue(engine.score >= 15000)
        assertEquals(2, engine.player.arcadeRollCharges)
    }

    @Test
    fun actionDeckLayoutRespectsMinimumTouchSizesAndLeftHandedSwap() {
        val rightDeck = SkyTalonLayout.computeActionDeck(leftHandedDeck = false)
        val leftDeck = SkyTalonLayout.computeActionDeck(leftHandedDeck = true)

        assertTrue(rightDeck.rollButton.w >= 56f && rightDeck.rollButton.h >= 56f)
        assertTrue(rightDeck.bombButton.w >= 56f && rightDeck.bombButton.h >= 56f)
        assertTrue(rightDeck.superButton.w >= 56f && rightDeck.superButton.h >= 56f)
        assertTrue(rightDeck.weapButton.h >= 52f)
        assertTrue(rightDeck.rollButton.x > rightDeck.weapButton.x)
        assertTrue(leftDeck.rollButton.x < leftDeck.weapButton.x)
        assertTrue(SkyTalonLayout.PAUSE_BUTTON_RECT.w >= 48f && SkyTalonLayout.PAUSE_BUTTON_RECT.h >= 48f)
    }

    @Test
    fun fixedTimestepAccumulatorClampsLargeDeltaTimes() {
        val engine = SkyTalonEngine()
        engine.startNewGame(GameMode.CAMPAIGN, AircraftId.P38_VALKYRIE, Difficulty.VETERAN)
        // Giant 10-second dt hitch should be clamped to MAX_FRAME_DT (0.05 s), staying inside CARRIER_LAUNCH
        engine.update(10.0f)
        assertEquals(MissionSubPhase.CARRIER_LAUNCH, engine.subPhase)
    }

    @Test
    fun pauseAndResumeStateTransitionsWorkCleanly() {
        val engine = SkyTalonEngine()
        engine.startNewGame(GameMode.CAMPAIGN, AircraftId.P38_VALKYRIE, Difficulty.VETERAN)
        engine.pauseGame()
        assertEquals(GamePhase.PAUSED, engine.phase)
        val tBefore = engine.scrollOffset
        engine.update(0.2f)
        assertEquals(tBefore, engine.scrollOffset, 0.001f)
        engine.resumeGame()
        assertEquals(GamePhase.PLAYING, engine.phase)
    }
}
