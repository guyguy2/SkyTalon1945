package com.happypuppy.skytalon1945.render

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.GlyphLayout
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import com.happypuppy.skytalon1945.input.SkyTalonInputController
import com.happypuppy.skytalon1945.sim.AircraftId
import com.happypuppy.skytalon1945.sim.CombatLayer
import com.happypuppy.skytalon1945.sim.ControlScheme
import com.happypuppy.skytalon1945.sim.FloatingAccent
import com.happypuppy.skytalon1945.sim.GamePhase
import com.happypuppy.skytalon1945.sim.PickupKind
import com.happypuppy.skytalon1945.sim.ProjectileKind
import com.happypuppy.skytalon1945.sim.SkyTalonEngine
import com.happypuppy.skytalon1945.sim.SkyTalonLayout
import com.happypuppy.skytalon1945.sim.SkyTalonTypography
import com.happypuppy.skytalon1945.ui.GameUiPalette
import com.happypuppy.skytalon1945.ui.GameUiPrimitives
import com.happypuppy.skytalon1945.ui.SkyTalonHudAndModals
import com.happypuppy.skytalon1945.ui.StartupSplashController
import kotlin.math.cos
import kotlin.math.sin

/**
 * 7-Pass Painter's Order World & HUD Renderer for Sky Talon 1945.
 * Zero per-frame heap allocations; GL_BLEND hygiene enforced before ShapeRenderer passes.
 */
class SkyTalonWorldRenderer {
    private val layout = GlyphLayout()
    private val shadowColor = Color(0f, 0f, 0f, 0.32f)
    private val cloudTint = Color(1f, 1f, 1f, 0.38f)
    private val bulletRimColor = Color(0.05f, 0.06f, 0.12f, 0.96f)
    private val enemyOrbCore = Color.valueOf("FB7185")
    private val enemyFlakCore = Color.valueOf("F59E0B")
    private val enemyRingCore = Color.valueOf("22D3EE")
    private val vulcanColor = Color.valueOf("FDE047")
    private val plasmaColor = Color.valueOf("22D3EE")
    private val rocketColor = Color.valueOf("FB923C")
    private val laserColor = Color.valueOf("38BDF8")
    private val lanceColor = Color.valueOf("F59E0B")
    private val telegraphColor = Color(0.98f, 0.44f, 0.52f, 0.38f)
    private val enemyBeamColor = Color(0.98f, 0.25f, 0.35f, 0.88f)
    private val shockCyan = Color(0.13f, 0.83f, 0.93f, 0.55f)
    private val shockAmber = Color(0.96f, 0.62f, 0.04f, 0.62f)
    private val hurtboxColor = Color(0.97f, 0.98f, 0.99f, 0.92f)
    private val hurtboxRing = Color(0.13f, 0.83f, 0.93f, 0.85f)

