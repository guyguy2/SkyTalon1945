package com.happypuppy.skytalon1945.render

import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.happypuppy.skytalon1945.sim.MissionSubPhase
import com.happypuppy.skytalon1945.sim.SkyTalonEngine
import kotlin.math.max

/**
 * Seamless vertical-scrolling cover-aspect sector backdrop and carrier flight deck renderer.
 * Zero black pillarboxes across 20:9 displays like Pixel_10.
 */
class SectorBackdropRenderer {

    fun render(
        batch: SpriteBatch,
        sprites: SkyTalonSprites,
        engine: SkyTalonEngine,
        leftX: Float,
        bottomY: Float,
        worldW: Float,
        worldH: Float,
        overscan: Float = 0f,
    ) {
        val bgTex = sprites.backdropForSector(engine.currentSector)
        val coverW = worldW + overscan * 2f
        val coverH = worldH + overscan * 2f
        val baseLeft = leftX - overscan
        val baseBottom = bottomY - overscan

        val scale = max(coverW / bgTex.width.toFloat(), coverH / bgTex.height.toFloat())
        val drawW = bgTex.width * scale
        val drawH = bgTex.height * scale
        val drawX = baseLeft + (coverW - drawW) * 0.5f

        val wrappedOffset = ((engine.scrollOffset % drawH) + drawH) % drawH
        val baseY = baseBottom - wrappedOffset

        batch.setColor(0.95f, 0.96f, 1.0f, 1.0f)
        batch.draw(bgTex, drawX, baseY, drawW, drawH)
        batch.draw(bgTex, drawX, baseY + drawH, drawW, drawH)

        // Draw carrier flight deck during Takeoff and Victory Flyover
        if (engine.subPhase == MissionSubPhase.CARRIER_LAUNCH ||
            engine.subPhase == MissionSubPhase.VICTORY_FLYOVER
        ) {
            val deck = sprites.bgCarrierDeck
            val dScale = max(coverW / deck.width.toFloat(), coverH / deck.height.toFloat())
            val dw = deck.width * dScale
            val dh = deck.height * dScale
            val dx = baseLeft + (coverW - dw) * 0.5f
            val dy = baseBottom + engine.carrierSlideY
            if (dy + dh > baseBottom && dy < baseBottom + coverH) {
                batch.setColor(1f, 1f, 1f, 0.96f)
                batch.draw(deck, dx, dy, dw, dh)
            }
        }
        batch.setColor(1f, 1f, 1f, 1f)
    }
}
