package com.happypuppy.skytalon1945.ui

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import com.happypuppy.skytalon1945.sim.SelectableWeaponId
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Zero-allocation ShapeRenderer vector iconography for Sky Talon 1945 HUD,
 * settings toggle rows, hangar, and modal action buttons.
 *
 * Caller must have an active ShapeRenderer.begin(ShapeType.Filled) pass.
 */
object SkyTalonUiIcons {
    private const val ARC_SEGMENTS_RESTART = 20
    private const val ARC_SEGMENTS_WAVE_INNER = 8
    private const val ARC_SEGMENTS_WAVE_OUTER = 10

    private val GEAR_COS = FloatArray(8) { i -> cos(i * 45.0 * PI / 180.0).toFloat() }
    private val GEAR_SIN = FloatArray(8) { i -> sin(i * 45.0 * PI / 180.0).toFloat() }

    private val RESTART_COS = FloatArray(ARC_SEGMENTS_RESTART + 1) { i ->
        cos((-20.0 + (-290.0 * i / ARC_SEGMENTS_RESTART)) * PI / 180.0).toFloat()
    }
    private val RESTART_SIN = FloatArray(ARC_SEGMENTS_RESTART + 1) { i ->
        sin((-20.0 + (-290.0 * i / ARC_SEGMENTS_RESTART)) * PI / 180.0).toFloat()
    }
    private val RESTART_HEAD_COS = cos(50.0 * PI / 180.0).toFloat()
    private val RESTART_HEAD_SIN = sin(50.0 * PI / 180.0).toFloat()

    private val WAVE_IN_COS = FloatArray(ARC_SEGMENTS_WAVE_INNER + 1) { i ->
        cos((48.0 - 96.0 * i / ARC_SEGMENTS_WAVE_INNER) * PI / 180.0).toFloat()
    }
    private val WAVE_IN_SIN = FloatArray(ARC_SEGMENTS_WAVE_INNER + 1) { i ->
        sin((48.0 - 96.0 * i / ARC_SEGMENTS_WAVE_INNER) * PI / 180.0).toFloat()
    }
    private val WAVE_OUT_COS = FloatArray(ARC_SEGMENTS_WAVE_OUTER + 1) { i ->
        cos((52.0 - 104.0 * i / ARC_SEGMENTS_WAVE_OUTER) * PI / 180.0).toFloat()
    }
    private val WAVE_OUT_SIN = FloatArray(ARC_SEGMENTS_WAVE_OUTER + 1) { i ->
        sin((52.0 - 104.0 * i / ARC_SEGMENTS_WAVE_OUTER) * PI / 180.0).toFloat()
    }

    private val STAR_OUTER_COS = FloatArray(5) { i -> cos((90.0 + i * 72.0) * PI / 180.0).toFloat() }
    private val STAR_OUTER_SIN = FloatArray(5) { i -> sin((90.0 + i * 72.0) * PI / 180.0).toFloat() }
    private val STAR_INNER_COS = FloatArray(5) { i -> cos((126.0 + i * 72.0) * PI / 180.0).toFloat() }
    private val STAR_INNER_SIN = FloatArray(5) { i -> sin((126.0 + i * 72.0) * PI / 180.0).toFloat() }

    private val HELP_ARC_COS = FloatArray(11) { i ->
        cos((155.0 - 195.0 * i / 10.0) * PI / 180.0).toFloat()
    }
    private val HELP_ARC_SIN = FloatArray(11) { i ->
        sin((155.0 - 195.0 * i / 10.0) * PI / 180.0).toFloat()
    }

    // Precomputed Barrel Roll loop-de-loop arc (145 deg clockwise to -125 deg = 270 deg)
    private const val ARC_SEGMENTS_ROLL = 20
    private val ROLL_ARC_COS = FloatArray(ARC_SEGMENTS_ROLL + 1) { i ->
        cos((145.0 - 270.0 * i / ARC_SEGMENTS_ROLL) * PI / 180.0).toFloat()
    }
    private val ROLL_ARC_SIN = FloatArray(ARC_SEGMENTS_ROLL + 1) { i ->
        sin((145.0 - 270.0 * i / ARC_SEGMENTS_ROLL) * PI / 180.0).toFloat()
    }
    private val ROLL_HEAD_COS = cos(-125.0 * PI / 180.0).toFloat()
    private val ROLL_HEAD_SIN = sin(-125.0 * PI / 180.0).toFloat()

    // Precomputed fixed icon orientations (zero per-frame trig)
    private val BOMB_COS = cos(-42.0 * PI / 180.0).toFloat()
    private val BOMB_SIN = sin(-42.0 * PI / 180.0).toFloat()
    private val ROCKET_COS = cos(38.0 * PI / 180.0).toFloat()
    private val ROCKET_SIN = sin(38.0 * PI / 180.0).toFloat()

