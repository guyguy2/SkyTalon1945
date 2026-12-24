package com.happypuppy.skytalon1945.ui

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.BitmapFont
import com.badlogic.gdx.graphics.g2d.GlyphLayout
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import com.happypuppy.skytalon1945.SkyTalonGdxGame
import com.happypuppy.skytalon1945.render.SkyTalonSprites
import com.happypuppy.skytalon1945.sim.AircraftCatalog
import com.happypuppy.skytalon1945.sim.AircraftId
import com.happypuppy.skytalon1945.sim.CombatSystems
import com.happypuppy.skytalon1945.sim.ControlScheme
import com.happypuppy.skytalon1945.sim.Difficulty
import com.happypuppy.skytalon1945.sim.GameMode
import com.happypuppy.skytalon1945.sim.GamePhase
import com.happypuppy.skytalon1945.sim.MusicMode
import com.happypuppy.skytalon1945.sim.SkyTalonConstants
import com.happypuppy.skytalon1945.sim.SkyTalonEngine
import com.happypuppy.skytalon1945.sim.SkyTalonLayout

private enum class ActiveSubModal {
    NONE,
    HOW_TO_PLAY,
    SETTINGS,
    RESET_CONFIRM,
    ABOUT,
}

/**
 * Option A Dark-First HUD, Boss Phase Banner, Bottom Action Deck,
 * and All Modal Overlays for Sky Talon 1945.
 */
