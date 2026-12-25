package com.happypuppy.skytalon1945.sim

/**
 * Pure-Kotlin typography tokens and zero-allocation modal layout geometry for Sky Talon 1945.
 * Zero android.* or com.badlogic.gdx.* imports so JVM glyph-fit and containment tests run
 * against the exact same coordinates and scales used at runtime.
 */
data class UiRect(
    var x: Float = 0f,
    var y: Float = 0f,
    var w: Float = 0f,
    var h: Float = 0f,
) {
    fun set(nx: Float, ny: Float, nw: Float, nh: Float): UiRect {
        x = nx
        y = ny
        w = nw
        h = nh
        return this
    }

    fun contains(px: Float, py: Float): Boolean =
        px >= x && px <= x + w && py >= y && py <= y + h

    val centerX: Float get() = x + w * 0.5f
    val centerY: Float get() = y + h * 0.5f
    val right: Float get() = x + w
    val top: Float get() = y + h
}

/**
 * Crisp typography scale tokens for the 36px `arcade_ui.fnt` bitmap atlas on the 540x960
 * portrait world (`eqSp ~= 27.43 * scale` on Pixel 10). Every scale stays <= 1.00 so the
 * bitmap font only downsamples with Linear filtering and subpixel positioning.
 */
object SkyTalonTypography {
    const val ARCADE_FONT_EM_SIZE = 36f
    const val ARCADE_FONT_CAP_HEIGHT = 27f
    const val ARCADE_FONT_DESCENT = 8f
    const val MAX_CRISP_SCALE = 1.00f
    const val BUTTON_ICON_W = 20f
    const val BUTTON_ICON_GAP = 9f

    // Intro Splash
    const val SPLASH_PRESENTS = 0.50f
    const val SPLASH_TITLE = 0.88f
    const val SPLASH_SKIP = 0.46f

    // Gameplay HUD, Boss Banner & Bottom Action Deck
    const val HUD_SCORE = 0.52f
    const val HUD_STAT = 0.50f
    const val HUD_PAUSE_ICON = 0.58f
    const val HUD_BOSS_NAME = 0.44f
    const val HUD_TELEMETRY = 0.44f
    const val ACTION_DECK_WEAP = 0.44f
    const val ACTION_DECK_BUTTON = 0.44f
    const val WORLD_POW_LABEL = 0.44f
    const val WORLD_FLOATING_POPUP = 0.48f

    // Shared Modal Hierarchy
    const val TITLE_LOGO = 0.84f
    const val TITLE_SUBTITLE = 0.46f
    const val TITLE_HIGHSCORE = 0.46f
    const val MODAL_TITLE = 0.74f
    const val MODAL_SUBTITLE = 0.48f
    const val PRIMARY_BUTTON = 0.56f
    const val SECONDARY_BUTTON = 0.52f

    // Settings Modal
    const val SETTINGS_ROW_LABEL = 0.52f
    const val SETTINGS_ROW_VALUE = 0.52f
    const val SETTINGS_RESET = 0.52f

    // Aircraft Select Modal
    const val AIRCRAFT_TITLE = 0.66f
    const val AIRCRAFT_SUBTITLE = 0.45f
    const val AIRCRAFT_NAME = 0.54f
    const val AIRCRAFT_STAT = 0.44f
    const val AIRCRAFT_ABILITY = 0.44f
    const val AIRCRAFT_DIFF = 0.52f

    // Hangar Shop Modal
    const val HANGAR_CREDITS = 0.56f
    const val HANGAR_STATS = 0.44f
    const val HANGAR_TAB = 0.52f
    const val HANGAR_ROW_TITLE = 0.50f
    const val HANGAR_ROW_SUB = 0.45f
    const val HANGAR_ACTION = 0.50f
    const val HANGAR_STATUS = 0.45f

    // How To Play Modal
    const val HOW_TO_BODY = 0.44f

    // About Modal
    const val ABOUT_VERSION = 0.48f
    const val ABOUT_TAGLINE = 0.48f
    const val ABOUT_TRUST = 0.48f