    // Precomputed 16-segment ring for turret crosshair reticle
    private const val RING_SEGMENTS = 16
    private val RING_COS = FloatArray(RING_SEGMENTS + 1) { i ->
        cos(i * 360.0 / RING_SEGMENTS * PI / 180.0).toFloat()
    }
    private val RING_SIN = FloatArray(RING_SEGMENTS + 1) { i ->
        sin(i * 360.0 / RING_SEGMENTS * PI / 180.0).toFloat()
    }

    fun drawPauseIcon(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        color: Color,
        scale: Float = 1f,
    ) {
        val barW = 4.6f * scale
        val barH = 16.8f * scale
        val gap = 4.4f * scale
        val half = barW + gap * 0.5f
        GameUiPrimitives.drawRoundedRectFilled(shapes, cx - half, cy - barH * 0.5f, barW, barH, 1.8f * scale, color)
        GameUiPrimitives.drawRoundedRectFilled(shapes, cx + gap * 0.5f, cy - barH * 0.5f, barW, barH, 1.8f * scale, color)
    }

    fun drawCloseIcon(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        color: Color,
        scale: Float = 1f,
    ) {
        val r = 7.4f * scale
        val thick = 2.8f * scale
        shapes.color = color
        drawThickLine(shapes, cx - r, cy - r, cx + r, cy + r, thick)
        drawThickLine(shapes, cx - r, cy + r, cx + r, cy - r, thick)
    }

    fun drawBackArrowIcon(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        color: Color,
        scale: Float = 1f,
    ) {
        shapes.color = color
        shapes.triangle(
            cx - 8.8f * scale, cy,
            cx - 0.8f * scale, cy + 7.0f * scale,
            cx - 0.8f * scale, cy - 7.0f * scale,
        )
        GameUiPrimitives.drawRoundedRectFilled(
            shapes, cx - 2.4f * scale, cy - 2.3f * scale, 11.4f * scale, 4.6f * scale, 1.6f * scale, color,
        )
    }

    fun drawHelpIcon(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        color: Color,
        bgCutout: Color,
        scale: Float = 1f,
    ) {
        shapes.color = color
        shapes.circle(cx, cy, 10.0f * scale, 22)
        shapes.color = bgCutout
        shapes.circle(cx, cy, 7.9f * scale, 20)
        shapes.color = color
        drawPrecomputedArc(shapes, cx, cy + 2.2f * scale, 1.8f * scale, 3.8f * scale, HELP_ARC_COS, HELP_ARC_SIN)
        shapes.rect(cx - 1.1f * scale, cy - 2.2f * scale, 2.2f * scale, 3.0f * scale)
        shapes.circle(cx, cy - 4.8f * scale, 1.4f * scale, 10)
    }

    fun drawSpeakerIcon(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        color: Color,
        muted: Boolean,
        scale: Float = 1f,
    ) {
        shapes.color = color
        shapes.rect(cx - 8.5f * scale, cy - 3.6f * scale, 4.2f * scale, 7.2f * scale)
        drawQuad(
            shapes,
            cx - 4.6f * scale, cy - 3.6f * scale,
            cx + 1.0f * scale, cy - 8.2f * scale,
            cx + 1.0f * scale, cy + 8.2f * scale,
            cx - 4.6f * scale, cy + 3.6f * scale,
        )
        if (!muted) {
            drawPrecomputedArc(shapes, cx + 1.6f * scale, cy, 3.2f * scale, 5.0f * scale, WAVE_IN_COS, WAVE_IN_SIN)
            drawPrecomputedArc(shapes, cx + 1.6f * scale, cy, 6.8f * scale, 8.6f * scale, WAVE_OUT_COS, WAVE_OUT_SIN)
        } else {
            drawThickLine(shapes, cx + 3.4f * scale, cy - 4.2f * scale, cx + 9.4f * scale, cy + 4.2f * scale, 2.2f * scale)
            drawThickLine(shapes, cx + 3.4f * scale, cy + 4.2f * scale, cx + 9.4f * scale, cy - 4.2f * scale, 2.2f * scale)
        }
    }

    fun drawMusicNoteIcon(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        color: Color,
        muted: Boolean,
        scale: Float = 1f,
    ) {
        shapes.color = color
        shapes.circle(cx - 5.2f * scale, cy - 5.2f * scale, 3.0f * scale, 12)
        shapes.circle(cx + 4.4f * scale, cy - 3.8f * scale, 3.0f * scale, 12)
        shapes.rect(cx - 3.2f * scale, cy - 5.2f * scale, 2.2f * scale, 12.2f * scale)
        shapes.rect(cx + 6.4f * scale, cy - 3.8f * scale, 2.2f * scale, 12.6f * scale)
        drawQuad(
            shapes,
            cx - 3.2f * scale, cy + 7.0f * scale,
            cx + 8.6f * scale, cy + 9.2f * scale,
            cx + 8.6f * scale, cy + 6.4f * scale,
            cx - 3.2f * scale, cy + 4.2f * scale,
        )
        if (muted) {
            drawThickLine(shapes, cx - 9.0f * scale, cy - 8.2f * scale, cx + 9.0f * scale, cy + 8.6f * scale, 2.4f * scale)
        }
    }

