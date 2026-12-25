package com.happypuppy.skytalon1945.sim

/**
 * Pure-Kotlin registry of Sky Talon 1945 icon controls per common_ui/STANDARDS.md Section 2.4.
 * Zero android.* or com.badlogic.gdx.* imports so JVM tests verify touch targets, gaps,
 * non-overlap, and contentDescriptions deterministically.
 */
enum class SkyTalonControlTier {
    ICON_ONLY,
    ICON_AND_LABEL,
}

enum class SkyTalonControlScreen {
    HUD,
    TITLE,
    AIRCRAFT_SELECT,
    PAUSE,
    DEBRIEF,
    END,
    HANGAR,
    HOW_TO_PLAY,
    SETTINGS,
    ABOUT,
}

data class SkyTalonIconControlSpec(
    val id: String,
    val screen: SkyTalonControlScreen,
    val contentDescription: String,
    val tier: SkyTalonControlTier,
    val bounds: UiRect,
    val hasToggleVisualState: Boolean = false,
)

object SkyTalonUiControls {
    const val MIN_TOUCH_TARGET: Float = 64f
    const val MIN_GAP: Float = 11f

    fun controlsForViewport(worldW: Float = 540f, worldH: Float = 960f): List<SkyTalonIconControlSpec> {
        val m = SkyTalonModalLayouts()
        val list = mutableListOf<SkyTalonIconControlSpec>()

        // HUD Pause (Tier 1 icon-only bars)
        list += SkyTalonIconControlSpec(
            id = "hud_pause",
            screen = SkyTalonControlScreen.HUD,
            contentDescription = "Pause sortie",
            tier = SkyTalonControlTier.ICON_ONLY,
            bounds = UiRect(
                SkyTalonLayout.PAUSE_BTN_X,
                SkyTalonLayout.PAUSE_BTN_Y,
                SkyTalonLayout.PAUSE_BTN_SIZE,
                SkyTalonLayout.PAUSE_BTN_SIZE,
            ),
        )

        // Title modal
        m.recomputeTitle(0f, 0f, worldW, worldH, hasSave = true)
        list += SkyTalonIconControlSpec("title_how_to", SkyTalonControlScreen.TITLE, "How to play", SkyTalonControlTier.ICON_AND_LABEL, m.titleHowToRect.copy())
        list += SkyTalonIconControlSpec("title_settings", SkyTalonControlScreen.TITLE, "Open settings", SkyTalonControlTier.ICON_AND_LABEL, m.titleSettingsRect.copy())
        list += SkyTalonIconControlSpec("title_about", SkyTalonControlScreen.TITLE, "About Sky Talon 1945", SkyTalonControlTier.ICON_AND_LABEL, m.titleAboutRect.copy())

        // Aircraft Select modal
        m.recomputeAircraftSelect(0f, 0f, worldW, worldH)
        list += SkyTalonIconControlSpec("select_back", SkyTalonControlScreen.AIRCRAFT_SELECT, "Back to title", SkyTalonControlTier.ICON_AND_LABEL, m.selectBackRect.copy())

        // Pause modal
        m.recomputePause(0f, 0f, worldW, worldH)
        list += SkyTalonIconControlSpec("pause_restart", SkyTalonControlScreen.PAUSE, "Restart mission", SkyTalonControlTier.ICON_AND_LABEL, m.secondaryModalBtn.copy())
        list += SkyTalonIconControlSpec("pause_settings", SkyTalonControlScreen.PAUSE, "Open settings", SkyTalonControlTier.ICON_AND_LABEL, m.tertiaryModalBtn.copy())
        list += SkyTalonIconControlSpec("pause_main_menu", SkyTalonControlScreen.PAUSE, "Return to main menu", SkyTalonControlTier.ICON_AND_LABEL, m.quaternaryModalBtn.copy())

        // Debrief & End modals
        m.recomputeDebrief(0f, 0f, worldW, worldH)
        list += SkyTalonIconControlSpec("debrief_main_menu", SkyTalonControlScreen.DEBRIEF, "Return to main menu", SkyTalonControlTier.ICON_AND_LABEL, m.secondaryModalBtn.copy())
        m.recomputeEnd(0f, 0f, worldW, worldH)
        list += SkyTalonIconControlSpec("end_main_menu", SkyTalonControlScreen.END, "Return to main menu", SkyTalonControlTier.ICON_AND_LABEL, m.secondaryModalBtn.copy())

        // Hangar Shop
        val hangar = HangarModalLayout()
        hangar.recompute(0f, 0f, worldW, worldH, HangarTab.ALWAYS_ON, 0)
        list += SkyTalonIconControlSpec("hangar_main_menu", SkyTalonControlScreen.HANGAR, "Save and return to main menu", SkyTalonControlTier.ICON_AND_LABEL, hangar.menuRect.copy())

        // How To Play modal
        m.recomputeHowToPlay(0f, 0f, worldW, worldH)
        list += SkyTalonIconControlSpec("howto_close", SkyTalonControlScreen.HOW_TO_PLAY, "Close how to play", SkyTalonControlTier.ICON_ONLY, m.topCloseRect.copy())

        // Settings modal
        m.recomputeSettings(0f, 0f, worldW, worldH)
        list += SkyTalonIconControlSpec("settings_close", SkyTalonControlScreen.SETTINGS, "Close settings", SkyTalonControlTier.ICON_ONLY, m.topCloseRect.copy())
        list += SkyTalonIconControlSpec("settings_sound", SkyTalonControlScreen.SETTINGS, "Toggle sound effects", SkyTalonControlTier.ICON_AND_LABEL, m.setSoundRect.copy(), hasToggleVisualState = true)
        list += SkyTalonIconControlSpec("settings_music", SkyTalonControlScreen.SETTINGS, "Cycle music mode", SkyTalonControlTier.ICON_AND_LABEL, m.setMusicRect.copy(), hasToggleVisualState = true)
        list += SkyTalonIconControlSpec("settings_haptics", SkyTalonControlScreen.SETTINGS, "Toggle haptic feedback", SkyTalonControlTier.ICON_AND_LABEL, m.setHapticsRect.copy(), hasToggleVisualState = true)
        list += SkyTalonIconControlSpec("settings_controls", SkyTalonControlScreen.SETTINGS, "Switch steering scheme", SkyTalonControlTier.ICON_AND_LABEL, m.setControlsRect.copy())
        list += SkyTalonIconControlSpec("settings_hand", SkyTalonControlScreen.SETTINGS, "Switch action deck handedness", SkyTalonControlTier.ICON_AND_LABEL, m.setHandRect.copy())
        list += SkyTalonIconControlSpec("settings_reduced_motion", SkyTalonControlScreen.SETTINGS, "Toggle reduced motion", SkyTalonControlTier.ICON_AND_LABEL, m.setReducedRect.copy(), hasToggleVisualState = true)
        list += SkyTalonIconControlSpec("settings_about", SkyTalonControlScreen.SETTINGS, "About Sky Talon 1945", SkyTalonControlTier.ICON_AND_LABEL, m.setAboutRect.copy())

        // About modal
        m.recomputeAbout(0f, 0f, worldW, worldH)
        list += SkyTalonIconControlSpec("about_close", SkyTalonControlScreen.ABOUT, "Close about modal", SkyTalonControlTier.ICON_ONLY, m.topCloseRect.copy())
        list += SkyTalonIconControlSpec("about_privacy", SkyTalonControlScreen.ABOUT, "Open privacy policy", SkyTalonControlTier.ICON_AND_LABEL, m.aboutPrivacyRect.copy())
        list += SkyTalonIconControlSpec("about_rate", SkyTalonControlScreen.ABOUT, "Rate on Google Play", SkyTalonControlTier.ICON_AND_LABEL, m.aboutRateRect.copy())

        return list
    }
}
