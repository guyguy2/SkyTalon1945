package com.happypuppy.skytalon1945.sim

/**
 * Pure-Kotlin corruption-safe save codec for Sky Talon 1945.
 * Persists high scores, active Campaign slot, and all GameSettings.
 * Zero android.* or com.badlogic.gdx.* imports.
 */
object SkyTalonSaveCodec {
    private const val HEADER = "ST1945_V1"

    fun encode(state: SavedState): String {
        val sb = StringBuilder(256)
        sb.append(HEADER).append('\n')
        sb.append("chs=").append(state.campaignHighScore.coerceAtLeast(0)).append('\n')
        sb.append("ahs=").append(state.arcadeHighScore.coerceAtLeast(0)).append('\n')
        sb.append("bm=").append(state.bestCampaignMission.coerceIn(0, 12)).append('\n')

        val s = state.settings
        sb.append("snd=").append(if (s.soundEnabled) 1 else 0).append('\n')
        sb.append("mus=").append(s.musicMode.name).append('\n')
        sb.append("hap=").append(if (s.hapticsEnabled) 1 else 0).append('\n')
        sb.append("ctl=").append(s.controlScheme.name).append('\n')
        sb.append("lhd=").append(if (s.leftHandedDeck) 1 else 0).append('\n')
        sb.append("rdm=").append(if (s.reducedMotion) 1 else 0).append('\n')

        val slot = state.activeCampaignSlot
        if (slot != null) {
            sb.append("slot=1").append('\n')
            sb.append("sl_sec=").append(slot.sector).append('\n')
            sb.append("sl_mis=").append(slot.mission).append('\n')
            sb.append("sl_air=").append(slot.aircraftId.name).append('\n')
            sb.append("sl_dif=").append(slot.difficulty.name).append('\n')
            sb.append("sl_scr=").append(slot.score).append('\n')
            sb.append("sl_crd=").append(slot.credits).append('\n')
            sb.append("sl_arm=").append(slot.armor.toInt()).append('\n')
            sb.append("sl_shd=").append(slot.phaseShields).append('\n')
            sb.append("sl_bmb=").append(slot.bombs).append('\n')
            sb.append("sl_wng=").append(slot.wingmen).append('\n')
            sb.append("sl_rol=").append(slot.rollCoolers).append('\n')
            val tAuto = slot.alwaysTiers[AlwaysWeaponId.TWIN_AUTOCANNON] ?: 1
            val tMic = slot.alwaysTiers[AlwaysWeaponId.WING_MICRO_MISSILES] ?: 0
            val tPls = slot.alwaysTiers[AlwaysWeaponId.DUAL_PLASMA_BOLTS] ?: 0
            sb.append("sl_alw=").append("$tAuto,$tMic,$tPls").append('\n')
            sb.append("sl_unl=").append(slot.unlockedSelectable.joinToString(",") { it.name }).append('\n')
            sb.append("sl_act=").append(slot.activeSelectableWeapon?.name ?: "NONE").append('\n')
        } else {
            sb.append("slot=0").append('\n')
        }
        return sb.toString()
    }

    fun decode(raw: String?): SavedState {
        if (raw.isNullOrBlank()) return SavedState()
        val lines = raw.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toList()
        if (lines.isEmpty() || lines.first() != HEADER) return SavedState()

        val map = mutableMapOf<String, String>()
        for (i in 1 until lines.size) {
            val eq = lines[i].indexOf('=')
            if (eq > 0) {
                map[lines[i].substring(0, eq)] = lines[i].substring(eq + 1)
            }
        }

        val chs = map["chs"]?.toIntOrNull()?.coerceAtLeast(0) ?: 0
        val ahs = map["ahs"]?.toIntOrNull()?.coerceAtLeast(0) ?: 0
        val bm = map["bm"]?.toIntOrNull()?.coerceIn(0, 12) ?: 0

        val settings = GameSettings(
            soundEnabled = (map["snd"] ?: "1") != "0",
            musicMode = parseEnum(map["mus"], MusicMode.ARCADE_16BIT),
            hapticsEnabled = (map["hap"] ?: "1") != "0",
            controlScheme = parseEnum(map["ctl"], ControlScheme.TOUCH_DRAG),
            leftHandedDeck = (map["lhd"] ?: "0") == "1",
            reducedMotion = (map["rdm"] ?: "0") == "1",
        )

        val slot = if (map["slot"] == "1") {
            decodeSlot(map)
        } else {
            null
        }

        return SavedState(
            campaignHighScore = chs,
            arcadeHighScore = ahs,
            bestCampaignMission = bm,
            activeCampaignSlot = slot,
            settings = settings,
        )
    }