    fun drawHapticsIcon(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        color: Color,
        bgCutout: Color,
        muted: Boolean,
        scale: Float = 1f,
    ) {
        GameUiPrimitives.drawRoundedRectFilled(
            shapes, cx - 4.6f * scale, cy - 8.2f * scale, 9.2f * scale, 16.4f * scale, 2.0f * scale, color,
        )
        GameUiPrimitives.drawRoundedRectFilled(
            shapes, cx - 3.0f * scale, cy - 5.4f * scale, 6.0f * scale, 10.8f * scale, 1.0f * scale, bgCutout,
        )
        shapes.color = color
        if (!muted) {
            shapes.rect(cx - 7.8f * scale, cy - 5.2f * scale, 1.8f * scale, 10.4f * scale)
            shapes.rect(cx + 6.0f * scale, cy - 5.2f * scale, 1.8f * scale, 10.4f * scale)
            shapes.rect(cx - 10.6f * scale, cy - 2.8f * scale, 1.6f * scale, 5.6f * scale)
            shapes.rect(cx + 9.0f * scale, cy - 2.8f * scale, 1.6f * scale, 5.6f * scale)
        } else {
            drawThickLine(shapes, cx - 8.8f * scale, cy - 7.8f * scale, cx + 8.8f * scale, cy + 7.8f * scale, 2.3f * scale)
        }
    }

    fun drawGamepadIcon(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        color: Color,
        bgCutout: Color,
        scale: Float = 1f,
    ) {
        GameUiPrimitives.drawRoundedRectFilled(
            shapes, cx - 10.4f * scale, cy - 6.0f * scale, 20.8f * scale, 12.0f * scale, 5.2f * scale, color,
        )
        shapes.color = bgCutout
        shapes.rect(cx - 7.2f * scale, cy - 1.1f * scale, 6.0f * scale, 2.2f * scale)
        shapes.rect(cx - 5.3f * scale, cy - 3.0f * scale, 2.2f * scale, 6.0f * scale)
        shapes.circle(cx + 4.4f * scale, cy + 1.8f * scale, 1.55f * scale, 10)
        shapes.circle(cx + 7.2f * scale, cy - 1.4f * scale, 1.55f * scale, 10)
    }

    fun drawSwapArrowsIcon(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        color: Color,
        scale: Float = 1f,
    ) {
        shapes.color = color
        // Top arrow pointing right
        shapes.rect(cx - 8.2f * scale, cy + 2.4f * scale, 11.4f * scale, 2.4f * scale)
        shapes.triangle(cx + 8.8f * scale, cy + 3.6f * scale, cx + 3.0f * scale, cy + 7.4f * scale, cx + 3.0f * scale, cy - 0.2f * scale)
        // Bottom arrow pointing left
        shapes.rect(cx - 3.2f * scale, cy - 4.8f * scale, 11.4f * scale, 2.4f * scale)
        shapes.triangle(cx - 8.8f * scale, cy - 3.6f * scale, cx - 3.0f * scale, cy + 0.2f * scale, cx - 3.0f * scale, cy - 7.4f * scale)
    }

    fun drawMotionIcon(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        color: Color,
        reduced: Boolean,
        scale: Float = 1f,
    ) {
        shapes.color = color
        val r = 5.4f * scale
        shapes.triangle(cx + 3.0f * scale, cy + r, cx + 3.0f * scale + r, cy, cx + 3.0f * scale, cy - r)
        shapes.triangle(cx + 3.0f * scale, cy + r, cx + 3.0f * scale - r, cy, cx + 3.0f * scale, cy - r)
        if (!reduced) {
            shapes.rect(cx - 9.4f * scale, cy + 3.2f * scale, 6.6f * scale, 2.0f * scale)
            shapes.rect(cx - 10.8f * scale, cy - 1.0f * scale, 7.6f * scale, 2.0f * scale)
            shapes.rect(cx - 8.4f * scale, cy - 5.2f * scale, 5.6f * scale, 2.0f * scale)
        } else {
            shapes.rect(cx - 9.2f * scale, cy - 1.0f * scale, 5.8f * scale, 2.0f * scale)
        }
    }

    fun drawSettingsGearIcon(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        color: Color,
        bgCutout: Color,
        scale: Float = 1f,
    ) {
        shapes.color = color
        val innerR = 6.2f * scale
        val outerR = 10.6f * scale
        val halfW = 2.0f * scale
        for (i in 0 until 8) {
            val ux = GEAR_COS[i]
            val uy = GEAR_SIN[i]
            val px = -uy * halfW
            val py = ux * halfW
            val x1 = cx + ux * innerR
            val y1 = cy + uy * innerR
            val x2 = cx + ux * outerR
            val y2 = cy + uy * outerR
            drawQuad(
                shapes,
                x1 - px, y1 - py,
                x1 + px, y1 + py,
                x2 + px * 0.82f, y2 + py * 0.82f,
                x2 - px * 0.82f, y2 - py * 0.82f,
            )
        }
        shapes.circle(cx, cy, 7.6f * scale, 20)
        shapes.color = bgCutout
        shapes.circle(cx, cy, 3.6f * scale, 16)
    }

