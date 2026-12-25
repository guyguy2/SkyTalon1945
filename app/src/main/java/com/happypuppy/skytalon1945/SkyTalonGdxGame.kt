package com.happypuppy.skytalon1945

import com.badlogic.gdx.ApplicationAdapter
import com.badlogic.gdx.Gdx
import com.badlogic.gdx.Input
import com.badlogic.gdx.graphics.GL20
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import com.badlogic.gdx.utils.viewport.ExtendViewport
import com.happypuppy.skytalon1945.audio.SkyTalonAudioController
import com.happypuppy.skytalon1945.data.GameRepository
import com.happypuppy.skytalon1945.input.SkyTalonInputController
import com.happypuppy.skytalon1945.render.SectorBackdropRenderer
import com.happypuppy.skytalon1945.render.SkyTalonSprites
import com.happypuppy.skytalon1945.render.SkyTalonWorldRenderer
import com.happypuppy.skytalon1945.sim.GamePhase
import com.happypuppy.skytalon1945.sim.SafeInsets
import com.happypuppy.skytalon1945.sim.SimEvent
import com.happypuppy.skytalon1945.sim.SkyTalonConstants
import com.happypuppy.skytalon1945.sim.SkyTalonEngine
import com.happypuppy.skytalon1945.sim.SkyTalonLayout
import com.happypuppy.skytalon1945.ui.AppBuildInfo
import com.happypuppy.skytalon1945.ui.GameUiPalette
import com.happypuppy.skytalon1945.ui.SkyTalonHudAndModals
import com.happypuppy.skytalon1945.ui.StartupSplashController

/**
 * Thin libGDX ApplicationAdapter coordinating ExtendViewport(540, 960),
 * pure-Kotlin SkyTalonEngine, 7-pass rendering, audio, persistence, and Option A UI.
 */
