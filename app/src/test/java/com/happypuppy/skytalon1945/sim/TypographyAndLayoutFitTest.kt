package com.happypuppy.skytalon1945.sim

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Glyph-fit, token-range, containment, non-overlap, and >= 48 touch-target guard tests across
 * every screen in Sky Talon 1945 using real `arcade_ui.fnt` glyph advances.
 */
class TypographyAndLayoutFitTest {

    private val viewports = listOf(
        // Standard 9:16 portrait, tall 20:9 Pixel 10 portrait, wide tablet portrait
        Pair(540f, 960f),
        Pair(540f, 1212f),
        Pair(720f, 960f),
    )

    private val advances: Map<Char, Int> by lazy { loadFontAdvances() }

    private fun loadFontAdvances(): Map<Char, Int> {
        val fnt = listOf(
            File("src/main/assets/fonts/arcade_ui.fnt"),
            File("app/src/main/assets/fonts/arcade_ui.fnt"),
        ).firstOrNull { it.exists() }
            ?: error("arcade_ui.fnt not found from ${File(".").absolutePath}")

        val map = HashMap<Char, Int>()
        fnt.readLines().filter { it.startsWith("char ") }.forEach { line ->
            val fields = line.split(Regex("\\s+")).mapNotNull { token ->
                val parts = token.split("=")
                if (parts.size == 2) parts[0] to parts[1] else null
            }.toMap()
            val id = fields["id"]?.toIntOrNull() ?: return@forEach
            val adv = fields["xadvance"]?.toIntOrNull() ?: return@forEach
            map[id.toChar()] = adv
        }
        return map
    }

    /** Exact GlyphLayout width in world units (sum of xadvance + 4px overhang). */
    private fun textWidth(text: String, scale: Float): Float {
        val px = text.sumOf { ch ->
            advances[ch] ?: error("Glyph '$ch' missing from arcade_ui.fnt")
        } + 4
        return px * scale
    }

    private fun capHeight(scale: Float): Float =
        SkyTalonTypography.ARCADE_FONT_CAP_HEIGHT * scale

    private fun descent(scale: Float): Float =
        SkyTalonTypography.ARCADE_FONT_DESCENT * scale

    private fun inkBoxCentered(text: String, centerX: Float, centerY: Float, scale: Float): UiRect {
        val w = textWidth(text, scale)
        val top = centerY + capHeight(scale) * 0.5f
        val bot = centerY - capHeight(scale) * 0.5f - descent(scale)
        return UiRect(centerX - w * 0.5f, bot, w, top - bot)
    }

    private fun inkBoxLeft(text: String, leftX: Float, centerY: Float, scale: Float): UiRect {
        val w = textWidth(text, scale)
        val top = centerY + capHeight(scale) * 0.5f
        val bot = centerY - capHeight(scale) * 0.5f - descent(scale)
        return UiRect(leftX, bot, w, top - bot)
    }

    private fun inkBoxRight(text: String, rightX: Float, centerY: Float, scale: Float): UiRect {
        val w = textWidth(text, scale)
        val top = centerY + capHeight(scale) * 0.5f
        val bot = centerY - capHeight(scale) * 0.5f - descent(scale)
        return UiRect(rightX - w, bot, w, top - bot)
    }

    private fun inkBoxCenteredWithIcon(text: String, centerX: Float, centerY: Float, scale: Float): UiRect {
        val w = SkyTalonTypography.BUTTON_ICON_W + SkyTalonTypography.BUTTON_ICON_GAP + textWidth(text, scale)
        val top = centerY + capHeight(scale) * 0.5f
        val bot = centerY - capHeight(scale) * 0.5f - descent(scale)
        return UiRect(centerX - w * 0.5f, bot, w, top - bot)
    }

    private fun overlaps(a: UiRect, b: UiRect): Boolean =
        a.x < b.right && a.right > b.x && a.y < b.top && a.top > b.y

    private fun inside(inner: UiRect, outer: UiRect, padX: Float = 0f, padY: Float = 0f): Boolean =
        inner.x >= outer.x + padX - 0.01f &&
            inner.y >= outer.y + padY - 0.01f &&
            inner.right <= outer.right - padX + 0.01f &&
            inner.top <= outer.top - padY + 0.01f

    private fun assertNoOverlaps(tag: String, boxes: List<Pair<String, UiRect>>) {
        for (i in boxes.indices) {
            for (j in i + 1 until boxes.size) {
                assertFalse(
                    "$tag: '${boxes[i].first}' ${boxes[i].second} overlaps '${boxes[j].first}' ${boxes[j].second}",
                    overlaps(boxes[i].second, boxes[j].second),
                )
            }
        }
    }

    private fun assertTouchTarget(tag: String, rect: UiRect) {
        assertTrue("$tag width ${rect.w} must be >= 64 (>= 48dp at 411dp)", rect.w >= 64f)
        assertTrue("$tag height ${rect.h} must be >= 64 (>= 48dp at 411dp)", rect.h >= 64f)
    }