    private fun decodeSlot(map: Map<String, String>): CampaignSlot? {
        val mission = map["sl_mis"]?.toIntOrNull()?.coerceIn(1, 12) ?: return null
        val sector = MissionCatalog.campaignMission(mission).sector
        val aircraftId = parseEnum(map["sl_air"], AircraftId.P38_VALKYRIE)
        val maxArmor = AircraftCatalog.specFor(aircraftId).baseArmor
        val difficulty = parseEnum(map["sl_dif"], Difficulty.VETERAN)
        val score = map["sl_scr"]?.toIntOrNull()?.coerceAtLeast(0) ?: 0
        val credits = map["sl_crd"]?.toIntOrNull()?.coerceAtLeast(0) ?: 0
        val armor = (map["sl_arm"]?.toIntOrNull()?.toFloat() ?: maxArmor).coerceIn(1f, maxArmor)
        val shields = (map["sl_shd"]?.toIntOrNull() ?: 1).coerceIn(0, SkyTalonConstants.MAX_PHASE_SHIELDS)
        val bombs = (map["sl_bmb"]?.toIntOrNull() ?: 2).coerceIn(0, SkyTalonConstants.MAX_MEGABOMBS)
        val wingmen = (map["sl_wng"]?.toIntOrNull() ?: 0).coerceIn(0, SkyTalonConstants.MAX_WINGMEN)
        val rollCoolers = (map["sl_rol"]?.toIntOrNull() ?: 0).coerceIn(0, SkyTalonConstants.MAX_ROLL_COOLERS)

        val alwaysParts = map["sl_alw"]?.split(',') ?: emptyList()
        val alwaysTiers = mapOf(
            AlwaysWeaponId.TWIN_AUTOCANNON to (alwaysParts.getOrNull(0)?.toIntOrNull()?.coerceIn(1, 4) ?: 1),
            AlwaysWeaponId.WING_MICRO_MISSILES to (alwaysParts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 3) ?: 0),
            AlwaysWeaponId.DUAL_PLASMA_BOLTS to (alwaysParts.getOrNull(2)?.toIntOrNull()?.coerceIn(0, 3) ?: 0),
        )

        val unlocked = linkedSetOf<SelectableWeaponId>()
        map["sl_unl"]?.split(',')?.forEach { token ->
            val trimmed = token.trim()
            if (trimmed.isNotEmpty()) {
                SelectableWeaponId.entries.firstOrNull { it.name == trimmed }?.let { unlocked.add(it) }
            }
        }
        val activeRaw = map["sl_act"]
        val active = SelectableWeaponId.entries.firstOrNull { it.name == activeRaw && it in unlocked }
            ?: unlocked.firstOrNull()

        return CampaignSlot(
            sector = sector,
            mission = mission,
            aircraftId = aircraftId,
            difficulty = difficulty,
            score = score,
            credits = credits,
            armor = armor,
            phaseShields = shields,
            bombs = bombs,
            wingmen = wingmen,
            rollCoolers = rollCoolers,
            alwaysTiers = alwaysTiers,
            unlockedSelectable = unlocked,
            activeSelectableWeapon = active,
        )
    }

    private inline fun <reified T : Enum<T>> parseEnum(raw: String?, fallback: T): T =
        enumValues<T>().firstOrNull { it.name == raw } ?: fallback
}
