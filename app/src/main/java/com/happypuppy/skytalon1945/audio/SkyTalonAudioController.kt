package com.happypuppy.skytalon1945.audio

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.audio.Music
import com.badlogic.gdx.audio.Sound
import com.badlogic.gdx.utils.Disposable
import com.happypuppy.skytalon1945.sim.BossEntity
import com.happypuppy.skytalon1945.sim.GameMode
import com.happypuppy.skytalon1945.sim.GamePhase
import com.happypuppy.skytalon1945.sim.GameSettings
import com.happypuppy.skytalon1945.sim.MusicMode
import com.happypuppy.skytalon1945.sim.ProjectileKind
import com.happypuppy.skytalon1945.sim.SimEvent
import kotlin.math.cos
import kotlin.math.sin

/**
 * Audio, prop-engine loop lifecycle, Dual Music Mode (16-Bit Arcade vs Amiga Paula),
 * haptics, and trauma screen shake controller for Sky Talon 1945.
 */
class SkyTalonAudioController : Disposable {
    private val sfxMap = mutableMapOf<String, Sound>()
    private val cooldownMs = mutableMapOf<String, Long>()

    private val propLoop: Sound = Gdx.audio.newSound(Gdx.files.internal("sfx/prop_engine_loop.wav"))
    private var propStreamId: Long = -1L

    private val titleHangarMusic: Music = Gdx.audio.newMusic(Gdx.files.internal("music/title_hangar_theme.wav")).apply {
        isLooping = true
        volume = 0.62f
    }
    private val sectorRockMusic: Music = Gdx.audio.newMusic(Gdx.files.internal("music/sector_rock_theme.wav")).apply {
        isLooping = true
        volume = 0.58f
    }
    private val arcadeSkyMusic: Music = Gdx.audio.newMusic(Gdx.files.internal("music/arcade_sky_theme.wav")).apply {
        isLooping = true
        volume = 0.58f
    }
    private val bossTransformMusic: Music = Gdx.audio.newMusic(Gdx.files.internal("music/boss_transform_theme.wav")).apply {
        isLooping = true
        volume = 0.62f
    }
    private var currentMusic: Music? = null

    private var trauma: Float = 0f
    private var shakeTime: Float = 0f
    var shakeOffsetX: Float = 0f
        private set
    var shakeOffsetY: Float = 0f
        private set

    init {
        val names = listOf(
            "gun_vulcan",
            "gun_plasma",
            "gun_rail_laser",
            "missile_launch",
            "rocket_fire",
            "charge_ready",
            "charge_fire",
            "loop_roll",
            "megabomb_boom",
            "shield_absorb",
            "shield_break",
            "hull_hit",
            "armor_low_warn",
            "enemy_hit_metal",
            "explosion_small",
            "explosion_ground",
            "explosion_boss_stage",
            "boss_transform_siren",
            "pow_pickup",
            "gold_glint_max",
            "gold_pickup",
            "shop_buy",
            "carrier_launch",
            "ui_click",
        )
        for (name in names) {
            sfxMap[name] = Gdx.audio.newSound(Gdx.files.internal("sfx/$name.wav"))
        }
    }

    fun playUiClick(settings: GameSettings) {
        if (!settings.soundEnabled) return
        playThrottled("ui_click", volume = 0.70f, minIntervalMs = 50L)
    }