    @Test
    fun allTypographyTokensRespectRangesAndCrispnessCeiling() {
        for ((name, scale) in SkyTalonTypography.ALL_TOKENS) {
            assertTrue("$name ($scale) must be > 0", scale > 0f)
            assertTrue("$name ($scale) must be <= 1.00 for crisp downsampling", scale <= SkyTalonTypography.MAX_CRISP_SCALE)
        }

        val midTokens = listOf(
            "SETTINGS_ROW_LABEL" to SkyTalonTypography.SETTINGS_ROW_LABEL,
            "SETTINGS_ROW_VALUE" to SkyTalonTypography.SETTINGS_ROW_VALUE,
            "SETTINGS_RESET" to SkyTalonTypography.SETTINGS_RESET,
            "HANGAR_TAB" to SkyTalonTypography.HANGAR_TAB,
            "HANGAR_ROW_TITLE" to SkyTalonTypography.HANGAR_ROW_TITLE,
            "HANGAR_ACTION" to SkyTalonTypography.HANGAR_ACTION,
            "AIRCRAFT_NAME" to SkyTalonTypography.AIRCRAFT_NAME,
            "AIRCRAFT_DIFF" to SkyTalonTypography.AIRCRAFT_DIFF,
            "SECONDARY_BUTTON" to SkyTalonTypography.SECONDARY_BUTTON,
        )
        for ((name, scale) in midTokens) {
            assertTrue("$name ($scale) must be in 0.50..0.56", scale in 0.50f..0.56f)
        }

        assertTrue(
            "AIRCRAFT_TITLE (${SkyTalonTypography.AIRCRAFT_TITLE}) must be in 0.64..0.68",
            SkyTalonTypography.AIRCRAFT_TITLE in 0.64f..0.68f,
        )

        val compactBodyTokens = listOf(
            "AIRCRAFT_ABILITY" to SkyTalonTypography.AIRCRAFT_ABILITY,
            "HOW_TO_BODY" to SkyTalonTypography.HOW_TO_BODY,
            "HANGAR_ROW_SUB" to SkyTalonTypography.HANGAR_ROW_SUB,
            "ACTION_DECK_BUTTON" to SkyTalonTypography.ACTION_DECK_BUTTON,
        )
        for ((name, scale) in compactBodyTokens) {
            assertTrue("$name ($scale) must be in 0.42..0.46", scale in 0.42f..0.46f)
        }
    }

    @Test
    fun simUiLayoutRemainsPureKotlinWithoutAndroidOrGdxImports() {
        val file = listOf(
            File("src/main/java/com/happypuppy/skytalon1945/sim/SkyTalonUiLayout.kt"),
            File("app/src/main/java/com/happypuppy/skytalon1945/sim/SkyTalonUiLayout.kt"),
        ).firstOrNull { it.exists() }
            ?: error("SkyTalonUiLayout.kt not found")
        val src = file.readText()
        assertFalse("sim/SkyTalonUiLayout.kt must not import android.*", src.contains("import android."))
        assertFalse("sim/SkyTalonUiLayout.kt must not import com.badlogic.gdx.*", src.contains("import com.badlogic.gdx."))
    }

    @Test
    fun settingsModalFitsAndNeverOverlapsAcrossViewports() {
        val modals = SkyTalonModalLayouts()
        val inset = SkyTalonModalLayouts.SETTINGS_ROW_TEXT_INSET
        for ((worldW, worldH) in viewports) {
            val tag = "Settings ${worldW}x$worldH"
            modals.recomputeSettings(0f, 0f, worldW, worldH)
            val worldRect = UiRect(0f, 0f, worldW, worldH)
            assertTrue("$tag card must fit viewport", inside(modals.card, worldRect, 12f, 12f))

            val rows = listOf(
                Triple(modals.setSoundRect, "SOUND EFFECTS", "OFF"),
                Triple(modals.setMusicRect, "MUSIC MODE", "16-Bit Arcade"),
                Triple(modals.setHapticsRect, "HAPTIC FEEDBACK", "OFF"),
                Triple(modals.setControlsRect, "STEERING", "VIRTUAL STICK"),
                Triple(modals.setHandRect, "ACTION DECK", "RIGHT-HANDED"),
                Triple(modals.setReducedRect, "REDUCED MOTION", "OFF"),
                Triple(modals.setAboutRect, "ABOUT SKY TALON 1945", "v10.10.10"),
            )
            val boxes = mutableListOf<Pair<String, UiRect>>()
            val titleBox = inkBoxCentered("SETTINGS", modals.card.centerX, modals.modalTitleY, SkyTalonTypography.MODAL_TITLE)
            assertTrue("$tag title fits card", inside(titleBox, modals.card, 16f, 12f))
            assertTouchTarget("$tag topClose", modals.topCloseRect)
            assertTrue("$tag topClose inside card", inside(modals.topCloseRect, modals.card, 10f, 10f))
            boxes += "title" to titleBox
            boxes += "topClose" to modals.topCloseRect

            for ((rect, label, value) in rows) {
                assertTouchTarget("$tag $label", rect)
                assertTrue("$tag $label row inside card", inside(rect, modals.card, 12f, 12f))
                val lBox = inkBoxLeft(label, rect.x + inset, rect.centerY, SkyTalonTypography.SETTINGS_ROW_LABEL)
                val rBox = inkBoxRight(value, rect.right - SkyTalonModalLayouts.SETTINGS_ROW_VALUE_INSET, rect.centerY, SkyTalonTypography.SETTINGS_ROW_VALUE)
                assertTrue("$tag '$label' fits row", inside(lBox, rect, 8f, 4f))
                assertTrue("$tag '$value' fits row", inside(rBox, rect, 8f, 4f))
                assertTrue("$tag '$label' clears '$value' by >= 12", lBox.right <= rBox.x - 12f)
                boxes += "row:$label" to rect
            }

            assertTouchTarget("$tag reset", modals.setResetRect)
            val resetText = inkBoxCentered("RESET ALL PROGRESS", modals.setResetRect.centerX, modals.setResetRect.centerY, SkyTalonTypography.SETTINGS_RESET)
            assertTrue("$tag reset label fits", inside(resetText, modals.setResetRect, 8f, 4f))
            boxes += "reset" to modals.setResetRect

            assertTouchTarget("$tag close", modals.setCloseRect)
            val closeText = inkBoxCentered("CLOSE", modals.setCloseRect.centerX, modals.setCloseRect.centerY, SkyTalonTypography.PRIMARY_BUTTON)
            assertTrue("$tag close label fits", inside(closeText, modals.setCloseRect, 8f, 4f))
            boxes += "close" to modals.setCloseRect

            assertNoOverlaps(tag, boxes)
        }
    }