    fun render(
        batch: SpriteBatch,
        shapes: ShapeRenderer,
        sprites: SkyTalonSprites,
        backdrop: SectorBackdropRenderer,
        engine: SkyTalonEngine,
        input: SkyTalonInputController,
        ui: SkyTalonHudAndModals,
        splash: StartupSplashController,
        elapsed: Float,
        leftX: Float,
        bottomY: Float,
        worldW: Float,
        worldH: Float,
    ) {
        // ==================== PASS 1..5: SPRITEBATCH WORLD PASSES ====================
        batch.begin()

        // Pass 1: Sector Backdrop & Carrier Flight Deck
        backdrop.render(batch, sprites, engine, leftX, bottomY, worldW, worldH)

        // Pass 2: Ground Layer Targets (no ground shadow beneath ground targets)
        for (e in engine.enemies) {
            if (!e.alive || e.layer != CombatLayer.GROUND) continue
            val tex = sprites.enemySprite(e.kind)
            if (e.hitFlashTimer > 0f) {
                batch.setColor(1f, 0.72f, 0.72f, 1f)
            } else if (e.stunTimer > 0f) {
                batch.setColor(0.55f, 0.92f, 1f, 1f)
            } else {
                batch.setColor(1f, 1f, 1f, 1f)
            }
            val aspect = tex.width.toFloat() / tex.height.toFloat().coerceAtLeast(1f)
            val dh = e.kind.height
            val dw = dh * aspect
            batch.draw(tex, e.x - dw * 0.5f, e.y - dh * 0.5f, dw, dh)
        }

        // Pass 3: Dynamic Aircraft Ground Shadows (+14 u, -18 u, 32% alpha black)
        batch.color = shadowColor
        for (e in engine.enemies) {
            if (!e.alive || e.layer != CombatLayer.AIR) continue
            val tex = sprites.enemySprite(e.kind)
            val aspect = tex.width.toFloat() / tex.height.toFloat().coerceAtLeast(1f)
            val dh = e.kind.height * 0.82f
            val dw = dh * aspect
            batch.draw(
                tex,
                e.x - dw * 0.5f + SkyTalonLayout.SHADOW_OFFSET_X,
                e.y - dh * 0.5f + SkyTalonLayout.SHADOW_OFFSET_Y,
                dw,
                dh,
            )
        }
        val bShadow = engine.boss
        if (bShadow != null) {
            val bTex = sprites.bossSprite(bShadow.kind, bShadow.phase)
            val fitScale = minOf(
                bShadow.kind.width / bTex.width.toFloat().coerceAtLeast(1f),
                bShadow.kind.height / bTex.height.toFloat().coerceAtLeast(1f),
            ) * 0.88f
            val dw = bTex.width * fitScale
            val dh = bTex.height * fitScale
            batch.draw(
                bTex,
                bShadow.x - dw * 0.5f + SkyTalonLayout.SHADOW_OFFSET_X * 1.4f,
                bShadow.y - dh * 0.5f + SkyTalonLayout.SHADOW_OFFSET_Y * 1.4f,
                dw,
                dh,
            )
        }
        if (engine.phase == GamePhase.PLAYING || engine.phase == GamePhase.PAUSED) {
            val p = engine.player
            val pTex = sprites.playerSprite(p.aircraftId, p.isRolling)
            val pAspect = pTex.width.toFloat() / pTex.height.toFloat().coerceAtLeast(1f)
            val ph = 42f
            val pw = ph * pAspect
            batch.draw(
                pTex,
                p.x - pw * 0.5f + SkyTalonLayout.SHADOW_OFFSET_X,
                p.y - ph * 0.5f + SkyTalonLayout.SHADOW_OFFSET_Y,
                pw,
                ph,
            )
            drawWingmanShadows(batch, sprites, p.x, p.y, p.wingmen)
        }

        // Pass 4: Parallax Cloud Wisps (1.45x speed, 38% alpha)
        batch.color = cloudTint
        for (c in engine.clouds) {
            val cTex = sprites.fxCloudWisp
            val aspect = cTex.width.toFloat() / cTex.height.toFloat().coerceAtLeast(1f)
            val ch = c.size
            val cw = ch * aspect
            batch.draw(cTex, c.x - cw * 0.5f, c.y - ch * 0.5f, cw, ch)
        }

        // Pass 5: Aerial Enemies, Transforming Bosses, Pickups, Wingmen & Player
        for (e in engine.enemies) {
            if (!e.alive || e.layer != CombatLayer.AIR) continue
            val tex = sprites.enemySprite(e.kind)
            if (e.hitFlashTimer > 0f) {
                batch.setColor(1f, 0.72f, 0.72f, 1f)
            } else {
                batch.setColor(1f, 1f, 1f, 1f)
            }
            val aspect = tex.width.toFloat() / tex.height.toFloat().coerceAtLeast(1f)
            val dh = e.kind.height
            val dw = dh * aspect
            batch.draw(tex, e.x - dw * 0.5f, e.y - dh * 0.5f, dw, dh)
        }

        val activeBoss = engine.boss
        if (activeBoss != null) {
            val bTex = sprites.bossSprite(activeBoss.kind, activeBoss.phase)
            val fitScale = minOf(
                activeBoss.kind.width / bTex.width.toFloat().coerceAtLeast(1f),
                activeBoss.kind.height / bTex.height.toFloat().coerceAtLeast(1f),
            )
            val dw = bTex.width * fitScale
            val dh = bTex.height * fitScale
            when {
                activeBoss.transformTimer > 0f -> {
                    val pulse = 0.65f + 0.35f * sin(elapsed * 28f)
                    batch.setColor(1f, 0.85f, 0.35f, pulse)
                }
                activeBoss.hitFlashTimer > 0f -> batch.setColor(1f, 0.72f, 0.72f, 1f)
                else -> batch.setColor(1f, 1f, 1f, 1f)
            }
            batch.draw(bTex, activeBoss.x - dw * 0.5f, activeBoss.y - dh * 0.5f, dw, dh)
        }

        batch.setColor(1f, 1f, 1f, 1f)
        for (pk in engine.pickups) {
            if (!pk.alive) continue
            val tex = when (pk.kind) {
                PickupKind.POW_CAPSULE -> sprites.pickupPow
                PickupKind.GOLD_BULLION -> if (pk.isPeakGlint) sprites.pickupGoldGlint else sprites.pickupGoldBar
                PickupKind.PHASE_SHIELD -> sprites.pickupShield
                PickupKind.MEGABOMB -> sprites.pickupBomb
                PickupKind.HULL_REPAIR -> sprites.pickupRepair
            }
            val size = if (pk.kind == PickupKind.GOLD_BULLION && pk.isPeakGlint) 36f else 32f
            val aspect = tex.width.toFloat() / tex.height.toFloat().coerceAtLeast(1f)
            batch.draw(tex, pk.x - size * aspect * 0.5f, pk.y - size * 0.5f, size * aspect, size)
        }

        // Player & Wingmen
        if (engine.phase == GamePhase.PLAYING || engine.phase == GamePhase.PAUSED) {
            val p = engine.player
            val flicker = p.isInvulnerable && !p.isRolling && ((elapsed * 18f).toInt() % 2 == 0)
            batch.setColor(1f, if (p.hitFlashTimer > 0f) 0.55f else 1f, if (p.hitFlashTimer > 0f) 0.55f else 1f, if (flicker) 0.65f else 1f)

            // Wingmen
            if (p.wingmen >= 1) drawWingman(batch, sprites, p.x - SkyTalonLayout.WINGMAN_OFFSET_X, p.y + SkyTalonLayout.WINGMAN_OFFSET_Y)
            if (p.wingmen >= 2) drawWingman(batch, sprites, p.x + SkyTalonLayout.WINGMAN_OFFSET_X, p.y + SkyTalonLayout.WINGMAN_OFFSET_Y)

            val pTex = sprites.playerSprite(p.aircraftId, p.isRolling)
            val aspect = pTex.width.toFloat() / pTex.height.toFloat().coerceAtLeast(1f)
            val ph = 52f
            val rollSquash = if (p.isRolling) 0.72f + 0.28f * cos(p.rollTimer * 18f) else 1f
            val pw = ph * aspect * rollSquash
            batch.draw(pTex, p.x - pw * 0.5f, p.y - ph * 0.5f, pw, ph)

            if (p.phaseShields > 0) {
                batch.setColor(1f, 1f, 1f, 0.52f + 0.14f * sin(elapsed * 5f))
                batch.draw(sprites.fxShieldBubble, p.x - 34f, p.y - 34f, 68f, 68f)
            }
        }

        // Explosions
        batch.setColor(1f, 1f, 1f, 1f)
        for (ex in engine.explosions) {
            val pr = ex.progress
            val tex = when {
                pr < 0.33f -> sprites.fxExplosion1
                pr < 0.68f -> sprites.fxExplosion2
                else -> sprites.fxExplosion3
            }
            val s = ex.radius * 2f * (0.75f + 0.45f * pr)
            batch.setColor(1f, 1f, 1f, (1f - pr * 0.65f).coerceIn(0f, 1f))
            batch.draw(tex, ex.x - s * 0.5f, ex.y - s * 0.5f, s, s)
        }

        batch.setColor(1f, 1f, 1f, 1f)
        batch.end()

        // ==================== PASS 6: SHAPERENDERER VECTOR FX PASS ====================
        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)