class SkyTalonGdxGame(
    private val buildInfo: AppBuildInfo = AppBuildInfo(),
    private val safeInsetsPxProvider: () -> SafeInsets = { SafeInsets() },
    private val onOpenPrivacyPolicy: () -> Unit = {},
    private val onRateApp: () -> Unit = {},
    private val onFirstFrameRendered: () -> Unit = {},
) : ApplicationAdapter() {
    private lateinit var viewport: ExtendViewport
    private lateinit var batch: SpriteBatch
    private lateinit var shapes: ShapeRenderer
    private lateinit var sprites: SkyTalonSprites
    private lateinit var backdrop: SectorBackdropRenderer
    private lateinit var renderer: SkyTalonWorldRenderer
    private lateinit var audio: SkyTalonAudioController
    private lateinit var repository: GameRepository
    private lateinit var engine: SkyTalonEngine
    private lateinit var splash: StartupSplashController
    private lateinit var ui: SkyTalonHudAndModals
    private lateinit var inputController: SkyTalonInputController

    private val frameEvents = mutableListOf<SimEvent>()
    private var elapsed: Float = 0f
    private var notifiedFirstFrame: Boolean = false
    private var lastSavedCampaignBest: Int = 0
    private var lastSavedArcadeBest: Int = 0
    private var lastPhase: GamePhase = GamePhase.INTRO

    override fun create() {
        viewport = ExtendViewport(SkyTalonLayout.WORLD_W, SkyTalonLayout.WORLD_H)
        batch = SpriteBatch()
        shapes = ShapeRenderer()
        sprites = SkyTalonSprites()
        backdrop = SectorBackdropRenderer()
        renderer = SkyTalonWorldRenderer()
        audio = SkyTalonAudioController()
        repository = GameRepository()
        engine = SkyTalonEngine(initialPhase = GamePhase.INTRO)
        splash = StartupSplashController()

        val saved = repository.load()
        engine.applySavedState(saved)
        lastSavedCampaignBest = saved.campaignHighScore
        lastSavedArcadeBest = saved.arcadeHighScore

        ui = SkyTalonHudAndModals(
            engine = engine,
            buildInfo = buildInfo,
            onPlayClickSfx = { audio.playUiClick(engine.settings) },
            onSaveSettings = { repository.save(engine.toSavedState()) },
            onOpenPrivacyPolicy = onOpenPrivacyPolicy,
            onRateApp = onRateApp,
        )

        inputController = SkyTalonInputController(
            viewport = viewport,
            engine = engine,
            isModalBlocking = { splash.isActive || ui.isModalBlocking() },
            isPauseButtonHit = { wx, wy -> ui.isPauseTap(wx, wy) },
            onTapWorld = { wx, wy ->
                if (splash.isActive) {
                    if (splash.skip()) {
                        engine.finishIntro()
                    }
                } else {
                    ui.handleTap(wx, wy)
                }
            },
            onBackPressed = {
                if (splash.isActive) {
                    if (splash.skip()) {
                        engine.finishIntro()
                    }
                } else {
                    ui.handleBackKey()
                }
            },
        )
        Gdx.input.inputProcessor = inputController
        Gdx.input.setCatchKey(Input.Keys.BACK, true)
    }

    override fun resize(width: Int, height: Int) {
        viewport.update(width, height, true)
        syncViewportAndSafeInsets()
    }

    private fun computeWorldSafeInsets(): SafeInsets {
        val px = safeInsetsPxProvider()
        val worldW = viewport.worldWidth
        val worldH = viewport.worldHeight
        val screenW = viewport.screenWidth
        val screenH = viewport.screenHeight
        val scaleY = if (screenH > 0) worldH / screenH.toFloat() else 0f
        val scaleX = if (screenW > 0) worldW / screenW.toFloat() else 0f
        return SafeInsets(
            top = (px.top * scaleY).coerceIn(0f, worldH * 0.22f),
            bottom = (px.bottom * scaleY).coerceIn(0f, worldH * 0.18f),
            left = (px.left * scaleX).coerceIn(0f, worldW * 0.15f),
            right = (px.right * scaleX).coerceIn(0f, worldW * 0.15f),
        )
    }

    private fun syncViewportAndSafeInsets(): SafeInsets {
        val worldH = viewport.worldHeight
        val safeInsets = computeWorldSafeInsets()
        engine.visibleArenaTop = SkyTalonLayout.computeVisibleArenaTop(worldH, safeInsets.top)
        engine.visibleArenaBottom = SkyTalonLayout.computeVisibleArenaBottom(safeInsets.bottom)
        inputController.safeBottomInset = safeInsets.bottom
        ui.updateViewportBounds(worldH, safeInsets)
        return safeInsets
    }

    override fun render() {
        val rawDt = Gdx.graphics.deltaTime
        val dt = rawDt.coerceIn(0f, SkyTalonConstants.MAX_FRAME_DT)
        elapsed += dt

        val sysReduced = buildInfo.isSystemReducedMotion()
        val effectiveReducedMotion = engine.settings.reducedMotion || sysReduced

        if (splash.isActive) {
            splash.step(rawDt, effectiveReducedMotion)
            if (!splash.isActive) {
                engine.finishIntro()
            }
        }

        val simInput = inputController.consumeSimInput()
        engine.update(rawDt, simInput)

        frameEvents.clear()
        engine.drainEvents(frameEvents)
        if (frameEvents.isNotEmpty()) {
            audio.handleEvents(frameEvents, engine.settings, sysReduced)
        }

        // Persist automatically on phase transitions (debrief/game over/victory) or new high scores
        if (engine.phase != lastPhase ||
            engine.campaignHighScore > lastSavedCampaignBest ||
            engine.arcadeHighScore > lastSavedArcadeBest
        ) {
            if (engine.phase == GamePhase.MISSION_DEBRIEF ||
                engine.phase == GamePhase.VICTORY ||
                engine.phase == GamePhase.GAME_OVER ||
                engine.campaignHighScore > lastSavedCampaignBest ||
                engine.arcadeHighScore > lastSavedArcadeBest
            ) {
                lastSavedCampaignBest = engine.campaignHighScore
                lastSavedArcadeBest = engine.arcadeHighScore
                repository.save(engine.toSavedState())
            }
            lastPhase = engine.phase
        }

        audio.syncMusicAndPropLoop(engine.phase, engine.mode, engine.boss, engine.settings, splash.isActive)
        if (engine.phase == GamePhase.PLAYING) {
            audio.updateShake(dt, effectiveReducedMotion)
        } else if (engine.phase != GamePhase.PAUSED) {
            audio.resetShake()
        }

        val safeInsets = syncViewportAndSafeInsets()
        val cam = viewport.camera
        val worldW = viewport.worldWidth
        val worldH = viewport.worldHeight
        val baseCamX = worldW * 0.5f
        val baseCamY = worldH * 0.5f
        val unshakenLeftX = 0f
        val unshakenBottomY = 0f
        val shakeX = if (engine.phase == GamePhase.PLAYING) audio.shakeOffsetX else 0f
        val shakeY = if (engine.phase == GamePhase.PLAYING) audio.shakeOffsetY else 0f

        Gdx.gl.glClearColor(GameUiPalette.BG_CANVAS.r, GameUiPalette.BG_CANVAS.g, GameUiPalette.BG_CANVAS.b, 1f)
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT)

        // World passes use shaken camera while anchoring backdrop to unshaken world origin (overscanned)
        cam.position.set(baseCamX + shakeX, baseCamY + shakeY, 0f)
        cam.update()
        batch.projectionMatrix = cam.combined
        shapes.projectionMatrix = cam.combined

        renderer.renderWorld(
            batch = batch,
            shapes = shapes,
            sprites = sprites,
            backdrop = backdrop,
            engine = engine,
            input = inputController,
            elapsed = elapsed,
            leftX = unshakenLeftX,
            bottomY = unshakenBottomY,
            worldW = worldW,
            worldH = worldH,
        )

        // HUD, Action Deck, Splash & Modals always render on the unshaken camera (and leave cam unshaken for input unproject)
        cam.position.set(baseCamX, baseCamY, 0f)
        cam.update()
        batch.projectionMatrix = cam.combined
        shapes.projectionMatrix = cam.combined

        ui.render(
            batch = batch,
            shapes = shapes,
            sprites = sprites,
            splash = splash,
            elapsed = elapsed,
            leftX = unshakenLeftX,
            bottomY = unshakenBottomY,
            worldW = worldW,
            worldH = worldH,
            safeInsets = safeInsets,
        )

        if (!notifiedFirstFrame) {
            notifiedFirstFrame = true
            onFirstFrameRendered()
        }
    }

    override fun pause() {
        engine.pauseGame()
        inputController.resetPointers()
        audio.onAppPaused()
        repository.save(engine.toSavedState())
    }

    override fun dispose() {
        batch.dispose()
        shapes.dispose()
        sprites.dispose()
        audio.dispose()
    }

    companion object {
        const val PRIVACY_POLICY_URL = "https://guyguy2.github.io/SkyTalon1945/privacy.html"
    }
}