    @Test
    fun hangarShopFitsAllTabsAndStatesAcrossViewports() {
        val hangar = HangarModalLayout()
        for ((worldW, worldH) in viewports) {
            val worldRect = UiRect(0f, 0f, worldW, worldH)
            for (tab in HangarTab.entries) {
                val masks = if (tab == HangarTab.ORDNANCE) listOf(0, 0b1111) else listOf(0)
                for (mask in masks) {
                    val tag = "Hangar $tab mask=$mask ${worldW}x$worldH"
                    hangar.recompute(0f, 0f, worldW, worldH, tab, mask)
                    assertTrue("$tag card width >= 484", hangar.card.w >= 484f)
                    assertTrue("$tag card fits viewport", inside(hangar.card, worldRect, 12f, 12f))

                    val titleBox = inkBoxCentered("MERCENARY HANGAR", hangar.card.centerX, hangar.titleCenterY, SkyTalonTypography.MODAL_TITLE)
                    val crBox = inkBoxLeft("CR: 999999", hangar.headerLeftX, hangar.headerStatsCenterY, SkyTalonTypography.HANGAR_CREDITS)
                    val statsBox = inkBoxRight("HP 125/125  SHD 5  BMB 5  WNG 2", hangar.headerRightX, hangar.headerStatsCenterY, SkyTalonTypography.HANGAR_STATS)
                    assertTrue("$tag title fits card", inside(titleBox, hangar.card, 12f, 8f))
                    assertTrue("$tag CR fits card", inside(crBox, hangar.card, 12f, 8f))
                    assertTrue("$tag stats fit card", inside(statsBox, hangar.card, 12f, 8f))
                    assertTrue("$tag CR clears stats by >= 12", crBox.right <= statsBox.x - 12f)

                    val boxes = mutableListOf<Pair<String, UiRect>>(
                        "title" to titleBox,
                        "cr" to crBox,
                        "stats" to statsBox,
                    )

                    for (i in HangarTab.entries.indices) {
                        val tr = hangar.tabRects[i]
                        assertTouchTarget("$tag tab[$i]", tr)
                        assertTrue("$tag tab[$i] inside card", inside(tr, hangar.card, 12f, 8f))
                        val label = HangarTab.entries[i].label
                        val iconBox = UiRect(tr.centerX - 9f, tr.centerY + 13f - 9f, 18f, 18f)
                        val tb = inkBoxCentered(label, tr.centerX, tr.centerY - 13f, SkyTalonTypography.HANGAR_TAB)
                        assertTrue("$tag tab '$label' icon fits tab rect", inside(iconBox, tr, 6f, 4f))
                        assertTrue("$tag tab '$label' label fits tab rect", inside(tb, tr, 6f, 4f))
                        assertFalse("$tag tab '$label' icon overlaps label", overlaps(iconBox, tb))
                        boxes += "tab:$label" to tr
                    }

                    val rowCount = when (tab) {
                        HangarTab.ALWAYS_ON -> AlwaysWeaponId.entries.size
                        HangarTab.ORDNANCE -> SelectableWeaponId.entries.size
                        HangarTab.DEFENSE -> DefenseItemId.entries.size
                    }
                    for (i in 0 until rowCount) {
                        val row = hangar.rowRects[i]
                        val act = hangar.rowActionRects[i]
                        val sell = hangar.rowSellRects[i]
                        assertTrue("$tag row[$i] inside card", inside(row, hangar.card, 12f, 8f))
                        assertTouchTarget("$tag action[$i]", act)
                        assertTrue("$tag action[$i] inside row", inside(act, row, 4f, 4f))

                        val (titleText, subText, actionLabel) = when (tab) {
                            HangarTab.ALWAYS_ON -> {
                                val item = AlwaysWeaponId.entries[i]
                                Triple("${item.title} (${item.layer.name})", "TIER 4 / ${item.maxTier}", "6800 CR")
                            }
                            HangarTab.ORDNANCE -> {
                                val w = SelectableWeaponId.entries[i]
                                val owned = (mask and (1 shl i)) != 0
                                Triple(
                                    "${w.shortCode} (${w.layer.name})",
                                    if (owned) "SELL +${HangarShop.sellBackRefund(w)} CR" else "COST ${w.cost} CR",
                                    if (owned) "EQUIP" else "BUY ${w.cost}",
                                )
                            }
                            HangarTab.DEFENSE -> {
                                val item = DefenseItemId.entries[i]
                                Triple(item.title, "ARMOR 125/125", "${item.cost} CR")
                            }
                        }

                        val tBox = inkBoxLeft(titleText, hangar.rowTextX, row.y + HangarModalLayout.ROW_TITLE_Y_OFFSET, SkyTalonTypography.HANGAR_ROW_TITLE)
                        val sBox = inkBoxLeft(subText, hangar.rowTextX, row.y + HangarModalLayout.ROW_SUB_Y_OFFSET, SkyTalonTypography.HANGAR_ROW_SUB)
                        val aIconBox = UiRect(act.centerX - 7f, act.centerY + 12f - 7f, 14f, 14f)
                        val aBox = inkBoxCentered(actionLabel, act.centerX, act.centerY - 12f, SkyTalonTypography.HANGAR_ACTION)
                        assertTrue("$tag row[$i] title '$titleText' fits row", inside(tBox, row, 6f, 4f))
                        assertTrue("$tag row[$i] sub '$subText' fits row", inside(sBox, row, 6f, 4f))
                        assertTrue("$tag row[$i] title clears action button", tBox.right <= act.x - 8f)
                        assertTrue("$tag row[$i] sub clears action button", sBox.right <= act.x - 8f)
                        assertTrue("$tag row[$i] title clears sub vertically", tBox.y >= sBox.top + 4f)
                        assertTrue("$tag row[$i] action icon fits button", inside(aIconBox, act, 6f, 4f))
                        assertTrue("$tag row[$i] action '$actionLabel' fits button", inside(aBox, act, 6f, 4f))
                        assertFalse("$tag row[$i] action icon overlaps label", overlaps(aIconBox, aBox))

                        if (sell.w > 0f) {
                            assertTouchTarget("$tag sell[$i]", sell)
                            assertTrue("$tag sell[$i] inside row", inside(sell, row, 4f, 4f))
                            assertFalse("$tag action[$i] overlaps sell[$i]", overlaps(act, sell))
                            val sellIconBox = UiRect(sell.centerX - 7f, sell.centerY + 12f - 7f, 14f, 14f)
                            val sellBox = inkBoxCentered("SURE?", sell.centerX, sell.centerY - 12f, SkyTalonTypography.HANGAR_ACTION)
                            assertTrue("$tag sell[$i] icon fits button", inside(sellIconBox, sell, 6f, 4f))
                            assertTrue("$tag sell[$i] 'SURE?' fits button", inside(sellBox, sell, 6f, 4f))
                            assertFalse("$tag sell[$i] icon overlaps label", overlaps(sellIconBox, sellBox))
                        }
                        boxes += "row:$i" to row
                    }

                    val statusBox = inkBoxCentered("TAP SELL AGAIN FOR +2880 CR", hangar.card.centerX, hangar.statusCenterY, SkyTalonTypography.HANGAR_STATUS)
                    assertTrue("$tag status fits card", inside(statusBox, hangar.card, 12f, 4f))
                    boxes += "status" to statusBox

                    assertTouchTarget("$tag launch", hangar.launchRect)
                    assertTouchTarget("$tag menu", hangar.menuRect)
                    val launchBox = inkBoxCentered("LAUNCH SORTIE S3-M12", hangar.launchRect.centerX, hangar.launchRect.centerY, SkyTalonTypography.PRIMARY_BUTTON)
                    val menuBox = inkBoxCenteredWithIcon("SAVE & MAIN MENU", hangar.menuRect.centerX, hangar.menuRect.centerY, SkyTalonTypography.SECONDARY_BUTTON)
                    assertTrue("$tag launch fits", inside(launchBox, hangar.launchRect, 8f, 4f))
                    assertTrue("$tag menu fits", inside(menuBox, hangar.menuRect, 8f, 4f))
                    boxes += "launch" to hangar.launchRect
                    boxes += "menu" to hangar.menuRect

                    assertNoOverlaps(tag, boxes)
                }
            }
        }
    }

