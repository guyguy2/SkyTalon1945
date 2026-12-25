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
        val dpPerWorldUnitAt411Dp = 411f / SkyTalonLayout.WORLD_W

        assertTrue(rightDeck.rollButton.w * dpPerWorldUnitAt411Dp >= 48f && rightDeck.rollButton.h * dpPerWorldUnitAt411Dp >= 48f)
        assertTrue(rightDeck.bombButton.w * dpPerWorldUnitAt411Dp >= 48f && rightDeck.bombButton.h * dpPerWorldUnitAt411Dp >= 48f)
        assertTrue(rightDeck.superButton.w * dpPerWorldUnitAt411Dp >= 48f && rightDeck.superButton.h * dpPerWorldUnitAt411Dp >= 48f)
        assertTrue(rightDeck.weapButton.h * dpPerWorldUnitAt411Dp >= 48f)
        val rollToBombGap = rightDeck.bombButton.x - (rightDeck.rollButton.x + rightDeck.rollButton.w)
        val bombToSuperGap = rightDeck.superButton.x - (rightDeck.bombButton.x + rightDeck.bombButton.w)
        assertTrue("Action button gap $rollToBombGap must be >= 8dp at 411dp", rollToBombGap * dpPerWorldUnitAt411Dp >= 8f)
        assertTrue("Action button gap $bombToSuperGap must be >= 8dp at 411dp", bombToSuperGap * dpPerWorldUnitAt411Dp >= 8f)
        assertTrue(rightDeck.rollButton.x > rightDeck.weapButton.x)
        assertTrue(leftDeck.rollButton.x < leftDeck.weapButton.x)
        assertTrue(SkyTalonLayout.PAUSE_BUTTON_RECT.w * dpPerWorldUnitAt411Dp >= 48f && SkyTalonLayout.PAUSE_BUTTON_RECT.h * dpPerWorldUnitAt411Dp >= 48f)
    }

    @Test
    fun highRefreshZeroSubstepFramesLatchDiscreteActionsAndRelativeDragDeltas() {
        val engine = SkyTalonEngine()
        engine.startNewGame(GameMode.CAMPAIGN, AircraftId.P38_VALKYRIE, Difficulty.VETERAN)
        repeat(100) { engine.update(SkyTalonConstants.FIXED_STEP) }
        assertEquals(MissionSubPhase.COMBAT, engine.subPhase)

        val startX = engine.player.x
        // First 120 Hz frame (dt = 1/120 < 1/60): executes 0 substeps, must latch roll + relative drag
        engine.update(1f / 120f, SimInput(moveDx = 24f, useRelativeDelta = true, triggerRoll = true))
        // Second 120 Hz frame with empty input: reaches 1/60 accumulator and must consume latched inputs
        engine.update(1f / 120f, SimInput())

        assertTrue("Latched roll from 0-substep 120 Hz frame must fire on next substep", engine.player.isRolling)
        assertEquals(startX + 24f, engine.player.x, 0.01f)
    }

    @Test
    fun restartCurrentMissionRevertsScoreCreditsArmorBombsAndWeaponsToSortieStart() {
        val engine = SkyTalonEngine()
        engine.startNewGame(GameMode.CAMPAIGN, AircraftId.P38_VALKYRIE, Difficulty.VETERAN)
        val startScore = engine.score
        val startCredits = engine.credits
        val startArmor = engine.player.armor
        val startShields = engine.player.phaseShields
        val startBombs = engine.player.bombs
        val startRollCooldown = engine.player.rollCooldownTimer

        // Advance into combat, take damage, spend bomb, earn kills/credits/gold
        repeat(100) { engine.update(SkyTalonConstants.FIXED_STEP) }
        engine.player.phaseShields = 0
        engine.player.armor = 35f
        engine.update(SkyTalonConstants.FIXED_STEP, SimInput(triggerBomb = true))
        engine.pickups.add(PickupEntity(PickupKind.GOLD_BULLION, engine.player.x, engine.player.y, glintTimer = 0.05f))
        engine.update(SkyTalonConstants.FIXED_STEP)
        assertTrue(engine.score > startScore)
        assertTrue(engine.credits > startCredits)
        assertEquals(startBombs - 1, engine.player.bombs)

        // Pause -> Restart Mission must revert all sortie-start state cleanly
        engine.pauseGame()
        engine.restartCurrentMission()
        assertEquals(GamePhase.PLAYING, engine.phase)
        assertEquals(MissionSubPhase.CARRIER_LAUNCH, engine.subPhase)
        assertEquals(startScore, engine.score)
        assertEquals(startCredits, engine.credits)
        assertEquals(startArmor, engine.player.armor, 0.01f)
        assertEquals(startShields, engine.player.phaseShields)
        assertEquals(startBombs, engine.player.bombs)
        assertEquals(startRollCooldown, engine.player.rollCooldownTimer, 0.01f)
    }

    @Test
    fun safeInsetsShiftTopHudPauseAndBottomActionDeckInwardWithoutStaticDeadZone() {
        // 20:9 Pixel 10 (540 x 1212) with 64u top cutout inset and 32u bottom gesture inset
        val worldH = 1212f
        val topInset = 64f
        val bottomInset = 32f
        val barY = SkyTalonLayout.computeHudBarY(worldH, topInset)
        val pauseRect = SkyTalonLayout.computePauseButtonRect(worldH, topInset)
        val deck = SkyTalonLayout.computeActionDeck(leftHandedDeck = false, bottomInset = bottomInset)
        val arenaTop = SkyTalonLayout.computeVisibleArenaTop(worldH, topInset)
        val arenaBottom = SkyTalonLayout.computeVisibleArenaBottom(bottomInset)

        // Top HUD sits cleanly below cutout band
        assertTrue("HUD top ${barY + SkyTalonLayout.HUD_HEIGHT} must be <= ${worldH - topInset}", barY + SkyTalonLayout.HUD_HEIGHT <= worldH - topInset + 0.01f)
        assertEquals(barY - SkyTalonLayout.BOSS_BANNER_HEIGHT, arenaTop, 0.01f)
        // Bottom action buttons sit cleanly above gesture band
        assertTrue("ROLL button bottom ${deck.rollButton.y} must clear bottomInset ($bottomInset)", deck.rollButton.y >= bottomInset + 8f)
        assertTrue("WEAP button bottom ${deck.weapButton.y} must clear bottomInset ($bottomInset)", deck.weapButton.y >= bottomInset + 8f)
        assertEquals(SkyTalonLayout.DECK_HEIGHT + bottomInset, arenaBottom, 0.01f)
        // F12: Upper-right arena spot (500, 925) must NOT hit live pause rect on 540x1212
        assertFalse("Point (500, 925) in upper-right arena must not be a pause hit on 20:9", pauseRect.contains(500f, 925f))
        assertTrue("Live pause rect center must hit pause", pauseRect.contains(pauseRect.centerX, pauseRect.centerY))
        // F15: Visible arena top formula is pure function of unshaken worldH + topInset (shake invariant)
        assertEquals(arenaTop, SkyTalonLayout.computeVisibleArenaTop(worldH, topInset), 0.001f)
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