    fun drawInfoIcon(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        color: Color,
        bgCutout: Color,
        scale: Float = 1f,
    ) {
        shapes.color = color
        shapes.circle(cx, cy, 10.0f * scale, 22)
        shapes.color = bgCutout
        shapes.circle(cx, cy, 7.9f * scale, 20)
        shapes.color = color
        shapes.circle(cx, cy + 4.2f * scale, 1.55f * scale, 12)
        GameUiPrimitives.drawRoundedRectFilled(
            shapes, cx - 1.4f * scale, cy - 5.4f * scale, 2.8f * scale, 7.2f * scale, 1.2f * scale, color,
        )
    }

    fun drawRestartIcon(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        color: Color,
        scale: Float = 1f,
    ) {
        val rMid = 8.4f * scale
        val halfThick = 1.75f * scale
        shapes.color = color
        drawPrecomputedArc(shapes, cx, cy, rMid - halfThick, rMid + halfThick, RESTART_COS, RESTART_SIN)
        val ux = RESTART_HEAD_COS
        val uy = RESTART_HEAD_SIN
        val tx = uy
        val ty = -ux
        val ax = cx + ux * rMid
        val ay = cy + uy * rMid
        val tipLen = 5.8f * scale
        val backLen = 1.4f * scale
        val barbHalfW = 4.8f * scale
        shapes.triangle(
            ax + tx * tipLen, ay + ty * tipLen,
            ax - tx * backLen + ux * barbHalfW, ay - ty * backLen + uy * barbHalfW,
            ax - tx * backLen - ux * barbHalfW, ay - ty * backLen - uy * barbHalfW,
        )
    }

    fun drawHomeIcon(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        color: Color,
        bgCutout: Color,
        scale: Float = 1f,
    ) {
        shapes.color = color
        shapes.triangle(
            cx - 10.8f * scale, cy + 0.4f * scale,
            cx + 10.8f * scale, cy + 0.4f * scale,
            cx, cy + 9.8f * scale,
        )
        GameUiPrimitives.drawRoundedRectFilled(
            shapes, cx - 7.8f * scale, cy - 9.0f * scale, 15.6f * scale, 10.2f * scale, 1.6f * scale, color,
        )
        GameUiPrimitives.drawRoundedRectFilled(
            shapes, cx - 2.6f * scale, cy - 9.2f * scale, 5.2f * scale, 6.2f * scale, 1.2f * scale, bgCutout,
        )
    }

    fun drawShieldIcon(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        color: Color,
        bgCutout: Color,
        scale: Float = 1f,
    ) {
        val w = 8.0f * scale
        val topY = cy + 9.4f * scale
        val midY = cy + 6.4f * scale
        val waistY = cy - 1.4f * scale
        val botY = cy - 9.4f * scale
        shapes.color = color
        shapes.triangle(cx, topY, cx - w, midY, cx + w, midY)
        shapes.rect(cx - w, waistY, w * 2f, midY - waistY)
        shapes.triangle(cx - w, waistY, cx + w, waistY, cx, botY)

        val iw = 5.4f * scale
        val iTop = cy + 6.8f * scale
        val iMid = cy + 4.6f * scale
        val iWaist = cy - 1.0f * scale
        val iBot = cy - 6.4f * scale
        shapes.color = bgCutout
        shapes.triangle(cx, iTop, cx - iw, iMid, cx + iw, iMid)
        shapes.rect(cx - iw, iWaist, iw * 2f, iMid - iWaist)
        shapes.triangle(cx - iw, iWaist, cx + iw, iWaist, cx, iBot)

        shapes.color = color
        drawThickLine(shapes, cx - 3.2f * scale, cy - 0.4f * scale, cx - 0.6f * scale, cy - 3.0f * scale, 1.9f * scale)
        drawThickLine(shapes, cx - 1.0f * scale, cy - 2.8f * scale, cx + 3.6f * scale, cy + 2.4f * scale, 1.9f * scale)
    }

    fun drawStarIcon(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        color: Color,
        scale: Float = 1f,
    ) {
        val outerR = 10.2f * scale
        val innerR = 4.4f * scale
        shapes.color = color
        for (i in 0 until 5) {
            val prevInner = (i + 4) % 5
            shapes.triangle(
                cx, cy,
                cx + STAR_OUTER_COS[i] * outerR, cy + STAR_OUTER_SIN[i] * outerR,
                cx + STAR_INNER_COS[i] * innerR, cy + STAR_INNER_SIN[i] * innerR,
            )
            shapes.triangle(
                cx, cy,
                cx + STAR_OUTER_COS[i] * outerR, cy + STAR_OUTER_SIN[i] * outerR,
                cx + STAR_INNER_COS[prevInner] * innerR, cy + STAR_INNER_SIN[prevInner] * innerR,
            )
        }
    }

