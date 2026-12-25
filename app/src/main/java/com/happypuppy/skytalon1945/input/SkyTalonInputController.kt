package com.happypuppy.skytalon1945.input

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.Input
import com.badlogic.gdx.InputAdapter
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.viewport.ExtendViewport
import com.happypuppy.skytalon1945.sim.ControlScheme
import com.happypuppy.skytalon1945.sim.GamePhase
import com.happypuppy.skytalon1945.sim.SimInput
import com.happypuppy.skytalon1945.sim.SkyTalonEngine
import com.happypuppy.skytalon1945.sim.SkyTalonLayout
import kotlin.math.hypot

/**
 * Multi-touch pointer-isolated input controller for Sky Talon 1945.
 * Supports TOUCH_DRAG (1:1 relative drag above deck), VIRTUAL_STICK (110 u thumb pad),
 * pointer-isolated ROLL/BOMB/SUPER/WEAP buttons, Left/Right-Handed swap, and hardware keys.
 */
class SkyTalonInputController(
    private val viewport: ExtendViewport,
    private val engine: SkyTalonEngine,
    private val isModalBlocking: () -> Boolean,
    private val isPauseButtonHit: (Float, Float) -> Boolean,
    private val onTapWorld: (Float, Float) -> Unit,
    private val onBackPressed: () -> Unit,
) : InputAdapter() {

    private val scratchVec = Vector2()

    var safeBottomInset: Float = 0f

    private var movePointerId: Int = -1
    private var prevMoveWorldX: Float = 0f
    private var prevMoveWorldY: Float = 0f
    private var pendingDragDx: Float = 0f
    private var pendingDragDy: Float = 0f

    var stickActive: Boolean = false
        private set
    var stickCenterX: Float = 112f
        private set
    var stickCenterY: Float = 230f
        private set
    var stickKnobX: Float = 112f
        private set
    var stickKnobY: Float = 230f
        private set
    private var stickNormX: Float = 0f
    private var stickNormY: Float = 0f

    private var queuedRoll: Boolean = false
    private var queuedBomb: Boolean = false
    private var queuedSuper: Boolean = false
    private var queuedWeap: Boolean = false

    private val actionPointers = mutableMapOf<Int, String>()

    override fun touchDown(screenX: Int, screenY: Int, pointer: Int, button: Int): Boolean {
        unproject(screenX, screenY)
        val wx = scratchVec.x
        val wy = scratchVec.y

        if (isModalBlocking() || engine.phase != GamePhase.PLAYING) {
            onTapWorld(wx, wy)
            return true
        }

        // Top-right Pause button check (live HUD bounds only; no static 960u dead zone)
        if (isPauseButtonHit(wx, wy)) {
            onTapWorld(wx, wy)
            return true
        }

        // Action Deck buttons (pointer-isolated)
        val deck = SkyTalonLayout.computeActionDeck(engine.settings.leftHandedDeck, safeBottomInset)
        when {
            deck.rollButton.contains(wx, wy) -> {
                queuedRoll = true
                actionPointers[pointer] = "ROLL"
                return true
            }
            deck.bombButton.contains(wx, wy) -> {
                queuedBomb = true
                actionPointers[pointer] = "BOMB"
                return true
            }
            deck.superButton.contains(wx, wy) -> {
                queuedSuper = true
                actionPointers[pointer] = "SUPER"
                return true
            }
            deck.weapButton.contains(wx, wy) -> {
                queuedWeap = true
                actionPointers[pointer] = "WEAP"
                return true
            }
        }

        // Flight movement pointer
        if (movePointerId == -1) {
            movePointerId = pointer
            prevMoveWorldX = wx
            prevMoveWorldY = wy
            if (engine.settings.controlScheme == ControlScheme.VIRTUAL_STICK) {
                stickActive = true
                stickCenterX = wx.coerceIn(72f, SkyTalonLayout.WORLD_W - 72f)
                val minStickY = engine.visibleArenaBottom + 40f
                val maxStickY = (engine.visibleArenaTop - 80f).coerceAtLeast(minStickY + 20f)
                stickCenterY = wy.coerceIn(minStickY, maxStickY)
                stickKnobX = stickCenterX
                stickKnobY = stickCenterY
                stickNormX = 0f
                stickNormY = 0f
            }
        }
        return true
    }

    override fun touchDragged(screenX: Int, screenY: Int, pointer: Int): Boolean {
        if (isModalBlocking() || engine.phase != GamePhase.PLAYING) return false
        if (pointer != movePointerId) return false
        unproject(screenX, screenY)
        val wx = scratchVec.x
        val wy = scratchVec.y

        if (engine.settings.controlScheme == ControlScheme.TOUCH_DRAG) {
            pendingDragDx += (wx - prevMoveWorldX)
            pendingDragDy += (wy - prevMoveWorldY)
            prevMoveWorldX = wx
            prevMoveWorldY = wy
        } else {
            val dx = wx - stickCenterX
            val dy = wy - stickCenterY
            val dist = hypot(dx, dy)
            val maxR = SkyTalonLayout.VIRTUAL_STICK_RADIUS
            if (dist > maxR && dist > 0.001f) {
                stickKnobX = stickCenterX + (dx / dist) * maxR
                stickKnobY = stickCenterY + (dy / dist) * maxR
            } else {
                stickKnobX = wx
                stickKnobY = wy
            }
            val normMag = (dist / maxR).coerceIn(0f, 1f)
            if (normMag <= SkyTalonLayout.VIRTUAL_STICK_DEADZONE) {
                stickNormX = 0f
                stickNormY = 0f
            } else {
                val scaled = (normMag - SkyTalonLayout.VIRTUAL_STICK_DEADZONE) /
                    (1f - SkyTalonLayout.VIRTUAL_STICK_DEADZONE)
                stickNormX = if (dist > 0.001f) (dx / dist) * scaled else 0f
                stickNormY = if (dist > 0.001f) (dy / dist) * scaled else 0f
            }
        }
        return true
    }

    override fun touchUp(screenX: Int, screenY: Int, pointer: Int, button: Int): Boolean {
        actionPointers.remove(pointer)
        if (pointer == movePointerId) {
            movePointerId = -1
            stickActive = false
            stickNormX = 0f
            stickNormY = 0f
        }
        return true
    }

    override fun touchCancelled(screenX: Int, screenY: Int, pointer: Int, button: Int): Boolean =
        touchUp(screenX, screenY, pointer, button)

    override fun keyDown(keycode: Int): Boolean {
        if (keycode == Input.Keys.BACK || keycode == Input.Keys.ESCAPE || keycode == Input.Keys.P) {
            onBackPressed()
            return true
        }
        if (engine.phase == GamePhase.PLAYING && !isModalBlocking()) {
            when (keycode) {
                Input.Keys.SPACE, Input.Keys.Z -> queuedRoll = true
                Input.Keys.X -> queuedBomb = true
                Input.Keys.SHIFT_LEFT, Input.Keys.SHIFT_RIGHT, Input.Keys.C -> queuedSuper = true
                Input.Keys.TAB -> queuedWeap = true
            }
        }
        return false
    }

    fun consumeSimInput(): SimInput {
        val roll = queuedRoll
        val bomb = queuedBomb
        val sup = queuedSuper
        val weap = queuedWeap
        queuedRoll = false
        queuedBomb = false
        queuedSuper = false
        queuedWeap = false

        if (isModalBlocking() || engine.phase != GamePhase.PLAYING) {
            pendingDragDx = 0f
            pendingDragDy = 0f
            return SimInput()
        }

        // Keyboard directional fallback
        var keyX = 0f
        var keyY = 0f
        if (Gdx.input.isKeyPressed(Input.Keys.LEFT) || Gdx.input.isKeyPressed(Input.Keys.A)) keyX -= 1f
        if (Gdx.input.isKeyPressed(Input.Keys.RIGHT) || Gdx.input.isKeyPressed(Input.Keys.D)) keyX += 1f
        if (Gdx.input.isKeyPressed(Input.Keys.DOWN) || Gdx.input.isKeyPressed(Input.Keys.S)) keyY -= 1f
        if (Gdx.input.isKeyPressed(Input.Keys.UP) || Gdx.input.isKeyPressed(Input.Keys.W)) keyY += 1f

        val useRel = engine.settings.controlScheme == ControlScheme.TOUCH_DRAG &&
            (pendingDragDx != 0f || pendingDragDy != 0f) &&
            keyX == 0f && keyY == 0f

        return if (useRel) {
            val dx = pendingDragDx
            val dy = pendingDragDy
            pendingDragDx = 0f
            pendingDragDy = 0f
            SimInput(
                moveDx = dx,
                moveDy = dy,
                useRelativeDelta = true,
                triggerRoll = roll,
                triggerBomb = bomb,
                triggerSuper = sup,
                cycleWeapon = weap,
            )
        } else {
            pendingDragDx = 0f
            pendingDragDy = 0f
            val vx = if (keyX != 0f) keyX else stickNormX
            val vy = if (keyY != 0f) keyY else stickNormY
            SimInput(
                moveDx = vx,
                moveDy = vy,
                useRelativeDelta = false,
                triggerRoll = roll,
                triggerBomb = bomb,
                triggerSuper = sup,
                cycleWeapon = weap,
            )
        }
    }

    fun resetPointers() {
        movePointerId = -1
        stickActive = false
        stickNormX = 0f
        stickNormY = 0f
        pendingDragDx = 0f
        pendingDragDy = 0f
        queuedRoll = false
        queuedBomb = false
        queuedSuper = false
        queuedWeap = false
        actionPointers.clear()
    }

    private fun unproject(screenX: Int, screenY: Int) {
        scratchVec.set(screenX.toFloat(), screenY.toFloat())
        viewport.unproject(scratchVec)
    }
}