    @Test
    fun aircraftSelectFitsAllFightersAndDifficultiesAcrossViewports() {
        val modals = SkyTalonModalLayouts()
        for ((worldW, worldH) in viewports) {
            val tag = "AircraftSelect ${worldW}x$worldH"
            modals.recomputeAircraftSelect(0f, 0f, worldW, worldH)
            val worldRect = UiRect(0f, 0f, worldW, worldH)
            assertTrue("$tag card fits viewport", inside(modals.card, worldRect, 12f, 12f))

            val titleBox = inkBoxCentered("SELECT AIRCRAFT (ARCADE 1945)", modals.card.centerX, modals.aircraftTitleY, SkyTalonTypography.AIRCRAFT_TITLE)
            val subBox = inkBoxCentered("CHOOSE FIGHTER & DIFFICULTY", modals.card.centerX, modals.aircraftSubtitleY, SkyTalonTypography.AIRCRAFT_SUBTITLE)
            assertTrue("$tag title fits card", inside(titleBox, modals.card, 12f, 8f))
            assertTrue("$tag subtitle fits card", inside(subBox, modals.card, 12f, 8f))

            val boxes = mutableListOf<Pair<String, UiRect>>(
                "title" to titleBox,
                "subtitle" to subBox,
            )

            for (i in AircraftCatalog.ALL.indices) {
                val spec = AircraftCatalog.ALL[i]
                val r = modals.aircraftCardRects[i]
                assertTouchTarget("$tag aircraft[$i]", r)
                assertTrue("$tag aircraft[$i] inside card", inside(r, modals.card, 12f, 8f))
                val tx = r.x + SkyTalonModalLayouts.AIRCRAFT_TEXT_OFFSET_X
                val nameBox = inkBoxLeft(spec.displayName, tx, r.y + SkyTalonModalLayouts.AIRCRAFT_NAME_Y_OFFSET, SkyTalonTypography.AIRCRAFT_NAME)
                val statBox = inkBoxLeft("SPD ${spec.speed.toInt()}  ARMOR ${spec.baseArmor.toInt()}", tx, r.y + SkyTalonModalLayouts.AIRCRAFT_STAT_Y_OFFSET, SkyTalonTypography.AIRCRAFT_STAT)
                val superBox = inkBoxLeft("SUPER: ${spec.chargeShotName}", tx, r.y + SkyTalonModalLayouts.AIRCRAFT_SUPER_Y_OFFSET, SkyTalonTypography.AIRCRAFT_ABILITY)
                val bombBox = inkBoxLeft("BOMB: ${spec.megabombName}", tx, r.y + SkyTalonModalLayouts.AIRCRAFT_BOMB_Y_OFFSET, SkyTalonTypography.AIRCRAFT_ABILITY)

                for ((lbl, box) in listOf("name" to nameBox, "stat" to statBox, "super" to superBox, "bomb" to bombBox)) {
                    assertTrue("$tag ${spec.displayName} $lbl fits card $r", inside(box, r, 6f, 4f))
                }
                assertNoOverlaps("$tag ${spec.displayName} lines", listOf("name" to nameBox, "stat" to statBox, "super" to superBox, "bomb" to bombBox))
                boxes += "aircraft:${spec.displayName}" to r
            }

            for (i in Difficulty.entries.indices) {
                val d = Difficulty.entries[i]
                val dr = modals.diffRects[i]
                val label = if (d == Difficulty.ELITE) "ELITE +40%" else d.label
                assertTouchTarget("$tag diff:$label", dr)
                assertTrue("$tag diff:$label inside card", inside(dr, modals.card, 12f, 8f))
                val db = inkBoxCentered(label, dr.centerX, dr.centerY, SkyTalonTypography.AIRCRAFT_DIFF)
                assertTrue("$tag diff '$label' fits button", inside(db, dr, 6f, 4f))
                boxes += "diff:$label" to dr
            }

            assertTouchTarget("$tag launch", modals.selectLaunchRect)
            assertTouchTarget("$tag back", modals.selectBackRect)
            val launchBox = inkBoxCentered("LAUNCH SORTIE", modals.selectLaunchRect.centerX, modals.selectLaunchRect.centerY, SkyTalonTypography.PRIMARY_BUTTON)
            val backBox = inkBoxCenteredWithIcon("BACK", modals.selectBackRect.centerX, modals.selectBackRect.centerY, SkyTalonTypography.SECONDARY_BUTTON)
            assertTrue("$tag launch fits", inside(launchBox, modals.selectLaunchRect, 8f, 4f))
            assertTrue("$tag back fits", inside(backBox, modals.selectBackRect, 8f, 4f))
            boxes += "launch" to modals.selectLaunchRect
            boxes += "back" to modals.selectBackRect

            assertNoOverlaps(tag, boxes)
        }
    }