    /**
     * Barrel Roll evasion maneuver icon: bold 270-degree clockwise loop-de-loop arrow
     * surrounding a crisp swept-wing fighter silhouette.
     */
    fun drawBarrelRollIcon(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        primaryColor: Color,
        accentColor: Color,
        scale: Float = 1f,
    ) {
        val rMid = 11.4f * scale
        val halfThick = 1.95f * scale
        shapes.color = primaryColor
        drawPrecomputedArc(shapes, cx, cy, rMid - halfThick, rMid + halfThick, ROLL_ARC_COS, ROLL_ARC_SIN)

        // Clockwise arrowhead at arc end (-125 deg)
        val ux = ROLL_HEAD_COS
        val uy = ROLL_HEAD_SIN
        val tx = uy
        val ty = -ux
        val ax = cx + ux * rMid
        val ay = cy + uy * rMid
        val tipLen = 6.2f * scale
        val backLen = 1.4f * scale
        val barbHalfW = 4.9f * scale
        shapes.triangle(
            ax + tx * tipLen, ay + ty * tipLen,
            ax - tx * backLen + ux * barbHalfW, ay - ty * backLen + uy * barbHalfW,
            ax - tx * backLen - ux * barbHalfW, ay - ty * backLen - uy * barbHalfW,
        )

        // Inner swept-wing fighter silhouette banking inside the loop
        shapes.color = accentColor
        // Fuselage
        shapes.triangle(
            cx, cy + 6.8f * scale,
            cx - 1.5f * scale, cy + 1.8f * scale,
            cx + 1.5f * scale, cy + 1.8f * scale,
        )
        shapes.rect(cx - 1.35f * scale, cy - 5.2f * scale, 2.7f * scale, 7.2f * scale)
        // Swept main wings
        shapes.triangle(
            cx, cy + 2.6f * scale,
            cx - 6.6f * scale, cy - 1.6f * scale,
            cx + 6.6f * scale, cy - 1.6f * scale,
        )
        // Tail stabilizer
        shapes.rect(cx - 3.0f * scale, cy - 5.6f * scale, 6.0f * scale, 1.5f * scale)
    }

    /**
     * Classic aerial megabomb angled down-right with flared box tail fins,
     * plump body, contrasting warhead band, and nose fuse tip.
     */
    fun drawBombIcon(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        primaryColor: Color,
        accentColor: Color,
        detailColor: Color,
        scale: Float = 1f,
    ) {
        val c = BOMB_COS
        val sn = BOMB_SIN
        val s = scale * 0.92f

        // Flared tail stabilizer box fins
        shapes.color = primaryColor
        drawRotQuad(shapes, cx, cy, c, sn, s, -14.8f, -6.2f, -9.6f, -3.6f, -9.6f, 3.6f, -14.8f, 6.2f)
        // Rear fin end-plate highlight
        shapes.color = accentColor
        drawRotQuad(shapes, cx, cy, c, sn, s, -15.4f, -6.2f, -13.6f, -6.2f, -13.6f, 6.2f, -15.4f, 6.2f)

        // Tail collar + tapered rear fuselage + plump main body
        shapes.color = primaryColor
        drawRotQuad(shapes, cx, cy, c, sn, s, -10.0f, -2.5f, -6.5f, -3.2f, -6.5f, 3.2f, -10.0f, 2.5f)
        drawRotQuad(shapes, cx, cy, c, sn, s, -6.5f, -3.2f, -1.0f, -6.0f, -1.0f, 6.0f, -6.5f, 3.2f)
        drawRotQuad(shapes, cx, cy, c, sn, s, -1.0f, -6.0f, 5.2f, -6.0f, 5.2f, 6.0f, -1.0f, 6.0f)
        val noseCx = cx + (5.2f * c) * s
        val noseCy = cy + (5.2f * sn) * s
        shapes.circle(noseCx, noseCy, 6.0f * s, 16)

        // Contrasting warhead band stripe + nose fuse cap
        shapes.color = detailColor
        drawRotQuad(shapes, cx, cy, c, sn, s, 2.2f, -6.0f, 5.2f, -6.0f, 5.2f, 6.0f, 2.2f, 6.0f)
        shapes.color = accentColor
        drawRotTriangle(shapes, cx, cy, c, sn, s, 10.6f, -2.0f, 10.6f, 2.0f, 13.6f, 0f)
    }

