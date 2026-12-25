package com.happypuppy.skytalon1945.sim

import kotlin.math.abs
import kotlin.math.hypot

/**
 * Pure-Kotlin 60 Hz deterministic Sky Talon 1945 engine.
 * Zero android.* or com.badlogic.gdx.* imports.
 */
class SkyTalonEngine(
    initialPhase: GamePhase = GamePhase.INTRO,
    seed: Long = 0x517A1045L,
) {
    var phase: GamePhase = initialPhase
    var subPhase: MissionSubPhase = MissionSubPhase.CARRIER_LAUNCH
    var mode: GameMode = GameMode.CAMPAIGN
    var difficulty: Difficulty = Difficulty.VETERAN
    var selectedAircraft: AircraftId = AircraftId.P38_VALKYRIE

    var currentSector: Int = 1
    var currentMission: Int = 1
    var arcadeStage: Int = 1
    var arcadeLoop: Int = 1
    var nextArcadeRollMilestone: Int = SkyTalonConstants.ARCADE_ROLL_SCORE_STEP

    var score: Int = 0
    var credits: Int = 600
    var campaignHighScore: Int = 0
    var arcadeHighScore: Int = 0
    var bestCampaignMission: Int = 0
    var lastRunNewBest: Boolean = false

    var missionTime: Float = 0f
    var subPhaseTimer: Float = 0f
    var scrollOffset: Float = 0f
    var carrierSlideY: Float = 0f
    var visibleArenaTop: Float = SkyTalonLayout.ARENA_TOP
    var visibleArenaBottom: Float = SkyTalonLayout.ARENA_BOTTOM

    var settings: GameSettings = GameSettings()
    var player: PlayerState = PlayerState()
    var boss: BossEntity? = null
    var lastDebrief: MissionDebriefStats = MissionDebriefStats(sector = 0, mission = 0)

    val enemies = mutableListOf<EnemyEntity>()
    val projectiles = mutableListOf<ProjectileEntity>()
    val pickups = mutableListOf<PickupEntity>()
    val explosions = mutableListOf<ExplosionFx>()
    val popups = mutableListOf<FloatingTextFx>()
    val shockwaves = mutableListOf<ShockwaveFx>()
    val beams = mutableListOf<BeamFx>()
    val clouds = mutableListOf<CloudWisp>()

    private val pendingEvents = mutableListOf<SimEvent>()
    private val rng = SplitMix64(seed)
    private var accumulator: Float = 0f
    private var nextEnemyId: Int = 1
    private var spawnedWaveFlags = BooleanArray(0)
    private var bossSpawnedForMission: Boolean = false
    private val redAceSquadAlive = mutableMapOf<Int, Int>()

    // Per-mission stats
    private var missionAirKills: Int = 0
    private var missionGroundKills: Int = 0
    private var missionGoldCount: Int = 0
    private var missionGoldGlintMax: Int = 0
    private var missionGlintChain: Int = 0
    private var missionMaxGlintChain: Int = 0
    private var missionCreditsEarned: Int = 0
    private var missionScoreStart: Int = 0

    // Saved Campaign slot
    private var savedCampaignSlot: CampaignSlot? = null

    // Latched high-refresh-rate inputs (preserved across 0-substep frames on 90/120 Hz phones)
    private var latchedRoll: Boolean = false
    private var latchedBomb: Boolean = false
    private var latchedSuper: Boolean = false
    private var latchedCycleWeapon: Boolean = false
    private var latchedDragDx: Float = 0f
    private var latchedDragDy: Float = 0f
    private var hasLatchedRelativeDrag: Boolean = false

    // Immutable sortie-start snapshot for clean Pause -> Restart Mission rollback
    private data class MissionStartSnapshot(
        val score: Int,
        val credits: Int,
        val nextArcadeRollMilestone: Int,
        val armor: Float,
        val maxArmor: Float,
        val phaseShields: Int,
        val bombs: Int,
        val wingmen: Int,
        val rollCoolers: Int,
        val arcadeRollCharges: Int,
        val chargeMeter: Float,
        val rollCooldownTimer: Float,
        val alwaysTiers: Map<AlwaysWeaponId, Int>,
        val unlockedSelectable: Set<SelectableWeaponId>,
        val activeSelectableWeapon: SelectableWeaponId?,
    )

    private var missionStartSnapshot: MissionStartSnapshot? = null

    private fun clearInputLatches() {
        latchedRoll = false
        latchedBomb = false
        latchedSuper = false
        latchedCycleWeapon = false
        latchedDragDx = 0f
        latchedDragDy = 0f
        hasLatchedRelativeDrag = false
    }

    private fun captureMissionStartSnapshot(): MissionStartSnapshot = MissionStartSnapshot(
        score = score,
        credits = credits,
        nextArcadeRollMilestone = nextArcadeRollMilestone,
        armor = player.armor,
        maxArmor = player.maxArmor,
        phaseShields = player.phaseShields,
        bombs = player.bombs,
        wingmen = player.wingmen,
        rollCoolers = player.rollCoolers,
        arcadeRollCharges = player.arcadeRollCharges,
        chargeMeter = player.chargeMeter,
        rollCooldownTimer = player.rollCooldownTimer,
        alwaysTiers = player.alwaysTiers.toMap(),
        unlockedSelectable = player.unlockedSelectable.toSet(),
        activeSelectableWeapon = player.activeSelectableWeapon,
    )

    init {
        initClouds()
    }

    private fun initClouds() {
        clouds.clear()
        for (i in 0 until 7) {
            clouds.add(
                CloudWisp(
                    x = rng.nextRange(40f, SkyTalonLayout.WORLD_W - 40f),
                    y = SkyTalonLayout.ARENA_BOTTOM + i * 115f,
                    speedScale = rng.nextRange(1.30f, 1.55f),
                    size = rng.nextRange(95f, 145f),
                )
            )
        }
    }

    fun currentMissionDef(): MissionDefinition =
        if (mode == GameMode.CAMPAIGN) {
            MissionCatalog.campaignMission(currentMission)
        } else {
            MissionCatalog.arcadeStage(arcadeStage)
        }

    fun hasSavedCampaign(): Boolean = savedCampaignSlot != null

    fun savedCampaignSummary(): String? {
        val s = savedCampaignSlot ?: return null
        return "S${s.sector}-M${s.mission}"
    }

    fun finishIntro() {
        if (phase == GamePhase.INTRO) {
            phase = GamePhase.READY
        }
    }

    fun openAircraftSelect(targetMode: GameMode) {
        mode = targetMode
        phase = GamePhase.AIRCRAFT_SELECT
    }

    fun startNewGame(
        targetMode: GameMode = mode,
        aircraftId: AircraftId = selectedAircraft,
        targetDifficulty: Difficulty = difficulty,
    ) {
        mode = targetMode
        selectedAircraft = aircraftId
        difficulty = targetDifficulty
        score = 0
        lastRunNewBest = false
        lastDebrief = MissionDebriefStats(sector = 0, mission = 0)
        clearInputLatches()

        val spec = AircraftCatalog.specFor(aircraftId)
        player = PlayerState(
            x = SkyTalonLayout.WORLD_W * 0.5f,
            y = 220f,
            aircraftId = aircraftId,
            armor = spec.baseArmor,
            maxArmor = spec.baseArmor,
            phaseShields = if (targetMode == GameMode.CAMPAIGN) 1 else 2,
            bombs = if (targetMode == GameMode.CAMPAIGN) 2 else 3,
            wingmen = 0,
            rollCoolers = 0,
            arcadeRollCharges = SkyTalonConstants.ARCADE_INITIAL_ROLL_CHARGES,
        )

        if (targetMode == GameMode.CAMPAIGN) {
            credits = 600
            currentSector = 1
            currentMission = 1
            savedCampaignSlot = buildCampaignSlot()
        } else {
            credits = 0
            arcadeStage = 1
            arcadeLoop = 1
            currentSector = 1
            currentMission = 1
            nextArcadeRollMilestone = SkyTalonConstants.ARCADE_ROLL_SCORE_STEP
        }
        startMissionSortie()
    }

    fun continueCampaign(): Boolean {
        val slot = savedCampaignSlot ?: return false
        mode = GameMode.CAMPAIGN
        currentSector = slot.sector
        currentMission = slot.mission
        selectedAircraft = slot.aircraftId
        difficulty = slot.difficulty
        score = slot.score
        credits = slot.credits
        lastRunNewBest = false

        val spec = AircraftCatalog.specFor(slot.aircraftId)
        player = PlayerState(
            x = SkyTalonLayout.WORLD_W * 0.5f,
            y = 220f,
            aircraftId = slot.aircraftId,
            armor = slot.armor.coerceIn(25f, spec.baseArmor),
            maxArmor = spec.baseArmor,
            phaseShields = slot.phaseShields.coerceIn(0, SkyTalonConstants.MAX_PHASE_SHIELDS),
            bombs = slot.bombs.coerceIn(0, SkyTalonConstants.MAX_MEGABOMBS),
            wingmen = slot.wingmen.coerceIn(0, SkyTalonConstants.MAX_WINGMEN),
            rollCoolers = slot.rollCoolers.coerceIn(0, SkyTalonConstants.MAX_ROLL_COOLERS),
            unlockedSelectable = slot.unlockedSelectable.toMutableSet(),
            activeSelectableWeapon = slot.activeSelectableWeapon,
        )
        for ((k, v) in slot.alwaysTiers) {
            player.alwaysTiers[k] = v.coerceIn(0, k.maxTier)
        }
        phase = GamePhase.HANGAR_SHOP
        return true
    }

    fun startMissionSortie() {
        clearInputLatches()
        missionStartSnapshot = captureMissionStartSnapshot()
        val def = currentMissionDef()
        currentSector = def.sector
        missionTime = 0f
        subPhase = MissionSubPhase.CARRIER_LAUNCH
        subPhaseTimer = SkyTalonConstants.CARRIER_LAUNCH_DURATION
        carrierSlideY = 0f
        boss = null
        bossSpawnedForMission = false
        enemies.clear()
        projectiles.clear()
        pickups.clear()
        explosions.clear()
        popups.clear()
        shockwaves.clear()
        beams.clear()
        redAceSquadAlive.clear()
        spawnedWaveFlags = BooleanArray(def.waves.size)

        player.x = SkyTalonLayout.WORLD_W * 0.5f
        player.y = (visibleArenaBottom + 64f).coerceAtLeast(220f)
        player.rollTimer = 0f
        player.invulnTimer = 0.35f
        player.activeBeamTimer = 0f
        player.powOverclock = 0

        missionAirKills = 0
        missionGroundKills = 0
        missionGoldCount = 0
        missionGoldGlintMax = 0
        missionGlintChain = 0
        missionMaxGlintChain = 0
        missionCreditsEarned = 0
        missionScoreStart = score

        phase = GamePhase.PLAYING
        pendingEvents.add(SimEvent.CarrierLaunch)
    }

    fun restartCurrentMission() {
        val snap = missionStartSnapshot
        if (snap != null) {
            score = snap.score
            credits = snap.credits
            nextArcadeRollMilestone = snap.nextArcadeRollMilestone
            player.armor = snap.armor
            player.maxArmor = snap.maxArmor
            player.phaseShields = snap.phaseShields
            player.bombs = snap.bombs
            player.wingmen = snap.wingmen
            player.rollCoolers = snap.rollCoolers
            player.arcadeRollCharges = snap.arcadeRollCharges
            player.chargeMeter = snap.chargeMeter
            player.rollCooldownTimer = snap.rollCooldownTimer
            player.alwaysTiers.clear()
            player.alwaysTiers.putAll(snap.alwaysTiers)
            player.unlockedSelectable.clear()
            player.unlockedSelectable.addAll(snap.unlockedSelectable)
            player.activeSelectableWeapon = snap.activeSelectableWeapon
        }
        startMissionSortie()
    }

    fun pauseGame() {
        if (phase == GamePhase.PLAYING) {
            clearInputLatches()
            phase = GamePhase.PAUSED
        }
    }

    fun resumeGame() {
        if (phase == GamePhase.PAUSED) {
            clearInputLatches()
            phase = GamePhase.PLAYING
        }
    }

    fun returnToMenu() {
        clearInputLatches()
        phase = GamePhase.READY
    }

    fun openHangarShop() {
        if (mode == GameMode.CAMPAIGN && phase == GamePhase.MISSION_DEBRIEF) {
            if (currentMission < MissionCatalog.CAMPAIGN_MISSIONS.size) {
                currentMission += 1
                currentSector = MissionCatalog.campaignMission(currentMission).sector
            }
            savedCampaignSlot = buildCampaignSlot()
            phase = GamePhase.HANGAR_SHOP
        }
    }

    fun launchNextMissionFromShopOrDebrief() {
        if (mode == GameMode.CAMPAIGN) {
            if (currentMission >= MissionCatalog.CAMPAIGN_MISSIONS.size) {
                savedCampaignSlot = null
                phase = GamePhase.VICTORY
                return
            }
            currentMission += 1
            currentSector = MissionCatalog.campaignMission(currentMission).sector
            savedCampaignSlot = buildCampaignSlot()
            startMissionSortie()
        } else {
            arcadeStage += 1
            arcadeLoop = ((arcadeStage - 1) / 3) + 1
            currentSector = ((arcadeStage - 1) % 3) + 1
            startMissionSortie()
        }
    }

    fun shopBuyAlways(id: AlwaysWeaponId): ShopActionResult {
        val (newCr, res) = HangarShop.buyAlwaysWeapon(player, credits, id)
        credits = newCr
        if (res is ShopActionResult.Success) {
            savedCampaignSlot = buildCampaignSlot()
            pendingEvents.add(SimEvent.ShopPurchased)
        }
        return res
    }

    fun shopBuyOrEquipSelectable(weapon: SelectableWeaponId): ShopActionResult {
        val (newCr, res) = HangarShop.buyOrEquipSelectable(player, credits, weapon)
        credits = newCr
        if (res is ShopActionResult.Success) {
            savedCampaignSlot = buildCampaignSlot()
            pendingEvents.add(SimEvent.ShopPurchased)
        }
        return res
    }

    fun shopSellSelectable(weapon: SelectableWeaponId): ShopActionResult {
        val (newCr, res) = HangarShop.sellSelectable(player, credits, weapon)
        credits = newCr
        if (res is ShopActionResult.Success) {
            savedCampaignSlot = buildCampaignSlot()
            pendingEvents.add(SimEvent.ShopPurchased)
        }
        return res
    }

    fun shopBuyDefense(item: DefenseItemId): ShopActionResult {
        val (newCr, res) = HangarShop.buyDefenseItem(player, credits, item)
        credits = newCr
        if (res is ShopActionResult.Success) {
            savedCampaignSlot = buildCampaignSlot()
            pendingEvents.add(SimEvent.ShopPurchased)
        }
        return res
    }

    fun update(rawDt: Float, input: SimInput = SimInput()) {
        val dt = rawDt.coerceIn(0f, SkyTalonConstants.MAX_FRAME_DT)
        if (phase != GamePhase.PLAYING) {
            accumulator = 0f
            clearInputLatches()
            return
        }

        // Latch discrete actions and relative drag deltas so 0-substep frames on 90/120 Hz
        // displays never drop taps or drag travel.
        if (input.triggerRoll) latchedRoll = true
        if (input.triggerBomb) latchedBomb = true
        if (input.triggerSuper) latchedSuper = true
        if (input.cycleWeapon) latchedCycleWeapon = true
        if (input.useRelativeDelta) {
            latchedDragDx += input.moveDx
            latchedDragDy += input.moveDy
            hasLatchedRelativeDrag = true
        } else if (input.moveDx != 0f || input.moveDy != 0f) {
            latchedDragDx = 0f
            latchedDragDy = 0f
            hasLatchedRelativeDrag = false
        }

        accumulator += dt
        var substeps = 0
        var appliedDiscrete = false
        while (accumulator >= SkyTalonConstants.FIXED_STEP && substeps < SkyTalonConstants.MAX_SUBSTEPS) {
            val stepInput = if (!appliedDiscrete) {
                appliedDiscrete = true
                val useRel = hasLatchedRelativeDrag
                val mdx = if (useRel) latchedDragDx else input.moveDx
                val mdy = if (useRel) latchedDragDy else input.moveDy
                val roll = latchedRoll
                val bomb = latchedBomb
                val sup = latchedSuper
                val weap = latchedCycleWeapon
                clearInputLatches()
                SimInput(
                    moveDx = mdx,
                    moveDy = mdy,
                    useRelativeDelta = useRel,
                    triggerRoll = roll,
                    triggerBomb = bomb,
                    triggerSuper = sup,
                    cycleWeapon = weap,
                )
            } else {
                SimInput(
                    moveDx = if (input.useRelativeDelta) 0f else input.moveDx,
                    moveDy = if (input.useRelativeDelta) 0f else input.moveDy,
                    useRelativeDelta = false,
                )
            }
            stepSimulation(SkyTalonConstants.FIXED_STEP, stepInput)
            accumulator -= SkyTalonConstants.FIXED_STEP
            substeps++
            if (phase != GamePhase.PLAYING) {
                clearInputLatches()
                break
            }
        }
    }

    private fun stepSimulation(dt: Float, input: SimInput) {
        val def = currentMissionDef()
        scrollOffset += def.terrainSpeed * dt

        // Update background parallax clouds
        for (c in clouds) {
            c.y -= def.terrainSpeed * c.speedScale * dt
            if (c.y < visibleArenaBottom - c.size) {
                c.y = visibleArenaTop + c.size
                c.x = rng.nextRange(36f, SkyTalonLayout.WORLD_W - 36f)
            }
        }

        // Update FX timers
        updateFxLists(dt)

        // Sub-phase: Carrier Launch
        if (subPhase == MissionSubPhase.CARRIER_LAUNCH) {
            subPhaseTimer -= dt
            carrierSlideY -= 190f * dt
            val launchProgress = 1f - (subPhaseTimer / SkyTalonConstants.CARRIER_LAUNCH_DURATION).coerceIn(0f, 1f)
            val baseLaunchY = (visibleArenaBottom + 44f).coerceAtLeast(200f)
            player.y = baseLaunchY + 70f * launchProgress
            if (subPhaseTimer <= 0f) {
                subPhase = MissionSubPhase.COMBAT
            }
            return
        }

        // Sub-phase: Victory Flyover
        if (subPhase == MissionSubPhase.VICTORY_FLYOVER) {
            subPhaseTimer -= dt
            carrierSlideY += 160f * dt
            val dynamicMaxY = (visibleArenaTop - 52f).coerceAtLeast(SkyTalonLayout.PLAYER_MAX_Y)
            player.y = (player.y + 110f * dt).coerceAtMost(dynamicMaxY)
            // Magnet-pull any remaining pickups (e.g. boss / final mid-boss Gold Bullion) so they are collected cleanly
            val magnetSpeed = 640f * dt
            for (pk in pickups) {
                if (!pk.alive) continue
                val dx = player.x - pk.x
                val dy = player.y - pk.y
                val dist = hypot(dx, dy)
                if (dist <= magnetSpeed) {
                    pk.x = player.x
                    pk.y = player.y
                } else {
                    pk.x += (dx / dist) * magnetSpeed
                    pk.y += (dy / dist) * magnetSpeed
                }
            }
            updatePickupsAndCleanup(dt)
            if (subPhaseTimer <= 0f) {
                completeMission()
            }
            return
        }

        // Active Combat
        missionTime += dt
        updatePlayerMovementAndActions(dt, input)

        // Spawn scheduled waves
        for (i in def.waves.indices) {
            if (!spawnedWaveFlags[i] && missionTime >= def.waves[i].triggerTime) {
                spawnedWaveFlags[i] = true
                spawnWave(def.waves[i])
            }
        }

        // Spawn boss when scheduled & clear remaining waves if needed
        if (def.bossKind != null && !bossSpawnedForMission && missionTime >= def.bossSpawnTime) {
            bossSpawnedForMission = true
            boss = BossAiSystem.spawnBoss(def.bossKind, difficulty, arcadeLoop, visibleArenaTop)
            popups.add(
                FloatingTextFx(
                    x = SkyTalonLayout.WORLD_W * 0.5f,
                    y = visibleArenaTop - 80f,
                    text = "WARNING: ${def.bossKind.phase1Name}",
                    accentKind = FloatingAccent.DANGER,
                    duration = 1.6f,
                )
            )
        }

        // Player auto-fire & active Charge Beam
        WeaponSystems.updateAutoFire(
            dt = dt,
            player = player,
            enemies = enemies,
            boss = boss,
            projectiles = projectiles,
            beams = beams,
            events = pendingEvents,
            arenaTop = visibleArenaTop,
            onEnemyLaserHit = { addChargeFromHit() },
            onBossLaserHit = { dmg ->
                addChargeFromHit()
                damageBoss(dmg)
            },
        )
        WeaponSystems.updateActiveValkyrieBeam(
            dt = dt,
            player = player,
            enemies = enemies,
            boss = boss,
            beams = beams,
            arenaTop = visibleArenaTop,
            onBossHit = { dmg -> damageBoss(dmg) },
        )

        // Update homing missiles
        WeaponSystems.updateHomingProjectiles(dt, projectiles, enemies, boss)

        // Update projectiles & collisions
        updateProjectiles(dt)

        // Update enemies & player collision
        CombatSystems.updateEnemies(
            dt = dt,
            terrainSpeed = def.terrainSpeed,
            difficulty = difficulty,
            arcadeLoop = arcadeLoop,
            enemies = enemies,
            player = player,
            projectiles = projectiles,
            arenaTop = visibleArenaTop,
            arenaBottom = visibleArenaBottom,
        )
        checkEnemyBodyCollisions()

        // Update Boss AI
        val activeBoss = boss
        if (activeBoss != null) {
            BossAiSystem.updateBoss(
                dt = dt,
                boss = activeBoss,
                player = player,
                difficulty = difficulty,
                arcadeLoop = arcadeLoop,
                projectiles = projectiles,
                beams = beams,
                events = pendingEvents,
                popups = popups,
                onPlayerDamaged = { dmg -> handlePlayerHit(dmg) },
            )
            projectiles.removeAll { !it.alive }
        }

        // Process enemies killed by direct beam/auto-fire
        val killedIter = enemies.iterator()
        while (killedIter.hasNext()) {
            val e = killedIter.next()
            if (e.alive && e.hp <= 0f) {
                e.alive = false
                handleEnemyKilled(e)
            }
            if (!e.alive) killedIter.remove()
        }

        // Update pickups
        updatePickupsAndCleanup(dt)

        // Check mission completion
        val allWavesSpawned = spawnedWaveFlags.all { it }
        if (allWavesSpawned && enemies.isEmpty() && (def.bossKind == null || (bossSpawnedForMission && boss == null))) {
            subPhase = MissionSubPhase.VICTORY_FLYOVER
            subPhaseTimer = SkyTalonConstants.VICTORY_FLYOVER_DURATION
            carrierSlideY = -280f
        }
    }

    private fun updatePickupsAndCleanup(dt: Float) {
        CombatSystems.updatePickups(
            dt = dt,
            pickups = pickups,
            player = player,
            mode = mode,
            difficulty = difficulty,
            glintChain = missionGlintChain,
            popups = popups,
            events = pendingEvents,
            arenaBottom = visibleArenaBottom,
            onGrantReward = { pts, cr, newChain ->
                addScore(pts)
                credits += cr
                missionCreditsEarned += cr
                if (pts >= SkyTalonConstants.GOLD_OFF_GLINT_PTS) {
                    missionGoldCount += 1
                    if (pts == SkyTalonConstants.GOLD_GLINT_MAX_PTS) {
                        missionGoldGlintMax += 1
                    }
                    missionGlintChain = newChain
                    if (newChain > missionMaxGlintChain) missionMaxGlintChain = newChain
                }
            },
        )
        pickups.removeAll { !it.alive }
    }

    private fun updatePlayerMovementAndActions(dt: Float, input: SimInput) {
        if (player.rollTimer > 0f) player.rollTimer = (player.rollTimer - dt).coerceAtLeast(0f)
        if (player.rollCooldownTimer > 0f) player.rollCooldownTimer = (player.rollCooldownTimer - dt).coerceAtLeast(0f)
        if (player.invulnTimer > 0f) player.invulnTimer = (player.invulnTimer - dt).coerceAtLeast(0f)
        if (player.hitFlashTimer > 0f) player.hitFlashTimer = (player.hitFlashTimer - dt).coerceAtLeast(0f)

        val spec = AircraftCatalog.specFor(player.aircraftId)
        if (input.useRelativeDelta) {
            player.x += input.moveDx
            player.y += input.moveDy
        } else {
            val mag = hypot(input.moveDx, input.moveDy)
            val nx = if (mag > 1f) input.moveDx / mag else input.moveDx
            val ny = if (mag > 1f) input.moveDy / mag else input.moveDy
            player.x += nx * spec.speed * dt
            player.y += ny * spec.speed * dt
        }
        player.x = player.x.coerceIn(SkyTalonLayout.PLAYER_MIN_X, SkyTalonLayout.PLAYER_MAX_X)
        val dynamicMinY = (visibleArenaBottom + 28f).coerceAtLeast(SkyTalonLayout.PLAYER_MIN_Y)
        val dynamicMaxY = (visibleArenaTop - 52f).coerceAtLeast(SkyTalonLayout.PLAYER_MAX_Y)
        player.y = player.y.coerceIn(dynamicMinY, dynamicMaxY)

        if (input.cycleWeapon) {
            WeaponSystems.cycleSelectableWeapon(player)
        }
        if (input.triggerRoll) {
            CombatSystems.triggerLoopRoll(player, mode, pendingEvents)
        }
        if (input.triggerBomb) {
            val bonusPts = CombatSystems.triggerMegabomb(
                player = player,
                enemies = enemies,
                boss = boss,
                projectiles = projectiles,
                shockwaves = shockwaves,
                popups = popups,
                events = pendingEvents,
                onEnemyKilled = { e -> handleEnemyKilled(e) },
                onBossDamaged = { dmg -> damageBoss(dmg) },
            )
            if (bonusPts > 0) addScore(bonusPts)
        }
        if (input.triggerSuper) {
            WeaponSystems.triggerChargeShot(
                player = player,
                enemies = enemies,
                boss = boss,
                projectiles = projectiles,
                beams = beams,
                events = pendingEvents,
                arenaTop = visibleArenaTop,
                onBossHit = { dmg -> damageBoss(dmg) },
            )
        }
    }

    private fun spawnWave(w: WaveSpawn) {
        val loopHpScale = if (mode == GameMode.ARCADE_1945) 1f + 0.20f * (arcadeLoop - 1) else 1f
        val hp = w.kind.baseHp * difficulty.enemyHpScale * loopHpScale
        val isGround = w.kind.layer == CombatLayer.GROUND
        if (w.squadId > 0) {
            redAceSquadAlive[w.squadId] = (redAceSquadAlive[w.squadId] ?: 0) + w.count
        }

        for (i in 0 until w.count) {
            val ex = (w.xStart + i * w.xStep).coerceIn(36f, SkyTalonLayout.WORLD_W - 36f)
            val ey = visibleArenaTop + 34f + i * (if (isGround) 24f else 28f)
            val vx = when (w.motion) {
                EnemyMotionPattern.HOVER_STRAFE -> if (i % 2 == 0) 78f else -78f
                else -> 0f
            }
            val vy = when (w.motion) {
                EnemyMotionPattern.GROUND_SCROLL, EnemyMotionPattern.GUNBOAT_WAKE -> 0f
                EnemyMotionPattern.HOVER_STRAFE -> -95f
                else -> -92f - (w.kind.ordinal % 3) * 14f
            }
            enemies.add(
                EnemyEntity(
                    id = nextEnemyId++,
                    kind = w.kind,
                    x = ex,
                    y = ey,
                    vx = vx,
                    vy = vy,
                    hp = hp,
                    maxHp = hp,
                    motion = w.motion,
                    fireTimer = 0.65f + (i % 3) * 0.35f,
                    squadId = w.squadId,
                    dropsGold = w.dropsGold && i == w.count - 1,
                    baseX = ex,
                )
            )
        }
    }

    private fun updateProjectiles(dt: Float) {
        val halfHurtW = SkyTalonLayout.PLAYER_HURTBOX_W * 0.5f
        val halfHurtH = SkyTalonLayout.PLAYER_HURTBOX_H * 0.5f

        for (p in projectiles) {
            if (!p.alive) continue
            p.age += dt
            p.x += p.vx * dt
            p.y += p.vy * dt
            if (p.age >= p.maxAge ||
                p.x < -40f || p.x > SkyTalonLayout.WORLD_W + 40f ||
                p.y < visibleArenaBottom - 40f || p.y > visibleArenaTop + 60f
            ) {
                p.alive = false
                continue
            }

            if (p.fromPlayer) {
                // Hit enemies
                for (e in enemies) {
                    if (!e.alive || !WeaponSystems.canProjectileHitLayer(p.targetLayer, e.layer)) continue
                    val hitW = e.kind.width * 0.45f + p.radius
                    val hitH = e.kind.height * 0.45f + p.radius
                    if (abs(p.x - e.x) <= hitW && abs(p.y - e.y) <= hitH) {
                        val dmg = WeaponSystems.effectiveDamageForTarget(p.kind, p.damage, e.layer)
                        e.hp -= dmg
                        e.hitFlashTimer = 0.08f
                        addChargeFromHit()
                        if (p.splashRadius > 0f) {
                            applyRocketSplash(p.x, p.y, p.splashRadius, p.damage * 0.7f, e.id)
                        }
                        if (!p.piercing) p.alive = false
                        if (e.hp <= 0f) {
                            e.alive = false
                            handleEnemyKilled(e)
                        } else {
                            pendingEvents.add(SimEvent.EnemyHitMetal)
                        }
                        if (!p.alive) break
                    }
                }
                // Hit boss & shield orbs
                val activeBoss = boss
                if (p.alive && activeBoss != null && !activeBoss.isInvulnerable &&
                    WeaponSystems.canProjectileHitLayer(p.targetLayer, CombatLayer.AIR)
                ) {
                    // Check Solaris destructible shield orbs first
                    var hitOrb = false
                    for (orb in activeBoss.shieldOrbs) {
                        if (!orb.alive) continue
                        val ox = activeBoss.x + kotlin.math.cos(orb.angleRad) * 86f
                        val oy = activeBoss.y + kotlin.math.sin(orb.angleRad) * 62f
                        if (hypot(p.x - ox, p.y - oy) <= 18f + p.radius) {
                            orb.hp -= p.damage
                            if (orb.hp <= 0f) orb.alive = false
                            hitOrb = true
                            if (!p.piercing) p.alive = false
                            pendingEvents.add(SimEvent.EnemyHitMetal)
                            break
                        }
                    }
                    if (!hitOrb && p.alive) {
                        val bw = activeBoss.kind.width * 0.46f + p.radius
                        val bh = activeBoss.kind.height * 0.44f + p.radius
                        if (abs(p.x - activeBoss.x) <= bw && abs(p.y - activeBoss.y) <= bh) {
                            damageBoss(p.damage)
                            addChargeFromHit()
                            if (!p.piercing) p.alive = false
                        }
                    }
                }
            } else {
                // Enemy projectile vs player 12x14 u core hurtbox
                if (abs(p.x - player.x) <= halfHurtW + p.radius * 0.65f &&
                    abs(p.y - player.y) <= halfHurtH + p.radius * 0.65f
                ) {
                    p.alive = false
                    handlePlayerHit(p.damage)
                }
            }
        }
        projectiles.removeAll { !it.alive }
    }

    private fun applyRocketSplash(sx: Float, sy: Float, splashRadius: Float, splashDmg: Float, excludeId: Int) {
        explosions.add(ExplosionFx(sx, sy, splashRadius * 0.75f, duration = 0.28f, isGround = true))
        for (other in enemies) {
            if (!other.alive || other.id == excludeId || other.layer != CombatLayer.GROUND) continue
            if (hypot(other.x - sx, other.y - sy) <= splashRadius + other.kind.width * 0.3f) {
                other.hp -= splashDmg
                other.hitFlashTimer = 0.08f
                if (other.hp <= 0f) {
                    other.alive = false
                    handleEnemyKilled(other)
                }
            }
        }
    }

    private fun checkEnemyBodyCollisions() {
        val halfHurtW = SkyTalonLayout.PLAYER_HURTBOX_W * 0.5f
        val halfHurtH = SkyTalonLayout.PLAYER_HURTBOX_H * 0.5f
        for (e in enemies) {
            if (!e.alive || e.layer != CombatLayer.AIR) continue
            if (abs(e.x - player.x) <= halfHurtW + e.kind.width * 0.35f &&
                abs(e.y - player.y) <= halfHurtH + e.kind.height * 0.35f
            ) {
                if (!e.kind.isMidBoss) {
                    e.alive = false
                    handleEnemyKilled(e)
                }
                handlePlayerHit(28f)
            }
        }
        val b = boss
        if (b != null && !b.isInvulnerable) {
            if (abs(b.x - player.x) <= halfHurtW + b.kind.width * 0.36f &&
                abs(b.y - player.y) <= halfHurtH + b.kind.height * 0.36f
            ) {
                handlePlayerHit(30f)
            }
        }
    }

    private fun handleEnemyKilled(e: EnemyEntity) {
        val isGround = e.layer == CombatLayer.GROUND
        if (isGround) missionGroundKills++ else missionAirKills++

        val cr = (e.kind.creditValue * difficulty.creditMultiplier).toInt()
        credits += cr
        missionCreditsEarned += cr
        addScore(e.kind.scoreValue)

        val isLarge = e.kind.isMidBoss || e.kind == EnemyKind.HEAVY_BOMBER || e.kind == EnemyKind.GROUND_GUNBOAT
        explosions.add(
            ExplosionFx(
                x = e.x,
                y = e.y,
                radius = if (isLarge) 44f else 28f,
                duration = if (isLarge) 0.50f else 0.34f,
                isGround = isGround,
                isLarge = isLarge,
            )
        )
        pendingEvents.add(SimEvent.EnemyDestroyed(isGround, isLarge))

        // Red Ace 5-plane squad clear -> guaranteed cycling POW capsule
        if (e.squadId > 0) {
            val rem = (redAceSquadAlive[e.squadId] ?: 1) - 1
            if (rem <= 0) {
                redAceSquadAlive.remove(e.squadId)
                pickups.add(PickupEntity(PickupKind.POW_CAPSULE, e.x, e.y))
            } else {
                redAceSquadAlive[e.squadId] = rem
            }
        }

        // Ground depots / fuel silos / gunboats / mid-bosses drop Gold Bullion Bars
        if (e.dropsGold) {
            pickups.add(PickupEntity(PickupKind.GOLD_BULLION, e.x, e.y))
        }
    }

    private fun damageBoss(dmg: Float) {
        val b = boss ?: return
        if (b.isInvulnerable) return
        b.hp -= dmg
        b.hitFlashTimer = 0.06f
        pendingEvents.add(SimEvent.EnemyHitMetal)

        BossAiSystem.checkAndTriggerTransformation(b, projectiles, pendingEvents, popups)

        if (b.hp <= 0f) {
            b.hp = 0f
            val cr = (b.kind.creditValue * difficulty.creditMultiplier).toInt()
            credits += cr
            missionCreditsEarned += cr
            addScore(b.kind.scoreValue)
            explosions.add(ExplosionFx(b.x, b.y, 92f, duration = 0.85f, isLarge = true))
            explosions.add(ExplosionFx(b.x - 42f, b.y + 18f, 56f, duration = 0.65f, isLarge = true))
            explosions.add(ExplosionFx(b.x + 42f, b.y - 18f, 56f, duration = 0.65f, isLarge = true))
            for (i in projectiles.indices) {
                val proj = projectiles[i]
                if (!proj.fromPlayer) proj.alive = false
            }
            pickups.add(PickupEntity(PickupKind.GOLD_BULLION, b.x, b.y))
            pendingEvents.add(SimEvent.BossDefeated(b.kind))
            boss = null
        }
    }

    private fun handlePlayerHit(dmg: Float) {
        val destroyed = CombatSystems.applyPlayerDamage(dmg, player, difficulty, mode, popups, pendingEvents)
        if (destroyed) {
            explosions.add(ExplosionFx(player.x, player.y, 52f, duration = 0.6f, isLarge = true))
            if (mode == GameMode.CAMPAIGN) {
                savedCampaignSlot = null
            }
            phase = GamePhase.GAME_OVER
        }
    }

    private fun addChargeFromHit() {
        val prev = player.chargeMeter
        if (prev >= SkyTalonConstants.CHARGE_SUPER_MAX) return
        player.chargeMeter = (prev + SkyTalonConstants.CHARGE_PER_HIT)
            .coerceAtMost(SkyTalonConstants.CHARGE_SUPER_MAX)
        if (prev < SkyTalonConstants.CHARGE_SUPER_MAX &&
            player.chargeMeter >= SkyTalonConstants.CHARGE_SUPER_MAX
        ) {
            pendingEvents.add(SimEvent.ChargeReady)
        }
    }

    private fun addScore(points: Int) {
        score += points
        if (mode == GameMode.CAMPAIGN) {
            if (score > campaignHighScore) {
                campaignHighScore = score
                lastRunNewBest = true
            }
        } else {
            if (score > arcadeHighScore) {
                arcadeHighScore = score
                lastRunNewBest = true
            }
            while (score >= nextArcadeRollMilestone) {
                if (player.arcadeRollCharges < SkyTalonConstants.ARCADE_MAX_ROLL_CHARGES) {
                    player.arcadeRollCharges += 1
                    popups.add(
                        FloatingTextFx(
                            x = player.x,
                            y = player.y + 34f,
                            text = "ROLL CHARGE +1",
                            accentKind = FloatingAccent.PRIMARY,
                        )
                    )
                }
                nextArcadeRollMilestone += SkyTalonConstants.ARCADE_ROLL_SCORE_STEP
            }
        }
    }

    private fun completeMission() {
        val def = currentMissionDef()
        val bonusCr = (def.completionBonusCredits * difficulty.creditMultiplier).toInt()
        val hullRatio = (player.armor / player.maxArmor).coerceIn(0f, 1f)
        val hullBonus = (200 * hullRatio * difficulty.creditMultiplier).toInt()
        credits += bonusCr + hullBonus
        missionCreditsEarned += bonusCr + hullBonus

        if (mode == GameMode.CAMPAIGN) {
            if (currentMission > bestCampaignMission) {
                bestCampaignMission = currentMission
            }
            lastDebrief = MissionDebriefStats(
                sector = def.sector,
                mission = def.missionNumber,
                missionName = def.name,
                airKills = missionAirKills,
                groundKills = missionGroundKills,
                goldBarsCollected = missionGoldCount,
                goldGlintMaxCount = missionGoldGlintMax,
                maxGlintChain = missionMaxGlintChain,
                creditsEarned = missionCreditsEarned,
                missionBonusCredits = bonusCr,
                scoreEarned = score - missionScoreStart,
                hullBonusCredits = hullBonus,
            )
            if (currentMission >= MissionCatalog.CAMPAIGN_MISSIONS.size) {
                savedCampaignSlot = null
                phase = GamePhase.VICTORY
            } else {
                savedCampaignSlot = buildCampaignSlot(missionOverride = currentMission + 1)
                phase = GamePhase.MISSION_DEBRIEF
            }
        } else {
            lastDebrief = MissionDebriefStats(
                sector = def.sector,
                mission = arcadeStage,
                missionName = def.name,
                airKills = missionAirKills,
                groundKills = missionGroundKills,
                goldBarsCollected = missionGoldCount,
                goldGlintMaxCount = missionGoldGlintMax,
                maxGlintChain = missionMaxGlintChain,
                creditsEarned = missionCreditsEarned,
                missionBonusCredits = bonusCr,
                scoreEarned = score - missionScoreStart,
                hullBonusCredits = hullBonus,
            )
            phase = GamePhase.MISSION_DEBRIEF
        }
    }

    private fun updateFxLists(dt: Float) {
        explosions.forEach { it.age += dt }
        explosions.removeAll { !it.alive }
        popups.forEach { it.age += dt; it.y += 28f * dt }
        popups.removeAll { !it.alive }
        shockwaves.forEach { it.age += dt }
        shockwaves.removeAll { !it.alive }
        beams.forEach { it.age += dt }
        beams.removeAll { !it.alive }
    }

    fun drainEvents(out: MutableList<SimEvent>) {
        if (pendingEvents.isEmpty()) return
        out.addAll(pendingEvents)
        pendingEvents.clear()
    }

    fun buildCampaignSlot(missionOverride: Int = currentMission): CampaignSlot {
        val targetMission = missionOverride.coerceIn(1, MissionCatalog.CAMPAIGN_MISSIONS.size)
        return CampaignSlot(
            sector = MissionCatalog.campaignMission(targetMission).sector,
            mission = targetMission,
            aircraftId = selectedAircraft,
            difficulty = difficulty,
            score = score,
            credits = credits,
            armor = player.armor,
            phaseShields = player.phaseShields,
            bombs = player.bombs,
            wingmen = player.wingmen,
            rollCoolers = player.rollCoolers,
            alwaysTiers = player.alwaysTiers.toMap(),
            unlockedSelectable = player.unlockedSelectable.toSet(),
            activeSelectableWeapon = player.activeSelectableWeapon,
        )
    }

    fun toSavedState(): SavedState = SavedState(
        campaignHighScore = campaignHighScore,
        arcadeHighScore = arcadeHighScore,
        bestCampaignMission = bestCampaignMission,
        activeCampaignSlot = savedCampaignSlot,
        settings = settings,
    )

    fun applySavedState(saved: SavedState) {
        campaignHighScore = saved.campaignHighScore.coerceAtLeast(0)
        arcadeHighScore = saved.arcadeHighScore.coerceAtLeast(0)
        bestCampaignMission = saved.bestCampaignMission.coerceIn(0, MissionCatalog.CAMPAIGN_MISSIONS.size)
        savedCampaignSlot = saved.activeCampaignSlot
        settings = saved.settings
    }

    fun resetAllProgress() {
        campaignHighScore = 0
        arcadeHighScore = 0
        bestCampaignMission = 0
        savedCampaignSlot = null
        score = 0
        lastRunNewBest = false
    }
}