    // Debrief, Victory / Game Over & Reset Confirm
    const val DEBRIEF_STAT_LABEL = 0.46f
    const val DEBRIEF_STAT_VALUE = 0.50f
    const val END_NEW_BEST = 0.56f
    const val END_SCORE = 0.60f
    const val END_HIGH_SCORE = 0.50f
    const val END_STAGE = 0.48f
    const val RESET_TITLE = 0.68f
    const val RESET_BODY = 0.46f

    val ALL_TOKENS: List<Pair<String, Float>> = listOf(
        "SPLASH_PRESENTS" to SPLASH_PRESENTS,
        "SPLASH_TITLE" to SPLASH_TITLE,
        "SPLASH_SKIP" to SPLASH_SKIP,
        "HUD_SCORE" to HUD_SCORE,
        "HUD_STAT" to HUD_STAT,
        "HUD_PAUSE_ICON" to HUD_PAUSE_ICON,
        "HUD_BOSS_NAME" to HUD_BOSS_NAME,
        "HUD_TELEMETRY" to HUD_TELEMETRY,
        "ACTION_DECK_WEAP" to ACTION_DECK_WEAP,
        "ACTION_DECK_BUTTON" to ACTION_DECK_BUTTON,
        "WORLD_POW_LABEL" to WORLD_POW_LABEL,
        "WORLD_FLOATING_POPUP" to WORLD_FLOATING_POPUP,
        "TITLE_LOGO" to TITLE_LOGO,
        "TITLE_SUBTITLE" to TITLE_SUBTITLE,
        "TITLE_HIGHSCORE" to TITLE_HIGHSCORE,
        "MODAL_TITLE" to MODAL_TITLE,
        "MODAL_SUBTITLE" to MODAL_SUBTITLE,
        "PRIMARY_BUTTON" to PRIMARY_BUTTON,
        "SECONDARY_BUTTON" to SECONDARY_BUTTON,
        "SETTINGS_ROW_LABEL" to SETTINGS_ROW_LABEL,
        "SETTINGS_ROW_VALUE" to SETTINGS_ROW_VALUE,
        "SETTINGS_RESET" to SETTINGS_RESET,
        "AIRCRAFT_TITLE" to AIRCRAFT_TITLE,
        "AIRCRAFT_SUBTITLE" to AIRCRAFT_SUBTITLE,
        "AIRCRAFT_NAME" to AIRCRAFT_NAME,
        "AIRCRAFT_STAT" to AIRCRAFT_STAT,
        "AIRCRAFT_ABILITY" to AIRCRAFT_ABILITY,
        "AIRCRAFT_DIFF" to AIRCRAFT_DIFF,
        "HANGAR_CREDITS" to HANGAR_CREDITS,
        "HANGAR_STATS" to HANGAR_STATS,
        "HANGAR_TAB" to HANGAR_TAB,
        "HANGAR_ROW_TITLE" to HANGAR_ROW_TITLE,
        "HANGAR_ROW_SUB" to HANGAR_ROW_SUB,
        "HANGAR_ACTION" to HANGAR_ACTION,
        "HANGAR_STATUS" to HANGAR_STATUS,
        "HOW_TO_BODY" to HOW_TO_BODY,
        "ABOUT_VERSION" to ABOUT_VERSION,
        "ABOUT_TAGLINE" to ABOUT_TAGLINE,
        "ABOUT_TRUST" to ABOUT_TRUST,
        "DEBRIEF_STAT_LABEL" to DEBRIEF_STAT_LABEL,
        "DEBRIEF_STAT_VALUE" to DEBRIEF_STAT_VALUE,
        "END_NEW_BEST" to END_NEW_BEST,
        "END_SCORE" to END_SCORE,
        "END_HIGH_SCORE" to END_HIGH_SCORE,
        "END_STAGE" to END_STAGE,
        "RESET_TITLE" to RESET_TITLE,
        "RESET_BODY" to RESET_BODY,
    )
}

