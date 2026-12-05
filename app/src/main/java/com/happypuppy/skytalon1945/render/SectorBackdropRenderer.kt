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
    ) {
        val bgTex = sprites.backdropForSector(engine.currentSector)
        val scale = max(worldW / bgTex.width.toFloat(), worldH / bgTex.height.toFloat())
        val drawW = bgTex.width * scale
        val drawH = bgTex.height * scale
        val drawX = leftX + (worldW - drawW) * 0.5f

        val wrappedOffset = ((engine.scrollOffset % drawH) + drawH) % drawH
        val baseY = bottomY - wrappedOffset

        batch.setColor(0.95f, 0.96f, 1.0f, 1.0f)
        batch.draw(bgTex, drawX, baseY, drawW, drawH)
        batch.draw(bgTex, drawX, baseY + drawH, drawW, drawH)

        // Draw carrier flight deck during Takeoff and Victory Flyover
        if (engine.subPhase == MissionSubPhase.CARRIER_LAUNCH ||
            engine.subPhase == MissionSubPhase.VICTORY_FLYOVER
        ) {
            val deck = sprites.bgCarrierDeck
            val dScale = max(worldW / deck.width.toFloat(), worldH / deck.height.toFloat())
            val dw = deck.width * dScale
            val dh = deck.height * dScale
            val dx = leftX + (worldW - dw) * 0.5f
            val dy = bottomY + engine.carrierSlideY
            if (dy + dh > bottomY && dy < bottomY + worldH) {
                batch.setColor(1f, 1f, 1f, 0.96f)
                batch.draw(deck, dx, dy, dw, dh)
            }
        }
        batch.setColor(1f, 1f, 1f, 1f)
    }
}