    /**
     * High-voltage lightning bolt with optional twin spark diamonds for the Super Attack button.
     */
    fun drawSuperLightningIcon(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        primaryColor: Color,
        accentColor: Color,
        scale: Float = 1f,
        showSparks: Boolean = true,
    ) {
        val s = scale
        shapes.color = primaryColor
        // Upper bolt blade
        shapes.triangle(
            cx + 3.8f * s, cy + 14.4f * s,
            cx - 8.8f * s, cy - 1.2f * s,
            cx + 1.4f * s, cy - 1.2f * s,
        )
        // Lower bolt blade
        shapes.triangle(
            cx - 3.8f * s, cy - 14.4f * s,
            cx + 8.8f * s, cy + 1.2f * s,
            cx - 1.4f * s, cy + 1.2f * s,
        )

        if (showSparks) {
            shapes.color = accentColor
            // Top-left spark diamond
            drawDiamond(shapes, cx - 8.8f * s, cy + 8.2f * s, 2.6f * s)
            // Bottom-right spark diamond
            drawDiamond(shapes, cx + 8.8f * s, cy - 8.2f * s, 2.6f * s)
        }
    }

    /**
     * Dispatches a distinct weapon silhouette for the bottom action deck WEAP button.
     */
    fun drawWeaponIcon(
        shapes: ShapeRenderer,
        weapon: SelectableWeaponId?,
        cx: Float,
        cy: Float,
        primaryColor: Color,
        accentColor: Color,
        scale: Float = 1f,
    ) {
        when (weapon) {
            null -> drawTwinCannonIcon(shapes, cx, cy, primaryColor, accentColor, scale)
            SelectableWeaponId.GROUND_ROCKETS -> drawRocketIcon(shapes, cx, cy, primaryColor, accentColor, scale)
            SelectableWeaponId.HOMING_AIR_MISSILES -> drawHomingMissileIcon(shapes, cx, cy, primaryColor, accentColor, scale)
            SelectableWeaponId.AUTO_TRACK_TURRET -> drawCrosshairIcon(shapes, cx, cy, primaryColor, accentColor, scale)
            SelectableWeaponId.TWIN_RAIL_LASER -> drawRailLaserIcon(shapes, cx, cy, primaryColor, accentColor, scale)
        }
    }

    /**
     * Twin autocannon barrels with horizontal wing mount brace (Main Gun / Always-On tab).
     */
    fun drawTwinCannonIcon(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        primaryColor: Color,
        accentColor: Color,
        scale: Float = 1f,
    ) {
        val s = scale
        // Wing mount cross-brace
        shapes.color = accentColor
        GameUiPrimitives.drawRoundedRectFilled(
            shapes, cx - 9.2f * s, cy - 5.4f * s, 18.4f * s, 3.4f * s, 1.4f * s, accentColor,
        )
        // Twin parallel gun barrels
        shapes.color = primaryColor
        val barrelOffset = 4.6f * s
        val barrelW = 3.2f * s
        // Left barrel
        shapes.rect(cx - barrelOffset - barrelW * 0.5f, cy - 9.2f * s, barrelW, 15.8f * s)
        shapes.triangle(
            cx - barrelOffset - barrelW * 0.5f, cy + 6.6f * s,
            cx - barrelOffset + barrelW * 0.5f, cy + 6.6f * s,
            cx - barrelOffset, cy + 10.6f * s,
        )
        // Right barrel
        shapes.rect(cx + barrelOffset - barrelW * 0.5f, cy - 9.2f * s, barrelW, 15.8f * s)
        shapes.triangle(
            cx + barrelOffset - barrelW * 0.5f, cy + 6.6f * s,
            cx + barrelOffset + barrelW * 0.5f, cy + 6.6f * s,
            cx + barrelOffset, cy + 10.6f * s,
        )
        // Twin muzzle flash accent pips
        shapes.color = accentColor
        shapes.circle(cx - barrelOffset, cy + 10.6f * s, 1.3f * s, 8)
        shapes.circle(cx + barrelOffset, cy + 10.6f * s, 1.3f * s, 8)
    }

    /**
     * Swept-fin aerial rocket angled up-right (Ground Rockets / Hangar Ordnance tab).
     */
    fun drawRocketIcon(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        primaryColor: Color,
        accentColor: Color,
        scale: Float = 1f,
    ) {
        val c = ROCKET_COS
        val sn = ROCKET_SIN
        val s = scale * 0.78f

        // Exhaust plume
        shapes.color = accentColor
        drawRotTriangle(shapes, cx, cy, c, sn, s, -8.8f, -3.0f, -8.8f, 3.0f, -15.6f, 0f)
        // Swept delta tail fins
        drawRotTriangle(shapes, cx, cy, c, sn, s, -9.2f, 2.8f, -2.0f, 2.8f, -10.2f, 8.0f)
        drawRotTriangle(shapes, cx, cy, c, sn, s, -9.2f, -2.8f, -2.0f, -2.8f, -10.2f, -8.0f)

        // Rocket tube body
        shapes.color = primaryColor
        drawRotQuad(shapes, cx, cy, c, sn, s, -8.8f, -3.0f, 5.8f, -3.0f, 5.8f, 3.0f, -8.8f, 3.0f)

        // Warhead collar + pointed nose cone
        shapes.color = accentColor
        drawRotQuad(shapes, cx, cy, c, sn, s, 3.4f, -3.0f, 5.8f, -3.0f, 5.8f, 3.0f, 3.4f, 3.0f)
        drawRotTriangle(shapes, cx, cy, c, sn, s, 5.8f, -3.2f, 5.8f, 3.2f, 14.6f, 0f)
    }