object SkyTalonCopy {
    val HOW_TO_PLAY_LINES: List<String> = listOf(
        "STEER: Drag anywhere or use Virtual Stick",
        "AUTO-FIRE: Main & Always-On weapons fire automatically",
        "ROLL: 0.85s Barrel Loop with 100% bullet i-frames",
        "BOMB: Clears all enemy bullets & blasts Air + Ground",
        "SUPER: Wingman-amplified Charge Shot at 100%",
        "WEAP: Cycle Selectable Heavy Ordnance mid-flight",
        "GOLD BULLION: Grab on white flash = 2,000 pts + 350 CR",
        "RED ACE SQUAD: Wipe all 5 planes for cycling POW",
        "BOSSES: Transform at 50% HP - watch Phase 2 fans",
    )

    const val ABOUT_TAGLINE: String = "16-bit vertical shmup by Happy Puppy Apps"
    const val ABOUT_TRUST_TEXT: String = "Offline - Ad-free - No data collected"
}

/**
 * Reusable zero-allocation layout geometry for Hangar Shop modal (`484 x 776`).
 */
class HangarModalLayout {
    val card = UiRect()
    val tabRects = Array(3) { UiRect() }
    val rowRects = Array(5) { UiRect() }
    val rowActionRects = Array(5) { UiRect() }
    val rowSellRects = Array(5) { UiRect() }
    val launchRect = UiRect()
    val menuRect = UiRect()

    var titleCenterY: Float = 0f
    var headerStatsCenterY: Float = 0f
    var headerLeftX: Float = 0f
    var headerRightX: Float = 0f
    var rowTextX: Float = 0f
    var statusCenterY: Float = 0f

    fun recompute(
        leftX: Float,
        bottomY: Float,
        worldW: Float,
        worldH: Float,
        activeTab: HangarTab,
        ownedOrdnanceMask: Int,
    ) {
        val cx = leftX + worldW * 0.5f
        val cy = bottomY + worldH * 0.5f
        card.set(cx - CARD_W * 0.5f, cy - CARD_H * 0.5f, CARD_W, CARD_H)
        val top = card.top

        titleCenterY = top - 32f
        headerStatsCenterY = top - 64f
        headerLeftX = card.x + CARD_PAD
        headerRightX = card.right - CARD_PAD

        val innerW = CARD_W - CARD_PAD * 2f
        val tabW = (innerW - TAB_GAP * 2f) / 3f
        val tabY = top - 148f
        for (i in 0 until 3) {
            tabRects[i].set(card.x + CARD_PAD + i * (tabW + TAB_GAP), tabY, tabW, TAB_H)
        }

        val listTop = tabY - 12f
        val rowCount = when (activeTab) {
            HangarTab.ALWAYS_ON -> AlwaysWeaponId.entries.size
            HangarTab.ORDNANCE -> SelectableWeaponId.entries.size
            HangarTab.DEFENSE -> DefenseItemId.entries.size
        }
        rowTextX = card.x + CARD_PAD + ROW_TEXT_INSET

        for (i in 0 until 5) {
            if (i >= rowCount) {
                rowRects[i].set(0f, 0f, 0f, 0f)
                rowActionRects[i].set(0f, 0f, 0f, 0f)
                rowSellRects[i].set(0f, 0f, 0f, 0f)
                continue
            }
            val ry = listTop - (i + 1) * ROW_H - i * ROW_GAP
            rowRects[i].set(card.x + CARD_PAD, ry, innerW, ROW_H)
            val btnY = ry + (ROW_H - ACTION_BTN_H) * 0.5f
            val rowRight = rowRects[i].right

            if (activeTab == HangarTab.ORDNANCE && ((ownedOrdnanceMask and (1 shl i)) != 0)) {
                val sellX = rowRight - ROW_BTN_INSET - SELL_BTN_W
                val equipX = sellX - OWNED_BTN_GAP - EQUIP_BTN_W
                rowActionRects[i].set(equipX, btnY, EQUIP_BTN_W, ACTION_BTN_H)
                rowSellRects[i].set(sellX, btnY, SELL_BTN_W, ACTION_BTN_H)
            } else {
                val buyX = rowRight - ROW_BTN_INSET - SINGLE_ACTION_BTN_W
                rowActionRects[i].set(buyX, btnY, SINGLE_ACTION_BTN_W, ACTION_BTN_H)
                rowSellRects[i].set(0f, 0f, 0f, 0f)
            }
        }

        menuRect.set(card.x + CARD_PAD, card.y + 18f, innerW, MENU_BTN_H)
        launchRect.set(card.x + CARD_PAD, card.y + 94f, innerW, LAUNCH_BTN_H)
        statusCenterY = launchRect.top + 24f
    }