class SkyTalonHudAndModals(
    private val engine: SkyTalonEngine,
    private val buildInfo: AppBuildInfo,
    private val onPlayClickSfx: () -> Unit,
    private val onSaveSettings: () -> Unit,
    private val onOpenPrivacyPolicy: () -> Unit,
    private val onRateApp: () -> Unit,
) {
    private val layout = GlyphLayout()
    private val hangarOverlay = HangarShopOverlay(engine, onPlayClickSfx, onSaveSettings)
    private var subModal: ActiveSubModal = ActiveSubModal.NONE
    private var selectedModeForNext: GameMode = GameMode.CAMPAIGN
    private var selectedDiffForNext: Difficulty = Difficulty.VETERAN
    private var selectedAircraftForNext: AircraftId = AircraftId.P38_VALKYRIE

    private val cardRect = HitRect()
    private val pauseBtnRect = HitRect(
        SkyTalonLayout.PAUSE_BTN_X,
        SkyTalonLayout.PAUSE_BTN_Y,
        SkyTalonLayout.PAUSE_BTN_SIZE,
        SkyTalonLayout.PAUSE_BTN_SIZE,
    )

    // Title buttons
    private val titleContinueRect = HitRect()
    private val titleCampaignRect = HitRect()
    private val titleArcadeRect = HitRect()
    private val titleHowToRect = HitRect()
    private val titleSettingsRect = HitRect()
    private val titleAboutRect = HitRect()

    // Aircraft select buttons
    private val aircraftCardRects = Array(3) { HitRect() }
    private val diffRects = Array(3) { HitRect() }
    private val selectLaunchRect = HitRect()
    private val selectBackRect = HitRect()

    // Pause / Debrief / Victory / Game Over buttons
    private val primaryModalBtn = HitRect()
    private val secondaryModalBtn = HitRect()
    private val tertiaryModalBtn = HitRect()
    private val quaternaryModalBtn = HitRect()

    // Settings buttons (all wired)
    private val setSoundRect = HitRect()
    private val setMusicRect = HitRect()
    private val setHapticsRect = HitRect()
    private val setControlsRect = HitRect()
    private val setHandRect = HitRect()
    private val setReducedRect = HitRect()
    private val setAboutRect = HitRect()
    private val setResetRect = HitRect()
    private val setCloseRect = HitRect()

    // Reset confirm buttons
    private val resetCancelRect = HitRect()
    private val resetConfirmRect = HitRect()

    // About & How-To buttons
    private val aboutPrivacyRect = HitRect()
    private val aboutRateRect = HitRect()
    private val modalCloseRect = HitRect()

    fun isPauseTap(wx: Float, wy: Float): Boolean =
        pauseBtnRect.contains(wx, wy)

    fun isModalBlocking(): Boolean =
        subModal != ActiveSubModal.NONE || engine.phase != GamePhase.PLAYING

    fun render(
        batch: SpriteBatch,
        shapes: ShapeRenderer,
        sprites: SkyTalonSprites,
        splash: StartupSplashController,
        elapsed: Float,
        leftX: Float,
        bottomY: Float,
        worldW: Float,
        worldH: Float,
    ) {
        val font = sprites.font

        // 1. In-Game Happy Puppy + Sky Talon 1945 Intro Splash
        if (splash.isActive || engine.phase == GamePhase.INTRO) {
            renderIntroSplash(batch, shapes, sprites, splash, leftX, bottomY, worldW, worldH)
            return
        }

        // 2. Gameplay HUD + Boss Banner + Bottom Action Deck
        if (engine.phase == GamePhase.PLAYING || engine.phase == GamePhase.PAUSED) {
            renderGameplayHudAndDeck(batch, shapes, font, elapsed, leftX, bottomY, worldW, worldH)
        }

        // 3. Sub-modals take priority over underlying phase overlays
        when (subModal) {
            ActiveSubModal.HOW_TO_PLAY -> {
                renderHowToPlay(batch, shapes, font, leftX, bottomY, worldW, worldH)
                return
            }
            ActiveSubModal.SETTINGS -> {
                renderSettings(batch, shapes, font, leftX, bottomY, worldW, worldH)
                return
            }
            ActiveSubModal.RESET_CONFIRM -> {
                renderResetConfirm(batch, shapes, font, leftX, bottomY, worldW, worldH)
                return
            }
            ActiveSubModal.ABOUT -> {
                renderAbout(batch, shapes, sprites, leftX, bottomY, worldW, worldH)
                return
            }
            ActiveSubModal.NONE -> Unit
        }

        // 4. Primary phase modals
        when (engine.phase) {
            GamePhase.READY -> renderTitle(batch, shapes, font, leftX, bottomY, worldW, worldH)
            GamePhase.AIRCRAFT_SELECT -> renderAircraftSelect(batch, shapes, sprites, leftX, bottomY, worldW, worldH)
            GamePhase.PAUSED -> renderPauseModal(batch, shapes, font, leftX, bottomY, worldW, worldH)
            GamePhase.MISSION_DEBRIEF -> renderDebriefModal(batch, shapes, font, leftX, bottomY, worldW, worldH)
            GamePhase.HANGAR_SHOP -> hangarOverlay.render(batch, shapes, font, layout, leftX, bottomY, worldW, worldH)
            GamePhase.VICTORY -> renderEndModal(batch, shapes, font, isVictory = true, leftX, bottomY, worldW, worldH)
            GamePhase.GAME_OVER -> renderEndModal(batch, shapes, font, isVictory = false, leftX, bottomY, worldW, worldH)
            GamePhase.INTRO, GamePhase.PLAYING -> Unit
        }
    }

    private fun renderIntroSplash(
        batch: SpriteBatch,
        shapes: ShapeRenderer,
        sprites: SkyTalonSprites,
        splash: StartupSplashController,
        leftX: Float,
        bottomY: Float,
        worldW: Float,
        worldH: Float,
    ) {
        val cx = leftX + worldW * 0.5f
        val cy = bottomY + worldH * 0.5f
        val bgAlpha = splash.backdropAlpha
        val fgAlpha = splash.contentAlpha
        val scale = splash.contentScale

        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        shapes.setColor(GameUiPalette.BG_CANVAS.r, GameUiPalette.BG_CANVAS.g, GameUiPalette.BG_CANVAS.b, bgAlpha)
        shapes.rect(leftX, bottomY, worldW, worldH)
        // Progress bar
        val barW = 240f
        val barH = 8f
        shapes.setColor(0.17f, 0.23f, 0.36f, fgAlpha)
        shapes.rect(cx - barW * 0.5f, cy - 170f, barW, barH)
        shapes.setColor(GameUiPalette.ACCENT_PRIMARY.r, GameUiPalette.ACCENT_PRIMARY.g, GameUiPalette.ACCENT_PRIMARY.b, fgAlpha)
        shapes.rect(cx - barW * 0.5f, cy - 170f, barW * splash.progress, barH)
        shapes.end()

        batch.begin()
        val logo = sprites.happyPuppyLogo
        val lw = 240f * scale
        val lh = lw * (logo.height.toFloat() / logo.width.toFloat())
        batch.setColor(1f, 1f, 1f, fgAlpha)
        batch.draw(logo, cx - lw * 0.5f, cy + 36f, lw, lh)

        val pTex = sprites.playerValkyrie
        val ph = 64f * scale
        val pw = ph * (pTex.width.toFloat() / pTex.height.toFloat())
        batch.draw(pTex, cx - pw * 0.5f, cy - 58f, pw, ph)
        batch.setColor(1f, 1f, 1f, 1f)

        val primaryColor = Color(GameUiPalette.TEXT_PRIMARY.r, GameUiPalette.TEXT_PRIMARY.g, GameUiPalette.TEXT_PRIMARY.b, fgAlpha)
        val cyanColor = Color(GameUiPalette.ACCENT_PRIMARY.r, GameUiPalette.ACCENT_PRIMARY.g, GameUiPalette.ACCENT_PRIMARY.b, fgAlpha)
        val mutedColor = Color(GameUiPalette.TEXT_SECONDARY.r, GameUiPalette.TEXT_SECONDARY.g, GameUiPalette.TEXT_SECONDARY.b, fgAlpha)

        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "HAPPY PUPPY APPS PRESENTS", cx, cy + 16f, 0.50f, mutedColor)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "SKY TALON 1945", cx, cy - 108f, 0.88f, cyanColor)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "TAP TO SKIP", cx, cy - 204f, 0.44f, primaryColor)
        batch.end()
    }

    private fun renderGameplayHudAndDeck(
        batch: SpriteBatch,
        shapes: ShapeRenderer,
        font: BitmapFont,
        elapsed: Float,
        leftX: Float,
        bottomY: Float,
        worldW: Float,
        worldH: Float,
    ) {
        val deck = SkyTalonLayout.computeActionDeck(engine.settings.leftHandedDeck)
        val p = engine.player
        val def = engine.currentMissionDef()
        val boss = engine.boss
        val topY = bottomY + worldH
        val barH = SkyTalonLayout.HUD_HEIGHT
        val barY = (topY - barH - 20f).coerceAtLeast(SkyTalonLayout.HUD_BOTTOM)
        pauseBtnRect.set(SkyTalonLayout.PAUSE_BTN_X, barY + (barH - SkyTalonLayout.PAUSE_BTN_SIZE) * 0.5f, SkyTalonLayout.PAUSE_BTN_SIZE, SkyTalonLayout.PAUSE_BTN_SIZE)

        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)

        // Top Option A HUD bar anchored cleanly at the top of the viewport (respecting cutout margin)
        shapes.color = GameUiPalette.SURFACE_HUD
        shapes.rect(leftX, barY, worldW, topY - barY)
        shapes.color = GameUiPalette.BORDER_SUBTLE
        shapes.rect(leftX, barY, worldW, 2f)

        // Armor bar inside HUD
        val armorRatio = (p.armor / p.maxArmor).coerceIn(0f, 1f)
        val armorBarX = 16f
        val armorBarY = barY + 10f
        val armorBarW = 152f
        val armorBarH = 12f
        GameUiPrimitives.drawRoundedRectFilled(shapes, armorBarX, armorBarY, armorBarW, armorBarH, 4f, GameUiPalette.SURFACE_ELEVATED)
        val armorColor = when {
            armorRatio <= 0.25f -> GameUiPalette.ACCENT_DANGER
            armorRatio <= 0.50f -> GameUiPalette.ACCENT_WARN
            else -> GameUiPalette.ACCENT_SUCCESS
        }
        if (armorRatio > 0f) {
            GameUiPrimitives.drawRoundedRectFilled(shapes, armorBarX, armorBarY, (armorBarW * armorRatio).coerceAtLeast(6f), armorBarH, 4f, armorColor)
        }

        // Phase Shield pips (0..5)
        for (i in 0 until SkyTalonConstants.MAX_PHASE_SHIELDS) {
            val pipX = 180f + i * 18f
            val pipY = barY + 10f
            shapes.color = if (i < p.phaseShields) GameUiPalette.ACCENT_PRIMARY else GameUiPalette.SURFACE_ELEVATED
            shapes.rect(pipX, pipY, 13f, 12f)
        }

        // Pause button (>= 48x48)
        GameUiPrimitives.drawButtonFilled(shapes, pauseBtnRect, GameUiPalette.SURFACE_ELEVATED, 10f)

        // Boss Health & Phase Banner right beneath Top HUD bar
        val bossBannerY = barY - SkyTalonLayout.BOSS_BANNER_HEIGHT
        if (boss != null) {
            shapes.color = GameUiPalette.SURFACE_HUD
            shapes.rect(leftX, bossBannerY, worldW, SkyTalonLayout.BOSS_BANNER_HEIGHT)
            val barX = 18f
            val bFillY = bossBannerY + 6f
            val barW = SkyTalonLayout.WORLD_W - 36f
            val bFillH = 10f
            GameUiPrimitives.drawRoundedRectFilled(shapes, barX, bFillY, barW, bFillH, 4f, GameUiPalette.SURFACE_ELEVATED)
            val fillColor = if (boss.phase >= 2) GameUiPalette.ACCENT_DANGER else GameUiPalette.ACCENT_WARN
            if (boss.hpFraction > 0f) {
                GameUiPrimitives.drawRoundedRectFilled(shapes, barX, bFillY, (barW * boss.hpFraction).coerceAtLeast(6f), bFillH, 4f, fillColor)
            }
            // 50% transformation marker notch
            shapes.color = GameUiPalette.TEXT_PRIMARY
            shapes.rect(barX + barW * 0.5f - 1.5f, bFillY - 2f, 3f, bFillH + 4f)
        }

        // Bottom Action & Telemetry Deck (y = 0..148)
        shapes.color = GameUiPalette.SURFACE_HUD
        shapes.rect(leftX, bottomY, worldW, SkyTalonLayout.DECK_HEIGHT - bottomY)
        shapes.color = GameUiPalette.BORDER_SUBTLE
        shapes.rect(leftX, SkyTalonLayout.DECK_TOP - 2f, worldW, 2f)

        // Charge meter inside telemetry area
        val tel = deck.telemetryArea
        GameUiPrimitives.drawRoundedRectFilled(shapes, tel.x, tel.y + 8f, tel.w, 14f, 6f, GameUiPalette.SURFACE_ELEVATED)
        val chargeFrac = (p.chargeMeter / SkyTalonConstants.CHARGE_SUPER_MAX).coerceIn(0f, 1f)
        if (chargeFrac > 0f) {
            val cCol = if (chargeFrac >= 1f) GameUiPalette.ACCENT_WARN else GameUiPalette.ACCENT_PRIMARY
            GameUiPrimitives.drawRoundedRectFilled(shapes, tel.x, tel.y + 8f, (tel.w * chargeFrac).coerceAtLeast(8f), 14f, 6f, cCol)
        }

        // WEAP cycle button
        GameUiPrimitives.drawButtonFilled(
            shapes,
            deck.weapButton,
            if (p.activeSelectableWeapon != null) GameUiPalette.SURFACE_ELEVATED else Color(0.09f, 0.12f, 0.22f, 0.9f),
            12f,
        )

        // ROLL / BOMB / SUPER action buttons
        val rollReady = if (engine.mode == GameMode.CAMPAIGN) {
            p.rollCooldownTimer <= 0f && !p.isRolling
        } else {
            p.arcadeRollCharges > 0 && !p.isRolling
        }
        val bombReady = p.bombs > 0
        val superReady = p.chargeMeter >= SkyTalonConstants.CHARGE_SUPER_MAX

        GameUiPrimitives.drawButtonFilled(
            shapes,
            deck.rollButton,
            if (rollReady) GameUiPalette.ACCENT_PRIMARY else GameUiPalette.SURFACE_ELEVATED,
            14f,
        )
        GameUiPrimitives.drawButtonFilled(
            shapes,
            deck.bombButton,
            if (bombReady) GameUiPalette.ACCENT_DANGER else GameUiPalette.SURFACE_ELEVATED,
            14f,
        )
        GameUiPrimitives.drawButtonFilled(
            shapes,
            deck.superButton,
            if (superReady) GameUiPalette.ACCENT_WARN else GameUiPalette.SURFACE_ELEVATED,
            14f,
        )

        shapes.end()

        // Text layer
        batch.begin()
        val hudTextY = barY + 46f
        GameUiPrimitives.drawLeftText(batch, font, layout, "SCORE ${engine.score}", 16f, hudTextY, 0.50f, GameUiPalette.TEXT_PRIMARY)
        val rightStat = if (engine.mode == GameMode.CAMPAIGN) "CR ${engine.credits}" else "HI ${maxOf(engine.arcadeHighScore, engine.score)}"
        GameUiPrimitives.drawCenteredText(batch, font, layout, rightStat, 286f, hudTextY, 0.46f, GameUiPalette.ACCENT_SUCCESS)
        GameUiPrimitives.drawRightText(batch, font, layout, def.code, SkyTalonLayout.PAUSE_BTN_X - 12f, hudTextY, 0.46f, GameUiPalette.ACCENT_PRIMARY)

        // Pause icon bars
        GameUiPrimitives.drawCenteredText(batch, font, layout, "II", pauseBtnRect.centerX, pauseBtnRect.centerY, 0.56f, GameUiPalette.TEXT_PRIMARY)

        // Boss callsign label
        if (boss != null) {
            val bTitle = if (boss.phase >= 2) boss.kind.phase2Name else boss.kind.phase1Name
            GameUiPrimitives.drawCenteredText(
                batch, font, layout, bTitle,
                SkyTalonLayout.WORLD_W * 0.5f, bossBannerY + 26f, 0.40f,
                if (boss.phase >= 2) GameUiPalette.ACCENT_DANGER else GameUiPalette.ACCENT_WARN,
            )
        }

        // Telemetry labels
        val superText = if (superReady) {
            if (((elapsed * 6f).toInt() % 2) == 0) "SUPER READY!" else "TAP SUPER!"
        } else {
            "SUPER ${p.chargeMeter.toInt()}%  WNG:${p.wingmen}"
        }
        GameUiPrimitives.drawLeftText(batch, font, layout, superText, tel.x, tel.y + 38f, 0.40f, if (superReady) GameUiPalette.ACCENT_WARN else GameUiPalette.TEXT_PRIMARY)

        val weapTitle = p.activeSelectableWeapon?.shortCode ?: "MAIN GUN"
        GameUiPrimitives.drawCenteredText(
            batch, font, layout, "WEAP: $weapTitle",
            deck.weapButton.centerX, deck.weapButton.centerY, 0.39f,
            if (p.activeSelectableWeapon != null) GameUiPalette.ACCENT_PRIMARY else GameUiPalette.TEXT_SECONDARY,
        )

        val rollLabel = if (engine.mode == GameMode.CAMPAIGN) {
            if (rollReady) "ROLL" else String.format("%.1f", p.rollCooldownTimer)
        } else {
            "ROLL ${p.arcadeRollCharges}"
        }
        GameUiPrimitives.drawCenteredText(
            batch, font, layout, rollLabel,
            deck.rollButton.centerX, deck.rollButton.centerY, 0.38f,
            if (rollReady) GameUiPalette.BG_CANVAS else GameUiPalette.TEXT_SECONDARY,
        )
        GameUiPrimitives.drawCenteredText(
            batch, font, layout, "BOMB ${p.bombs}",
            deck.bombButton.centerX, deck.bombButton.centerY, 0.36f,
            if (bombReady) GameUiPalette.BG_CANVAS else GameUiPalette.TEXT_SECONDARY,
        )
        GameUiPrimitives.drawCenteredText(
            batch, font, layout, "SUPER",
            deck.superButton.centerX, deck.superButton.centerY, 0.38f,
            if (superReady) GameUiPalette.BG_CANVAS else GameUiPalette.TEXT_SECONDARY,
        )
        batch.end()
    }

    private fun renderTitle(
        batch: SpriteBatch,
        shapes: ShapeRenderer,
        font: BitmapFont,
        leftX: Float,
        bottomY: Float,
        worldW: Float,
        worldH: Float,
    ) {
        val cx = leftX + worldW * 0.5f
        val cy = bottomY + worldH * 0.5f
        val cardW = 412f
        val hasSave = engine.hasSavedCampaign()
        val cardH = if (hasSave) 590f else 530f
        cardRect.set(cx - cardW * 0.5f, cy - cardH * 0.5f, cardW, cardH)

        GameUiPrimitives.drawModalBackdropAndCard(shapes, leftX, bottomY, worldW, worldH, cardRect, GameUiPalette.ACCENT_PRIMARY)

        var y = cardRect.y + cardH - 178f
        if (hasSave) {
            titleContinueRect.set(cardRect.x + 24f, y, cardW - 48f, 54f)
            y -= 66f
        } else {
            titleContinueRect.set(0f, 0f, 0f, 0f)
        }
        titleCampaignRect.set(cardRect.x + 24f, y, cardW - 48f, 54f)
        y -= 66f
        titleArcadeRect.set(cardRect.x + 24f, y, cardW - 48f, 52f)
        y -= 66f
        titleHowToRect.set(cardRect.x + 24f, y, cardW - 48f, 48f)
        y -= 60f
        val halfW = (cardW - 60f) * 0.5f
        titleSettingsRect.set(cardRect.x + 24f, y, halfW, 48f)
        titleAboutRect.set(cardRect.x + 36f + halfW, y, halfW, 48f)

        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        if (hasSave) {
            GameUiPrimitives.drawButtonFilled(shapes, titleContinueRect, GameUiPalette.ACCENT_SUCCESS, 12f)
            GameUiPrimitives.drawButtonFilled(shapes, titleCampaignRect, GameUiPalette.SURFACE_ELEVATED, 12f)
        } else {
            GameUiPrimitives.drawButtonFilled(shapes, titleCampaignRect, GameUiPalette.ACCENT_PRIMARY, 12f)
        }
        GameUiPrimitives.drawButtonFilled(shapes, titleArcadeRect, GameUiPalette.ACCENT_WARN, 12f)
        GameUiPrimitives.drawButtonFilled(shapes, titleHowToRect, GameUiPalette.SURFACE_ELEVATED, 12f)
        GameUiPrimitives.drawButtonFilled(shapes, titleSettingsRect, GameUiPalette.SURFACE_ELEVATED, 12f)
        GameUiPrimitives.drawButtonFilled(shapes, titleAboutRect, GameUiPalette.SURFACE_ELEVATED, 12f)
        shapes.end()

        batch.begin()
        GameUiPrimitives.drawCenteredText(batch, font, layout, "SKY TALON 1945", cx, cardRect.y + cardH - 46f, 0.84f, GameUiPalette.ACCENT_PRIMARY)
        GameUiPrimitives.drawCenteredText(batch, font, layout, "16-BIT VERTICAL STRIKE", cx, cardRect.y + cardH - 80f, 0.44f, GameUiPalette.TEXT_SECONDARY)
        GameUiPrimitives.drawCenteredText(
            batch, font, layout,
            "CAMP HI: ${engine.campaignHighScore}   ARC HI: ${engine.arcadeHighScore}",
            cx, cardRect.y + cardH - 110f, 0.42f, GameUiPalette.ACCENT_WARN,
        )

        if (hasSave) {
            GameUiPrimitives.drawCenteredText(
                batch, font, layout,
                "CONTINUE ${engine.savedCampaignSummary()}",
                titleContinueRect.centerX, titleContinueRect.centerY, 0.54f, GameUiPalette.BG_CANVAS,
            )
            GameUiPrimitives.drawCenteredText(
                batch, font, layout,
                "NEW CAMPAIGN",
                titleCampaignRect.centerX, titleCampaignRect.centerY, 0.52f, GameUiPalette.TEXT_PRIMARY,
            )
        } else {
            GameUiPrimitives.drawCenteredText(
                batch, font, layout,
                "CAMPAIGN SORTIE",
                titleCampaignRect.centerX, titleCampaignRect.centerY, 0.56f, GameUiPalette.BG_CANVAS,
            )
        }
        GameUiPrimitives.drawCenteredText(batch, font, layout, "ARCADE 1945", titleArcadeRect.centerX, titleArcadeRect.centerY, 0.54f, GameUiPalette.BG_CANVAS)
        GameUiPrimitives.drawCenteredText(batch, font, layout, "HOW TO PLAY", titleHowToRect.centerX, titleHowToRect.centerY, 0.48f, GameUiPalette.TEXT_PRIMARY)
        GameUiPrimitives.drawCenteredText(batch, font, layout, "SETTINGS", titleSettingsRect.centerX, titleSettingsRect.centerY, 0.48f, GameUiPalette.TEXT_PRIMARY)
        GameUiPrimitives.drawCenteredText(batch, font, layout, "ABOUT", titleAboutRect.centerX, titleAboutRect.centerY, 0.48f, GameUiPalette.TEXT_PRIMARY)
        batch.end()
    }

    private fun renderAircraftSelect(
        batch: SpriteBatch,
        shapes: ShapeRenderer,
        sprites: SkyTalonSprites,
        leftX: Float,
        bottomY: Float,
        worldW: Float,
        worldH: Float,
    ) {
        val cx = leftX + worldW * 0.5f
        val cy = bottomY + worldH * 0.5f
        val cardW = 420f
        val cardH = 720f
        cardRect.set(cx - cardW * 0.5f, cy - cardH * 0.5f, cardW, cardH)

        GameUiPrimitives.drawModalBackdropAndCard(shapes, leftX, bottomY, worldW, worldH, cardRect, GameUiPalette.ACCENT_PRIMARY)

        val rowTop = cardRect.y + cardH - 96f
        val rowH = 122f
        val rowGap = 12f
        for (i in 0 until 3) {
            aircraftCardRects[i].set(cardRect.x + 20f, rowTop - (i + 1) * rowH - i * rowGap, cardW - 40f, rowH)
        }

        val diffY = cardRect.y + 168f
        val diffW = (cardW - 56f) / 3f
        for (i in Difficulty.entries.indices) {
            diffRects[i].set(cardRect.x + 20f + i * (diffW + 8f), diffY, diffW, 50f)
        }

        selectLaunchRect.set(cardRect.x + 20f, cardRect.y + 92f, cardW - 40f, 56f)
        selectBackRect.set(cardRect.x + 20f, cardRect.y + 24f, cardW - 40f, 50f)

        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        for (i in AircraftCatalog.ALL.indices) {
            val spec = AircraftCatalog.ALL[i]
            val selected = spec.id == selectedAircraftForNext
            if (selected) {
                GameUiPrimitives.drawRoundedRectFilled(
                    shapes,
                    aircraftCardRects[i].x - 2f,
                    aircraftCardRects[i].y - 2f,
                    aircraftCardRects[i].w + 4f,
                    aircraftCardRects[i].h + 4f,
                    14f,
                    GameUiPalette.ACCENT_PRIMARY,
                )
            }
            GameUiPrimitives.drawRoundedRectFilled(
                shapes,
                aircraftCardRects[i].x,
                aircraftCardRects[i].y,
                aircraftCardRects[i].w,
                aircraftCardRects[i].h,
                12f,
                GameUiPalette.SURFACE_ELEVATED,
            )
        }

        for (i in Difficulty.entries.indices) {
            val selected = Difficulty.entries[i] == selectedDiffForNext
            GameUiPrimitives.drawButtonFilled(
                shapes,
                diffRects[i],
                if (selected) GameUiPalette.ACCENT_WARN else GameUiPalette.SURFACE_ELEVATED,
                10f,
            )
        }

        GameUiPrimitives.drawButtonFilled(shapes, selectLaunchRect, GameUiPalette.ACCENT_SUCCESS, 12f)
        GameUiPrimitives.drawButtonFilled(shapes, selectBackRect, GameUiPalette.SURFACE_ELEVATED, 12f)
        shapes.end()

        batch.begin()
        val font = sprites.font
        GameUiPrimitives.drawCenteredText(
            batch, font, layout,
            "SELECT AIRCRAFT (${selectedModeForNext.label})",
            cx, cardRect.y + cardH - 38f, 0.58f, GameUiPalette.ACCENT_PRIMARY,
        )
        GameUiPrimitives.drawCenteredText(
            batch, font, layout,
            "CHOOSE FIGHTER & DIFFICULTY",
            cx, cardRect.y + cardH - 68f, 0.42f, GameUiPalette.TEXT_SECONDARY,
        )

        for (i in AircraftCatalog.ALL.indices) {
            val spec = AircraftCatalog.ALL[i]
            val r = aircraftCardRects[i]
            val tex = sprites.playerSprite(spec.id, false)
            val aspect = tex.width.toFloat() / tex.height.toFloat().coerceAtLeast(1f)
            val ph = 64f
            val pw = ph * aspect
            batch.draw(tex, r.x + 14f, r.centerY - ph * 0.5f, pw, ph)

            val tx = r.x + 92f
            GameUiPrimitives.drawLeftText(batch, font, layout, spec.displayName, tx, r.y + r.h - 24f, 0.48f, GameUiPalette.ACCENT_PRIMARY)
            GameUiPrimitives.drawLeftText(batch, font, layout, "SPD ${spec.speed.toInt()}  ARMOR ${spec.baseArmor.toInt()}", tx, r.y + r.h - 50f, 0.39f, GameUiPalette.TEXT_PRIMARY)
            GameUiPrimitives.drawLeftText(batch, font, layout, "SUPER: ${spec.chargeShotName}", tx, r.y + r.h - 74f, 0.35f, GameUiPalette.ACCENT_WARN)
            GameUiPrimitives.drawLeftText(batch, font, layout, "BOMB: ${spec.megabombName}", tx, r.y + r.h - 98f, 0.35f, GameUiPalette.TEXT_SECONDARY)
        }

        for (i in Difficulty.entries.indices) {
            val d = Difficulty.entries[i]
            val selected = d == selectedDiffForNext
            val label = if (d == Difficulty.ELITE) "ELITE +40%" else d.label
            GameUiPrimitives.drawCenteredText(
                batch, font, layout, label,
                diffRects[i].centerX, diffRects[i].centerY, 0.40f,
                if (selected) GameUiPalette.BG_CANVAS else GameUiPalette.TEXT_PRIMARY,
            )
        }

        GameUiPrimitives.drawCenteredText(batch, font, layout, "LAUNCH SORTIE", selectLaunchRect.centerX, selectLaunchRect.centerY, 0.58f, GameUiPalette.BG_CANVAS)
        GameUiPrimitives.drawCenteredText(batch, font, layout, "BACK", selectBackRect.centerX, selectBackRect.centerY, 0.48f, GameUiPalette.TEXT_PRIMARY)
        batch.end()
    }

    private fun renderPauseModal(
        batch: SpriteBatch,
        shapes: ShapeRenderer,
        font: BitmapFont,
        leftX: Float,
        bottomY: Float,
        worldW: Float,
        worldH: Float,
    ) {
        val cx = leftX + worldW * 0.5f
        val cy = bottomY + worldH * 0.5f
        val cardW = 390f
        val cardH = 420f
        cardRect.set(cx - cardW * 0.5f, cy - cardH * 0.5f, cardW, cardH)
        GameUiPrimitives.drawModalBackdropAndCard(shapes, leftX, bottomY, worldW, worldH, cardRect, GameUiPalette.ACCENT_PRIMARY)

        primaryModalBtn.set(cardRect.x + 24f, cardRect.y + 246f, cardW - 48f, 54f)
        secondaryModalBtn.set(cardRect.x + 24f, cardRect.y + 180f, cardW - 48f, 50f)
        tertiaryModalBtn.set(cardRect.x + 24f, cardRect.y + 114f, cardW - 48f, 50f)
        quaternaryModalBtn.set(cardRect.x + 24f, cardRect.y + 48f, cardW - 48f, 50f)

        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        GameUiPrimitives.drawButtonFilled(shapes, primaryModalBtn, GameUiPalette.ACCENT_PRIMARY, 12f)
        GameUiPrimitives.drawButtonFilled(shapes, secondaryModalBtn, GameUiPalette.SURFACE_ELEVATED, 12f)
        GameUiPrimitives.drawButtonFilled(shapes, tertiaryModalBtn, GameUiPalette.SURFACE_ELEVATED, 12f)
        GameUiPrimitives.drawButtonFilled(shapes, quaternaryModalBtn, GameUiPalette.SURFACE_ELEVATED, 12f)
        shapes.end()

        batch.begin()
        GameUiPrimitives.drawCenteredText(batch, font, layout, "SORTIE PAUSED", cx, cardRect.y + cardH - 44f, 0.72f, GameUiPalette.ACCENT_PRIMARY)
        GameUiPrimitives.drawCenteredText(batch, font, layout, "${engine.currentMissionDef().code}  SCORE ${engine.score}", cx, cardRect.y + cardH - 82f, 0.46f, GameUiPalette.TEXT_SECONDARY)
        GameUiPrimitives.drawCenteredText(batch, font, layout, "RESUME", primaryModalBtn.centerX, primaryModalBtn.centerY, 0.56f, GameUiPalette.BG_CANVAS)
        GameUiPrimitives.drawCenteredText(batch, font, layout, "RESTART MISSION", secondaryModalBtn.centerX, secondaryModalBtn.centerY, 0.48f, GameUiPalette.TEXT_PRIMARY)
        GameUiPrimitives.drawCenteredText(batch, font, layout, "SETTINGS", tertiaryModalBtn.centerX, tertiaryModalBtn.centerY, 0.48f, GameUiPalette.TEXT_PRIMARY)
        GameUiPrimitives.drawCenteredText(batch, font, layout, "MAIN MENU", quaternaryModalBtn.centerX, quaternaryModalBtn.centerY, 0.48f, GameUiPalette.TEXT_PRIMARY)
        batch.end()
    }

    private fun renderDebriefModal(
        batch: SpriteBatch,
        shapes: ShapeRenderer,
        font: BitmapFont,
        leftX: Float,
        bottomY: Float,
        worldW: Float,
        worldH: Float,
    ) {
        val cx = leftX + worldW * 0.5f
        val cy = bottomY + worldH * 0.5f
        val cardW = 406f
        val cardH = 470f
        cardRect.set(cx - cardW * 0.5f, cy - cardH * 0.5f, cardW, cardH)
        GameUiPrimitives.drawModalBackdropAndCard(shapes, leftX, bottomY, worldW, worldH, cardRect, GameUiPalette.ACCENT_SUCCESS)

        primaryModalBtn.set(cardRect.x + 24f, cardRect.y + 90f, cardW - 48f, 54f)
        secondaryModalBtn.set(cardRect.x + 24f, cardRect.y + 24f, cardW - 48f, 50f)

        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        GameUiPrimitives.drawButtonFilled(shapes, primaryModalBtn, GameUiPalette.ACCENT_SUCCESS, 12f)
        GameUiPrimitives.drawButtonFilled(shapes, secondaryModalBtn, GameUiPalette.SURFACE_ELEVATED, 12f)
        shapes.end()

        val d = engine.lastDebrief
        batch.begin()
        GameUiPrimitives.drawCenteredText(batch, font, layout, "MISSION COMPLETE", cx, cardRect.y + cardH - 42f, 0.72f, GameUiPalette.ACCENT_SUCCESS)
        GameUiPrimitives.drawCenteredText(batch, font, layout, d.missionName, cx, cardRect.y + cardH - 78f, 0.48f, GameUiPalette.ACCENT_PRIMARY)

        var ty = cardRect.y + cardH - 134f
        val lx = cardRect.x + 32f
        val rx = cardRect.x + cardW - 32f
        drawStatRow(batch, font, "AIR / GROUND KILLS", "${d.airKills} / ${d.groundKills}", lx, rx, ty, GameUiPalette.TEXT_PRIMARY)
        ty -= 38f
        drawStatRow(batch, font, "GOLD BULLION (MAX GLINT)", "${d.goldBarsCollected} (${d.goldGlintMaxCount})", lx, rx, ty, GameUiPalette.ACCENT_WARN)
        ty -= 38f
        drawStatRow(batch, font, "MAX GLINT CHAIN", "${d.maxGlintChain}X", lx, rx, ty, GameUiPalette.ACCENT_WARN)
        ty -= 38f
        drawStatRow(batch, font, "MISSION + HULL BONUS", "+${d.missionBonusCredits + d.hullBonusCredits} CR", lx, rx, ty, GameUiPalette.ACCENT_SUCCESS)
        ty -= 38f
        drawStatRow(batch, font, "TOTAL CREDITS EARNED", "+${d.creditsEarned} CR", lx, rx, ty, GameUiPalette.ACCENT_PRIMARY)

        val primaryLabel = if (engine.mode == GameMode.CAMPAIGN) "OPEN MERCENARY HANGAR" else "NEXT STAGE"
        GameUiPrimitives.drawCenteredText(batch, font, layout, primaryLabel, primaryModalBtn.centerX, primaryModalBtn.centerY, 0.50f, GameUiPalette.BG_CANVAS)
        GameUiPrimitives.drawCenteredText(batch, font, layout, "MAIN MENU", secondaryModalBtn.centerX, secondaryModalBtn.centerY, 0.48f, GameUiPalette.TEXT_PRIMARY)
        batch.end()
    }

    private fun renderEndModal(
        batch: SpriteBatch,
        shapes: ShapeRenderer,
        font: BitmapFont,
        isVictory: Boolean,
        leftX: Float,
        bottomY: Float,
        worldW: Float,
        worldH: Float,
    ) {
        val cx = leftX + worldW * 0.5f
        val cy = bottomY + worldH * 0.5f
        val cardW = 400f
        val cardH = 420f
        cardRect.set(cx - cardW * 0.5f, cy - cardH * 0.5f, cardW, cardH)
        val border = if (isVictory) GameUiPalette.ACCENT_SUCCESS else GameUiPalette.ACCENT_DANGER
        GameUiPrimitives.drawModalBackdropAndCard(shapes, leftX, bottomY, worldW, worldH, cardRect, border)

        primaryModalBtn.set(cardRect.x + 24f, cardRect.y + 92f, cardW - 48f, 54f)
        secondaryModalBtn.set(cardRect.x + 24f, cardRect.y + 26f, cardW - 48f, 50f)

        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        GameUiPrimitives.drawButtonFilled(shapes, primaryModalBtn, if (isVictory) GameUiPalette.ACCENT_SUCCESS else GameUiPalette.ACCENT_PRIMARY, 12f)
        GameUiPrimitives.drawButtonFilled(shapes, secondaryModalBtn, GameUiPalette.SURFACE_ELEVATED, 12f)
        shapes.end()

        val hi = if (engine.mode == GameMode.CAMPAIGN) engine.campaignHighScore else engine.arcadeHighScore
        batch.begin()
        GameUiPrimitives.drawCenteredText(
            batch, font, layout,
            if (isVictory) "CAMPAIGN VICTORY!" else "AIRCRAFT LOST",
            cx, cardRect.y + cardH - 46f, 0.72f, border,
        )
        if (engine.lastRunNewBest) {
            GameUiPrimitives.drawCenteredText(batch, font, layout, "NEW BEST!", cx, cardRect.y + cardH - 84f, 0.54f, GameUiPalette.ACCENT_WARN)
        }
        GameUiPrimitives.drawCenteredText(batch, font, layout, "SCORE: ${engine.score}", cx, cardRect.y + cardH - 134f, 0.58f, GameUiPalette.TEXT_PRIMARY)
        GameUiPrimitives.drawCenteredText(batch, font, layout, "HIGH SCORE: $hi", cx, cardRect.y + cardH - 174f, 0.48f, GameUiPalette.TEXT_SECONDARY)
        GameUiPrimitives.drawCenteredText(batch, font, layout, "STAGE: ${engine.currentMissionDef().code}", cx, cardRect.y + cardH - 210f, 0.46f, GameUiPalette.ACCENT_PRIMARY)

        GameUiPrimitives.drawCenteredText(batch, font, layout, "PLAY AGAIN", primaryModalBtn.centerX, primaryModalBtn.centerY, 0.54f, GameUiPalette.BG_CANVAS)
        GameUiPrimitives.drawCenteredText(batch, font, layout, "MAIN MENU", secondaryModalBtn.centerX, secondaryModalBtn.centerY, 0.48f, GameUiPalette.TEXT_PRIMARY)
        batch.end()
    }

    private fun renderHowToPlay(
        batch: SpriteBatch,
        shapes: ShapeRenderer,
        font: BitmapFont,
        leftX: Float,
        bottomY: Float,
        worldW: Float,
        worldH: Float,
    ) {
        val cx = leftX + worldW * 0.5f
        val cy = bottomY + worldH * 0.5f
        val cardW = 420f
        val cardH = 560f
        cardRect.set(cx - cardW * 0.5f, cy - cardH * 0.5f, cardW, cardH)
        GameUiPrimitives.drawModalBackdropAndCard(shapes, leftX, bottomY, worldW, worldH, cardRect, GameUiPalette.ACCENT_PRIMARY)

        modalCloseRect.set(cardRect.x + 24f, cardRect.y + 22f, cardW - 48f, 52f)
        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        GameUiPrimitives.drawButtonFilled(shapes, modalCloseRect, GameUiPalette.ACCENT_PRIMARY, 12f)
        shapes.end()

        val lines = listOf(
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
        batch.begin()
        GameUiPrimitives.drawCenteredText(batch, font, layout, "HOW TO PLAY", cx, cardRect.y + cardH - 40f, 0.70f, GameUiPalette.ACCENT_PRIMARY)
        var ty = cardRect.y + cardH - 92f
        for (line in lines) {
            GameUiPrimitives.drawLeftText(batch, font, layout, line, cardRect.x + 22f, ty, 0.37f, GameUiPalette.TEXT_PRIMARY)
            ty -= 42f
        }
        GameUiPrimitives.drawCenteredText(batch, font, layout, "GOT IT", modalCloseRect.centerX, modalCloseRect.centerY, 0.54f, GameUiPalette.BG_CANVAS)
        batch.end()
    }

    private fun renderSettings(
        batch: SpriteBatch,
        shapes: ShapeRenderer,
        font: BitmapFont,
        leftX: Float,
        bottomY: Float,
        worldW: Float,
        worldH: Float,
    ) {
        val cx = leftX + worldW * 0.5f
        val cy = bottomY + worldH * 0.5f
        val cardW = 420f
        val cardH = 660f
        cardRect.set(cx - cardW * 0.5f, cy - cardH * 0.5f, cardW, cardH)
        GameUiPrimitives.drawModalBackdropAndCard(shapes, leftX, bottomY, worldW, worldH, cardRect, GameUiPalette.ACCENT_PRIMARY)

        val btnW = cardW - 44f
        val x0 = cardRect.x + 22f
        var y = cardRect.y + cardH - 126f
        val step = 56f
        val rects = listOf(setSoundRect, setMusicRect, setHapticsRect, setControlsRect, setHandRect, setReducedRect, setAboutRect, setResetRect)
        for (r in rects) {
            r.set(x0, y, btnW, 48f)
            y -= step
        }
        setCloseRect.set(x0, cardRect.y + 20f, btnW, 52f)

        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        for (i in 0 until rects.size - 1) {
            GameUiPrimitives.drawButtonFilled(shapes, rects[i], GameUiPalette.SURFACE_ELEVATED, 10f)
        }
        GameUiPrimitives.drawButtonFilled(shapes, setResetRect, Color(0.32f, 0.11f, 0.16f, 0.95f), 10f)
        GameUiPrimitives.drawButtonFilled(shapes, setCloseRect, GameUiPalette.ACCENT_PRIMARY, 12f)
        shapes.end()

        val s = engine.settings
        batch.begin()
        GameUiPrimitives.drawCenteredText(batch, font, layout, "SETTINGS", cx, cardRect.y + cardH - 38f, 0.72f, GameUiPalette.ACCENT_PRIMARY)
        drawSettingRow(batch, font, setSoundRect, "SOUND EFFECTS", if (s.soundEnabled) "ON" else "OFF", s.soundEnabled)
        drawSettingRow(batch, font, setMusicRect, "MUSIC MODE", s.musicMode.label, s.musicMode != MusicMode.OFF)
        drawSettingRow(batch, font, setHapticsRect, "HAPTIC FEEDBACK", if (s.hapticsEnabled) "ON" else "OFF", s.hapticsEnabled)
        drawSettingRow(batch, font, setControlsRect, "STEERING", s.controlScheme.label, true)
        drawSettingRow(batch, font, setHandRect, "ACTION DECK", if (s.leftHandedDeck) "LEFT-HANDED" else "RIGHT-HANDED", true)
        drawSettingRow(batch, font, setReducedRect, "REDUCED MOTION", if (s.reducedMotion) "ON" else "OFF", s.reducedMotion)
        drawSettingRow(batch, font, setAboutRect, "ABOUT SKY TALON 1945", "v${buildInfo.versionName}", true)
        GameUiPrimitives.drawCenteredText(batch, font, layout, "RESET ALL PROGRESS", setResetRect.centerX, setResetRect.centerY, 0.46f, GameUiPalette.ACCENT_DANGER)
        GameUiPrimitives.drawCenteredText(batch, font, layout, "CLOSE", setCloseRect.centerX, setCloseRect.centerY, 0.54f, GameUiPalette.BG_CANVAS)
        batch.end()
    }

    private fun renderResetConfirm(
        batch: SpriteBatch,
        shapes: ShapeRenderer,
        font: BitmapFont,
        leftX: Float,
        bottomY: Float,
        worldW: Float,
        worldH: Float,
    ) {
        val cx = leftX + worldW * 0.5f
        val cy = bottomY + worldH * 0.5f
        val cardW = 390f
        val cardH = 290f
        cardRect.set(cx - cardW * 0.5f, cy - cardH * 0.5f, cardW, cardH)
        GameUiPrimitives.drawModalBackdropAndCard(shapes, leftX, bottomY, worldW, worldH, cardRect, GameUiPalette.ACCENT_DANGER)

        resetCancelRect.set(cardRect.x + 24f, cardRect.y + 88f, cardW - 48f, 52f)
        resetConfirmRect.set(cardRect.x + 24f, cardRect.y + 24f, cardW - 48f, 50f)

        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        GameUiPrimitives.drawButtonFilled(shapes, resetCancelRect, GameUiPalette.ACCENT_PRIMARY, 12f)
        GameUiPrimitives.drawButtonFilled(shapes, resetConfirmRect, GameUiPalette.ACCENT_DANGER, 12f)
        shapes.end()

        batch.begin()
        GameUiPrimitives.drawCenteredText(batch, font, layout, "RESET PROGRESS?", cx, cardRect.y + cardH - 44f, 0.68f, GameUiPalette.ACCENT_DANGER)
        GameUiPrimitives.drawCenteredText(batch, font, layout, "Clears high scores & saved Campaign.", cx, cardRect.y + cardH - 96f, 0.42f, GameUiPalette.TEXT_SECONDARY)
        GameUiPrimitives.drawCenteredText(batch, font, layout, "CANCEL (SAFE)", resetCancelRect.centerX, resetCancelRect.centerY, 0.52f, GameUiPalette.BG_CANVAS)
        GameUiPrimitives.drawCenteredText(batch, font, layout, "YES, RESET DATA", resetConfirmRect.centerX, resetConfirmRect.centerY, 0.48f, GameUiPalette.BG_CANVAS)
        batch.end()
    }

    private fun renderAbout(
        batch: SpriteBatch,
        shapes: ShapeRenderer,
        sprites: SkyTalonSprites,
        leftX: Float,
        bottomY: Float,
        worldW: Float,
        worldH: Float,
    ) {
        val cx = leftX + worldW * 0.5f
        val cy = bottomY + worldH * 0.5f
        val cardW = 408f
        val cardH = 520f
        cardRect.set(cx - cardW * 0.5f, cy - cardH * 0.5f, cardW, cardH)
        GameUiPrimitives.drawModalBackdropAndCard(shapes, leftX, bottomY, worldW, worldH, cardRect, GameUiPalette.ACCENT_PRIMARY)

        aboutPrivacyRect.set(cardRect.x + 24f, cardRect.y + 150f, cardW - 48f, 50f)
        aboutRateRect.set(cardRect.x + 24f, cardRect.y + 88f, cardW - 48f, 50f)
        modalCloseRect.set(cardRect.x + 24f, cardRect.y + 22f, cardW - 48f, 52f)

        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        GameUiPrimitives.drawRoundedRectFilled(shapes, cx - 166f, cardRect.y + cardH - 273f, 332f, 30f, 15f, GameUiPalette.SURFACE_ELEVATED)
        GameUiPrimitives.drawButtonFilled(shapes, aboutPrivacyRect, GameUiPalette.SURFACE_ELEVATED, 12f)
        GameUiPrimitives.drawButtonFilled(shapes, aboutRateRect, GameUiPalette.SURFACE_ELEVATED, 12f)
        GameUiPrimitives.drawButtonFilled(shapes, modalCloseRect, GameUiPalette.ACCENT_PRIMARY, 12f)
        shapes.end()

        batch.begin()
        val font = sprites.font
        val logo = sprites.happyPuppyLogo
        val lw = 180f
        val lh = lw * (logo.height.toFloat() / logo.width.toFloat())
        batch.draw(logo, cx - lw * 0.5f, cardRect.y + cardH - 130f, lw, lh)

        GameUiPrimitives.drawCenteredText(batch, font, layout, "SKY TALON 1945", cx, cardRect.y + cardH - 156f, 0.70f, GameUiPalette.ACCENT_PRIMARY)
        GameUiPrimitives.drawCenteredText(batch, font, layout, "v${buildInfo.versionName} (${buildInfo.versionCode})", cx, cardRect.y + cardH - 190f, 0.44f, GameUiPalette.TEXT_SECONDARY)
        GameUiPrimitives.drawCenteredText(batch, font, layout, "16-bit vertical shmup by Happy Puppy Apps", cx, cardRect.y + cardH - 224f, 0.40f, GameUiPalette.TEXT_PRIMARY)
        val trustText = "Offline - Ad-free - No data collected"
        val baseTrustScale = 0.42f
        font.data.setScale(baseTrustScale)
        layout.setText(font, trustText)
        val trustScale = if (layout.width > 308f && layout.width > 0f) baseTrustScale * (308f / layout.width) else baseTrustScale
        GameUiPrimitives.drawCenteredText(batch, font, layout, trustText, cx, cardRect.y + cardH - 258f, trustScale, GameUiPalette.ACCENT_SUCCESS)

        GameUiPrimitives.drawCenteredText(batch, font, layout, "PRIVACY POLICY", aboutPrivacyRect.centerX, aboutPrivacyRect.centerY, 0.48f, GameUiPalette.TEXT_PRIMARY)
        GameUiPrimitives.drawCenteredText(batch, font, layout, "RATE ON GOOGLE PLAY", aboutRateRect.centerX, aboutRateRect.centerY, 0.48f, GameUiPalette.TEXT_PRIMARY)
        GameUiPrimitives.drawCenteredText(batch, font, layout, "CLOSE", modalCloseRect.centerX, modalCloseRect.centerY, 0.54f, GameUiPalette.BG_CANVAS)
        batch.end()
    }

    fun handleTap(wx: Float, wy: Float): Boolean {
        if (engine.phase == GamePhase.PLAYING && subModal == ActiveSubModal.NONE) {
            if (pauseBtnRect.contains(wx, wy)) {
                onPlayClickSfx()
                engine.pauseGame()
                return true
            }
            return false
        }

        when (subModal) {
            ActiveSubModal.HOW_TO_PLAY -> {
                if (modalCloseRect.contains(wx, wy)) {
                    onPlayClickSfx()
                    subModal = ActiveSubModal.NONE
                    return true
                }
                return true
            }
            ActiveSubModal.SETTINGS -> return handleSettingsTap(wx, wy)
            ActiveSubModal.RESET_CONFIRM -> {
                if (resetCancelRect.contains(wx, wy)) {
                    onPlayClickSfx()
                    subModal = ActiveSubModal.SETTINGS
                    return true
                }
                if (resetConfirmRect.contains(wx, wy)) {
                    onPlayClickSfx()
                    engine.resetAllProgress()
                    onSaveSettings()
                    subModal = ActiveSubModal.NONE
                    engine.returnToMenu()
                    return true
                }
                return true
            }
            ActiveSubModal.ABOUT -> {
                when {
                    aboutPrivacyRect.contains(wx, wy) -> {
                        onPlayClickSfx()
                        onOpenPrivacyPolicy()
                    }
                    aboutRateRect.contains(wx, wy) -> {
                        onPlayClickSfx()
                        onRateApp()
                    }
                    modalCloseRect.contains(wx, wy) -> {
                        onPlayClickSfx()
                        subModal = ActiveSubModal.NONE
                    }
                }
                return true
            }
            ActiveSubModal.NONE -> Unit
        }

        return when (engine.phase) {
            GamePhase.READY -> handleTitleTap(wx, wy)
            GamePhase.AIRCRAFT_SELECT -> handleAircraftSelectTap(wx, wy)
            GamePhase.PAUSED -> handlePauseTap(wx, wy)
            GamePhase.MISSION_DEBRIEF -> handleDebriefTap(wx, wy)
            GamePhase.HANGAR_SHOP -> hangarOverlay.handleTap(wx, wy)
            GamePhase.VICTORY, GamePhase.GAME_OVER -> handleEndTap(wx, wy)
            else -> false
        }
    }

    private fun handleTitleTap(wx: Float, wy: Float): Boolean {
        when {
            engine.hasSavedCampaign() && titleContinueRect.contains(wx, wy) -> {
                onPlayClickSfx()
                hangarOverlay.resetBanner()
                engine.continueCampaign()
                return true
            }
            titleCampaignRect.contains(wx, wy) -> {
                onPlayClickSfx()
                selectedModeForNext = GameMode.CAMPAIGN
                selectedDiffForNext = engine.difficulty
                selectedAircraftForNext = engine.selectedAircraft
                engine.openAircraftSelect(GameMode.CAMPAIGN)
                return true
            }
            titleArcadeRect.contains(wx, wy) -> {
                onPlayClickSfx()
                selectedModeForNext = GameMode.ARCADE_1945
                selectedDiffForNext = engine.difficulty
                selectedAircraftForNext = engine.selectedAircraft
                engine.openAircraftSelect(GameMode.ARCADE_1945)
                return true
            }
            titleHowToRect.contains(wx, wy) -> {
                onPlayClickSfx()
                subModal = ActiveSubModal.HOW_TO_PLAY
                return true
            }
            titleSettingsRect.contains(wx, wy) -> {
                onPlayClickSfx()
                subModal = ActiveSubModal.SETTINGS
                return true
            }
            titleAboutRect.contains(wx, wy) -> {
                onPlayClickSfx()
                subModal = ActiveSubModal.ABOUT
                return true
            }
        }
        return false
    }

    private fun handleAircraftSelectTap(wx: Float, wy: Float): Boolean {
        for (i in AircraftCatalog.ALL.indices) {
            if (aircraftCardRects[i].contains(wx, wy)) {
                onPlayClickSfx()
                selectedAircraftForNext = AircraftCatalog.ALL[i].id
                return true
            }
        }
        for (i in Difficulty.entries.indices) {
            if (diffRects[i].contains(wx, wy)) {
                onPlayClickSfx()
                selectedDiffForNext = Difficulty.entries[i]
                return true
            }
        }
        if (selectLaunchRect.contains(wx, wy)) {
            onPlayClickSfx()
            engine.startNewGame(selectedModeForNext, selectedAircraftForNext, selectedDiffForNext)
            onSaveSettings()
            return true
        }
        if (selectBackRect.contains(wx, wy)) {
            onPlayClickSfx()
            engine.returnToMenu()
            return true
        }
        return false
    }

    private fun handlePauseTap(wx: Float, wy: Float): Boolean {
        when {
            primaryModalBtn.contains(wx, wy) -> {
                onPlayClickSfx()
                engine.resumeGame()
                return true
            }
            secondaryModalBtn.contains(wx, wy) -> {
                onPlayClickSfx()
                engine.startMissionSortie()
                return true
            }
            tertiaryModalBtn.contains(wx, wy) -> {
                onPlayClickSfx()
                subModal = ActiveSubModal.SETTINGS
                return true
            }
            quaternaryModalBtn.contains(wx, wy) -> {
                onPlayClickSfx()
                onSaveSettings()
                engine.returnToMenu()
                return true
            }
        }
        return false
    }

    private fun handleDebriefTap(wx: Float, wy: Float): Boolean {
        if (primaryModalBtn.contains(wx, wy)) {
            onPlayClickSfx()
            if (engine.mode == GameMode.CAMPAIGN) {
                hangarOverlay.resetBanner()
                engine.openHangarShop()
            } else {
                engine.launchNextMissionFromShopOrDebrief()
            }
            onSaveSettings()
            return true
        }
        if (secondaryModalBtn.contains(wx, wy)) {
            onPlayClickSfx()
            onSaveSettings()
            engine.returnToMenu()
            return true
        }
        return false
    }

    private fun handleEndTap(wx: Float, wy: Float): Boolean {
        if (primaryModalBtn.contains(wx, wy)) {
            onPlayClickSfx()
            engine.startNewGame(engine.mode, engine.selectedAircraft, engine.difficulty)
            onSaveSettings()
            return true
        }
        if (secondaryModalBtn.contains(wx, wy)) {
            onPlayClickSfx()
            onSaveSettings()
            engine.returnToMenu()
            return true
        }
        return false
    }

    private fun handleSettingsTap(wx: Float, wy: Float): Boolean {
        val s = engine.settings
        when {
            setSoundRect.contains(wx, wy) -> {
                engine.settings = s.copy(soundEnabled = !s.soundEnabled)
                onPlayClickSfx()
                onSaveSettings()
            }
            setMusicRect.contains(wx, wy) -> {
                val modes = MusicMode.entries
                val next = modes[(s.musicMode.ordinal + 1) % modes.size]
                engine.settings = s.copy(musicMode = next)
                onPlayClickSfx()
                onSaveSettings()
            }
            setHapticsRect.contains(wx, wy) -> {
                engine.settings = s.copy(hapticsEnabled = !s.hapticsEnabled)
                onPlayClickSfx()
                onSaveSettings()
            }
            setControlsRect.contains(wx, wy) -> {
                val next = if (s.controlScheme == ControlScheme.TOUCH_DRAG) {
                    ControlScheme.VIRTUAL_STICK
                } else {
                    ControlScheme.TOUCH_DRAG
                }
                engine.settings = s.copy(controlScheme = next)
                onPlayClickSfx()
                onSaveSettings()
            }
            setHandRect.contains(wx, wy) -> {
                engine.settings = s.copy(leftHandedDeck = !s.leftHandedDeck)
                onPlayClickSfx()
                onSaveSettings()
            }
            setReducedRect.contains(wx, wy) -> {
                engine.settings = s.copy(reducedMotion = !s.reducedMotion)
                onPlayClickSfx()
                onSaveSettings()
            }
            setAboutRect.contains(wx, wy) -> {
                onPlayClickSfx()
                subModal = ActiveSubModal.ABOUT
            }
            setResetRect.contains(wx, wy) -> {
                onPlayClickSfx()
                subModal = ActiveSubModal.RESET_CONFIRM
            }
            setCloseRect.contains(wx, wy) -> {
                onPlayClickSfx()
                subModal = ActiveSubModal.NONE
            }
        }
        return true
    }

    fun handleBackKey() {
        when (subModal) {
            ActiveSubModal.RESET_CONFIRM -> {
                subModal = ActiveSubModal.SETTINGS
                return
            }
            ActiveSubModal.HOW_TO_PLAY, ActiveSubModal.SETTINGS, ActiveSubModal.ABOUT -> {
                subModal = ActiveSubModal.NONE
                return
            }
            ActiveSubModal.NONE -> Unit
        }
        when (engine.phase) {
            GamePhase.PLAYING -> engine.pauseGame()
            GamePhase.PAUSED -> engine.resumeGame()
            GamePhase.AIRCRAFT_SELECT -> engine.returnToMenu()
            GamePhase.HANGAR_SHOP, GamePhase.MISSION_DEBRIEF, GamePhase.VICTORY, GamePhase.GAME_OVER -> {
                onSaveSettings()
                engine.returnToMenu()
            }
            else -> Unit
        }
    }

    private fun drawStatRow(
        batch: SpriteBatch,
        font: BitmapFont,
        label: String,
        value: String,
        lx: Float,
        rx: Float,
        y: Float,
        valueColor: Color,
    ) {
        GameUiPrimitives.drawLeftText(batch, font, layout, label, lx, y, 0.42f, GameUiPalette.TEXT_SECONDARY)
        GameUiPrimitives.drawRightText(batch, font, layout, value, rx, y, 0.46f, valueColor)
    }

    private fun drawSettingRow(
        batch: SpriteBatch,
        font: BitmapFont,
        rect: HitRect,
        label: String,
        value: String,
        highlight: Boolean,
    ) {
        GameUiPrimitives.drawLeftText(batch, font, layout, label, rect.x + 14f, rect.centerY, 0.43f, GameUiPalette.TEXT_PRIMARY)
        GameUiPrimitives.drawRightText(
            batch, font, layout, value, rect.x + rect.w - 14f, rect.centerY, 0.43f,
            if (highlight) GameUiPalette.ACCENT_PRIMARY else GameUiPalette.TEXT_SECONDARY,
        )
    }
}