    @Test
    fun howToPlayAndAboutModalsFitWithoutClampingOrOverlap() {
        val modals = SkyTalonModalLayouts()
        for ((worldW, worldH) in viewports) {
            val worldRect = UiRect(0f, 0f, worldW, worldH)

            // How To Play
            val htTag = "HowToPlay ${worldW}x$worldH"
            modals.recomputeHowToPlay(0f, 0f, worldW, worldH)
            assertTrue("$htTag card width >= 480", modals.card.w >= 480f)
            assertTrue("$htTag card fits viewport", inside(modals.card, worldRect, 12f, 12f))
            val htBoxes = mutableListOf<Pair<String, UiRect>>()
            val htTitle = inkBoxCentered("HOW TO PLAY", modals.card.centerX, modals.modalTitleY, SkyTalonTypography.MODAL_TITLE)
            assertTrue("$htTag title fits", inside(htTitle, modals.card, 12f, 8f))
            assertTouchTarget("$htTag topClose", modals.topCloseRect)
            htBoxes += "title" to htTitle
            htBoxes += "topClose" to modals.topCloseRect

            var ty = modals.howToFirstLineY
            for ((idx, line) in SkyTalonCopy.HOW_TO_PLAY_LINES.withIndex()) {
                val lb = inkBoxLeft(line, modals.howToTextX, ty, SkyTalonTypography.HOW_TO_BODY)
                assertTrue("$htTag line[$idx] '$line' fits card ${modals.card}", inside(lb, modals.card, 12f, 4f))
                htBoxes += "line:$idx" to lb
                ty -= SkyTalonModalLayouts.HOW_TO_LINE_STEP
            }
            assertTouchTarget("$htTag close", modals.modalCloseRect)
            val gotIt = inkBoxCentered("GOT IT", modals.modalCloseRect.centerX, modals.modalCloseRect.centerY, SkyTalonTypography.PRIMARY_BUTTON)
            assertTrue("$htTag GOT IT fits", inside(gotIt, modals.modalCloseRect, 8f, 4f))
            htBoxes += "close" to modals.modalCloseRect
            assertNoOverlaps(htTag, htBoxes)

            // About
            val abTag = "About ${worldW}x$worldH"
            modals.recomputeAbout(0f, 0f, worldW, worldH)
            assertTrue("$abTag card width >= 464", modals.card.w >= 464f)
            assertTrue("$abTag trust pill width >= 410", modals.aboutTrustPill.w >= 410f)
            assertTrue("$abTag card fits viewport", inside(modals.card, worldRect, 12f, 12f))

            val cx = modals.card.centerX
            val logoBox = UiRect(
                cx - SkyTalonModalLayouts.ABOUT_LOGO_SIZE * 0.5f,
                modals.aboutLogoBottomY,
                SkyTalonModalLayouts.ABOUT_LOGO_SIZE,
                SkyTalonModalLayouts.ABOUT_LOGO_SIZE,
            )
            val nameBox = inkBoxCentered("SKY TALON 1945", cx, modals.aboutNameY, SkyTalonTypography.MODAL_TITLE)
            val verBox = inkBoxCentered("v10.10.10 (1000)", cx, modals.aboutVersionY, SkyTalonTypography.ABOUT_VERSION)
            val tagBox = inkBoxCentered(SkyTalonCopy.ABOUT_TAGLINE, cx, modals.aboutTaglineY, SkyTalonTypography.ABOUT_TAGLINE)
            val trustBox = inkBoxCentered(SkyTalonCopy.ABOUT_TRUST_TEXT, modals.aboutTrustPill.centerX, modals.aboutTrustPill.centerY, SkyTalonTypography.ABOUT_TRUST)

            for ((lbl, box) in listOf("logo" to logoBox, "name" to nameBox, "version" to verBox, "tagline" to tagBox)) {
                assertTrue("$abTag $lbl fits inside card", inside(box, modals.card, 16f, 12f))
            }
            assertTrue(
                "$abTag trust text must fit pill at full scale without auto-shrinking",
                trustBox.w <= modals.aboutTrustPill.w - SkyTalonModalLayouts.ABOUT_TRUST_TEXT_INSET * 2f,
            )
            assertTrue("$abTag trust text fits inside pill", inside(trustBox, modals.aboutTrustPill, 8f, 4f))

            val abButtons = listOf(
                Triple(modals.aboutPrivacyRect, "PRIVACY POLICY", SkyTalonTypography.SECONDARY_BUTTON),
                Triple(modals.aboutRateRect, "RATE ON GOOGLE PLAY", SkyTalonTypography.SECONDARY_BUTTON),
                Triple(modals.modalCloseRect, "CLOSE", SkyTalonTypography.PRIMARY_BUTTON),
            )
            for ((rect, lbl, scale) in abButtons) {
                assertTouchTarget("$abTag $lbl", rect)
                val tb = if (lbl == "CLOSE") {
                    inkBoxCentered(lbl, rect.centerX, rect.centerY, scale)
                } else {
                    inkBoxCenteredWithIcon(lbl, rect.centerX, rect.centerY, scale)
                }
                assertTrue("$abTag '$lbl' fits button", inside(tb, rect, 8f, 4f))
            }

            assertNoOverlaps(
                abTag,
                listOf(
                    "logo" to logoBox,
                    "topClose" to modals.topCloseRect,
                    "name" to nameBox,
                    "version" to verBox,
                    "tagline" to tagBox,
                    "trustPill" to modals.aboutTrustPill,
                    "privacy" to modals.aboutPrivacyRect,
                    "rate" to modals.aboutRateRect,
                    "close" to modals.modalCloseRect,
                ),
            )
        }
    }