    /**
     * Seeking air-to-air missile with radar lock corner brackets.
     */
    fun drawHomingMissileIcon(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        primaryColor: Color,
        accentColor: Color,
        scale: Float = 1f,
    ) {
        val s = scale
        // Radar lock corner brackets
        shapes.color = accentColor
        val br = 9.8f * s
        val arm = 4.2f * s
        val t = 1.7f * s
        // Top-left bracket
        shapes.rect(cx - br, cy + br - t, arm, t)
        shapes.rect(cx - br, cy + br - arm, t, arm)
        // Top-right bracket
        shapes.rect(cx + br - arm, cy + br - t, arm, t)
        shapes.rect(cx + br - t, cy + br - arm, t, arm)
        // Bottom-left bracket
        shapes.rect(cx - br, cy - br, arm, t)
        shapes.rect(cx - br, cy - br, t, arm)
        // Bottom-right bracket
        shapes.rect(cx + br - arm, cy - br, arm, t)
        shapes.rect(cx + br - t, cy - br, t, arm)

        // Vertical seeking missile in center
        shapes.color = primaryColor
        shapes.rect(cx - 2.2f * s, cy - 6.4f * s, 4.4f * s, 10.6f * s)
        shapes.triangle(cx - 2.2f * s, cy + 4.2f * s, cx + 2.2f * s, cy + 4.2f * s, cx, cy + 9.4f * s)
        shapes.triangle(cx - 2.2f * s, cy - 3.4f * s, cx - 2.2f * s, cy - 7.4f * s, cx - 5.6f * s, cy - 7.4f * s)
        shapes.triangle(cx + 2.2f * s, cy - 3.4f * s, cx + 2.2f * s, cy - 7.4f * s, cx + 5.6f * s, cy - 7.4f * s)
    }

    /**
     * Auto-track rotary turret targeting crosshair reticle.
     */
    fun drawCrosshairIcon(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        primaryColor: Color,
        accentColor: Color,
        scale: Float = 1f,
    ) {
        val s = scale
        shapes.color = primaryColor
        drawPrecomputedArc(shapes, cx, cy, 6.0f * s, 8.0f * s, RING_COS, RING_SIN)
        val tickW = 2.0f * s
        val tickLen = 4.6f * s
        shapes.rect(cx - tickW * 0.5f, cy + 6.4f * s, tickW, tickLen)
        shapes.rect(cx - tickW * 0.5f, cy - 6.4f * s - tickLen, tickW, tickLen)
        shapes.rect(cx + 6.4f * s, cy - tickW * 0.5f, tickLen, tickW)
        shapes.rect(cx - 6.4f * s - tickLen, cy - tickW * 0.5f, tickLen, tickW)

        shapes.color = accentColor
        shapes.circle(cx, cy, 2.3f * s, 12)
    }

    /**
     * Twin rail-laser emitter rails with focused central energy beam.
     */
    fun drawRailLaserIcon(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        primaryColor: Color,
        accentColor: Color,
        scale: Float = 1f,
    ) {
        val s = scale
        // Base capacitor block
        shapes.color = primaryColor
        GameUiPrimitives.drawRoundedRectFilled(
            shapes, cx - 8.2f * s, cy - 9.2f * s, 16.4f * s, 4.4f * s, 1.5f * s, primaryColor,
        )
        // Outer twin rail guides
        shapes.rect(cx - 7.2f * s, cy - 5.0f * s, 2.4f * s, 14.2f * s)
        shapes.rect(cx + 4.8f * s, cy - 5.0f * s, 2.4f * s, 14.2f * s)
        // Twin focused energy beam core
        shapes.color = accentColor
        shapes.rect(cx - 2.0f * s, cy - 4.8f * s, 4.0f * s, 15.8f * s)
        drawDiamond(shapes, cx, cy + 8.8f * s, 3.2f * s)
    }

    /**
     * Crisp checkmark icon for MAX tier / Equipped ON states in Hangar Shop.
     */
    fun drawCheckIcon(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        color: Color,
        scale: Float = 1f,
    ) {
        val s = scale
        val thick = 2.8f * s
        val x0 = cx - 7.2f * s
        val y0 = cy + 0.2f * s
        val xm = cx - 2.0f * s
        val ym = cy - 5.4f * s
        val x1 = cx + 7.6f * s
        val y1 = cy + 6.0f * s
        shapes.color = color
        drawThickLine(shapes, x0, y0, xm, ym, thick)
        drawThickLine(shapes, xm, ym, x1, y1, thick)
        shapes.circle(xm, ym, thick * 0.5f, 10)
    }

