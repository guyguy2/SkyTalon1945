package com.happypuppy.skytalon1945.sim

import com.happypuppy.skytalon1945.ui.StartupSplashController
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SaveCodecAndThemeTest {

    @Test
    fun roundTripPreservesHighScoresSettingsAndActiveCampaignSlot() {
        val slot = CampaignSlot(
            sector = 2,
            mission = 7,
            aircraftId = AircraftId.F4U_CORSAIR_X,
            difficulty = Difficulty.ELITE,
            score = 48250,
            credits = 3450,
            armor = 112f,
            phaseShields = 3,
            bombs = 4,
            wingmen = 2,
            rollCoolers = 1,
            alwaysTiers = mapOf(
                AlwaysWeaponId.TWIN_AUTOCANNON to 3,
                AlwaysWeaponId.WING_MICRO_MISSILES to 2,
                AlwaysWeaponId.DUAL_PLASMA_BOLTS to 1,
            ),
            unlockedSelectable = setOf(
                SelectableWeaponId.GROUND_ROCKETS,
                SelectableWeaponId.TWIN_RAIL_LASER,
            ),
            activeSelectableWeapon = SelectableWeaponId.TWIN_RAIL_LASER,
        )
        val settings = GameSettings(
            soundEnabled = false,
            musicMode = MusicMode.AMIGA_PAULA,
            hapticsEnabled = false,
            controlScheme = ControlScheme.VIRTUAL_STICK,
            leftHandedDeck = true,
            reducedMotion = true,
        )
        val state = SavedState(
            campaignHighScore = 91200,
            arcadeHighScore = 54300,
            bestCampaignMission = 10,
            activeCampaignSlot = slot,
            settings = settings,
        )

        val encoded = SkyTalonSaveCodec.encode(state)
        val decoded = SkyTalonSaveCodec.decode(encoded)

        assertEquals(91200, decoded.campaignHighScore)
        assertEquals(54300, decoded.arcadeHighScore)
        assertEquals(10, decoded.bestCampaignMission)
        assertEquals(settings, decoded.settings)
        assertEquals(slot, decoded.activeCampaignSlot)
    }

    @Test
    fun corruptAndEmptyStringsFallbackSafelyToDefaults() {
        val defaults = SavedState()
        assertEquals(defaults, SkyTalonSaveCodec.decode(null))
        assertEquals(defaults, SkyTalonSaveCodec.decode(""))
        assertEquals(defaults, SkyTalonSaveCodec.decode("CORRUPT_HEADER\nchs=abc\nslot=1\n"))
        assertEquals(defaults, SkyTalonSaveCodec.decode("ST1945_V1\nchs=-999\nsl_mis=bad\nslot=1"))
    }

    @Test
    fun outOfRangeSlotFieldsClampSafelyOnDecode() {
        val raw = """
            ST1945_V1
            chs=100
            ahs=200
            bm=99
            slot=1
            sl_mis=5
            sl_air=J7W_TEMPEST
            sl_arm=999
            sl_shd=99
            sl_bmb=99
            sl_wng=99
            sl_rol=99
            sl_alw=9,9,9
            sl_unl=GROUND_ROCKETS,UNKNOWN_WEAPON
            sl_act=TWIN_RAIL_LASER
        """.trimIndent()
        val decoded = SkyTalonSaveCodec.decode(raw)
        assertEquals(12, decoded.bestCampaignMission)
        val s = decoded.activeCampaignSlot!!
        assertEquals(2, s.sector)
        assertEquals(85f, s.armor, 0.01f) // J7W max armor
        assertEquals(5, s.phaseShields)
        assertEquals(5, s.bombs)
        assertEquals(2, s.wingmen)
        assertEquals(2, s.rollCoolers)
        assertEquals(4, s.alwaysTiers[AlwaysWeaponId.TWIN_AUTOCANNON])
        assertEquals(setOf(SelectableWeaponId.GROUND_ROCKETS), s.unlockedSelectable)
        assertEquals(SelectableWeaponId.GROUND_ROCKETS, s.activeSelectableWeapon)
    }

    @Test
    fun continueCampaignRestoresHangarShopWithSavedLoadout() {
        val engine = SkyTalonEngine()
        engine.startNewGame(GameMode.CAMPAIGN, AircraftId.F4U_CORSAIR_X, Difficulty.VETERAN)
        engine.currentMission = 6
        engine.credits = 2400
        engine.player.unlockedSelectable.add(SelectableWeaponId.HOMING_AIR_MISSILES)
        engine.player.activeSelectableWeapon = SelectableWeaponId.HOMING_AIR_MISSILES
        val saved = SavedState(
            campaignHighScore = 12000,
            arcadeHighScore = 5000,
            bestCampaignMission = 5,
            activeCampaignSlot = engine.buildCampaignSlot(),
            settings = GameSettings(musicMode = MusicMode.AMIGA_PAULA),
        )

        val restored = SkyTalonEngine()
        restored.applySavedState(saved)
        assertTrue(restored.hasSavedCampaign())
        assertEquals("S2-M6", restored.savedCampaignSummary())
        assertTrue(restored.continueCampaign())
        assertEquals(GamePhase.HANGAR_SHOP, restored.phase)
        assertEquals(6, restored.currentMission)
        assertEquals(2400, restored.credits)
        assertEquals(SelectableWeaponId.HOMING_AIR_MISSILES, restored.player.activeSelectableWeapon)
    }

    @Test
    fun resetAllProgressClearsHighScoresAndCampaignSlotWhileKeepingSettings() {
        val engine = SkyTalonEngine()
        engine.settings = GameSettings(soundEnabled = false, leftHandedDeck = true)
        engine.startNewGame(GameMode.CAMPAIGN, AircraftId.P38_VALKYRIE, Difficulty.VETERAN)
        engine.campaignHighScore = 50000
        engine.arcadeHighScore = 25000
        engine.bestCampaignMission = 8

        engine.resetAllProgress()
        assertEquals(0, engine.campaignHighScore)
        assertEquals(0, engine.arcadeHighScore)
        assertEquals(0, engine.bestCampaignMission)
        assertFalse(engine.hasSavedCampaign())
        assertNull(engine.toSavedState().activeCampaignSlot)
        assertTrue(engine.settings.leftHandedDeck)
    }

    @Test
    fun wcagPrimaryAndSecondaryTextMeetFourPointFiveContrastAcrossOptionASurfaces() {
        val surfaces = listOf(
            ThemeContrastSpec.BG_CANVAS_HEX,
            ThemeContrastSpec.SURFACE_HUD_HEX,
            ThemeContrastSpec.SURFACE_CARD_ELEVATED_HEX,
        )
        for (bg in surfaces) {
            val primaryRatio = ThemeContrastSpec.contrastRatio(ThemeContrastSpec.TEXT_PRIMARY_HEX, bg)
            val secondaryRatio = ThemeContrastSpec.contrastRatio(ThemeContrastSpec.TEXT_SECONDARY_HEX, bg)
            assertTrue("Primary text contrast $primaryRatio < 4.5", primaryRatio >= 4.5)
            assertTrue("Secondary text contrast $secondaryRatio < 4.5", secondaryRatio >= 4.5)
        }
    }

    @Test
    fun wcagAccentColorsMeetThreePointZeroUiContrastAcrossOptionASurfaces() {
        val surfaces = listOf(
            ThemeContrastSpec.BG_CANVAS_HEX,
            ThemeContrastSpec.SURFACE_HUD_HEX,
            ThemeContrastSpec.SURFACE_CARD_ELEVATED_HEX,
        )
        val accents = listOf(
            ThemeContrastSpec.ACCENT_PRIMARY_HEX,
            ThemeContrastSpec.ACCENT_WARN_HEX,
            ThemeContrastSpec.ACCENT_DANGER_HEX,
            ThemeContrastSpec.ACCENT_SUCCESS_HEX,
        )
        for (bg in surfaces) {
            for (accent in accents) {
                val ratio = ThemeContrastSpec.contrastRatio(accent, bg)
                assertTrue("Accent contrast $ratio < 3.0", ratio >= 3.0)
            }
        }
    }

    @Test
    fun separateHighScoresTrackCampaignAndArcadeIndependently() {
        val engine = SkyTalonEngine()
        engine.startNewGame(GameMode.CAMPAIGN, AircraftId.P38_VALKYRIE, Difficulty.VETERAN)
        repeat(100) { engine.update(SkyTalonConstants.FIXED_STEP) }
        engine.pickups.add(PickupEntity(PickupKind.GOLD_BULLION, engine.player.x, engine.player.y, glintTimer = 0.05f))
        engine.update(SkyTalonConstants.FIXED_STEP)
        assertTrue(engine.campaignHighScore >= 2000)
        assertEquals(0, engine.arcadeHighScore)

        engine.startNewGame(GameMode.ARCADE_1945, AircraftId.J7W_TEMPEST, Difficulty.VETERAN)
        repeat(100) { engine.update(SkyTalonConstants.FIXED_STEP) }
        engine.pickups.add(PickupEntity(PickupKind.GOLD_BULLION, engine.player.x, engine.player.y, glintTimer = 0.05f))
        engine.update(SkyTalonConstants.FIXED_STEP)
        assertTrue(engine.arcadeHighScore >= 2000)
    }

    @Test
    fun introAndMenuTransitionsBehavePredictably() {
        val engine = SkyTalonEngine(initialPhase = GamePhase.INTRO)
        engine.finishIntro()
        assertEquals(GamePhase.READY, engine.phase)
        engine.openAircraftSelect(GameMode.ARCADE_1945)
        assertEquals(GamePhase.AIRCRAFT_SELECT, engine.phase)
        assertEquals(GameMode.ARCADE_1945, engine.mode)
        engine.returnToMenu()
        assertEquals(GamePhase.READY, engine.phase)
    }

    @Test
    fun campaignContinueTracksUnclearedMissionOneAndClearedMissionThreeAcrossColdRestart() {
        // Case 1: Start Campaign M1 -> pause -> menu -> continue -> launch must stay on M1 (not skip to M2)
        val fresh = SkyTalonEngine()
        fresh.startNewGame(GameMode.CAMPAIGN, AircraftId.P38_VALKYRIE, Difficulty.VETERAN)
        fresh.pauseGame()
        fresh.returnToMenu()
        assertEquals("S1-M1", fresh.savedCampaignSummary())
        assertTrue(fresh.continueCampaign())
        assertEquals(GamePhase.HANGAR_SHOP, fresh.phase)
        assertEquals(1, fresh.currentMission)
        fresh.startMissionSortie()
        assertEquals(1, fresh.currentMission)

        // Case 2: Clear M3 -> save -> decode into fresh engine -> continue -> launch must start M4
        val prog = SkyTalonEngine()
        prog.startNewGame(GameMode.CAMPAIGN, AircraftId.P38_VALKYRIE, Difficulty.VETERAN)
        prog.currentMission = 3
        prog.startMissionSortie()
        repeat(95) { prog.update(SkyTalonConstants.FIXED_STEP) }
        prog.player.invulnTimer = 60f
        // Advance until all M3 waves have spawned, then wipe enemies to trigger victory flyover
        repeat(1500) { prog.update(SkyTalonConstants.FIXED_STEP) }
        prog.enemies.clear()
        prog.update(SkyTalonConstants.FIXED_STEP)
        assertEquals(MissionSubPhase.VICTORY_FLYOVER, prog.subPhase)
        repeat(120) { prog.update(SkyTalonConstants.FIXED_STEP) }
        assertEquals(GamePhase.MISSION_DEBRIEF, prog.phase)
        assertEquals(3, prog.lastDebrief.mission)
        assertEquals("S1-M4", prog.savedCampaignSummary())

        val encoded = SkyTalonSaveCodec.encode(prog.toSavedState())
        val restored = SkyTalonEngine()
        restored.applySavedState(SkyTalonSaveCodec.decode(encoded))
        assertEquals("S1-M4", restored.savedCampaignSummary())
        assertTrue(restored.continueCampaign())
        assertEquals(GamePhase.HANGAR_SHOP, restored.phase)
        assertEquals(4, restored.currentMission)
        restored.startMissionSortie()
        assertEquals(4, restored.currentMission)
    }

    @Test
    fun filledAccentButtonDarkTextMeetsWcagContrastAndHangarSureUsesBgCanvas() {
        val accents = listOf(
            ThemeContrastSpec.ACCENT_PRIMARY_HEX,
            ThemeContrastSpec.ACCENT_WARN_HEX,
            ThemeContrastSpec.ACCENT_DANGER_HEX,
            ThemeContrastSpec.ACCENT_SUCCESS_HEX,
        )
        for (accent in accents) {
            val ratio = ThemeContrastSpec.contrastRatio(ThemeContrastSpec.BG_CANVAS_HEX, accent)
            assertTrue("BG_CANVAS on accent 0x${accent.toString(16)} contrast $ratio < 4.5", ratio >= 4.5)
        }
        val badRatio = ThemeContrastSpec.contrastRatio(ThemeContrastSpec.TEXT_PRIMARY_HEX, ThemeContrastSpec.ACCENT_DANGER_HEX)
        assertTrue("TEXT_PRIMARY on ACCENT_DANGER is intentionally low contrast ($badRatio < 4.5)", badRatio < 4.5)

        val hangarFile = listOf(
            File("src/main/java/com/happypuppy/skytalon1945/ui/HangarShopOverlay.kt"),
            File("app/src/main/java/com/happypuppy/skytalon1945/ui/HangarShopOverlay.kt"),
        ).first { it.exists() }.readText()
        assertTrue(
            "HangarShopOverlay SURE? confirmation must render text in BG_CANVAS on ACCENT_DANGER",
            hangarFile.contains("if (pendingSellConfirm == w) GameUiPalette.BG_CANVAS else GameUiPalette.TEXT_PRIMARY"),
        )
    }

    @Test
    fun startupSplashEntersRevealingUnderlyingPhaseBeforeFinishing() {
        val splash = StartupSplashController()
        var sawRevealWhileActive = false
        repeat(60) {
            splash.step(0.03f, reducedMotion = false)
            if (splash.isActive && splash.isRevealingUnderlying) {
                sawRevealWhileActive = true
                assertEquals(0f, splash.contentAlpha, 0.001f)
                assertTrue(splash.backdropAlpha > 0f && splash.backdropAlpha < 1f)
            }
        }
        assertTrue("Splash must enter isRevealingUnderlying while still active", sawRevealWhileActive)
        assertFalse(splash.isActive)
    }
}