    @Test
    fun titlePauseDebriefEndAndResetModalsFitWithValidTouchTargets() {
        val modals = SkyTalonModalLayouts()
        val worldW = 540f
        val worldH = 960f
        val worldRect = UiRect(0f, 0f, worldW, worldH)

        // Title (both with and without saved campaign)
        for (hasSave in listOf(false, true)) {
            val tag = "Title hasSave=$hasSave"
            modals.recomputeTitle(0f, 0f, worldW, worldH, hasSave)
            assertTrue("$tag card fits viewport", inside(modals.card, worldRect, 12f, 12f))
            val cx = modals.card.centerX
            val boxes = mutableListOf<Pair<String, UiRect>>(
                "logo" to inkBoxCentered("SKY TALON 1945", cx, modals.titleLogoY, SkyTalonTypography.TITLE_LOGO),
                "sub" to inkBoxCentered("16-BIT VERTICAL STRIKE", cx, modals.titleSubtitleY, SkyTalonTypography.TITLE_SUBTITLE),
                "hi" to inkBoxCentered("CAMP HI: 999999   ARC HI: 999999", cx, modals.titleHighScoreY, SkyTalonTypography.TITLE_HIGHSCORE),
            )
            if (hasSave) {
                assertTouchTarget("$tag continue", modals.titleContinueRect)
                assertTrue(
                    "$tag continue label fits",
                    inside(inkBoxCentered("CONTINUE S3-M12", modals.titleContinueRect.centerX, modals.titleContinueRect.centerY, SkyTalonTypography.PRIMARY_BUTTON), modals.titleContinueRect, 8f, 4f),
                )
                boxes += "continue" to modals.titleContinueRect
            }
            val titleBtns = listOf(
                Triple(modals.titleCampaignRect, if (hasSave) "NEW CAMPAIGN" else "CAMPAIGN SORTIE", if (hasSave) SkyTalonTypography.SECONDARY_BUTTON else SkyTalonTypography.PRIMARY_BUTTON),
                Triple(modals.titleArcadeRect, "ARCADE 1945", SkyTalonTypography.PRIMARY_BUTTON),
                Triple(modals.titleHowToRect, "HOW TO PLAY", SkyTalonTypography.SECONDARY_BUTTON),
                Triple(modals.titleSettingsRect, "SETTINGS", SkyTalonTypography.SECONDARY_BUTTON),
                Triple(modals.titleAboutRect, "ABOUT", SkyTalonTypography.SECONDARY_BUTTON),
            )
            for ((r, lbl, sc) in titleBtns) {
                assertTouchTarget("$tag $lbl", r)
                val tb = if (lbl in setOf("HOW TO PLAY", "SETTINGS", "ABOUT")) {
                    inkBoxCenteredWithIcon(lbl, r.centerX, r.centerY, sc)
                } else {
                    inkBoxCentered(lbl, r.centerX, r.centerY, sc)
                }
                assertTrue("$tag '$lbl' fits", inside(tb, r, 8f, 4f))
                boxes += lbl to r
            }
            assertNoOverlaps(tag, boxes)
        }

        // Pause
        modals.recomputePause(0f, 0f, worldW, worldH)
        val pauseBtns = listOf(
            Triple(modals.primaryModalBtn, "RESUME", SkyTalonTypography.PRIMARY_BUTTON),
            Triple(modals.secondaryModalBtn, "RESTART MISSION", SkyTalonTypography.SECONDARY_BUTTON),
            Triple(modals.tertiaryModalBtn, "SETTINGS", SkyTalonTypography.SECONDARY_BUTTON),
            Triple(modals.quaternaryModalBtn, "MAIN MENU", SkyTalonTypography.SECONDARY_BUTTON),
        )
        val pauseBoxes = mutableListOf<Pair<String, UiRect>>(
            "title" to inkBoxCentered("SORTIE PAUSED", modals.card.centerX, modals.modalTitleY, SkyTalonTypography.MODAL_TITLE),
            "sub" to inkBoxCentered("S3-M12  SCORE 999999", modals.card.centerX, modals.modalSubtitleY, SkyTalonTypography.MODAL_SUBTITLE),
        )
        for ((r, lbl, sc) in pauseBtns) {
            assertTouchTarget("Pause $lbl", r)
            val tb = if (lbl == "RESUME") {
                inkBoxCentered(lbl, r.centerX, r.centerY, sc)
            } else {
                inkBoxCenteredWithIcon(lbl, r.centerX, r.centerY, sc)
            }
            assertTrue("Pause '$lbl' fits", inside(tb, r, 8f, 4f))
            pauseBoxes += lbl to r
        }
        assertNoOverlaps("Pause", pauseBoxes)

        // Debrief
        modals.recomputeDebrief(0f, 0f, worldW, worldH)
        var ty = modals.debriefFirstRowY
        val debriefRows = listOf(
            "AIR / GROUND KILLS" to "99 / 99",
            "GOLD BULLION (MAX GLINT)" to "24 (18)",
            "MAX GLINT CHAIN" to "12X",
            "MISSION + HULL BONUS" to "+4500 CR",
            "TOTAL CREDITS EARNED" to "+12500 CR",
        )
        for ((label, value) in debriefRows) {
            val lb = inkBoxLeft(label, modals.debriefLabelX, ty, SkyTalonTypography.DEBRIEF_STAT_LABEL)
            val vb = inkBoxRight(value, modals.debriefValueX, ty, SkyTalonTypography.DEBRIEF_STAT_VALUE)
            assertTrue("Debrief '$label' fits card", inside(lb, modals.card, 12f, 4f))
            assertTrue("Debrief '$value' fits card", inside(vb, modals.card, 12f, 4f))
            assertTrue("Debrief '$label' clears '$value'", lb.right <= vb.x - 10f)
            ty -= SkyTalonModalLayouts.DEBRIEF_ROW_STEP
        }
        assertTouchTarget("Debrief primary", modals.primaryModalBtn)
        assertTouchTarget("Debrief secondary", modals.secondaryModalBtn)
        assertTrue(
            "Debrief primary fits",
            inside(inkBoxCentered("OPEN MERCENARY HANGAR", modals.primaryModalBtn.centerX, modals.primaryModalBtn.centerY, SkyTalonTypography.PRIMARY_BUTTON), modals.primaryModalBtn, 8f, 4f),
        )

        // Victory / Game Over
        modals.recomputeEnd(0f, 0f, worldW, worldH)
        assertTouchTarget("End primary", modals.primaryModalBtn)
        assertTouchTarget("End secondary", modals.secondaryModalBtn)

        // Reset Confirm
        modals.recomputeResetConfirm(0f, 0f, worldW, worldH)
        val resetBody = inkBoxCentered("Clears high scores & saved Campaign.", modals.card.centerX, modals.resetBodyY, SkyTalonTypography.RESET_BODY)
        assertTrue("Reset body fits card", inside(resetBody, modals.card, 12f, 4f))
        assertTouchTarget("Reset cancel", modals.resetCancelRect)
        assertTouchTarget("Reset confirm", modals.resetConfirmRect)
    }