    /**
     * Crisp credit coin token icon for Hangar Shop purchase / upgrade buttons.
     */
    fun drawCoinIcon(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        color: Color,
        bgCutout: Color,
        scale: Float = 1f,
    ) {
        val s = scale
        shapes.color = color
        shapes.circle(cx, cy, 8.6f * s, 20)
        shapes.color = bgCutout
        shapes.circle(cx, cy, 6.2f * s, 18)
        shapes.color = color
        shapes.circle(cx, cy, 4.5f * s, 16)
        shapes.color = bgCutout
        shapes.rect(cx - 1.1f * s, cy - 2.8f * s, 2.2f * s, 5.6f * s)
    }

    /**
     * Crisp trash/refund bin icon for Hangar Shop ordnance sell-back button.
     */
    fun drawTrashRefundIcon(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        color: Color,
        bgCutout: Color,
        scale: Float = 1f,
    ) {
        val s = scale
        shapes.color = color
        // Top handle + lid bar
        shapes.rect(cx - 3.0f * s, cy + 6.4f * s, 6.0f * s, 2.2f * s)
        GameUiPrimitives.drawRoundedRectFilled(
            shapes, cx - 7.8f * s, cy + 4.0f * s, 15.6f * s, 2.6f * s, 1.0f * s, color,
        )
        // Tapered bin body
        drawQuad(
            shapes,
            cx - 6.4f * s, cy + 3.2f * s,
            cx + 6.4f * s, cy + 3.2f * s,
            cx + 5.0f * s, cy - 8.4f * s,
            cx - 5.0f * s, cy - 8.4f * s,
        )
        // Two inner vertical flute cutouts
        shapes.color = bgCutout
        shapes.rect(cx - 2.6f * s, cy - 6.0f * s, 1.6f * s, 7.2f * s)
        shapes.rect(cx + 1.0f * s, cy - 6.0f * s, 1.6f * s, 7.2f * s)
    }

    private fun drawDiamond(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        r: Float,
    ) {
        shapes.triangle(cx, cy + r, cx + r, cy, cx, cy - r)
        shapes.triangle(cx, cy + r, cx - r, cy, cx, cy - r)
    }

    private fun drawRotQuad(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        c: Float,
        sn: Float,
        s: Float,
        x0: Float,
        y0: Float,
        x1: Float,
        y1: Float,
        x2: Float,
        y2: Float,
        x3: Float,
        y3: Float,
    ) {
        drawQuad(
            shapes,
            cx + (x0 * c - y0 * sn) * s,
            cy + (x0 * sn + y0 * c) * s,
            cx + (x1 * c - y1 * sn) * s,
            cy + (x1 * sn + y1 * c) * s,
            cx + (x2 * c - y2 * sn) * s,
            cy + (x2 * sn + y2 * c) * s,
            cx + (x3 * c - y3 * sn) * s,
            cy + (x3 * sn + y3 * c) * s,
        )
    }

    private fun drawRotTriangle(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        c: Float,
        sn: Float,
        s: Float,
        x0: Float,
        y0: Float,
        x1: Float,
        y1: Float,
        x2: Float,
        y2: Float,
    ) {
        shapes.triangle(
            cx + (x0 * c - y0 * sn) * s,
            cy + (x0 * sn + y0 * c) * s,
            cx + (x1 * c - y1 * sn) * s,
            cy + (x1 * sn + y1 * c) * s,
            cx + (x2 * c - y2 * sn) * s,
            cy + (x2 * sn + y2 * c) * s,
        )
    }

    private fun drawPrecomputedArc(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        rIn: Float,
        rOut: Float,
        cosTable: FloatArray,
        sinTable: FloatArray,
    ) {
        for (i in 0 until cosTable.size - 1) {
            val c0 = cosTable[i]
            val s0 = sinTable[i]
            val c1 = cosTable[i + 1]
            val s1 = sinTable[i + 1]
            drawQuad(
                shapes,
                cx + c0 * rIn, cy + s0 * rIn,
                cx + c0 * rOut, cy + s0 * rOut,
                cx + c1 * rOut, cy + s1 * rOut,
                cx + c1 * rIn, cy + s1 * rIn,
            )
        }
    }

    private fun drawThickLine(
        shapes: ShapeRenderer,
        x1: Float,
        y1: Float,
        x2: Float,
        y2: Float,
        thickness: Float,
    ) {
        val dx = x2 - x1
        val dy = y2 - y1
        val len = sqrt(dx * dx + dy * dy)
        if (len < 1e-4f) return
        val nx = -dy / len * (thickness * 0.5f)
        val ny = dx / len * (thickness * 0.5f)
        drawQuad(
            shapes,
            x1 - nx, y1 - ny,
            x1 + nx, y1 + ny,
            x2 + nx, y2 + ny,
            x2 - nx, y2 - ny,
        )
    }

    private fun drawQuad(
        shapes: ShapeRenderer,
        x1: Float, y1: Float,
        x2: Float, y2: Float,
        x3: Float, y3: Float,
        x4: Float, y4: Float,
    ) {
        shapes.triangle(x1, y1, x2, y2, x3, y3)
        shapes.triangle(x1, y1, x3, y3, x4, y4)
    }
}
