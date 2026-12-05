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
        audio.updateShake(dt, effectiveReducedMotion)

        val cam = viewport.camera
        val baseCamX = viewport.worldWidth * 0.5f
        val baseCamY = viewport.worldHeight * 0.5f
        cam.position.set(baseCamX + audio.shakeOffsetX, baseCamY + audio.shakeOffsetY, 0f)
        cam.update()

        val worldW = viewport.worldWidth
        val worldH = viewport.worldHeight
        val leftX = cam.position.x - worldW * 0.5f
        val bottomY = cam.position.y - worldH * 0.5f
        val topY = bottomY + worldH
        val hudBarY = (topY - SkyTalonLayout.HUD_HEIGHT - 20f).coerceAtLeast(SkyTalonLayout.HUD_BOTTOM)
        engine.visibleArenaTop = hudBarY - SkyTalonLayout.BOSS_BANNER_HEIGHT

        Gdx.gl.glClearColor(GameUiPalette.BG_CANVAS.r, GameUiPalette.BG_CANVAS.g, GameUiPalette.BG_CANVAS.b, 1f)
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT)

        batch.projectionMatrix = cam.combined
        shapes.projectionMatrix = cam.combined

        renderer.render(
            batch = batch,
            shapes = shapes,
            sprites = sprites,
            backdrop = backdrop,
            engine = engine,
            input = inputController,
            ui = ui,
            splash = splash,
            elapsed = elapsed,
            leftX = leftX,
            bottomY = bottomY,
            worldW = worldW,
            worldH = worldH,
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
        const val PRIVACY_POLICY_URL = "https://happypuppyapps.github.io/privacy-policy/"
    }
}
