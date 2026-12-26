package com.happypuppy.skytalon1945.ui

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.BitmapFont
import com.badlogic.gdx.graphics.g2d.GlyphLayout
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import com.happypuppy.skytalon1945.render.SkyTalonSprites
import com.happypuppy.skytalon1945.sim.AircraftCatalog
import com.happypuppy.skytalon1945.sim.AircraftId
import com.happypuppy.skytalon1945.sim.CombatSystems
import com.happypuppy.skytalon1945.sim.ControlScheme
import com.happypuppy.skytalon1945.sim.Difficulty
import com.happypuppy.skytalon1945.sim.GameMode
import com.happypuppy.skytalon1945.sim.GamePhase
import com.happypuppy.skytalon1945.sim.MusicMode
import com.happypuppy.skytalon1945.sim.SafeInsets
import com.happypuppy.skytalon1945.sim.SkyTalonConstants
import com.happypuppy.skytalon1945.sim.SkyTalonCopy
import com.happypuppy.skytalon1945.sim.SkyTalonEngine
import com.happypuppy.skytalon1945.sim.SkyTalonLayout
import com.happypuppy.skytalon1945.sim.SkyTalonModalLayouts
import com.happypuppy.skytalon1945.sim.SkyTalonTypography
import kotlin.math.ceil
import kotlin.math.sin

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
    private val modals = SkyTalonModalLayouts()
    private var subModal: ActiveSubModal = ActiveSubModal.NONE
    private var selectedModeForNext: GameMode = GameMode.CAMPAIGN
    private var selectedDiffForNext: Difficulty = Difficulty.VETERAN
    private var selectedAircraftForNext: AircraftId = AircraftId.P38_VALKYRIE

    private val pauseBtnRect = HitRect(
        SkyTalonLayout.PAUSE_BTN_X,
        SkyTalonLayout.PAUSE_BTN_Y,
        SkyTalonLayout.PAUSE_BTN_SIZE,
        SkyTalonLayout.PAUSE_BTN_SIZE,
    )

    // Pre-allocated colors to keep render() allocation-free
    private val splashPrimaryColor = Color()
    private val splashCyanColor = Color()
    private val splashMutedColor = Color()
    private val weapInactiveBg = Color(0.09f, 0.12f, 0.22f, 0.9f)
    private val resetRowBg = Color(0.32f, 0.11f, 0.16f, 0.95f)
    private val superChargingTint = Color(0.96f, 0.62f, 0.04f, 0.20f)
    private val superReadyRimColor = Color()

    fun updateViewportBounds(worldH: Float, safeInsets: SafeInsets) {
        val livePause = SkyTalonLayout.computePauseButtonRect(worldH, safeInsets.top)
        pauseBtnRect.set(livePause.x, livePause.y, livePause.w, livePause.h)
    }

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
        safeInsets: SafeInsets = SafeInsets(),
    ) {
        val font = sprites.font
        val modalBottomY = bottomY + safeInsets.bottom
        val modalWorldH = (worldH - safeInsets.top - safeInsets.bottom).coerceAtLeast(1f)

        // 1. In-Game Happy Puppy + Sky Talon 1945 Intro Splash
        if (splash.isActive || engine.phase == GamePhase.INTRO) {
            if (splash.isRevealingUnderlying) {
                renderTitle(batch, shapes, font, leftX, bottomY, worldW, worldH, modalBottomY, modalWorldH)
            }
            renderIntroSplash(batch, shapes, sprites, splash, leftX, bottomY, worldW, worldH)
            return
        }

        // 2. Gameplay HUD + Boss Banner + Bottom Action Deck
        if (engine.phase == GamePhase.PLAYING || engine.phase == GamePhase.PAUSED) {
            renderGameplayHudAndDeck(batch, shapes, font, elapsed, leftX, bottomY, worldW, worldH, safeInsets)
        }

        // 3. Sub-modals take priority over underlying phase overlays
        when (subModal) {
            ActiveSubModal.HOW_TO_PLAY -> {
                renderHowToPlay(batch, shapes, font, leftX, bottomY, worldW, worldH, modalBottomY, modalWorldH)
                return
            }
            ActiveSubModal.SETTINGS -> {
                renderSettings(batch, shapes, font, leftX, bottomY, worldW, worldH, modalBottomY, modalWorldH)
                return
            }
            ActiveSubModal.RESET_CONFIRM -> {
                renderResetConfirm(batch, shapes, font, leftX, bottomY, worldW, worldH, modalBottomY, modalWorldH)
                return
            }
            ActiveSubModal.ABOUT -> {
                renderAbout(batch, shapes, sprites, leftX, bottomY, worldW, worldH, modalBottomY, modalWorldH)
                return
            }
            ActiveSubModal.NONE -> Unit
        }

        // 4. Primary phase modals
        when (engine.phase) {
            GamePhase.READY -> renderTitle(batch, shapes, font, leftX, bottomY, worldW, worldH, modalBottomY, modalWorldH)
            GamePhase.AIRCRAFT_SELECT -> renderAircraftSelect(batch, shapes, sprites, leftX, bottomY, worldW, worldH, modalBottomY, modalWorldH)
            GamePhase.PAUSED -> renderPauseModal(batch, shapes, font, leftX, bottomY, worldW, worldH, modalBottomY, modalWorldH)
            GamePhase.MISSION_DEBRIEF -> renderDebriefModal(batch, shapes, font, leftX, bottomY, worldW, worldH, modalBottomY, modalWorldH)
            GamePhase.HANGAR_SHOP -> hangarOverlay.render(batch, shapes, font, layout, leftX, bottomY, worldW, worldH, modalBottomY, modalWorldH)
            GamePhase.VICTORY -> renderEndModal(batch, shapes, font, isVictory = true, leftX, bottomY, worldW, worldH, modalBottomY, modalWorldH)
            GamePhase.GAME_OVER -> renderEndModal(batch, shapes, font, isVictory = false, leftX, bottomY, worldW, worldH, modalBottomY, modalWorldH)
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
        if (fgAlpha > 0.001f) {
            // Progress bar
            val barW = 240f
            val barH = 8f
            shapes.setColor(0.17f, 0.23f, 0.36f, fgAlpha)
            shapes.rect(cx - barW * 0.5f, cy - 170f, barW, barH)
            shapes.setColor(GameUiPalette.ACCENT_PRIMARY.r, GameUiPalette.ACCENT_PRIMARY.g, GameUiPalette.ACCENT_PRIMARY.b, fgAlpha)
            shapes.rect(cx - barW * 0.5f, cy - 170f, barW * splash.progress, barH)
        }
        shapes.end()

        if (fgAlpha <= 0.001f) return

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

        splashPrimaryColor.set(GameUiPalette.TEXT_PRIMARY.r, GameUiPalette.TEXT_PRIMARY.g, GameUiPalette.TEXT_PRIMARY.b, fgAlpha)
        splashCyanColor.set(GameUiPalette.ACCENT_PRIMARY.r, GameUiPalette.ACCENT_PRIMARY.g, GameUiPalette.ACCENT_PRIMARY.b, fgAlpha)
        splashMutedColor.set(GameUiPalette.TEXT_SECONDARY.r, GameUiPalette.TEXT_SECONDARY.g, GameUiPalette.TEXT_SECONDARY.b, fgAlpha)

        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "HAPPY PUPPY APPS PRESENTS", cx, cy + 16f, SkyTalonTypography.SPLASH_PRESENTS, splashMutedColor)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "SKY TALON 1945", cx, cy - 108f, SkyTalonTypography.SPLASH_TITLE, splashCyanColor)
        GameUiPrimitives.drawCenteredText(batch, sprites.font, layout, "TAP TO SKIP", cx, cy - 204f, SkyTalonTypography.SPLASH_SKIP, splashPrimaryColor)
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
        safeInsets: SafeInsets,
    ) {
        val deck = SkyTalonLayout.computeActionDeck(engine.settings.leftHandedDeck, safeInsets.bottom)
        val p = engine.player
        val def = engine.currentMissionDef()
        val boss = engine.boss
        val topY = bottomY + worldH
        val barY = SkyTalonLayout.computeHudBarY(worldH, safeInsets.top)
        val livePause = SkyTalonLayout.computePauseButtonRect(worldH, safeInsets.top)
        pauseBtnRect.set(livePause.x, livePause.y, livePause.w, livePause.h)

        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)

        // Top Option A HUD bar anchored below top safe cutout/system bar inset
        shapes.color = GameUiPalette.SURFACE_HUD
        shapes.rect(leftX, barY, worldW, topY - barY)
        shapes.color = GameUiPalette.BORDER_SUBTLE
        shapes.rect(leftX, barY, worldW, 2f)

        // Armor bar inside HUD
        val armorRatio = (p.armor / p.maxArmor).coerceIn(0f, 1f)
        val armorBarX = 16f
        val armorBarY = barY + 12f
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
            val pipY = barY + 12f
            shapes.color = if (i < p.phaseShields) GameUiPalette.ACCENT_PRIMARY else GameUiPalette.SURFACE_ELEVATED
            shapes.rect(pipX, pipY, 13f, 12f)
        }

        // Pause button (Tier 1 icon-only >= 48dp on 411dp phones)
        GameUiPrimitives.drawButtonFilled(shapes, pauseBtnRect, GameUiPalette.SURFACE_ELEVATED, 10f)
        SkyTalonUiIcons.drawPauseIcon(shapes, pauseBtnRect.centerX, pauseBtnRect.centerY, GameUiPalette.TEXT_PRIMARY, scale = 1.0f)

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

        // Bottom Action & Telemetry Deck (lifted above bottom gesture inset)
        val deckTopY = deck.deckBounds.y + deck.deckBounds.h
        shapes.color = GameUiPalette.SURFACE_HUD
        shapes.rect(leftX, bottomY, worldW, deckTopY - bottomY)
        shapes.color = GameUiPalette.BORDER_SUBTLE
        shapes.rect(leftX, deckTopY - 2f, worldW, 2f)

        // Charge meter inside telemetry area
        val tel = deck.telemetryArea
        GameUiPrimitives.drawRoundedRectFilled(shapes, tel.x, tel.y + 8f, tel.w, 14f, 6f, GameUiPalette.SURFACE_ELEVATED)
        val chargeFrac = (p.chargeMeter / SkyTalonConstants.CHARGE_SUPER_MAX).coerceIn(0f, 1f)
        if (chargeFrac > 0f) {
            val cCol = if (chargeFrac >= 1f) GameUiPalette.ACCENT_WARN else GameUiPalette.ACCENT_PRIMARY
            GameUiPrimitives.drawRoundedRectFilled(shapes, tel.x, tel.y + 8f, (tel.w * chargeFrac).coerceAtLeast(8f), 14f, 6f, cCol)
        }

        // WEAP cycle button (icon + active weapon short code + cycle arrows)
        val weapBtn = deck.weapButton
        val hasActiveOrdnance = p.activeSelectableWeapon != null
        val canCycleOrdnance = p.unlockedSelectable.isNotEmpty()
        if (hasActiveOrdnance) {
            GameUiPrimitives.drawRoundedRectFilled(
                shapes,
                weapBtn.x - 1.5f,
                weapBtn.y - 1.5f,
                weapBtn.w + 3f,
                weapBtn.h + 3f,
                13.5f,
                GameUiPalette.ACCENT_PRIMARY,
            )
        }
        GameUiPrimitives.drawButtonFilled(
            shapes,
            weapBtn,
            if (hasActiveOrdnance) GameUiPalette.SURFACE_ELEVATED else weapInactiveBg,
            12f,
        )
        SkyTalonUiIcons.drawWeaponIcon(
            shapes = shapes,
            weapon = p.activeSelectableWeapon,
            cx = weapBtn.x + WEAP_ICON_OFFSET_X,
            cy = weapBtn.centerY,
            primaryColor = if (hasActiveOrdnance) GameUiPalette.ACCENT_PRIMARY else GameUiPalette.TEXT_PRIMARY,
            accentColor = if (hasActiveOrdnance) GameUiPalette.ACCENT_WARN else GameUiPalette.TEXT_SECONDARY,
            scale = 1.0f,
        )
        SkyTalonUiIcons.drawSwapArrowsIcon(
            shapes = shapes,
            cx = weapBtn.x + weapBtn.w - WEAP_SWAP_INSET_X,
            cy = weapBtn.centerY,
            color = if (canCycleOrdnance) GameUiPalette.ACCENT_PRIMARY else GameUiPalette.BORDER_SUBTLE,
            scale = 0.72f,
        )

        // ROLL / BOMB / SUPER icon action buttons
        val rollReady = if (engine.mode == GameMode.CAMPAIGN) {
            p.rollCooldownTimer <= 0f && !p.isRolling
        } else {
            p.arcadeRollCharges > 0 && !p.isRolling
        }
        val rollCoolingDown = engine.mode == GameMode.CAMPAIGN && !rollReady && !p.isRolling && p.rollCooldownTimer > 0f
        val bombReady = p.bombs > 0
        val superReady = p.chargeMeter >= SkyTalonConstants.CHARGE_SUPER_MAX

        // 1. Barrel Roll button
        val rollBtn = deck.rollButton
        val rollBg = when {
            p.isRolling -> GameUiPalette.ACCENT_SUCCESS
            rollReady -> GameUiPalette.ACCENT_PRIMARY
            else -> GameUiPalette.SURFACE_ELEVATED
        }
        GameUiPrimitives.drawButtonFilled(shapes, rollBtn, rollBg, 14f)
        if (engine.mode == GameMode.CAMPAIGN) {
            if (rollCoolingDown) {
                val maxCd = CombatSystems.effectiveRollCooldown(p.rollCoolers).coerceAtLeast(0.1f)
                val readyFrac = (1f - p.rollCooldownTimer / maxCd).coerceIn(0f, 1f)
                val barX = rollBtn.x + 8f
                val barY = rollBtn.y + 6f
                val barW = rollBtn.w - 16f
                GameUiPrimitives.drawRoundedRectFilled(shapes, barX, barY, barW, 5f, 2.5f, GameUiPalette.BG_CANVAS)
                if (readyFrac > 0.02f) {
                    GameUiPrimitives.drawRoundedRectFilled(
                        shapes,
                        barX,
                        barY,
                        (barW * readyFrac).coerceAtLeast(5f),
                        5f,
                        2.5f,
                        GameUiPalette.ACCENT_PRIMARY,
                    )
                }
                SkyTalonUiIcons.drawBarrelRollIcon(
                    shapes = shapes,
                    cx = rollBtn.centerX - 9f,
                    cy = rollBtn.centerY + 6f,
                    primaryColor = GameUiPalette.TEXT_SECONDARY,
                    accentColor = GameUiPalette.BORDER_SUBTLE,
                    scale = 0.84f,
                )
                // Compact cooldown tenths badge pill
                GameUiPrimitives.drawRoundedRectFilled(
                    shapes,
                    rollBtn.x + rollBtn.w - COOLDOWN_PILL_W - 4f,
                    rollBtn.y + 14f,
                    COOLDOWN_PILL_W,
                    COOLDOWN_PILL_H,
                    6f,
                    GameUiPalette.BG_CANVAS,
                )
            } else {
                SkyTalonUiIcons.drawBarrelRollIcon(
                    shapes = shapes,
                    cx = rollBtn.centerX,
                    cy = rollBtn.centerY,
                    primaryColor = GameUiPalette.BG_CANVAS,
                    accentColor = GameUiPalette.SURFACE_ELEVATED,
                    scale = 1.16f,
                )
            }
        } else {
            // Arcade 1945 mode: barrel roll icon + compact numeric charge badge
            SkyTalonUiIcons.drawBarrelRollIcon(
                shapes = shapes,
                cx = rollBtn.centerX - 6f,
                cy = rollBtn.centerY + 3f,
                primaryColor = if (rollReady || p.isRolling) GameUiPalette.BG_CANVAS else GameUiPalette.TEXT_SECONDARY,
                accentColor = if (rollReady || p.isRolling) GameUiPalette.SURFACE_ELEVATED else GameUiPalette.BORDER_SUBTLE,
                scale = 1.00f,
            )
            GameUiPrimitives.drawRoundedRectFilled(
                shapes,
                rollBtn.x + rollBtn.w - COUNT_BADGE_SIZE - 4f,
                rollBtn.y + 4f,
                COUNT_BADGE_SIZE,
                COUNT_BADGE_SIZE,
                6f,
                if (rollReady || p.isRolling) GameUiPalette.BG_CANVAS else GameUiPalette.SURFACE_HUD,
            )
        }

        // 2. Megabomb button (aerial bomb icon + compact numeric count badge)
        val bombBtn = deck.bombButton
        GameUiPrimitives.drawButtonFilled(
            shapes,
            bombBtn,
            if (bombReady) GameUiPalette.ACCENT_DANGER else GameUiPalette.SURFACE_ELEVATED,
            14f,
        )
        SkyTalonUiIcons.drawBombIcon(
            shapes = shapes,
            cx = bombBtn.centerX - 6f,
            cy = bombBtn.centerY + 3f,
            primaryColor = if (bombReady) GameUiPalette.BG_CANVAS else GameUiPalette.TEXT_SECONDARY,
            accentColor = if (bombReady) GameUiPalette.ACCENT_WARN else GameUiPalette.BORDER_SUBTLE,
            detailColor = if (bombReady) GameUiPalette.TEXT_PRIMARY else GameUiPalette.SURFACE_HUD,
            scale = 1.06f,
        )
        GameUiPrimitives.drawRoundedRectFilled(
            shapes,
            bombBtn.x + bombBtn.w - COUNT_BADGE_SIZE - 4f,
            bombBtn.y + 4f,
            COUNT_BADGE_SIZE,
            COUNT_BADGE_SIZE,
            6f,
            if (bombReady) GameUiPalette.BG_CANVAS else GameUiPalette.SURFACE_HUD,
        )

        // 3. Super Attack button (lightning bolt icon + charge bar / ready pulse rim)
        val superBtn = deck.superButton
        if (superReady) {
            val pulse = if (engine.settings.reducedMotion) 1f else 0.65f + 0.35f * sin(elapsed * 8f)
            superReadyRimColor.set(
                GameUiPalette.TEXT_PRIMARY.r,
                GameUiPalette.TEXT_PRIMARY.g,
                GameUiPalette.TEXT_PRIMARY.b,
                pulse,
            )
            GameUiPrimitives.drawRoundedRectFilled(
                shapes,
                superBtn.x - 2f,
                superBtn.y - 2f,
                superBtn.w + 4f,
                superBtn.h + 4f,
                16f,
                superReadyRimColor,
            )
            GameUiPrimitives.drawButtonFilled(shapes, superBtn, GameUiPalette.ACCENT_WARN, 14f)
            SkyTalonUiIcons.drawSuperLightningIcon(
                shapes = shapes,
                cx = superBtn.centerX,
                cy = superBtn.centerY,
                primaryColor = GameUiPalette.BG_CANVAS,
                accentColor = GameUiPalette.TEXT_PRIMARY,
                scale = 1.22f,
                showSparks = true,
            )
        } else {
            GameUiPrimitives.drawButtonFilled(shapes, superBtn, GameUiPalette.SURFACE_ELEVATED, 14f)
            if (chargeFrac > 0.02f) {
                val fillH = ((superBtn.h - 12f) * chargeFrac).coerceAtLeast(6f)
                GameUiPrimitives.drawRoundedRectFilled(
                    shapes,
                    superBtn.x + 4f,
                    superBtn.y + 4f,
                    superBtn.w - 8f,
                    fillH,
                    10f,
                    superChargingTint,
                )
            }
            val barX = superBtn.x + 8f
            val barY = superBtn.y + 6f
            val barW = superBtn.w - 16f
            GameUiPrimitives.drawRoundedRectFilled(shapes, barX, barY, barW, 5f, 2.5f, GameUiPalette.BG_CANVAS)
            if (chargeFrac > 0.02f) {
                GameUiPrimitives.drawRoundedRectFilled(
                    shapes,
                    barX,
                    barY,
                    (barW * chargeFrac).coerceAtLeast(5f),
                    5f,
                    2.5f,
                    GameUiPalette.ACCENT_WARN,
                )
            }
            SkyTalonUiIcons.drawSuperLightningIcon(
                shapes = shapes,
                cx = superBtn.centerX,
                cy = superBtn.centerY + 4f,
                primaryColor = GameUiPalette.TEXT_SECONDARY,
                accentColor = if (chargeFrac >= 0.5f) GameUiPalette.ACCENT_WARN else GameUiPalette.BORDER_SUBTLE,
                scale = 1.02f,
                showSparks = chargeFrac >= 0.5f,
            )
        }

        shapes.end()

        // Text layer
        batch.begin()
        val hudTextY = barY + 50f
        GameUiPrimitives.drawLeftText(batch, font, layout, "SCORE ${engine.score}", 16f, hudTextY, SkyTalonTypography.HUD_SCORE, GameUiPalette.TEXT_PRIMARY)
        val rightStat = if (engine.mode == GameMode.CAMPAIGN) "CR ${engine.credits}" else "HI ${maxOf(engine.arcadeHighScore, engine.score)}"
        GameUiPrimitives.drawCenteredText(batch, font, layout, rightStat, 280f, hudTextY, SkyTalonTypography.HUD_STAT, GameUiPalette.ACCENT_SUCCESS)
        GameUiPrimitives.drawRightText(batch, font, layout, def.code, SkyTalonLayout.PAUSE_BTN_X - 12f, hudTextY, SkyTalonTypography.HUD_STAT, GameUiPalette.ACCENT_PRIMARY)

        // Boss callsign label
        if (boss != null) {
            val bTitle = if (boss.phase >= 2) boss.kind.phase2Name else boss.kind.phase1Name
            GameUiPrimitives.drawCenteredText(
                batch, font, layout, bTitle,
                SkyTalonLayout.WORLD_W * 0.5f, bossBannerY + 26f, SkyTalonTypography.HUD_BOSS_NAME,
                if (boss.phase >= 2) GameUiPalette.ACCENT_DANGER else GameUiPalette.ACCENT_WARN,
            )
        }

        // Telemetry labels
        val superText = if (superReady) {
            if (((elapsed * 6f).toInt() % 2) == 0) "SUPER READY!" else "TAP SUPER!"
        } else {
            "SUPER ${p.chargeMeter.toInt()}%  WNG:${p.wingmen}"
        }
        GameUiPrimitives.drawLeftText(batch, font, layout, superText, tel.x, tel.y + 38f, SkyTalonTypography.HUD_TELEMETRY, if (superReady) GameUiPalette.ACCENT_WARN else GameUiPalette.TEXT_PRIMARY)

        // Active weapon short code (paired with leading weapon icon & trailing swap arrows)
        val weapTitle = p.activeSelectableWeapon?.shortCode ?: "MAIN"
        GameUiPrimitives.drawCenteredText(
            batch,
            font,
            layout,
            weapTitle,
            weapBtn.x + WEAP_LABEL_CENTER_OFFSET_X,
            weapBtn.centerY,
            SkyTalonTypography.ACTION_DECK_WEAP,
            if (hasActiveOrdnance) GameUiPalette.ACCENT_PRIMARY else GameUiPalette.TEXT_PRIMARY,
        )

        // Barrel Roll numeric badge (Arcade charges or Campaign cooldown tenths pill)
        if (engine.mode == GameMode.CAMPAIGN) {
            if (rollCoolingDown) {
                GameUiPrimitives.drawCenteredText(
                    batch,
                    font,
                    layout,
                    cooldownTenthsString(p.rollCooldownTimer),
                    rollBtn.x + rollBtn.w - COOLDOWN_PILL_W * 0.5f - 4f,
                    rollBtn.y + 14f + COOLDOWN_PILL_H * 0.5f,
                    SkyTalonTypography.ACTION_DECK_BUTTON,
                    GameUiPalette.TEXT_PRIMARY,
                )
            }
        } else {
            GameUiPrimitives.drawCenteredText(
                batch,
                font,
                layout,
                countString(p.arcadeRollCharges),
                rollBtn.x + rollBtn.w - COUNT_BADGE_SIZE * 0.5f - 4f,
                rollBtn.y + 4f + COUNT_BADGE_SIZE * 0.5f,
                SkyTalonTypography.ACTION_DECK_BUTTON,
                if (rollReady || p.isRolling) GameUiPalette.ACCENT_PRIMARY else GameUiPalette.TEXT_SECONDARY,
            )
        }

        // Megabomb numeric count badge
        GameUiPrimitives.drawCenteredText(
            batch,
            font,
            layout,
            countString(p.bombs),
            bombBtn.x + bombBtn.w - COUNT_BADGE_SIZE * 0.5f - 4f,
            bombBtn.y + 4f + COUNT_BADGE_SIZE * 0.5f,
            SkyTalonTypography.ACTION_DECK_BUTTON,
            if (bombReady) GameUiPalette.ACCENT_DANGER else GameUiPalette.TEXT_SECONDARY,
        )
        batch.end()
    }

    private fun measureButtonWithIconStartX(
        rect: HitRect,
        font: BitmapFont,
        label: String,
        scale: Float,
    ): Float {
        font.data.setScale(scale)
        layout.setText(font, label)
        val totalW = SkyTalonTypography.BUTTON_ICON_W + SkyTalonTypography.BUTTON_ICON_GAP + layout.width
        return rect.centerX - totalW * 0.5f
    }

    private fun renderTitle(
        batch: SpriteBatch,
        shapes: ShapeRenderer,
        font: BitmapFont,
        leftX: Float,
        bottomY: Float,
        worldW: Float,
        worldH: Float,
        modalBottomY: Float = bottomY,
        modalWorldH: Float = worldH,
    ) {
        val cx = leftX + worldW * 0.5f
        val hasSave = engine.hasSavedCampaign()
        modals.recomputeTitle(leftX, modalBottomY, worldW, modalWorldH, hasSave)
        val iconAndGap = SkyTalonTypography.BUTTON_ICON_W + SkyTalonTypography.BUTTON_ICON_GAP
        val howToStartX = measureButtonWithIconStartX(modals.titleHowToRect, font, "HOW TO PLAY", SkyTalonTypography.SECONDARY_BUTTON)
        val settingsStartX = measureButtonWithIconStartX(modals.titleSettingsRect, font, "SETTINGS", SkyTalonTypography.SECONDARY_BUTTON)
        val aboutStartX = measureButtonWithIconStartX(modals.titleAboutRect, font, "ABOUT", SkyTalonTypography.SECONDARY_BUTTON)

        GameUiPrimitives.drawModalBackdropAndCard(shapes, leftX, bottomY, worldW, worldH, modals.card, GameUiPalette.ACCENT_PRIMARY)

        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        if (hasSave) {
            GameUiPrimitives.drawButtonFilled(shapes, modals.titleContinueRect, GameUiPalette.ACCENT_SUCCESS, 12f)
            GameUiPrimitives.drawButtonFilled(shapes, modals.titleCampaignRect, GameUiPalette.SURFACE_ELEVATED, 12f)
        } else {
            GameUiPrimitives.drawButtonFilled(shapes, modals.titleCampaignRect, GameUiPalette.ACCENT_PRIMARY, 12f)
        }
        GameUiPrimitives.drawButtonFilled(shapes, modals.titleArcadeRect, GameUiPalette.ACCENT_WARN, 12f)
        GameUiPrimitives.drawButtonFilled(shapes, modals.titleHowToRect, GameUiPalette.SURFACE_ELEVATED, 12f)
        GameUiPrimitives.drawButtonFilled(shapes, modals.titleSettingsRect, GameUiPalette.SURFACE_ELEVATED, 12f)
        GameUiPrimitives.drawButtonFilled(shapes, modals.titleAboutRect, GameUiPalette.SURFACE_ELEVATED, 12f)

        SkyTalonUiIcons.drawHelpIcon(
            shapes, howToStartX + SkyTalonTypography.BUTTON_ICON_W * 0.5f, modals.titleHowToRect.centerY,
            GameUiPalette.ACCENT_PRIMARY, GameUiPalette.SURFACE_ELEVATED, scale = 0.92f,
        )
        SkyTalonUiIcons.drawSettingsGearIcon(
            shapes, settingsStartX + SkyTalonTypography.BUTTON_ICON_W * 0.5f, modals.titleSettingsRect.centerY,
            GameUiPalette.TEXT_PRIMARY, GameUiPalette.SURFACE_ELEVATED, scale = 0.90f,
        )
        SkyTalonUiIcons.drawInfoIcon(
            shapes, aboutStartX + SkyTalonTypography.BUTTON_ICON_W * 0.5f, modals.titleAboutRect.centerY,
            GameUiPalette.TEXT_PRIMARY, GameUiPalette.SURFACE_ELEVATED, scale = 0.92f,
        )
        shapes.end()

        batch.begin()
        GameUiPrimitives.drawCenteredText(batch, font, layout, "SKY TALON 1945", cx, modals.titleLogoY, SkyTalonTypography.TITLE_LOGO, GameUiPalette.ACCENT_PRIMARY)
        GameUiPrimitives.drawCenteredText(batch, font, layout, "16-BIT VERTICAL STRIKE", cx, modals.titleSubtitleY, SkyTalonTypography.TITLE_SUBTITLE, GameUiPalette.TEXT_SECONDARY)
        GameUiPrimitives.drawCenteredText(
            batch, font, layout,
            "CAMP HI: ${engine.campaignHighScore}   ARC HI: ${engine.arcadeHighScore}",
            cx, modals.titleHighScoreY, SkyTalonTypography.TITLE_HIGHSCORE, GameUiPalette.ACCENT_WARN,
        )

        if (hasSave) {
            GameUiPrimitives.drawCenteredText(
                batch, font, layout,
                "CONTINUE ${engine.savedCampaignSummary()}",
                modals.titleContinueRect.centerX, modals.titleContinueRect.centerY, SkyTalonTypography.PRIMARY_BUTTON, GameUiPalette.BG_CANVAS,
            )
            GameUiPrimitives.drawCenteredText(
                batch, font, layout,
                "NEW CAMPAIGN",
                modals.titleCampaignRect.centerX, modals.titleCampaignRect.centerY, SkyTalonTypography.SECONDARY_BUTTON, GameUiPalette.TEXT_PRIMARY,
            )
        } else {
            GameUiPrimitives.drawCenteredText(
                batch, font, layout,
                "CAMPAIGN SORTIE",
                modals.titleCampaignRect.centerX, modals.titleCampaignRect.centerY, SkyTalonTypography.PRIMARY_BUTTON, GameUiPalette.BG_CANVAS,
            )
        }
        GameUiPrimitives.drawCenteredText(batch, font, layout, "ARCADE 1945", modals.titleArcadeRect.centerX, modals.titleArcadeRect.centerY, SkyTalonTypography.PRIMARY_BUTTON, GameUiPalette.BG_CANVAS)
        GameUiPrimitives.drawLeftText(batch, font, layout, "HOW TO PLAY", howToStartX + iconAndGap, modals.titleHowToRect.centerY, SkyTalonTypography.SECONDARY_BUTTON, GameUiPalette.TEXT_PRIMARY)
        GameUiPrimitives.drawLeftText(batch, font, layout, "SETTINGS", settingsStartX + iconAndGap, modals.titleSettingsRect.centerY, SkyTalonTypography.SECONDARY_BUTTON, GameUiPalette.TEXT_PRIMARY)
        GameUiPrimitives.drawLeftText(batch, font, layout, "ABOUT", aboutStartX + iconAndGap, modals.titleAboutRect.centerY, SkyTalonTypography.SECONDARY_BUTTON, GameUiPalette.TEXT_PRIMARY)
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
        modalBottomY: Float = bottomY,
        modalWorldH: Float = worldH,
    ) {
        val cx = leftX + worldW * 0.5f
        modals.recomputeAircraftSelect(leftX, modalBottomY, worldW, modalWorldH)

        GameUiPrimitives.drawModalBackdropAndCard(shapes, leftX, bottomY, worldW, worldH, modals.card, GameUiPalette.ACCENT_PRIMARY)

        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        for (i in AircraftCatalog.ALL.indices) {
            val spec = AircraftCatalog.ALL[i]
            val selected = spec.id == selectedAircraftForNext
            val r = modals.aircraftCardRects[i]
            if (selected) {
                GameUiPrimitives.drawRoundedRectFilled(
                    shapes,
                    r.x - 2f,
                    r.y - 2f,
                    r.w + 4f,
                    r.h + 4f,
                    14f,
                    GameUiPalette.ACCENT_PRIMARY,
                )
            }
            GameUiPrimitives.drawRoundedRectFilled(
                shapes,
                r.x,
                r.y,
                r.w,
                r.h,
                12f,
                GameUiPalette.SURFACE_ELEVATED,
            )
        }

        for (i in Difficulty.entries.indices) {
            val selected = Difficulty.entries[i] == selectedDiffForNext
            GameUiPrimitives.drawButtonFilled(
                shapes,
                modals.diffRects[i],
                if (selected) GameUiPalette.ACCENT_WARN else GameUiPalette.SURFACE_ELEVATED,
                10f,
            )
        }

        GameUiPrimitives.drawButtonFilled(shapes, modals.selectLaunchRect, GameUiPalette.ACCENT_SUCCESS, 12f)
        GameUiPrimitives.drawButtonFilled(shapes, modals.selectBackRect, GameUiPalette.SURFACE_ELEVATED, 12f)
        val backStartX = measureButtonWithIconStartX(modals.selectBackRect, sprites.font, "BACK", SkyTalonTypography.SECONDARY_BUTTON)
        SkyTalonUiIcons.drawBackArrowIcon(
            shapes, backStartX + SkyTalonTypography.BUTTON_ICON_W * 0.5f, modals.selectBackRect.centerY,
            GameUiPalette.TEXT_PRIMARY, scale = 0.92f,
        )
        shapes.end()

        batch.begin()
        val font = sprites.font
        GameUiPrimitives.drawCenteredText(
            batch, font, layout,
            "SELECT AIRCRAFT (${selectedModeForNext.label})",
            cx, modals.aircraftTitleY, SkyTalonTypography.AIRCRAFT_TITLE, GameUiPalette.ACCENT_PRIMARY,
        )
        GameUiPrimitives.drawCenteredText(
            batch, font, layout,
            "CHOOSE FIGHTER & DIFFICULTY",
            cx, modals.aircraftSubtitleY, SkyTalonTypography.AIRCRAFT_SUBTITLE, GameUiPalette.TEXT_SECONDARY,
        )

        for (i in AircraftCatalog.ALL.indices) {
            val spec = AircraftCatalog.ALL[i]
            val r = modals.aircraftCardRects[i]
            val tex = sprites.playerSprite(spec.id, false)
            val aspect = tex.width.toFloat() / tex.height.toFloat().coerceAtLeast(1f)
            val ph = 64f
            val pw = ph * aspect
            batch.draw(tex, r.x + 12f, r.centerY - ph * 0.5f, pw, ph)

            val tx = r.x + SkyTalonModalLayouts.AIRCRAFT_TEXT_OFFSET_X
            GameUiPrimitives.drawLeftText(batch, font, layout, spec.displayName, tx, r.y + SkyTalonModalLayouts.AIRCRAFT_NAME_Y_OFFSET, SkyTalonTypography.AIRCRAFT_NAME, GameUiPalette.ACCENT_PRIMARY)
            GameUiPrimitives.drawLeftText(batch, font, layout, "SPD ${spec.speed.toInt()}  ARMOR ${spec.baseArmor.toInt()}", tx, r.y + SkyTalonModalLayouts.AIRCRAFT_STAT_Y_OFFSET, SkyTalonTypography.AIRCRAFT_STAT, GameUiPalette.TEXT_PRIMARY)
            GameUiPrimitives.drawLeftText(batch, font, layout, "SUPER: ${spec.chargeShotName}", tx, r.y + SkyTalonModalLayouts.AIRCRAFT_SUPER_Y_OFFSET, SkyTalonTypography.AIRCRAFT_ABILITY, GameUiPalette.ACCENT_WARN)
            GameUiPrimitives.drawLeftText(batch, font, layout, "BOMB: ${spec.megabombName}", tx, r.y + SkyTalonModalLayouts.AIRCRAFT_BOMB_Y_OFFSET, SkyTalonTypography.AIRCRAFT_ABILITY, GameUiPalette.TEXT_SECONDARY)
        }

        for (i in Difficulty.entries.indices) {
            val d = Difficulty.entries[i]
            val selected = d == selectedDiffForNext
            val label = if (d == Difficulty.ELITE) "ELITE +40%" else d.label
            GameUiPrimitives.drawCenteredText(
                batch, font, layout, label,
                modals.diffRects[i].centerX, modals.diffRects[i].centerY, SkyTalonTypography.AIRCRAFT_DIFF,
                if (selected) GameUiPalette.BG_CANVAS else GameUiPalette.TEXT_PRIMARY,
            )
        }

        GameUiPrimitives.drawCenteredText(batch, font, layout, "LAUNCH SORTIE", modals.selectLaunchRect.centerX, modals.selectLaunchRect.centerY, SkyTalonTypography.PRIMARY_BUTTON, GameUiPalette.BG_CANVAS)
        GameUiPrimitives.drawLeftText(
            batch, font, layout, "BACK",
            backStartX + SkyTalonTypography.BUTTON_ICON_W + SkyTalonTypography.BUTTON_ICON_GAP,
            modals.selectBackRect.centerY, SkyTalonTypography.SECONDARY_BUTTON, GameUiPalette.TEXT_PRIMARY,
        )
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
        modalBottomY: Float = bottomY,
        modalWorldH: Float = worldH,
    ) {
        val cx = leftX + worldW * 0.5f
        modals.recomputePause(leftX, modalBottomY, worldW, modalWorldH)
        val iconAndGap = SkyTalonTypography.BUTTON_ICON_W + SkyTalonTypography.BUTTON_ICON_GAP
        val restartStartX = measureButtonWithIconStartX(modals.secondaryModalBtn, font, "RESTART MISSION", SkyTalonTypography.SECONDARY_BUTTON)
        val settingsStartX = measureButtonWithIconStartX(modals.tertiaryModalBtn, font, "SETTINGS", SkyTalonTypography.SECONDARY_BUTTON)
        val menuStartX = measureButtonWithIconStartX(modals.quaternaryModalBtn, font, "MAIN MENU", SkyTalonTypography.SECONDARY_BUTTON)
        GameUiPrimitives.drawModalBackdropAndCard(shapes, leftX, bottomY, worldW, worldH, modals.card, GameUiPalette.ACCENT_PRIMARY)

        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        GameUiPrimitives.drawButtonFilled(shapes, modals.primaryModalBtn, GameUiPalette.ACCENT_PRIMARY, 12f)
        GameUiPrimitives.drawButtonFilled(shapes, modals.secondaryModalBtn, GameUiPalette.SURFACE_ELEVATED, 12f)
        GameUiPrimitives.drawButtonFilled(shapes, modals.tertiaryModalBtn, GameUiPalette.SURFACE_ELEVATED, 12f)
        GameUiPrimitives.drawButtonFilled(shapes, modals.quaternaryModalBtn, GameUiPalette.SURFACE_ELEVATED, 12f)

        SkyTalonUiIcons.drawRestartIcon(
            shapes, restartStartX + SkyTalonTypography.BUTTON_ICON_W * 0.5f, modals.secondaryModalBtn.centerY,
            GameUiPalette.ACCENT_WARN, scale = 0.94f,
        )
        SkyTalonUiIcons.drawSettingsGearIcon(
            shapes, settingsStartX + SkyTalonTypography.BUTTON_ICON_W * 0.5f, modals.tertiaryModalBtn.centerY,
            GameUiPalette.TEXT_PRIMARY, GameUiPalette.SURFACE_ELEVATED, scale = 0.90f,
        )
        SkyTalonUiIcons.drawHomeIcon(
            shapes, menuStartX + SkyTalonTypography.BUTTON_ICON_W * 0.5f, modals.quaternaryModalBtn.centerY,
            GameUiPalette.TEXT_PRIMARY, GameUiPalette.SURFACE_ELEVATED, scale = 0.92f,
        )
        shapes.end()

        batch.begin()
        GameUiPrimitives.drawCenteredText(batch, font, layout, "SORTIE PAUSED", cx, modals.modalTitleY, SkyTalonTypography.MODAL_TITLE, GameUiPalette.ACCENT_PRIMARY)
        GameUiPrimitives.drawCenteredText(batch, font, layout, "${engine.currentMissionDef().code}  SCORE ${engine.score}", cx, modals.modalSubtitleY, SkyTalonTypography.MODAL_SUBTITLE, GameUiPalette.TEXT_SECONDARY)
        GameUiPrimitives.drawCenteredText(batch, font, layout, "RESUME", modals.primaryModalBtn.centerX, modals.primaryModalBtn.centerY, SkyTalonTypography.PRIMARY_BUTTON, GameUiPalette.BG_CANVAS)
        GameUiPrimitives.drawLeftText(batch, font, layout, "RESTART MISSION", restartStartX + iconAndGap, modals.secondaryModalBtn.centerY, SkyTalonTypography.SECONDARY_BUTTON, GameUiPalette.TEXT_PRIMARY)
        GameUiPrimitives.drawLeftText(batch, font, layout, "SETTINGS", settingsStartX + iconAndGap, modals.tertiaryModalBtn.centerY, SkyTalonTypography.SECONDARY_BUTTON, GameUiPalette.TEXT_PRIMARY)
        GameUiPrimitives.drawLeftText(batch, font, layout, "MAIN MENU", menuStartX + iconAndGap, modals.quaternaryModalBtn.centerY, SkyTalonTypography.SECONDARY_BUTTON, GameUiPalette.TEXT_PRIMARY)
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
        modalBottomY: Float = bottomY,
        modalWorldH: Float = worldH,
    ) {
        val cx = leftX + worldW * 0.5f
        modals.recomputeDebrief(leftX, modalBottomY, worldW, modalWorldH)
        val menuStartX = measureButtonWithIconStartX(modals.secondaryModalBtn, font, "MAIN MENU", SkyTalonTypography.SECONDARY_BUTTON)
        GameUiPrimitives.drawModalBackdropAndCard(shapes, leftX, bottomY, worldW, worldH, modals.card, GameUiPalette.ACCENT_SUCCESS)

        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        GameUiPrimitives.drawButtonFilled(shapes, modals.primaryModalBtn, GameUiPalette.ACCENT_SUCCESS, 12f)
        GameUiPrimitives.drawButtonFilled(shapes, modals.secondaryModalBtn, GameUiPalette.SURFACE_ELEVATED, 12f)
        SkyTalonUiIcons.drawHomeIcon(
            shapes, menuStartX + SkyTalonTypography.BUTTON_ICON_W * 0.5f, modals.secondaryModalBtn.centerY,
            GameUiPalette.TEXT_PRIMARY, GameUiPalette.SURFACE_ELEVATED, scale = 0.92f,
        )
        shapes.end()

        val d = engine.lastDebrief
        batch.begin()
        GameUiPrimitives.drawCenteredText(batch, font, layout, "MISSION COMPLETE", cx, modals.modalTitleY, SkyTalonTypography.MODAL_TITLE, GameUiPalette.ACCENT_SUCCESS)
        GameUiPrimitives.drawCenteredText(batch, font, layout, d.missionName, cx, modals.modalSubtitleY, SkyTalonTypography.MODAL_SUBTITLE, GameUiPalette.ACCENT_PRIMARY)

        var ty = modals.debriefFirstRowY
        val lx = modals.debriefLabelX
        val rx = modals.debriefValueX
        drawStatRow(batch, font, "AIR / GROUND KILLS", "${d.airKills} / ${d.groundKills}", lx, rx, ty, GameUiPalette.TEXT_PRIMARY)
        ty -= SkyTalonModalLayouts.DEBRIEF_ROW_STEP
        drawStatRow(batch, font, "GOLD BULLION (MAX GLINT)", "${d.goldBarsCollected} (${d.goldGlintMaxCount})", lx, rx, ty, GameUiPalette.ACCENT_WARN)
        ty -= SkyTalonModalLayouts.DEBRIEF_ROW_STEP
        drawStatRow(batch, font, "MAX GLINT CHAIN", "${d.maxGlintChain}X", lx, rx, ty, GameUiPalette.ACCENT_WARN)
        ty -= SkyTalonModalLayouts.DEBRIEF_ROW_STEP
        drawStatRow(batch, font, "MISSION + HULL BONUS", "+${d.missionBonusCredits + d.hullBonusCredits} CR", lx, rx, ty, GameUiPalette.ACCENT_SUCCESS)
        ty -= SkyTalonModalLayouts.DEBRIEF_ROW_STEP
        drawStatRow(batch, font, "TOTAL CREDITS EARNED", "+${d.creditsEarned} CR", lx, rx, ty, GameUiPalette.ACCENT_PRIMARY)

        val primaryLabel = if (engine.mode == GameMode.CAMPAIGN) "OPEN MERCENARY HANGAR" else "NEXT STAGE"
        GameUiPrimitives.drawCenteredText(batch, font, layout, primaryLabel, modals.primaryModalBtn.centerX, modals.primaryModalBtn.centerY, SkyTalonTypography.PRIMARY_BUTTON, GameUiPalette.BG_CANVAS)
        GameUiPrimitives.drawLeftText(
            batch, font, layout, "MAIN MENU",
            menuStartX + SkyTalonTypography.BUTTON_ICON_W + SkyTalonTypography.BUTTON_ICON_GAP,
            modals.secondaryModalBtn.centerY, SkyTalonTypography.SECONDARY_BUTTON, GameUiPalette.TEXT_PRIMARY,
        )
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
        modalBottomY: Float = bottomY,
        modalWorldH: Float = worldH,
    ) {
        val cx = leftX + worldW * 0.5f
        modals.recomputeEnd(leftX, modalBottomY, worldW, modalWorldH)
        val menuStartX = measureButtonWithIconStartX(modals.secondaryModalBtn, font, "MAIN MENU", SkyTalonTypography.SECONDARY_BUTTON)
        val border = if (isVictory) GameUiPalette.ACCENT_SUCCESS else GameUiPalette.ACCENT_DANGER
        GameUiPrimitives.drawModalBackdropAndCard(shapes, leftX, bottomY, worldW, worldH, modals.card, border)

        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        GameUiPrimitives.drawButtonFilled(shapes, modals.primaryModalBtn, if (isVictory) GameUiPalette.ACCENT_SUCCESS else GameUiPalette.ACCENT_PRIMARY, 12f)
        GameUiPrimitives.drawButtonFilled(shapes, modals.secondaryModalBtn, GameUiPalette.SURFACE_ELEVATED, 12f)
        SkyTalonUiIcons.drawHomeIcon(
            shapes, menuStartX + SkyTalonTypography.BUTTON_ICON_W * 0.5f, modals.secondaryModalBtn.centerY,
            GameUiPalette.TEXT_PRIMARY, GameUiPalette.SURFACE_ELEVATED, scale = 0.92f,
        )
        shapes.end()

        val hi = if (engine.mode == GameMode.CAMPAIGN) engine.campaignHighScore else engine.arcadeHighScore
        batch.begin()
        GameUiPrimitives.drawCenteredText(
            batch, font, layout,
            if (isVictory) "CAMPAIGN VICTORY!" else "AIRCRAFT LOST",
            cx, modals.modalTitleY, SkyTalonTypography.MODAL_TITLE, border,
        )
        if (engine.lastRunNewBest) {
            GameUiPrimitives.drawCenteredText(batch, font, layout, "NEW BEST!", cx, modals.endNewBestY, SkyTalonTypography.END_NEW_BEST, GameUiPalette.ACCENT_WARN)
        }
        GameUiPrimitives.drawCenteredText(batch, font, layout, "SCORE: ${engine.score}", cx, modals.endScoreY, SkyTalonTypography.END_SCORE, GameUiPalette.TEXT_PRIMARY)
        GameUiPrimitives.drawCenteredText(batch, font, layout, "HIGH SCORE: $hi", cx, modals.endHighScoreY, SkyTalonTypography.END_HIGH_SCORE, GameUiPalette.TEXT_SECONDARY)
        GameUiPrimitives.drawCenteredText(batch, font, layout, "STAGE: ${engine.currentMissionDef().code}", cx, modals.endStageY, SkyTalonTypography.END_STAGE, GameUiPalette.ACCENT_PRIMARY)

        GameUiPrimitives.drawCenteredText(batch, font, layout, "PLAY AGAIN", modals.primaryModalBtn.centerX, modals.primaryModalBtn.centerY, SkyTalonTypography.PRIMARY_BUTTON, GameUiPalette.BG_CANVAS)
        GameUiPrimitives.drawLeftText(
            batch, font, layout, "MAIN MENU",
            menuStartX + SkyTalonTypography.BUTTON_ICON_W + SkyTalonTypography.BUTTON_ICON_GAP,
            modals.secondaryModalBtn.centerY, SkyTalonTypography.SECONDARY_BUTTON, GameUiPalette.TEXT_PRIMARY,
        )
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
        modalBottomY: Float = bottomY,
        modalWorldH: Float = worldH,
    ) {
        val cx = leftX + worldW * 0.5f
        modals.recomputeHowToPlay(leftX, modalBottomY, worldW, modalWorldH)
        GameUiPrimitives.drawModalBackdropAndCard(shapes, leftX, bottomY, worldW, worldH, modals.card, GameUiPalette.ACCENT_PRIMARY)

        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        GameUiPrimitives.drawButtonFilled(shapes, modals.topCloseRect, GameUiPalette.SURFACE_ELEVATED, 10f)
        SkyTalonUiIcons.drawCloseIcon(shapes, modals.topCloseRect.centerX, modals.topCloseRect.centerY, GameUiPalette.TEXT_PRIMARY, scale = 1.0f)
        GameUiPrimitives.drawButtonFilled(shapes, modals.modalCloseRect, GameUiPalette.ACCENT_PRIMARY, 12f)
        shapes.end()

        batch.begin()
        GameUiPrimitives.drawCenteredText(batch, font, layout, "HOW TO PLAY", cx, modals.modalTitleY, SkyTalonTypography.MODAL_TITLE, GameUiPalette.ACCENT_PRIMARY)
        var ty = modals.howToFirstLineY
        for (line in SkyTalonCopy.HOW_TO_PLAY_LINES) {
            GameUiPrimitives.drawLeftText(batch, font, layout, line, modals.howToTextX, ty, SkyTalonTypography.HOW_TO_BODY, GameUiPalette.TEXT_PRIMARY)
            ty -= SkyTalonModalLayouts.HOW_TO_LINE_STEP
        }
        GameUiPrimitives.drawCenteredText(batch, font, layout, "GOT IT", modals.modalCloseRect.centerX, modals.modalCloseRect.centerY, SkyTalonTypography.PRIMARY_BUTTON, GameUiPalette.BG_CANVAS)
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
        modalBottomY: Float = bottomY,
        modalWorldH: Float = worldH,
    ) {
        val cx = leftX + worldW * 0.5f
        modals.recomputeSettings(leftX, modalBottomY, worldW, modalWorldH)
        GameUiPrimitives.drawModalBackdropAndCard(shapes, leftX, bottomY, worldW, worldH, modals.card, GameUiPalette.ACCENT_PRIMARY)

        val s = engine.settings
        val rects = modals.settingsRowRects
        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        GameUiPrimitives.drawButtonFilled(shapes, modals.topCloseRect, GameUiPalette.SURFACE_ELEVATED, 10f)
        SkyTalonUiIcons.drawCloseIcon(shapes, modals.topCloseRect.centerX, modals.topCloseRect.centerY, GameUiPalette.TEXT_PRIMARY, scale = 1.0f)

        for (i in 0 until rects.size - 1) {
            GameUiPrimitives.drawButtonFilled(shapes, rects[i], GameUiPalette.SURFACE_ELEVATED, 10f)
        }
        GameUiPrimitives.drawButtonFilled(shapes, modals.setResetRect, resetRowBg, 10f)
        GameUiPrimitives.drawButtonFilled(shapes, modals.setCloseRect, GameUiPalette.ACCENT_PRIMARY, 12f)

        val iconX = modals.setSoundRect.x + SkyTalonModalLayouts.SETTINGS_ROW_ICON_OFFSET
        SkyTalonUiIcons.drawSpeakerIcon(
            shapes, iconX, modals.setSoundRect.centerY,
            if (s.soundEnabled) GameUiPalette.ACCENT_PRIMARY else GameUiPalette.TEXT_SECONDARY,
            muted = !s.soundEnabled, scale = 1.0f,
        )
        SkyTalonUiIcons.drawMusicNoteIcon(
            shapes, iconX, modals.setMusicRect.centerY,
            if (s.musicMode != MusicMode.OFF) GameUiPalette.ACCENT_PRIMARY else GameUiPalette.TEXT_SECONDARY,
            muted = s.musicMode == MusicMode.OFF, scale = 1.0f,
        )
        SkyTalonUiIcons.drawHapticsIcon(
            shapes, iconX, modals.setHapticsRect.centerY,
            if (s.hapticsEnabled) GameUiPalette.ACCENT_PRIMARY else GameUiPalette.TEXT_SECONDARY,
            GameUiPalette.SURFACE_ELEVATED, muted = !s.hapticsEnabled, scale = 1.0f,
        )
        SkyTalonUiIcons.drawGamepadIcon(
            shapes, iconX, modals.setControlsRect.centerY,
            GameUiPalette.ACCENT_PRIMARY, GameUiPalette.SURFACE_ELEVATED, scale = 1.0f,
        )
        SkyTalonUiIcons.drawSwapArrowsIcon(
            shapes, iconX, modals.setHandRect.centerY,
            GameUiPalette.ACCENT_PRIMARY, scale = 1.0f,
        )
        SkyTalonUiIcons.drawMotionIcon(
            shapes, iconX, modals.setReducedRect.centerY,
            if (s.reducedMotion) GameUiPalette.ACCENT_PRIMARY else GameUiPalette.TEXT_SECONDARY,
            reduced = s.reducedMotion, scale = 1.0f,
        )
        SkyTalonUiIcons.drawInfoIcon(
            shapes, iconX, modals.setAboutRect.centerY,
            GameUiPalette.ACCENT_PRIMARY, GameUiPalette.SURFACE_ELEVATED, scale = 0.96f,
        )
        shapes.end()

        batch.begin()
        GameUiPrimitives.drawCenteredText(batch, font, layout, "SETTINGS", cx, modals.modalTitleY, SkyTalonTypography.MODAL_TITLE, GameUiPalette.ACCENT_PRIMARY)
        drawSettingRow(batch, font, modals.setSoundRect, "SOUND EFFECTS", if (s.soundEnabled) "ON" else "OFF", s.soundEnabled)
        drawSettingRow(batch, font, modals.setMusicRect, "MUSIC MODE", s.musicMode.label, s.musicMode != MusicMode.OFF)
        drawSettingRow(batch, font, modals.setHapticsRect, "HAPTIC FEEDBACK", if (s.hapticsEnabled) "ON" else "OFF", s.hapticsEnabled)
        drawSettingRow(batch, font, modals.setControlsRect, "STEERING", s.controlScheme.label, true)
        drawSettingRow(batch, font, modals.setHandRect, "ACTION DECK", if (s.leftHandedDeck) "LEFT-HANDED" else "RIGHT-HANDED", true)
        drawSettingRow(batch, font, modals.setReducedRect, "REDUCED MOTION", if (s.reducedMotion) "ON" else "OFF", s.reducedMotion)
        drawSettingRow(batch, font, modals.setAboutRect, "ABOUT SKY TALON 1945", "v${buildInfo.versionName}", true)
        GameUiPrimitives.drawCenteredText(batch, font, layout, "RESET ALL PROGRESS", modals.setResetRect.centerX, modals.setResetRect.centerY, SkyTalonTypography.SETTINGS_RESET, GameUiPalette.ACCENT_DANGER)
        GameUiPrimitives.drawCenteredText(batch, font, layout, "CLOSE", modals.setCloseRect.centerX, modals.setCloseRect.centerY, SkyTalonTypography.PRIMARY_BUTTON, GameUiPalette.BG_CANVAS)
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
        modalBottomY: Float = bottomY,
        modalWorldH: Float = worldH,
    ) {
        val cx = leftX + worldW * 0.5f
        modals.recomputeResetConfirm(leftX, modalBottomY, worldW, modalWorldH)
        GameUiPrimitives.drawModalBackdropAndCard(shapes, leftX, bottomY, worldW, worldH, modals.card, GameUiPalette.ACCENT_DANGER)

        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        GameUiPrimitives.drawButtonFilled(shapes, modals.resetCancelRect, GameUiPalette.ACCENT_PRIMARY, 12f)
        GameUiPrimitives.drawButtonFilled(shapes, modals.resetConfirmRect, GameUiPalette.ACCENT_DANGER, 12f)
        shapes.end()

        batch.begin()
        GameUiPrimitives.drawCenteredText(batch, font, layout, "RESET PROGRESS?", cx, modals.modalTitleY, SkyTalonTypography.RESET_TITLE, GameUiPalette.ACCENT_DANGER)
        GameUiPrimitives.drawCenteredText(batch, font, layout, "Clears high scores & saved Campaign.", cx, modals.resetBodyY, SkyTalonTypography.RESET_BODY, GameUiPalette.TEXT_SECONDARY)
        GameUiPrimitives.drawCenteredText(batch, font, layout, "CANCEL (SAFE)", modals.resetCancelRect.centerX, modals.resetCancelRect.centerY, SkyTalonTypography.PRIMARY_BUTTON, GameUiPalette.BG_CANVAS)
        GameUiPrimitives.drawCenteredText(batch, font, layout, "YES, RESET DATA", modals.resetConfirmRect.centerX, modals.resetConfirmRect.centerY, SkyTalonTypography.SECONDARY_BUTTON, GameUiPalette.BG_CANVAS)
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
        modalBottomY: Float = bottomY,
        modalWorldH: Float = worldH,
    ) {
        val cx = leftX + worldW * 0.5f
        modals.recomputeAbout(leftX, modalBottomY, worldW, modalWorldH)
        val iconAndGap = SkyTalonTypography.BUTTON_ICON_W + SkyTalonTypography.BUTTON_ICON_GAP
        val privacyStartX = measureButtonWithIconStartX(modals.aboutPrivacyRect, sprites.font, "PRIVACY POLICY", SkyTalonTypography.SECONDARY_BUTTON)
        val rateStartX = measureButtonWithIconStartX(modals.aboutRateRect, sprites.font, "RATE ON GOOGLE PLAY", SkyTalonTypography.SECONDARY_BUTTON)
        GameUiPrimitives.drawModalBackdropAndCard(shapes, leftX, bottomY, worldW, worldH, modals.card, GameUiPalette.ACCENT_PRIMARY)

        val pill = modals.aboutTrustPill
        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        GameUiPrimitives.drawButtonFilled(shapes, modals.topCloseRect, GameUiPalette.SURFACE_ELEVATED, 10f)
        SkyTalonUiIcons.drawCloseIcon(shapes, modals.topCloseRect.centerX, modals.topCloseRect.centerY, GameUiPalette.TEXT_PRIMARY, scale = 1.0f)

        GameUiPrimitives.drawRoundedRectFilled(shapes, pill.x, pill.y, pill.w, pill.h, pill.h * 0.5f, GameUiPalette.SURFACE_ELEVATED)
        GameUiPrimitives.drawButtonFilled(shapes, modals.aboutPrivacyRect, GameUiPalette.SURFACE_ELEVATED, 12f)
        GameUiPrimitives.drawButtonFilled(shapes, modals.aboutRateRect, GameUiPalette.SURFACE_ELEVATED, 12f)
        GameUiPrimitives.drawButtonFilled(shapes, modals.modalCloseRect, GameUiPalette.ACCENT_PRIMARY, 12f)

        SkyTalonUiIcons.drawShieldIcon(
            shapes, privacyStartX + SkyTalonTypography.BUTTON_ICON_W * 0.5f, modals.aboutPrivacyRect.centerY,
            GameUiPalette.TEXT_PRIMARY, GameUiPalette.SURFACE_ELEVATED, scale = 0.94f,
        )
        SkyTalonUiIcons.drawStarIcon(
            shapes, rateStartX + SkyTalonTypography.BUTTON_ICON_W * 0.5f, modals.aboutRateRect.centerY,
            GameUiPalette.ACCENT_WARN, scale = 0.94f,
        )
        shapes.end()

        batch.begin()
        val font = sprites.font
        val logo = sprites.happyPuppyLogo
        val lw = SkyTalonModalLayouts.ABOUT_LOGO_SIZE
        val lh = lw * (logo.height.toFloat() / logo.width.toFloat())
        batch.draw(logo, cx - lw * 0.5f, modals.aboutLogoBottomY, lw, lh)

        GameUiPrimitives.drawCenteredText(batch, font, layout, "SKY TALON 1945", cx, modals.aboutNameY, SkyTalonTypography.MODAL_TITLE, GameUiPalette.ACCENT_PRIMARY)
        GameUiPrimitives.drawCenteredText(batch, font, layout, "v${buildInfo.versionName} (${buildInfo.versionCode})", cx, modals.aboutVersionY, SkyTalonTypography.ABOUT_VERSION, GameUiPalette.TEXT_SECONDARY)
        GameUiPrimitives.drawCenteredText(batch, font, layout, SkyTalonCopy.ABOUT_TAGLINE, cx, modals.aboutTaglineY, SkyTalonTypography.ABOUT_TAGLINE, GameUiPalette.TEXT_PRIMARY)

        val trustText = SkyTalonCopy.ABOUT_TRUST_TEXT
        val maxTrustW = pill.w - SkyTalonModalLayouts.ABOUT_TRUST_TEXT_INSET * 2f
        val baseTrustScale = SkyTalonTypography.ABOUT_TRUST
        font.data.setScale(baseTrustScale)
        layout.setText(font, trustText)
        val trustScale = if (layout.width > maxTrustW && layout.width > 0f) {
            baseTrustScale * (maxTrustW / layout.width)
        } else {
            baseTrustScale
        }
        GameUiPrimitives.drawCenteredText(batch, font, layout, trustText, pill.centerX, pill.centerY, trustScale, GameUiPalette.ACCENT_SUCCESS)

        GameUiPrimitives.drawLeftText(batch, font, layout, "PRIVACY POLICY", privacyStartX + iconAndGap, modals.aboutPrivacyRect.centerY, SkyTalonTypography.SECONDARY_BUTTON, GameUiPalette.TEXT_PRIMARY)
        GameUiPrimitives.drawLeftText(batch, font, layout, "RATE ON GOOGLE PLAY", rateStartX + iconAndGap, modals.aboutRateRect.centerY, SkyTalonTypography.SECONDARY_BUTTON, GameUiPalette.ACCENT_WARN)
        GameUiPrimitives.drawCenteredText(batch, font, layout, "CLOSE", modals.modalCloseRect.centerX, modals.modalCloseRect.centerY, SkyTalonTypography.PRIMARY_BUTTON, GameUiPalette.BG_CANVAS)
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
                if (modals.modalCloseRect.contains(wx, wy) || modals.topCloseRect.contains(wx, wy)) {
                    onPlayClickSfx()
                    subModal = ActiveSubModal.NONE
                    return true
                }
                return true
            }
            ActiveSubModal.SETTINGS -> return handleSettingsTap(wx, wy)
            ActiveSubModal.RESET_CONFIRM -> {
                if (modals.resetCancelRect.contains(wx, wy)) {
                    onPlayClickSfx()
                    subModal = ActiveSubModal.SETTINGS
                    return true
                }
                if (modals.resetConfirmRect.contains(wx, wy)) {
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
                    modals.aboutPrivacyRect.contains(wx, wy) -> {
                        onPlayClickSfx()
                        onOpenPrivacyPolicy()
                    }
                    modals.aboutRateRect.contains(wx, wy) -> {
                        onPlayClickSfx()
                        onRateApp()
                    }
                    modals.modalCloseRect.contains(wx, wy) || modals.topCloseRect.contains(wx, wy) -> {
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
            engine.hasSavedCampaign() && modals.titleContinueRect.contains(wx, wy) -> {
                onPlayClickSfx()
                hangarOverlay.resetBanner()
                engine.continueCampaign()
                return true
            }
            modals.titleCampaignRect.contains(wx, wy) -> {
                onPlayClickSfx()
                selectedModeForNext = GameMode.CAMPAIGN
                selectedDiffForNext = engine.difficulty
                selectedAircraftForNext = engine.selectedAircraft
                engine.openAircraftSelect(GameMode.CAMPAIGN)
                return true
            }
            modals.titleArcadeRect.contains(wx, wy) -> {
                onPlayClickSfx()
                selectedModeForNext = GameMode.ARCADE_1945
                selectedDiffForNext = engine.difficulty
                selectedAircraftForNext = engine.selectedAircraft
                engine.openAircraftSelect(GameMode.ARCADE_1945)
                return true
            }
            modals.titleHowToRect.contains(wx, wy) -> {
                onPlayClickSfx()
                subModal = ActiveSubModal.HOW_TO_PLAY
                return true
            }
            modals.titleSettingsRect.contains(wx, wy) -> {
                onPlayClickSfx()
                subModal = ActiveSubModal.SETTINGS
                return true
            }
            modals.titleAboutRect.contains(wx, wy) -> {
                onPlayClickSfx()
                subModal = ActiveSubModal.ABOUT
                return true
            }
        }
        return false
    }

    private fun handleAircraftSelectTap(wx: Float, wy: Float): Boolean {
        for (i in AircraftCatalog.ALL.indices) {
            if (modals.aircraftCardRects[i].contains(wx, wy)) {
                onPlayClickSfx()
                selectedAircraftForNext = AircraftCatalog.ALL[i].id
                return true
            }
        }
        for (i in Difficulty.entries.indices) {
            if (modals.diffRects[i].contains(wx, wy)) {
                onPlayClickSfx()
                selectedDiffForNext = Difficulty.entries[i]
                return true
            }
        }
        if (modals.selectLaunchRect.contains(wx, wy)) {
            onPlayClickSfx()
            engine.startNewGame(selectedModeForNext, selectedAircraftForNext, selectedDiffForNext)
            onSaveSettings()
            return true
        }
        if (modals.selectBackRect.contains(wx, wy)) {
            onPlayClickSfx()
            engine.returnToMenu()
            return true
        }
        return false
    }

    private fun handlePauseTap(wx: Float, wy: Float): Boolean {
        when {
            modals.primaryModalBtn.contains(wx, wy) -> {
                onPlayClickSfx()
                engine.resumeGame()
                return true
            }
            modals.secondaryModalBtn.contains(wx, wy) -> {
                onPlayClickSfx()
                engine.restartCurrentMission()
                return true
            }
            modals.tertiaryModalBtn.contains(wx, wy) -> {
                onPlayClickSfx()
                subModal = ActiveSubModal.SETTINGS
                return true
            }
            modals.quaternaryModalBtn.contains(wx, wy) -> {
                onPlayClickSfx()
                onSaveSettings()
                engine.returnToMenu()
                return true
            }
        }
        return false
    }

    private fun handleDebriefTap(wx: Float, wy: Float): Boolean {
        if (modals.primaryModalBtn.contains(wx, wy)) {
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
        if (modals.secondaryModalBtn.contains(wx, wy)) {
            onPlayClickSfx()
            onSaveSettings()
            engine.returnToMenu()
            return true
        }
        return false
    }

    private fun handleEndTap(wx: Float, wy: Float): Boolean {
        if (modals.primaryModalBtn.contains(wx, wy)) {
            onPlayClickSfx()
            engine.startNewGame(engine.mode, engine.selectedAircraft, engine.difficulty)
            onSaveSettings()
            return true
        }
        if (modals.secondaryModalBtn.contains(wx, wy)) {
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
            modals.setSoundRect.contains(wx, wy) -> {
                engine.settings = s.copy(soundEnabled = !s.soundEnabled)
                onPlayClickSfx()
                onSaveSettings()
            }
            modals.setMusicRect.contains(wx, wy) -> {
                val modes = MusicMode.entries
                val next = modes[(s.musicMode.ordinal + 1) % modes.size]
                engine.settings = s.copy(musicMode = next)
                onPlayClickSfx()
                onSaveSettings()
            }
            modals.setHapticsRect.contains(wx, wy) -> {
                engine.settings = s.copy(hapticsEnabled = !s.hapticsEnabled)
                onPlayClickSfx()
                onSaveSettings()
            }
            modals.setControlsRect.contains(wx, wy) -> {
                val next = if (s.controlScheme == ControlScheme.TOUCH_DRAG) {
                    ControlScheme.VIRTUAL_STICK
                } else {
                    ControlScheme.TOUCH_DRAG
                }
                engine.settings = s.copy(controlScheme = next)
                onPlayClickSfx()
                onSaveSettings()
            }
            modals.setHandRect.contains(wx, wy) -> {
                engine.settings = s.copy(leftHandedDeck = !s.leftHandedDeck)
                onPlayClickSfx()
                onSaveSettings()
            }
            modals.setReducedRect.contains(wx, wy) -> {
                engine.settings = s.copy(reducedMotion = !s.reducedMotion)
                onPlayClickSfx()
                onSaveSettings()
            }
            modals.setAboutRect.contains(wx, wy) -> {
                onPlayClickSfx()
                subModal = ActiveSubModal.ABOUT
            }
            modals.setResetRect.contains(wx, wy) -> {
                onPlayClickSfx()
                subModal = ActiveSubModal.RESET_CONFIRM
            }
            modals.setCloseRect.contains(wx, wy) || modals.topCloseRect.contains(wx, wy) -> {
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
        GameUiPrimitives.drawLeftText(batch, font, layout, label, lx, y, SkyTalonTypography.DEBRIEF_STAT_LABEL, GameUiPalette.TEXT_SECONDARY)
        GameUiPrimitives.drawRightText(batch, font, layout, value, rx, y, SkyTalonTypography.DEBRIEF_STAT_VALUE, valueColor)
    }

    private fun drawSettingRow(
        batch: SpriteBatch,
        font: BitmapFont,
        rect: HitRect,
        label: String,
        value: String,
        highlight: Boolean,
    ) {
        GameUiPrimitives.drawLeftText(batch, font, layout, label, rect.x + SkyTalonModalLayouts.SETTINGS_ROW_TEXT_INSET, rect.centerY, SkyTalonTypography.SETTINGS_ROW_LABEL, GameUiPalette.TEXT_PRIMARY)
        GameUiPrimitives.drawRightText(
            batch, font, layout, value, rect.right - SkyTalonModalLayouts.SETTINGS_ROW_VALUE_INSET, rect.centerY, SkyTalonTypography.SETTINGS_ROW_VALUE,
            if (highlight) GameUiPalette.ACCENT_PRIMARY else GameUiPalette.TEXT_SECONDARY,
        )
    }

    companion object {
        const val WEAP_ICON_OFFSET_X = 24f
        const val WEAP_SWAP_INSET_X = 18f
        const val WEAP_LABEL_CENTER_OFFSET_X = 88f
        const val COUNT_BADGE_SIZE = 22f
        const val COOLDOWN_PILL_W = 34f
        const val COOLDOWN_PILL_H = 22f

        private val COUNT_STRINGS = Array(100) { it.toString() }
        private val TENTHS_STRINGS = Array(100) { i -> "${i / 10}.${i % 10}" }

        fun countString(count: Int): String =
            COUNT_STRINGS[count.coerceIn(0, COUNT_STRINGS.lastIndex)]

        fun cooldownTenthsString(seconds: Float): String {
            val tenths = ceil((seconds.coerceAtLeast(0f) * 10f).toDouble()).toInt()
            return TENTHS_STRINGS[tenths.coerceIn(0, TENTHS_STRINGS.lastIndex)]
        }
    }
}