    fun handleEvents(events: List<SimEvent>, settings: GameSettings, systemReducedMotion: Boolean) {
        val reducedMotion = settings.reducedMotion || systemReducedMotion
        for (ev in events) {
            when (ev) {
                is SimEvent.WeaponFired -> if (settings.soundEnabled) {
                    when (ev.kind) {
                        ProjectileKind.VULCAN -> playThrottled("gun_vulcan", 0.34f, 65L)
                        ProjectileKind.PLASMA -> playThrottled("gun_plasma", 0.48f, 90L)
                        ProjectileKind.RAIL_LASER -> playThrottled("gun_rail_laser", 0.58f, 90L)
                        ProjectileKind.MICRO_MISSILE, ProjectileKind.HOMING_MISSILE -> playThrottled("missile_launch", 0.45f, 110L)
                        ProjectileKind.GROUND_ROCKET -> playThrottled("rocket_fire", 0.55f, 110L)
                        else -> playThrottled("gun_vulcan", 0.32f, 70L)
                    }
                }
                SimEvent.ChargeReady -> if (settings.soundEnabled) {
                    playThrottled("charge_ready", 0.78f, 250L)
                }
                is SimEvent.ChargeFired -> {
                    if (settings.soundEnabled) playThrottled("charge_fire", 0.88f, 150L)
                    addTrauma(0.32f, reducedMotion)
                    vibrate(settings, 40)
                }
                SimEvent.LoopRollStarted -> {
                    if (settings.soundEnabled) playThrottled("loop_roll", 0.80f, 150L)
                    vibrate(settings, 24)
                }
                is SimEvent.MegabombDetonated -> {
                    if (settings.soundEnabled) playThrottled("megabomb_boom", 0.95f, 250L)
                    addTrauma(0.65f, reducedMotion)
                    vibrate(settings, 75)
                }
                SimEvent.ShieldAbsorbed -> {
                    if (settings.soundEnabled) playThrottled("shield_absorb", 0.85f, 90L)
                    addTrauma(0.25f, reducedMotion)
                    vibrate(settings, 35)
                }
                SimEvent.ShieldBroken -> {
                    if (settings.soundEnabled) playThrottled("shield_break", 0.90f, 120L)
                    addTrauma(0.42f, reducedMotion)
                    vibrate(settings, 55)
                }
                SimEvent.HullHit -> {
                    if (settings.soundEnabled) playThrottled("hull_hit", 0.90f, 90L)
                    addTrauma(0.48f, reducedMotion)
                    vibrate(settings, 60)
                }
                SimEvent.ArmorLowWarn -> if (settings.soundEnabled) {
                    playThrottled("armor_low_warn", 0.85f, 900L)
                }
                SimEvent.WingmanSacrificed -> {
                    if (settings.soundEnabled) playThrottled("shield_break", 0.90f, 150L)
                    addTrauma(0.50f, reducedMotion)
                    vibrate(settings, 70)
                }
                SimEvent.EnemyHitMetal -> if (settings.soundEnabled) {
                    playThrottled("enemy_hit_metal", 0.30f, 55L)
                }
                is SimEvent.EnemyDestroyed -> {
                    if (settings.soundEnabled) {
                        val key = when {
                            ev.isGround -> "explosion_ground"
                            ev.isLarge -> "explosion_boss_stage"
                            else -> "explosion_small"
                        }
                        playThrottled(key, if (ev.isLarge) 0.88f else 0.65f, 50L)
                    }
                    if (ev.isLarge) addTrauma(0.30f, reducedMotion)
                }
                is SimEvent.BossTransformStarted -> {
                    if (settings.soundEnabled) playThrottled("boss_transform_siren", 0.95f, 400L)
                    addTrauma(0.55f, reducedMotion)
                    vibrate(settings, 70)
                }
                is SimEvent.BossDefeated -> {
                    if (settings.soundEnabled) playThrottled("explosion_boss_stage", 0.98f, 300L)
                    addTrauma(0.75f, reducedMotion)
                    vibrate(settings, 90)
                }
                is SimEvent.PowCollected -> {
                    if (settings.soundEnabled) playThrottled("pow_pickup", 0.85f, 80L)
                    vibrate(settings, 20)
                }
                is SimEvent.GoldCollected -> {
                    if (settings.soundEnabled) {
                        playThrottled(if (ev.peakGlint) "gold_glint_max" else "gold_pickup", 0.85f, 60L)
                    }
                    vibrate(settings, if (ev.peakGlint) 30 else 15)
                }
                SimEvent.CarrierLaunch -> if (settings.soundEnabled) {
                    playThrottled("carrier_launch", 0.82f, 300L)
                }
                SimEvent.ShopPurchased -> {
                    if (settings.soundEnabled) playThrottled("shop_buy", 0.82f, 50L)
                    vibrate(settings, 18)
                }
                SimEvent.EliteWeaponDamaged -> if (settings.soundEnabled) {
                    playThrottled("armor_low_warn", 0.90f, 250L)
                }
            }
        }
    }