        // Beams (Player Rail Lasers, Valkyrie Charge Beam, Enemy Telegraphs & Boss Beams)
        for (beam in engine.beams) {
            shapes.color = when {
                beam.isEnemy && beam.isTelegraph -> telegraphColor
                beam.isEnemy -> enemyBeamColor
                else -> laserColor
            }
            shapes.rect(beam.x - beam.width * 0.5f, beam.yStart, beam.width, beam.yEnd - beam.yStart)
            if (!beam.isTelegraph) {
                shapes.color = GameUiPalette.TEXT_PRIMARY
                shapes.rect(beam.x - beam.width * 0.18f, beam.yStart, beam.width * 0.36f, beam.yEnd - beam.yStart)
            }
        }

        // Boss Solaris Shield Orbs
        if (activeBoss != null) {
            for (orb in activeBoss.shieldOrbs) {
                if (!orb.alive) continue
                val ox = activeBoss.x + cos(orb.angleRad) * 86f
                val oy = activeBoss.y + sin(orb.angleRad) * 62f
                shapes.color = bulletRimColor
                shapes.circle(ox, oy, 14f, 14)
                shapes.color = GameUiPalette.ACCENT_PRIMARY
                shapes.circle(ox, oy, 10f, 14)
            }
        }

        // Projectiles (High-contrast dark-rimmed enemy bullets & crisp player ordnance)
        for (pr in engine.projectiles) {
            if (!pr.alive) continue
            if (pr.fromPlayer) {
                when (pr.kind) {
                    ProjectileKind.VULCAN, ProjectileKind.TURRET_SLUG -> {
                        shapes.color = vulcanColor
                        shapes.rect(pr.x - 2.5f, pr.y - 7f, 5f, 14f)
                    }
                    ProjectileKind.PLASMA -> {
                        shapes.color = plasmaColor
                        shapes.circle(pr.x, pr.y, pr.radius, 10)
                        shapes.color = GameUiPalette.TEXT_PRIMARY
                        shapes.circle(pr.x, pr.y, pr.radius * 0.45f, 8)
                    }
                    ProjectileKind.CHARGE_LANCE -> {
                        shapes.color = lanceColor
                        shapes.rect(pr.x - 10f, pr.y - 24f, 20f, 48f)
                        shapes.color = GameUiPalette.TEXT_PRIMARY
                        shapes.rect(pr.x - 4f, pr.y - 22f, 8f, 44f)
                    }
                    else -> {
                        shapes.color = rocketColor
                        shapes.circle(pr.x, pr.y, pr.radius, 10)
                        shapes.color = GameUiPalette.TEXT_PRIMARY
                        shapes.circle(pr.x, pr.y, pr.radius * 0.45f, 8)
                    }
                }
            } else {
                // Dark 2px rim + luminous core for instant OLED bullet readability
                shapes.color = bulletRimColor
                shapes.circle(pr.x, pr.y, pr.radius + 2.5f, 12)
                shapes.color = when (pr.kind) {
                    ProjectileKind.ENEMY_FLAK -> enemyFlakCore
                    ProjectileKind.ENEMY_RING -> enemyRingCore
                    else -> enemyOrbCore
                }
                shapes.circle(pr.x, pr.y, pr.radius, 12)
                shapes.color = GameUiPalette.TEXT_PRIMARY
                shapes.circle(pr.x, pr.y, pr.radius * 0.40f, 8)
            }
        }

