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

data class SafeInsets(
    val top: Float = 0f,
    val bottom: Float = 0f,
    val left: Float = 0f,
    val right: Float = 0f,
)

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

    // Top Option A HUD Bar (PAUSE 64u >= 48dp at 411dp phone width)
    const val HUD_HEIGHT = 76f
    const val HUD_BOTTOM = WORLD_H - HUD_HEIGHT // 884f
    const val HUD_TOP = WORLD_H // 960f
    const val PAUSE_BTN_SIZE = 64f
    const val PAUSE_BTN_X = WORLD_W - 12f - PAUSE_BTN_SIZE // 464f
    const val PAUSE_BTN_Y = HUD_BOTTOM + (HUD_HEIGHT - PAUSE_BTN_SIZE) * 0.5f

    // Boss Health & Phase Banner
    const val BOSS_BANNER_HEIGHT = 36f
    const val BOSS_BANNER_BOTTOM = HUD_BOTTOM - BOSS_BANNER_HEIGHT // 848f
    const val BOSS_BANNER_TOP = HUD_BOTTOM // 884f

    // Air + Ground Combat Arena
    const val ARENA_BOTTOM = 156f
    const val ARENA_TOP = BOSS_BANNER_BOTTOM // 848f
    const val ARENA_HEIGHT = ARENA_TOP - ARENA_BOTTOM // 692f

    // Player Flight Clamp Bounds & Core Cockpit Hurtbox
    const val PLAYER_MIN_X = 28f
    const val PLAYER_MAX_X = 512f
    const val PLAYER_MIN_Y = ARENA_BOTTOM + 28f // 184f
    const val PLAYER_MAX_Y = ARENA_TOP - 52f // 796f
    const val PLAYER_HURTBOX_W = 12f
    const val PLAYER_HURTBOX_H = 14f

    // Flank Wingman Offsets
    const val WINGMAN_OFFSET_X = 34f
    const val WINGMAN_OFFSET_Y = -6f

    // Dynamic Aircraft Ground Shadow Offset (+14 u, -18 u)
    const val SHADOW_OFFSET_X = 14f
    const val SHADOW_OFFSET_Y = -18f

    // Bottom Action & Telemetry Deck (buttons >= 64u = 48.7dp, gaps >= 11u = 8.4dp on 411dp)
    const val DECK_BOTTOM = 0f
    const val DECK_TOP = 156f
    const val DECK_HEIGHT = 156f

    const val ACTION_BTN_SIZE = 64f
    const val ACTION_BTN_W = 78f
    const val ACTION_BTN_H = 64f
    const val ACTION_BTN_GAP = 11f
    const val DECK_EDGE_MARGIN = 16f
    const val WEAP_BTN_W = 164f
    const val WEAP_BTN_H = 64f
    const val TELEMETRY_W = 240f
    const val TELEMETRY_H = 54f

    const val VIRTUAL_STICK_DIAMETER = 110f
    const val VIRTUAL_STICK_RADIUS = 55f
    const val VIRTUAL_STICK_DEADZONE = 0.12f

    const val TOUCH_DRAG_VISUAL_CLEARANCE_Y = 48f

    val PAUSE_BUTTON_RECT = SimRect(PAUSE_BTN_X, PAUSE_BTN_Y, PAUSE_BTN_SIZE, PAUSE_BTN_SIZE)

    fun computeHudBarY(worldH: Float, topInset: Float = 0f): Float {
        val safeTop = topInset.coerceAtLeast(0f)
        val minBarY = ARENA_BOTTOM + BOSS_BANNER_HEIGHT + 240f
        return (worldH - HUD_HEIGHT - safeTop).coerceAtLeast(minBarY)
    }

    fun computeVisibleArenaTop(worldH: Float, topInset: Float = 0f): Float =
        computeHudBarY(worldH, topInset) - BOSS_BANNER_HEIGHT

    fun computeVisibleArenaBottom(bottomInset: Float = 0f): Float =
        DECK_HEIGHT + bottomInset.coerceAtLeast(0f)

    fun computePauseButtonRect(worldH: Float, topInset: Float = 0f): SimRect {
        val barY = computeHudBarY(worldH, topInset)
        return SimRect(
            PAUSE_BTN_X,
            barY + (HUD_HEIGHT - PAUSE_BTN_SIZE) * 0.5f,
            PAUSE_BTN_SIZE,
            PAUSE_BTN_SIZE,
        )
    }

    fun computeActionDeck(leftHandedDeck: Boolean, bottomInset: Float = 0f): ActionDeckLayout {
        val safeBottom = bottomInset.coerceAtLeast(0f)
        val deckBounds = SimRect(0f, DECK_BOTTOM, WORLD_W, DECK_HEIGHT + safeBottom)
        val actionY = 14f + safeBottom
        val weapY = 14f + safeBottom
        val telemetryY = 90f + safeBottom

        // 3 action buttons: ROLL, BOMB, SUPER (each 78x64 >= 48dp at 411dp, spacing 11 >= 8dp)
        val groupW = ACTION_BTN_W * 3f + ACTION_BTN_GAP * 2f // 256 u
        return if (!leftHandedDeck) {
            // Right-Handed: telemetry + WEAP on left, ROLL/BOMB/SUPER on right
            val startX = WORLD_W - DECK_EDGE_MARGIN - groupW
            val roll = SimRect(startX, actionY, ACTION_BTN_W, ACTION_BTN_H)
            val bomb = SimRect(startX + ACTION_BTN_W + ACTION_BTN_GAP, actionY, ACTION_BTN_W, ACTION_BTN_H)
            val sup = SimRect(startX + (ACTION_BTN_W + ACTION_BTN_GAP) * 2f, actionY, ACTION_BTN_W, ACTION_BTN_H)
            val weap = SimRect(DECK_EDGE_MARGIN, weapY, WEAP_BTN_W, WEAP_BTN_H)
            val telemetry = SimRect(DECK_EDGE_MARGIN, telemetryY, TELEMETRY_W, TELEMETRY_H)
            ActionDeckLayout(
                deckBounds = deckBounds,
                rollButton = roll,
                bombButton = bomb,
                superButton = sup,
                weapButton = weap,
                telemetryArea = telemetry,
                virtualStickAnchorX = 112f,
                virtualStickAnchorY = 230f + safeBottom,
            )
        } else {
            // Left-Handed: ROLL/BOMB/SUPER on left, telemetry + WEAP on right
            val startX = DECK_EDGE_MARGIN
            val roll = SimRect(startX, actionY, ACTION_BTN_W, ACTION_BTN_H)
            val bomb = SimRect(startX + ACTION_BTN_W + ACTION_BTN_GAP, actionY, ACTION_BTN_W, ACTION_BTN_H)
            val sup = SimRect(startX + (ACTION_BTN_W + ACTION_BTN_GAP) * 2f, actionY, ACTION_BTN_W, ACTION_BTN_H)
            val weap = SimRect(WORLD_W - DECK_EDGE_MARGIN - WEAP_BTN_W, weapY, WEAP_BTN_W, WEAP_BTN_H)
            val telemetry = SimRect(WORLD_W - DECK_EDGE_MARGIN - TELEMETRY_W, telemetryY, TELEMETRY_W, TELEMETRY_H)
            ActionDeckLayout(
                deckBounds = deckBounds,
                rollButton = roll,
                bombButton = bomb,
                superButton = sup,
                weapButton = weap,
                telemetryArea = telemetry,
                virtualStickAnchorX = WORLD_W - 112f,
                virtualStickAnchorY = 230f + safeBottom,
            )
        }
    }
}
