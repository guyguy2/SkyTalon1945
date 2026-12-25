package com.happypuppy.skytalon1945.sim

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class UiIconControlsTest {

    private fun resolveFile(relPath: String): File {
        val candidates = listOf(File(relPath), File("app/$relPath"))
        return candidates.firstOrNull { it.exists() }
            ?: error("$relPath not found from ${File(".").absolutePath}")
    }

    private fun rectGap(a: UiRect, b: UiRect): Float {
        val dx = maxOf(0f, b.x - a.right, a.x - b.right)
        val dy = maxOf(0f, b.y - a.top, a.y - b.top)
        return maxOf(dx, dy)
    }

    @Test
    fun registryIsPureKotlinWithNoAndroidOrGdxImports() {
        val src = resolveFile("src/main/java/com/happypuppy/skytalon1945/sim/SkyTalonUiControls.kt").readText()
        assertFalse("SkyTalonUiControls.kt must not import android.*", src.contains("import android."))
        assertFalse("SkyTalonUiControls.kt must not import com.badlogic.gdx.*", src.contains("import com.badlogic.gdx."))
    }

    @Test
    fun allControlsHaveUniqueIdsContentDescriptionsAndTouchTargetFloor() {
        val controls = SkyTalonUiControls.controlsForViewport(540f, 960f)
        val ids = controls.map { it.id }
        assertEquals("Control IDs must be unique", ids.size, ids.toSet().size)
        assertTrue("Registry must cover all screens", controls.size >= 20)

        val world = UiRect(0f, 0f, 540f, 960f)
        for (spec in controls) {
            val r = spec.bounds
            assertTrue("${spec.id} contentDescription must be non-blank", spec.contentDescription.isNotBlank())
            assertTrue("${spec.id} width ${r.w} >= ${SkyTalonUiControls.MIN_TOUCH_TARGET}", r.w >= SkyTalonUiControls.MIN_TOUCH_TARGET)
            assertTrue("${spec.id} height ${r.h} >= ${SkyTalonUiControls.MIN_TOUCH_TARGET}", r.h >= SkyTalonUiControls.MIN_TOUCH_TARGET)
            assertTrue("${spec.id} inside 540x960 world", r.x >= world.x && r.right <= world.right && r.y >= world.y && r.top <= world.top)
        }
    }

    @Test
    fun toggleRowsDeclareVisualToggleStateAndSiblingControlsMaintain8UnitGap() {
        val controls = SkyTalonUiControls.controlsForViewport(540f, 960f)
        val toggleIds = controls.filter { it.hasToggleVisualState }.map { it.id }.toSet()
        assertEquals(
            setOf("settings_sound", "settings_music", "settings_haptics", "settings_reduced_motion"),
            toggleIds,
        )

        val byScreen = controls.groupBy { it.screen }
        for ((screen, items) in byScreen) {
            for (i in items.indices) {
                for (j in i + 1 until items.size) {
                    val a = items[i]
                    val b = items[j]
                    val gap = rectGap(a.bounds, b.bounds)
                    assertTrue(
                        "$screen: ${a.id} vs ${b.id} gap=$gap must be >= ${SkyTalonUiControls.MIN_GAP}",
                        gap >= SkyTalonUiControls.MIN_GAP - 0.01f,
                    )
                }
            }
        }
    }

    @Test
    fun hudPauseUsesVectorIconInsteadOfRawAsciiII() {
        val hudSrc = resolveFile("src/main/java/com/happypuppy/skytalon1945/ui/SkyTalonHudAndModals.kt").readText()
        assertFalse("HUD must draw vector pause icon instead of raw ASCII 'II'", hudSrc.contains("\"II\""))
        assertTrue("HUD must call SkyTalonUiIcons.drawPauseIcon", hudSrc.contains("SkyTalonUiIcons.drawPauseIcon"))
    }
}
