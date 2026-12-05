package com.happypuppy.skytalon1945.data

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.Preferences
import com.happypuppy.skytalon1945.sim.SavedState
import com.happypuppy.skytalon1945.sim.SkyTalonSaveCodec

/**
 * Corruption-safe local Preferences persistence for Sky Talon 1945 (zero PII, zero network).
 */
class GameRepository(
    prefsName: String = PREFS_NAME,
) {
    private val prefs: Preferences = Gdx.app.getPreferences(prefsName)

    fun load(): SavedState {
        val raw = try {
            prefs.getString(KEY_STATE, "")
        } catch (_: Exception) {
            ""
        }
        return SkyTalonSaveCodec.decode(raw)
    }

    fun save(state: SavedState) {
        try {
            prefs.putString(KEY_STATE, SkyTalonSaveCodec.encode(state))
            prefs.flush()
        } catch (_: Exception) {
            // Keep resilient on storage write failures.
        }
    }

    companion object {
        const val PREFS_NAME = "sky_talon_1945_prefs"
        private const val KEY_STATE = "save_v1"
    }
}
