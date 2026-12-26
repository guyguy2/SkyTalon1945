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
        for (leftHanded in listOf(false, true)) {
            val controls = SkyTalonUiControls.controlsForViewport(540f, 960f, leftHandedDeck = leftHanded)
            val ids = controls.map { it.id }
            assertEquals("Control IDs must be unique (leftHanded=$leftHanded)", ids.size, ids.toSet().size)
            assertTrue("Registry must cover all screens (leftHanded=$leftHanded)", controls.size >= 24)

            val idSet = ids.toSet()
            for (deckId in listOf("deck_weap", "deck_roll", "deck_bomb", "deck_super")) {
                assertTrue("Action deck control '$deckId' must be registered", deckId in idSet)
            }
            for (tabId in listOf("hangar_tab_always", "hangar_tab_ordnance", "hangar_tab_defense")) {
                assertTrue("Hangar tab '$tabId' must be registered", tabId in idSet)
            }

            val world = UiRect(0f, 0f, 540f, 960f)
            for (spec in controls) {
                val r = spec.bounds
                assertTrue("${spec.id} contentDescription must be non-blank", spec.contentDescription.isNotBlank())
                assertTrue("${spec.id} width ${r.w} >= ${SkyTalonUiControls.MIN_TOUCH_TARGET}", r.w >= SkyTalonUiControls.MIN_TOUCH_TARGET)
                assertTrue("${spec.id} height ${r.h} >= ${SkyTalonUiControls.MIN_TOUCH_TARGET}", r.h >= SkyTalonUiControls.MIN_TOUCH_TARGET)
                assertTrue("${spec.id} inside 540x960 world", r.x >= world.x && r.right <= world.right && r.y >= world.y && r.top <= world.top)
            }
        }
    }

    @Test
    fun toggleRowsDeclareVisualToggleStateAndSiblingControlsMaintain8UnitGap() {
        for (leftHanded in listOf(false, true)) {
            val controls = SkyTalonUiControls.controlsForViewport(540f, 960f, leftHandedDeck = leftHanded)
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
                            "$screen (leftHanded=$leftHanded): ${a.id} vs ${b.id} gap=$gap must be >= ${SkyTalonUiControls.MIN_GAP}",
                            gap >= SkyTalonUiControls.MIN_GAP - 0.01f,
                        )
                    }
                }
            }
        }
    }

    @Test
    fun hudPauseAndActionDeckUseVectorIconsWithoutRawTextLabelsOrFormatAllocations() {
        val hudSrc = resolveFile("src/main/java/com/happypuppy/skytalon1945/ui/SkyTalonHudAndModals.kt").readText()
        assertFalse("HUD must draw vector pause icon instead of raw ASCII 'II'", hudSrc.contains("\"II\""))
        assertTrue("HUD must call SkyTalonUiIcons.drawPauseIcon", hudSrc.contains("SkyTalonUiIcons.drawPauseIcon"))

        assertTrue("Action deck must call drawBarrelRollIcon", hudSrc.contains("SkyTalonUiIcons.drawBarrelRollIcon"))
        assertTrue("Action deck must call drawBombIcon", hudSrc.contains("SkyTalonUiIcons.drawBombIcon"))
        assertTrue("Action deck must call drawSuperLightningIcon", hudSrc.contains("SkyTalonUiIcons.drawSuperLightningIcon"))
        assertTrue("Action deck must call drawWeaponIcon", hudSrc.contains("SkyTalonUiIcons.drawWeaponIcon"))
        assertTrue("Action deck must call drawSwapArrowsIcon", hudSrc.contains("SkyTalonUiIcons.drawSwapArrowsIcon"))

        assertFalse("Action deck must not render plain 'ROLL' text", hudSrc.contains("\"ROLL\""))
        assertFalse("Action deck must not render 'ROLL ' charge text", hudSrc.contains("\"ROLL \${"))
        assertFalse("Action deck must not render 'BOMB ' text", hudSrc.contains("\"BOMB \${"))
        assertFalse("Action deck must not render plain 'SUPER' button text", hudSrc.contains("\"SUPER\""))
        assertFalse("Action deck must not render 'WEAP: ' prefix text", hudSrc.contains("\"WEAP: "))
        assertFalse("HUD hot path must not allocate via String.format", hudSrc.contains("String.format"))

        val hangarSrc = resolveFile("src/main/java/com/happypuppy/skytalon1945/ui/HangarShopOverlay.kt").readText()
        assertTrue("Hangar tabs must draw twin cannon icon", hangarSrc.contains("SkyTalonUiIcons.drawTwinCannonIcon"))
        assertTrue("Hangar tabs must draw rocket icon", hangarSrc.contains("SkyTalonUiIcons.drawRocketIcon"))
        assertTrue("Hangar tabs must draw shield icon", hangarSrc.contains("SkyTalonUiIcons.drawShieldIcon"))
        assertTrue("Hangar actions must draw check icon", hangarSrc.contains("SkyTalonUiIcons.drawCheckIcon"))
        assertTrue("Hangar actions must draw coin icon", hangarSrc.contains("SkyTalonUiIcons.drawCoinIcon"))
        assertTrue("Hangar sell must draw trash/refund icon", hangarSrc.contains("SkyTalonUiIcons.drawTrashRefundIcon"))
    }

    @Test
    fun cachedHudBadgeAndCooldownStringsFormatWithoutAllocation() {
        assertEquals("0", com.happypuppy.skytalon1945.ui.SkyTalonHudAndModals.countString(-3))
        assertEquals("5", com.happypuppy.skytalon1945.ui.SkyTalonHudAndModals.countString(5))
        assertEquals("99", com.happypuppy.skytalon1945.ui.SkyTalonHudAndModals.countString(150))
        assertEquals("0.0", com.happypuppy.skytalon1945.ui.SkyTalonHudAndModals.cooldownTenthsString(0f))
        assertEquals("0.1", com.happypuppy.skytalon1945.ui.SkyTalonHudAndModals.cooldownTenthsString(0.02f))
        assertEquals("4.5", com.happypuppy.skytalon1945.ui.SkyTalonHudAndModals.cooldownTenthsString(4.5f))
    }
}