    fun syncMusicAndPropLoop(
        phase: GamePhase,
        mode: GameMode,
        boss: BossEntity?,
        settings: GameSettings,
        splashActive: Boolean,
    ) {
        // 1. Prop engine loop strictly tied to active PLAYING + soundEnabled
        val shouldPlayProp = !splashActive && phase == GamePhase.PLAYING && settings.soundEnabled
        if (shouldPlayProp) {
            if (propStreamId < 0L) {
                propStreamId = propLoop.loop(0.32f)
            }
        } else {
            stopPropLoop()
        }

        // 2. Music mode routing
        if (splashActive || settings.musicMode == MusicMode.OFF) {
            stopAllMusic()
            return
        }

        val desired: Music? = when (settings.musicMode) {
            MusicMode.OFF -> null
            MusicMode.AMIGA_PAULA -> {
                when (phase) {
                    GamePhase.READY, GamePhase.AIRCRAFT_SELECT, GamePhase.HANGAR_SHOP, GamePhase.MISSION_DEBRIEF ->
                        titleHangarMusic
                    else -> null
                }
            }
            MusicMode.ARCADE_16BIT -> {
                when {
                    phase == GamePhase.PLAYING && boss != null -> bossTransformMusic
                    phase == GamePhase.PLAYING && mode == GameMode.ARCADE_1945 -> arcadeSkyMusic
                    phase == GamePhase.PLAYING -> sectorRockMusic
                    phase == GamePhase.READY || phase == GamePhase.AIRCRAFT_SELECT ||
                        phase == GamePhase.HANGAR_SHOP || phase == GamePhase.MISSION_DEBRIEF ||
                        phase == GamePhase.VICTORY -> titleHangarMusic
                    phase == GamePhase.PAUSED -> currentMusic // pause cleanly below
                    else -> null
                }
            }
        }

        if (phase == GamePhase.PAUSED) {
            currentMusic?.let { if (it.isPlaying) it.pause() }
            return
        }

        if (desired !== currentMusic) {
            currentMusic?.stop()
            currentMusic = desired
        }
        desired?.let {
            if (!it.isPlaying) it.play()
        }
    }

    fun stopPropLoop() {
        if (propStreamId >= 0L) {
            propLoop.stop(propStreamId)
            propStreamId = -1L
        }
    }

    fun onAppPaused() {
        stopPropLoop()
        currentMusic?.let { if (it.isPlaying) it.pause() }
    }

    fun resetShake() {
        trauma = 0f
        shakeOffsetX = 0f
        shakeOffsetY = 0f
    }

    fun updateShake(dt: Float, reducedMotion: Boolean) {
        if (reducedMotion || trauma <= 0.001f) {
            trauma = 0f
            shakeOffsetX = 0f
            shakeOffsetY = 0f
            return
        }
        shakeTime += dt
        val amount = trauma * trauma * 11f
        shakeOffsetX = (sin(shakeTime * 68f) * amount)
        shakeOffsetY = (cos(shakeTime * 59f) * amount)
        trauma = (trauma - dt * 1.9f).coerceAtLeast(0f)
    }

    private fun addTrauma(delta: Float, reducedMotion: Boolean) {
        if (!reducedMotion) {
            trauma = (trauma + delta).coerceAtMost(1.0f)
        }
    }

    private fun vibrate(settings: GameSettings, ms: Int) {
        if (settings.hapticsEnabled) {
            try {
                Gdx.input.vibrate(ms)
            } catch (_: Exception) {
                // Ignore on devices without vibrator service.
            }
        }
    }

    private fun playThrottled(name: String, volume: Float, minIntervalMs: Long) {
        val sound = sfxMap[name] ?: return
        val now = System.currentTimeMillis()
        val last = cooldownMs[name] ?: 0L
        if (now - last < minIntervalMs) return
        cooldownMs[name] = now
        sound.play(volume.coerceIn(0f, 1f))
    }

    private fun stopAllMusic() {
        listOf(titleHangarMusic, sectorRockMusic, arcadeSkyMusic, bossTransformMusic).forEach {
            if (it.isPlaying) it.stop()
        }
        currentMusic = null
    }

    override fun dispose() {
        stopPropLoop()
        propLoop.dispose()
        sfxMap.values.forEach { it.dispose() }
        sfxMap.clear()
        titleHangarMusic.dispose()
        sectorRockMusic.dispose()
        arcadeSkyMusic.dispose()
        bossTransformMusic.dispose()
    }
}