    @Test
    fun gameplayHudBossBannerAndActionDeckFitWithoutOverlap() {
        for (leftHanded in listOf(false, true)) {
            val tag = "HUD/Deck leftHanded=$leftHanded"
            val deck = SkyTalonLayout.computeActionDeck(leftHanded)

            val rollRect = UiRect(deck.rollButton.x, deck.rollButton.y, deck.rollButton.w, deck.rollButton.h)
            val bombRect = UiRect(deck.bombButton.x, deck.bombButton.y, deck.bombButton.w, deck.bombButton.h)
            val superRect = UiRect(deck.superButton.x, deck.superButton.y, deck.superButton.w, deck.superButton.h)
            val weapRect = UiRect(deck.weapButton.x, deck.weapButton.y, deck.weapButton.w, deck.weapButton.h)
            val telRect = UiRect(deck.telemetryArea.x, deck.telemetryArea.y, deck.telemetryArea.w, deck.telemetryArea.h)
            val deckRect = UiRect(deck.deckBounds.x, deck.deckBounds.y, deck.deckBounds.w, deck.deckBounds.h)

            for ((lbl, r) in listOf("ROLL" to rollRect, "BOMB" to bombRect, "SUPER" to superRect, "WEAP" to weapRect)) {
                assertTouchTarget("$tag $lbl", r)
                assertTrue("$tag $lbl inside deck", inside(r, deckRect, 8f, 8f))
            }
            assertNoOverlaps(tag, listOf("ROLL" to rollRect, "BOMB" to bombRect, "SUPER" to superRect, "WEAP" to weapRect, "TEL" to telRect))

            // Verify worst-case icon + badge / short-code layouts fit each deck button cleanly
            val rollBadgePill = UiRect(rollRect.right - 34f - 4f, rollRect.y + 14f, 34f, 22f)
            assertTrue("$tag ROLL cooldown pill inside button", inside(rollBadgePill, rollRect, 2f, 2f))
            assertTrue("$tag ROLL '4.5' fits cooldown pill", inside(inkBoxCentered("4.5", rollBadgePill.centerX, rollBadgePill.centerY, SkyTalonTypography.ACTION_DECK_BUTTON), rollBadgePill, 2f, 1f))
            val countBadge = UiRect(bombRect.right - 22f - 4f, bombRect.y + 4f, 22f, 22f)
            assertTrue("$tag BOMB count badge inside button", inside(countBadge, bombRect, 2f, 2f))
            assertTrue("$tag BOMB '5' fits count badge", inside(inkBoxCentered("5", countBadge.centerX, countBadge.centerY, SkyTalonTypography.ACTION_DECK_BUTTON), countBadge, 2f, 1f))
            val weapIconBox = UiRect(weapRect.x + 24f - 12f, weapRect.centerY - 12f, 24f, 24f)
            val weapSwapBox = UiRect(weapRect.right - 18f - 7f, weapRect.centerY - 7f, 14f, 14f)
            for (code in listOf("MAIN") + SelectableWeaponId.entries.map { it.shortCode }) {
                val codeBox = inkBoxCentered(code, weapRect.x + 88f, weapRect.centerY, SkyTalonTypography.ACTION_DECK_WEAP)
                assertTrue("$tag WEAP '$code' fits button", inside(codeBox, weapRect, 6f, 4f))
                assertFalse("$tag WEAP '$code' overlaps weapon icon", overlaps(codeBox, weapIconBox))
                assertFalse("$tag WEAP '$code' overlaps swap icon", overlaps(codeBox, weapSwapBox))
            }
            assertTrue("$tag SUPER telemetry fits", inside(inkBoxLeft("SUPER 100%  WNG:2", telRect.x, telRect.y + 38f, SkyTalonTypography.HUD_TELEMETRY), telRect, 0f, 2f))

            // Top HUD bar text non-overlap
            val barY = SkyTalonLayout.HUD_BOTTOM
            val hudTextY = barY + 50f
            val scoreBox = inkBoxLeft("SCORE 999999", 16f, hudTextY, SkyTalonTypography.HUD_SCORE)
            val statBox = inkBoxCentered("CR 999999", 280f, hudTextY, SkyTalonTypography.HUD_STAT)
            val codeBox = inkBoxRight("S3-M12", SkyTalonLayout.PAUSE_BTN_X - 12f, hudTextY, SkyTalonTypography.HUD_STAT)
            val pauseRect = UiRect(SkyTalonLayout.PAUSE_BTN_X, SkyTalonLayout.PAUSE_BTN_Y, SkyTalonLayout.PAUSE_BTN_SIZE, SkyTalonLayout.PAUSE_BTN_SIZE)
            assertTouchTarget("$tag pause", pauseRect)
            assertNoOverlaps("$tag topHUD", listOf("score" to scoreBox, "stat" to statBox, "code" to codeBox, "pause" to pauseRect))

            // Boss banner callsign fits
            for (boss in BossKind.entries) {
                for (name in listOf(boss.phase1Name, boss.phase2Name)) {
                    assertTrue(
                        "$tag boss '$name' fits width",
                        textWidth(name, SkyTalonTypography.HUD_BOSS_NAME) <= SkyTalonLayout.WORLD_W - 36f,
                    )
                }
            }
        }
    }
}