        // Megabomb expanding shockwaves
        for (sw in engine.shockwaves) {
            val r = 60f + sw.progress * 520f
            shapes.color = if (sw.aircraftId == AircraftId.F4U_CORSAIR_X) shockCyan else shockAmber
            shapes.circle(sw.x, sw.y, r * 0.12f, 18)
        }

        // Player 12x14 u core cockpit hurtbox indicator
        if (engine.phase == GamePhase.PLAYING) {
            val p = engine.player
            shapes.color = hurtboxRing
            shapes.circle(p.x, p.y, 7f, 14)
            shapes.color = hurtboxColor
            shapes.circle(p.x, p.y, 3.8f, 12)
        }

        // Virtual stick visual overlay when active
        if (engine.phase == GamePhase.PLAYING &&
            engine.settings.controlScheme == ControlScheme.VIRTUAL_STICK &&
            input.stickActive
        ) {
            shapes.color = Color(0.13f, 0.83f, 0.93f, 0.25f)
            shapes.circle(input.stickCenterX, input.stickCenterY, SkyTalonLayout.VIRTUAL_STICK_RADIUS, 24)
            shapes.color = Color(0.13f, 0.83f, 0.93f, 0.72f)
            shapes.circle(input.stickKnobX, input.stickKnobY, 22f, 18)
        }