    companion object {
        const val CARD_W = 496f
        const val CARD_H = 856f
        const val CARD_PAD = 18f
        const val TAB_H = 64f
        const val TAB_GAP = 11f
        const val ROW_H = 88f
        const val ROW_GAP = 11f
        const val ROW_TEXT_INSET = 12f
        const val ROW_BTN_INSET = 10f
        const val ROW_TITLE_Y_OFFSET = 60f
        const val ROW_SUB_Y_OFFSET = 26f
        const val ACTION_BTN_H = 64f
        const val SINGLE_ACTION_BTN_W = 118f
        const val EQUIP_BTN_W = 92f
        const val SELL_BTN_W = 86f
        const val OWNED_BTN_GAP = 11f
        const val LAUNCH_BTN_H = 64f
        const val MENU_BTN_H = 64f
    }
}

/**
 * Reusable zero-allocation layout geometry for Title, Aircraft Select, Settings, How To Play,
 * About, Pause, Debrief, Victory/Game Over, and Reset Confirm modals.
 */
class SkyTalonModalLayouts {
    val card = UiRect()

    // Title
    val titleContinueRect = UiRect()
    val titleCampaignRect = UiRect()
    val titleArcadeRect = UiRect()
    val titleHowToRect = UiRect()
    val titleSettingsRect = UiRect()
    val titleAboutRect = UiRect()
    var titleLogoY: Float = 0f
    var titleSubtitleY: Float = 0f
    var titleHighScoreY: Float = 0f

    // Aircraft Select
    val aircraftCardRects = Array(3) { UiRect() }
    val diffRects = Array(3) { UiRect() }
    val selectLaunchRect = UiRect()
    val selectBackRect = UiRect()
    var aircraftTitleY: Float = 0f
    var aircraftSubtitleY: Float = 0f

    // Pause / Debrief / Victory / Game Over
    val primaryModalBtn = UiRect()
    val secondaryModalBtn = UiRect()
    val tertiaryModalBtn = UiRect()
    val quaternaryModalBtn = UiRect()
    var modalTitleY: Float = 0f
    var modalSubtitleY: Float = 0f
    var debriefFirstRowY: Float = 0f
    var debriefLabelX: Float = 0f
    var debriefValueX: Float = 0f
    var endNewBestY: Float = 0f
    var endScoreY: Float = 0f
    var endHighScoreY: Float = 0f
    var endStageY: Float = 0f

    // How To Play / Dismissible Modals Top-Right X Close Button
    val modalCloseRect = UiRect()
    val topCloseRect = UiRect()
    var howToFirstLineY: Float = 0f
    var howToTextX: Float = 0f

    // Settings
    val setSoundRect = UiRect()
    val setMusicRect = UiRect()
    val setHapticsRect = UiRect()
    val setControlsRect = UiRect()
    val setHandRect = UiRect()
    val setReducedRect = UiRect()
    val setAboutRect = UiRect()
    val setResetRect = UiRect()
    val setCloseRect = UiRect()
    val settingsRowRects: List<UiRect> = listOf(
        setSoundRect,
        setMusicRect,
        setHapticsRect,
        setControlsRect,
        setHandRect,
        setReducedRect,
        setAboutRect,
        setResetRect,
    )

