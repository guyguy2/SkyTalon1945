package com.happypuppy.skytalon1945.sim

/**
 * Exact 540x960 Y-up virtual world geometry, bounds, and Action Deck hitboxes.
 * Pure Kotlin (zero android.* / com.badlogic.gdx.* imports).
 */
data class SimRect(
    val x: Float = 0f,
    val y: Float = 0f,
    val w: Float = 0f,
    val h: Float = 0f,
) {
    fun contains(px: Float, py: Float): Boolean =
        px >= x && px <= x + w && py >= y && py <= y + h

    val centerX: Float get() = x + w * 0.5f
    val centerY: Float get() = y + h * 0.5f
}

data class ActionDeckLayout(
    val deckBounds: SimRect,
    val rollButton: SimRect,
    val bombButton: SimRect,
    val superButton: SimRect,
    val weapButton: SimRect,
    val telemetryArea: SimRect,
    val virtualStickAnchorX: Float,
    val virtualStickAnchorY: Float,
)

object SkyTalonLayout {
    const val WORLD_W = 540f
    const val WORLD_H = 960f

    // Top Option A HUD Bar
    const val HUD_BOTTOM = 892f
    const val HUD_TOP = 960f
    const val HUD_HEIGHT = 68f
    const val PAUSE_BTN_SIZE = 50f
    const val PAUSE_BTN_X = WORLD_W - 14f - PAUSE_BTN_SIZE
    const val PAUSE_BTN_Y = HUD_BOTTOM + (HUD_HEIGHT - PAUSE_BTN_SIZE) * 0.5f

    // Boss Health & Phase Banner
    const val BOSS_BANNER_BOTTOM = 856f
    const val BOSS_BANNER_TOP = 892f
    const val BOSS_BANNER_HEIGHT = 36f

    // Air + Ground Combat Arena
    const val ARENA_BOTTOM = 148f
    const val ARENA_TOP = 856f
    const val ARENA_HEIGHT = ARENA_TOP - ARENA_BOTTOM // 708f

    // Player Flight Clamp Bounds & Core Cockpit Hurtbox
    const val PLAYER_MIN_X = 28f
    const val PLAYER_MAX_X = 512f
    const val PLAYER_MIN_Y = 176f
    const val PLAYER_MAX_Y = 804f
    const val PLAYER_HURTBOX_W = 12f
    const val PLAYER_HURTBOX_H = 14f

    // Flank Wingman Offsets
    const val WINGMAN_OFFSET_X = 34f
    const val WINGMAN_OFFSET_Y = -6f

    // Dynamic Aircraft Ground Shadow Offset (+14 u, -18 u)
    const val SHADOW_OFFSET_X = 14f
    const val SHADOW_OFFSET_Y = -18f

    // Bottom Action & Telemetry Deck
    const val DECK_BOTTOM = 0f
    const val DECK_TOP = 148f
    const val DECK_HEIGHT = 148f

    const val ACTION_BTN_SIZE = 60f
    const val ACTION_BTN_GAP = 10f
    const val DECK_EDGE_MARGIN = 20f
    const val WEAP_BTN_W = 148f
    const val WEAP_BTN_H = 54f

    const val VIRTUAL_STICK_DIAMETER = 110f
    const val VIRTUAL_STICK_RADIUS = 55f
    const val VIRTUAL_STICK_DEADZONE = 0.12f

    const val TOUCH_DRAG_VISUAL_CLEARANCE_Y = 48f

    val PAUSE_BUTTON_RECT = SimRect(PAUSE_BTN_X, PAUSE_BTN_Y, PAUSE_BTN_SIZE, PAUSE_BTN_SIZE)

    fun computeActionDeck(leftHandedDeck: Boolean): ActionDeckLayout {
        val deckBounds = SimRect(0f, DECK_BOTTOM, WORLD_W, DECK_HEIGHT)
        val actionY = 18f
        val weapY = 18f

        // 3 action buttons: ROLL, BOMB, SUPER (each >= 56x56, spacing >= 8, edge margin >= 20)
        val groupW = ACTION_BTN_SIZE * 3f + ACTION_BTN_GAP * 2f // 200 u
        return if (!leftHandedDeck) {
            // Right-Handed: telemetry + WEAP on left, ROLL/BOMB/SUPER on right
            val startX = WORLD_W - DECK_EDGE_MARGIN - groupW
            val roll = SimRect(startX, actionY, ACTION_BTN_SIZE, ACTION_BTN_SIZE)
            val bomb = SimRect(startX + ACTION_BTN_SIZE + ACTION_BTN_GAP, actionY, ACTION_BTN_SIZE, ACTION_BTN_SIZE)
            val sup = SimRect(startX + (ACTION_BTN_SIZE + ACTION_BTN_GAP) * 2f, actionY, ACTION_BTN_SIZE, ACTION_BTN_SIZE)
            val weap = SimRect(DECK_EDGE_MARGIN, weapY, WEAP_BTN_W, WEAP_BTN_H)
            val telemetry = SimRect(DECK_EDGE_MARGIN, 80f, 220f, 54f)
            ActionDeckLayout(
                deckBounds = deckBounds,
                rollButton = roll,
                bombButton = bomb,
                superButton = sup,
                weapButton = weap,
                telemetryArea = telemetry,
                virtualStickAnchorX = 112f,
                virtualStickAnchorY = 230f,
            )
        } else {
            // Left-Handed: ROLL/BOMB/SUPER on left, telemetry + WEAP on right
            val startX = DECK_EDGE_MARGIN
            val roll = SimRect(startX, actionY, ACTION_BTN_SIZE, ACTION_BTN_SIZE)
            val bomb = SimRect(startX + ACTION_BTN_SIZE + ACTION_BTN_GAP, actionY, ACTION_BTN_SIZE, ACTION_BTN_SIZE)
            val sup = SimRect(startX + (ACTION_BTN_SIZE + ACTION_BTN_GAP) * 2f, actionY, ACTION_BTN_SIZE, ACTION_BTN_SIZE)
            val weap = SimRect(WORLD_W - DECK_EDGE_MARGIN - WEAP_BTN_W, weapY, WEAP_BTN_W, WEAP_BTN_H)
            val telemetry = SimRect(WORLD_W - DECK_EDGE_MARGIN - 220f, 80f, 220f, 54f)
            ActionDeckLayout(
                deckBounds = deckBounds,
                rollButton = roll,
                bombButton = bomb,
                superButton = sup,
                weapButton = weap,
                telemetryArea = telemetry,
                virtualStickAnchorX = WORLD_W - 112f,
                virtualStickAnchorY = 230f,
            )
        }
    }
}