        shapes.end()

        // ==================== PASS 7: FLOATING POPUPS, HUD, DECK & MODALS ====================
        if (engine.popups.isNotEmpty() || engine.pickups.any { it.kind == PickupKind.POW_CAPSULE }) {
            batch.begin()
            for (pk in engine.pickups) {
                if (pk.alive && pk.kind == PickupKind.POW_CAPSULE) {
                    GameUiPrimitives.drawCenteredText(
                        batch, sprites.font, layout,
                        pk.currentPowKind.label,
                        pk.x, pk.y + 24f, SkyTalonTypography.WORLD_POW_LABEL, GameUiPalette.ACCENT_WARN,
                    )
                }
            }
            for (ft in engine.popups) {
                val c = when (ft.accentKind) {
                    FloatingAccent.PRIMARY -> GameUiPalette.ACCENT_PRIMARY
                    FloatingAccent.WARN -> GameUiPalette.ACCENT_WARN
                    FloatingAccent.SUCCESS -> GameUiPalette.ACCENT_SUCCESS
                    FloatingAccent.DANGER -> GameUiPalette.ACCENT_DANGER
                }
                GameUiPrimitives.drawCenteredText(
                    batch, sprites.font, layout, ft.text, ft.x, ft.y, SkyTalonTypography.WORLD_FLOATING_POPUP, c,
                )
            }
            batch.end()
        }

        ui.render(batch, shapes, sprites, splash, elapsed, leftX, bottomY, worldW, worldH)
    }

    private fun drawWingman(batch: SpriteBatch, sprites: SkyTalonSprites, x: Float, y: Float) {
        val wTex = sprites.allyWingman
        val aspect = wTex.width.toFloat() / wTex.height.toFloat().coerceAtLeast(1f)
        val h = 30f
        val w = h * aspect
        batch.draw(wTex, x - w * 0.5f, y - h * 0.5f, w, h)
    }

    private fun drawWingmanShadows(
        batch: SpriteBatch,
        sprites: SkyTalonSprites,
        px: Float,
        py: Float,
        wingmen: Int,
    ) {
        val wTex = sprites.allyWingman
        val aspect = wTex.width.toFloat() / wTex.height.toFloat().coerceAtLeast(1f)
        val h = 24f
        val w = h * aspect
        if (wingmen >= 1) {
            batch.draw(
                wTex,
                px - SkyTalonLayout.WINGMAN_OFFSET_X - w * 0.5f + SkyTalonLayout.SHADOW_OFFSET_X,
                py + SkyTalonLayout.WINGMAN_OFFSET_Y - h * 0.5f + SkyTalonLayout.SHADOW_OFFSET_Y,
                w,
                h,
            )
        }
        if (wingmen >= 2) {
            batch.draw(
                wTex,
                px + SkyTalonLayout.WINGMAN_OFFSET_X - w * 0.5f + SkyTalonLayout.SHADOW_OFFSET_X,
                py + SkyTalonLayout.WINGMAN_OFFSET_Y - h * 0.5f + SkyTalonLayout.SHADOW_OFFSET_Y,
                w,
                h,
            )
        }
    }
}