    // Reset Confirm
    val resetCancelRect = UiRect()
    val resetConfirmRect = UiRect()
    var resetBodyY: Float = 0f

    // About
    val aboutTrustPill = UiRect()
    val aboutPrivacyRect = UiRect()
    val aboutRateRect = UiRect()
    var aboutLogoBottomY: Float = 0f
    var aboutNameY: Float = 0f
    var aboutVersionY: Float = 0f
    var aboutTaglineY: Float = 0f

    fun recomputeTitle(leftX: Float, bottomY: Float, worldW: Float, worldH: Float, hasSave: Boolean) {
        val cx = leftX + worldW * 0.5f
        val cy = bottomY + worldH * 0.5f
        val cardH = if (hasSave) TITLE_CARD_H_SAVE else TITLE_CARD_H_FRESH
        card.set(cx - TITLE_CARD_W * 0.5f, cy - cardH * 0.5f, TITLE_CARD_W, cardH)

        titleLogoY = card.top - 46f
        titleSubtitleY = card.top - 82f
        titleHighScoreY = card.top - 114f

        val btnW = TITLE_CARD_W - 48f
        val bx = card.x + 24f
        var y = card.top - 204f
        if (hasSave) {
            titleContinueRect.set(bx, y, btnW, 64f)
            y -= 76f
        } else {
            titleContinueRect.set(0f, 0f, 0f, 0f)
        }
        titleCampaignRect.set(bx, y, btnW, 64f)
        y -= 76f
        titleArcadeRect.set(bx, y, btnW, 64f)
        y -= 76f
        titleHowToRect.set(bx, y, btnW, 64f)
        y -= 76f
        val gap = 12f
        val halfW = (btnW - gap) * 0.5f
        titleSettingsRect.set(bx, y, halfW, 64f)
        titleAboutRect.set(bx + halfW + gap, y, halfW, 64f)
    }

    fun recomputeAircraftSelect(leftX: Float, bottomY: Float, worldW: Float, worldH: Float) {
        val cx = leftX + worldW * 0.5f
        val cy = bottomY + worldH * 0.5f
        card.set(cx - AIRCRAFT_CARD_W * 0.5f, cy - AIRCRAFT_CARD_H * 0.5f, AIRCRAFT_CARD_W, AIRCRAFT_CARD_H)

        aircraftTitleY = card.top - 36f
        aircraftSubtitleY = card.top - 68f

        val pad = AIRCRAFT_CARD_PAD
        val innerW = AIRCRAFT_CARD_W - pad * 2f
        val rowTop = card.top - 94f
        for (i in 0 until 3) {
            aircraftCardRects[i].set(
                card.x + pad,
                rowTop - (i + 1) * AIRCRAFT_ROW_H - i * AIRCRAFT_ROW_GAP,
                innerW,
                AIRCRAFT_ROW_H,
            )
        }

        val diffGap = 11f
        val diffW = (innerW - diffGap * 2f) / 3f
        val diffY = card.y + 178f
        for (i in 0 until 3) {
            diffRects[i].set(card.x + pad + i * (diffW + diffGap), diffY, diffW, 64f)
        }

        selectLaunchRect.set(card.x + pad, card.y + 100f, innerW, 64f)
        selectBackRect.set(card.x + pad, card.y + 24f, innerW, 64f)
    }

    fun recomputePause(leftX: Float, bottomY: Float, worldW: Float, worldH: Float) {
        val cx = leftX + worldW * 0.5f
        val cy = bottomY + worldH * 0.5f
        card.set(cx - PAUSE_CARD_W * 0.5f, cy - PAUSE_CARD_H * 0.5f, PAUSE_CARD_W, PAUSE_CARD_H)
        modalTitleY = card.top - 44f
        modalSubtitleY = card.top - 84f
        val bx = card.x + 24f
        val bw = PAUSE_CARD_W - 48f
        primaryModalBtn.set(bx, card.y + 256f, bw, 64f)
        secondaryModalBtn.set(bx, card.y + 180f, bw, 64f)
        tertiaryModalBtn.set(bx, card.y + 104f, bw, 64f)
        quaternaryModalBtn.set(bx, card.y + 28f, bw, 64f)
    }

    fun recomputeDebrief(leftX: Float, bottomY: Float, worldW: Float, worldH: Float) {
        val cx = leftX + worldW * 0.5f
        val cy = bottomY + worldH * 0.5f
        card.set(cx - DEBRIEF_CARD_W * 0.5f, cy - DEBRIEF_CARD_H * 0.5f, DEBRIEF_CARD_W, DEBRIEF_CARD_H)
        modalTitleY = card.top - 42f
        modalSubtitleY = card.top - 80f
        debriefFirstRowY = card.top - 138f
        debriefLabelX = card.x + 28f
        debriefValueX = card.right - 28f
        val bx = card.x + 24f
        val bw = DEBRIEF_CARD_W - 48f
        primaryModalBtn.set(bx, card.y + 100f, bw, 64f)
        secondaryModalBtn.set(bx, card.y + 24f, bw, 64f)
    }

    fun recomputeEnd(leftX: Float, bottomY: Float, worldW: Float, worldH: Float) {
        val cx = leftX + worldW * 0.5f
        val cy = bottomY + worldH * 0.5f
        card.set(cx - END_CARD_W * 0.5f, cy - END_CARD_H * 0.5f, END_CARD_W, END_CARD_H)
        modalTitleY = card.top - 46f
        endNewBestY = card.top - 86f
        endScoreY = card.top - 138f
        endHighScoreY = card.top - 178f
        endStageY = card.top - 216f
        val bx = card.x + 24f
        val bw = END_CARD_W - 48f
        primaryModalBtn.set(bx, card.y + 100f, bw, 64f)
        secondaryModalBtn.set(bx, card.y + 24f, bw, 64f)
    }

    fun recomputeHowToPlay(leftX: Float, bottomY: Float, worldW: Float, worldH: Float) {
        val cx = leftX + worldW * 0.5f
        val cy = bottomY + worldH * 0.5f
        card.set(cx - HOW_TO_CARD_W * 0.5f, cy - HOW_TO_CARD_H * 0.5f, HOW_TO_CARD_W, HOW_TO_CARD_H)
        topCloseRect.set(card.right - 76f, card.top - 76f, 64f, 64f)
        modalTitleY = topCloseRect.centerY
        howToTextX = card.x + HOW_TO_TEXT_INSET
        howToFirstLineY = card.top - 114f
        modalCloseRect.set(card.x + 24f, card.y + 24f, HOW_TO_CARD_W - 48f, 64f)
    }

    fun recomputeSettings(leftX: Float, bottomY: Float, worldW: Float, worldH: Float) {
        val cx = leftX + worldW * 0.5f
        val cy = bottomY + worldH * 0.5f
        card.set(cx - SETTINGS_CARD_W * 0.5f, cy - SETTINGS_CARD_H * 0.5f, SETTINGS_CARD_W, SETTINGS_CARD_H)
        topCloseRect.set(card.right - 76f, card.top - 76f, 64f, 64f)
        modalTitleY = topCloseRect.centerY
        val btnW = SETTINGS_CARD_W - SETTINGS_CARD_PAD * 2f
        val x0 = card.x + SETTINGS_CARD_PAD
        var y = card.top - 152f
        for (r in settingsRowRects) {
            r.set(x0, y, btnW, SETTINGS_ROW_H)
            y -= SETTINGS_ROW_STEP
        }
        setCloseRect.set(x0, card.y + 24f, btnW, 64f)
    }

    fun recomputeResetConfirm(leftX: Float, bottomY: Float, worldW: Float, worldH: Float) {
        val cx = leftX + worldW * 0.5f
        val cy = bottomY + worldH * 0.5f
        card.set(cx - RESET_CARD_W * 0.5f, cy - RESET_CARD_H * 0.5f, RESET_CARD_W, RESET_CARD_H)
        modalTitleY = card.top - 44f
        resetBodyY = card.top - 98f
        val bx = card.x + 24f
        val bw = RESET_CARD_W - 48f
        resetCancelRect.set(bx, card.y + 100f, bw, 64f)
        resetConfirmRect.set(bx, card.y + 24f, bw, 64f)
    }

    fun recomputeAbout(leftX: Float, bottomY: Float, worldW: Float, worldH: Float) {
        val cx = leftX + worldW * 0.5f
        val cy = bottomY + worldH * 0.5f
        card.set(cx - ABOUT_CARD_W * 0.5f, cy - ABOUT_CARD_H * 0.5f, ABOUT_CARD_W, ABOUT_CARD_H)
        topCloseRect.set(card.right - 76f, card.top - 76f, 64f, 64f)

        aboutLogoBottomY = card.top - 20f - ABOUT_LOGO_SIZE
        aboutNameY = card.top - 142f
        aboutVersionY = card.top - 174f
        aboutTaglineY = card.top - 206f

        aboutTrustPill.set(
            cx - ABOUT_TRUST_PILL_W * 0.5f,
            card.top - 272f,
            ABOUT_TRUST_PILL_W,
            ABOUT_TRUST_PILL_H,
        )

        val bx = card.x + 24f
        val bw = ABOUT_CARD_W - 48f
        aboutPrivacyRect.set(bx, card.y + 176f, bw, 64f)
        aboutRateRect.set(bx, card.y + 100f, bw, 64f)
        modalCloseRect.set(bx, card.y + 24f, bw, 64f)
    }

    companion object {
        const val TITLE_CARD_W = 456f
        const val TITLE_CARD_H_SAVE = 532f
        const val TITLE_CARD_H_FRESH = 456f

        const val AIRCRAFT_CARD_W = 496f
        const val AIRCRAFT_CARD_H = 796f
        const val AIRCRAFT_CARD_PAD = 18f
        const val AIRCRAFT_ROW_H = 132f
        const val AIRCRAFT_ROW_GAP = 12f
        const val AIRCRAFT_TEXT_OFFSET_X = 92f
        const val AIRCRAFT_NAME_Y_OFFSET = 108f
        const val AIRCRAFT_STAT_Y_OFFSET = 78f
        const val AIRCRAFT_SUPER_Y_OFFSET = 50f
        const val AIRCRAFT_BOMB_Y_OFFSET = 22f

        const val PAUSE_CARD_W = 432f
        const val PAUSE_CARD_H = 468f

        const val DEBRIEF_CARD_W = 456f
        const val DEBRIEF_CARD_H = 532f
        const val DEBRIEF_ROW_STEP = 40f

        const val END_CARD_W = 432f
        const val END_CARD_H = 476f

        const val HOW_TO_CARD_W = 492f
        const val HOW_TO_CARD_H = 640f
        const val HOW_TO_TEXT_INSET = 18f
        const val HOW_TO_LINE_STEP = 46f

        const val SETTINGS_CARD_W = 496f
        const val SETTINGS_CARD_H = 796f
        const val SETTINGS_CARD_PAD = 20f
        const val SETTINGS_ROW_H = 64f
        const val SETTINGS_ROW_STEP = 76f
        const val SETTINGS_ROW_ICON_OFFSET = 26f
        const val SETTINGS_ROW_TEXT_INSET = 48f
        const val SETTINGS_ROW_VALUE_INSET = 16f

        const val RESET_CARD_W = 432f
        const val RESET_CARD_H = 336f

        const val ABOUT_CARD_W = 472f
        const val ABOUT_CARD_H = 540f
        const val ABOUT_LOGO_SIZE = 96f
        const val ABOUT_TRUST_PILL_W = 410f
        const val ABOUT_TRUST_PILL_H = 40f
        const val ABOUT_TRUST_TEXT_INSET = 12f
    }
}
