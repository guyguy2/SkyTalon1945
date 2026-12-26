package com.happypuppy.skytalon1945.ui

import com.badlogic.gdx.graphics.g2d.BitmapFont
import com.badlogic.gdx.graphics.g2d.GlyphLayout
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import com.happypuppy.skytalon1945.sim.AlwaysWeaponId
import com.happypuppy.skytalon1945.sim.DefenseItemId
import com.happypuppy.skytalon1945.sim.HangarModalLayout
import com.happypuppy.skytalon1945.sim.HangarShop
import com.happypuppy.skytalon1945.sim.HangarTab
import com.happypuppy.skytalon1945.sim.SelectableWeaponId
import com.happypuppy.skytalon1945.sim.ShopActionResult
import com.happypuppy.skytalon1945.sim.SkyTalonConstants
import com.happypuppy.skytalon1945.sim.SkyTalonEngine
import com.happypuppy.skytalon1945.sim.SkyTalonTypography

/**
 * Tabbed Mercenary Hangar Shop modal (ALWAYS-ON / ORDNANCE / DEFENSE)
 * with 60% sell-back confirmation and Option A card styling.
 */
class HangarShopOverlay(
    private val engine: SkyTalonEngine,
    private val onPlayClickSfx: () -> Unit,
    private val onSaveState: () -> Unit,
) {
    var activeTab: HangarTab = HangarTab.ALWAYS_ON
    private var statusMessage: String = "GEAR UP FOR NEXT SORTIE"
    private var pendingSellConfirm: SelectableWeaponId? = null

    private val modalLayout = HangarModalLayout()

    fun resetBanner() {
        statusMessage = "GEAR UP FOR NEXT SORTIE"
        pendingSellConfirm = null
    }

    private fun computeOwnedOrdnanceMask(): Int {
        var mask = 0
        for (i in SelectableWeaponId.entries.indices) {
            if (SelectableWeaponId.entries[i] in engine.player.unlockedSelectable) {
                mask = mask or (1 shl i)
            }
        }
        return mask
    }

    fun render(
        batch: SpriteBatch,
        shapes: ShapeRenderer,
        font: BitmapFont,
        layout: GlyphLayout,
        leftX: Float,
        bottomY: Float,
        worldW: Float,
        worldH: Float,
        modalBottomY: Float = bottomY,
        modalWorldH: Float = worldH,
    ) {
        val cx = leftX + worldW * 0.5f
        val ownedMask = computeOwnedOrdnanceMask()
        modalLayout.recompute(leftX, modalBottomY, worldW, modalWorldH, activeTab, ownedMask)

        val cardRect = modalLayout.card
        val tabRects = modalLayout.tabRects
        val rowRects = modalLayout.rowRects
        val rowActionRects = modalLayout.rowActionRects
        val rowSellRects = modalLayout.rowSellRects
        val launchRect = modalLayout.launchRect
        val menuRect = modalLayout.menuRect

        GameUiPrimitives.drawModalBackdropAndCard(
            shapes = shapes,
            leftX = leftX,
            bottomY = bottomY,
            worldW = worldW,
            worldH = worldH,
            card = cardRect,
            accentBorder = GameUiPalette.ACCENT_WARN,
        )

        val rowCount = when (activeTab) {
            HangarTab.ALWAYS_ON -> AlwaysWeaponId.entries.size
            HangarTab.ORDNANCE -> SelectableWeaponId.entries.size
            HangarTab.DEFENSE -> DefenseItemId.entries.size
        }

        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)

        // Tabs (stacked icon over label)
        for (i in HangarTab.entries.indices) {
            val tab = HangarTab.entries[i]
            val selected = tab == activeTab
            val tr = tabRects[i]
            val bg = if (selected) GameUiPalette.ACCENT_PRIMARY else GameUiPalette.SURFACE_ELEVATED
            val iconPrimary = if (selected) GameUiPalette.BG_CANVAS else GameUiPalette.TEXT_PRIMARY
            val iconAccent = if (selected) GameUiPalette.SURFACE_ELEVATED else GameUiPalette.ACCENT_PRIMARY
            GameUiPrimitives.drawButtonFilled(shapes, tr, bg, 10f)
            val iconCy = tr.centerY + TAB_ICON_OFFSET_Y
            when (tab) {
                HangarTab.ALWAYS_ON -> SkyTalonUiIcons.drawTwinCannonIcon(shapes, tr.centerX, iconCy, iconPrimary, iconAccent, scale = 0.78f)
                HangarTab.ORDNANCE -> SkyTalonUiIcons.drawRocketIcon(shapes, tr.centerX, iconCy, iconPrimary, iconAccent, scale = 0.78f)
                HangarTab.DEFENSE -> SkyTalonUiIcons.drawShieldIcon(shapes, tr.centerX, iconCy, iconPrimary, bg, scale = 0.80f)
            }
        }

        // Item rows
        val p = engine.player
        for (i in 0 until rowCount) {
            val row = rowRects[i]
            GameUiPrimitives.drawRoundedRectFilled(
                shapes,
                row.x,
                row.y,
                row.w,
                row.h,
                12f,
                GameUiPalette.SURFACE_ELEVATED,
            )
            val actRect = rowActionRects[i]
            val actIconCy = actRect.centerY + ACTION_ICON_OFFSET_Y
            when (activeTab) {
                HangarTab.ALWAYS_ON -> {
                    val item = AlwaysWeaponId.entries[i]
                    val tier = p.alwaysTiers[item] ?: 0
                    val nextCost = HangarShop.nextAlwaysWeaponCost(item, tier)
                    val affordable = nextCost != null && engine.credits >= nextCost
                    val actBg = if (affordable) GameUiPalette.ACCENT_PRIMARY else GameUiPalette.BORDER_SUBTLE
                    val actFg = if (affordable) GameUiPalette.BG_CANVAS else GameUiPalette.TEXT_SECONDARY
                    GameUiPrimitives.drawButtonFilled(shapes, actRect, actBg, 10f)
                    if (nextCost == null) {
                        SkyTalonUiIcons.drawCheckIcon(shapes, actRect.centerX, actIconCy, GameUiPalette.ACCENT_SUCCESS, scale = 0.72f)
                    } else {
                        SkyTalonUiIcons.drawCoinIcon(shapes, actRect.centerX, actIconCy, actFg, actBg, scale = 0.74f)
                    }
                }
                HangarTab.ORDNANCE -> {
                    val w = SelectableWeaponId.entries[i]
                    val owned = w in p.unlockedSelectable
                    if (owned) {
                        val active = p.activeSelectableWeapon == w
                        val actBg = if (active) GameUiPalette.ACCENT_SUCCESS else GameUiPalette.ACCENT_PRIMARY
                        GameUiPrimitives.drawButtonFilled(shapes, actRect, actBg, 10f)
                        if (active) {
                            SkyTalonUiIcons.drawCheckIcon(shapes, actRect.centerX, actIconCy, GameUiPalette.BG_CANVAS, scale = 0.72f)
                        } else {
                            SkyTalonUiIcons.drawSwapArrowsIcon(shapes, actRect.centerX, actIconCy, GameUiPalette.BG_CANVAS, scale = 0.70f)
                        }
                        val sellRect = rowSellRects[i]
                        val confirming = pendingSellConfirm == w
                        val sellBg = if (confirming) GameUiPalette.ACCENT_DANGER else GameUiPalette.BORDER_SUBTLE
                        val sellFg = if (confirming) GameUiPalette.BG_CANVAS else GameUiPalette.TEXT_PRIMARY
                        GameUiPrimitives.drawButtonFilled(shapes, sellRect, sellBg, 10f)
                        SkyTalonUiIcons.drawTrashRefundIcon(shapes, sellRect.centerX, sellRect.centerY + ACTION_ICON_OFFSET_Y, sellFg, sellBg, scale = 0.74f)
                    } else {
                        val canBuy = engine.credits >= w.cost
                        val actBg = if (canBuy) GameUiPalette.ACCENT_WARN else GameUiPalette.BORDER_SUBTLE
                        val actFg = if (canBuy) GameUiPalette.BG_CANVAS else GameUiPalette.TEXT_SECONDARY
                        GameUiPrimitives.drawButtonFilled(shapes, actRect, actBg, 10f)
                        SkyTalonUiIcons.drawCoinIcon(shapes, actRect.centerX, actIconCy, actFg, actBg, scale = 0.74f)
                    }
                }
                HangarTab.DEFENSE -> {
                    val affordable = isRowAffordable(i)
                    val actBg = if (affordable) GameUiPalette.ACCENT_PRIMARY else GameUiPalette.BORDER_SUBTLE
                    val actFg = if (affordable) GameUiPalette.BG_CANVAS else GameUiPalette.TEXT_SECONDARY
                    GameUiPrimitives.drawButtonFilled(shapes, actRect, actBg, 10f)
                    SkyTalonUiIcons.drawCoinIcon(shapes, actRect.centerX, actIconCy, actFg, actBg, scale = 0.74f)
                }
            }
        }

        // Bottom CTAs
        GameUiPrimitives.drawButtonFilled(shapes, launchRect, GameUiPalette.ACCENT_SUCCESS, 12f)
        GameUiPrimitives.drawButtonFilled(shapes, menuRect, GameUiPalette.SURFACE_ELEVATED, 12f)
        font.data.setScale(SkyTalonTypography.SECONDARY_BUTTON)
        layout.setText(font, "SAVE & MAIN MENU")
        val menuStartX = menuRect.centerX - (SkyTalonTypography.BUTTON_ICON_W + SkyTalonTypography.BUTTON_ICON_GAP + layout.width) * 0.5f
        SkyTalonUiIcons.drawHomeIcon(
            shapes,
            menuStartX + SkyTalonTypography.BUTTON_ICON_W * 0.5f,
            menuRect.centerY,
            GameUiPalette.TEXT_PRIMARY,
            GameUiPalette.SURFACE_ELEVATED,
            scale = 0.92f,
        )
        shapes.end()

        // Text layer
        batch.begin()
        GameUiPrimitives.drawCenteredText(
            batch, font, layout,
            "MERCENARY HANGAR",
            cx, modalLayout.titleCenterY, SkyTalonTypography.MODAL_TITLE, GameUiPalette.ACCENT_WARN,
        )
        GameUiPrimitives.drawLeftText(
            batch, font, layout,
            "CR: ${engine.credits}",
            modalLayout.headerLeftX, modalLayout.headerStatsCenterY, SkyTalonTypography.HANGAR_CREDITS, GameUiPalette.ACCENT_SUCCESS,
        )
        GameUiPrimitives.drawRightText(
            batch, font, layout,
            "HP ${p.armor.toInt()}/${p.maxArmor.toInt()}  SHD ${p.phaseShields}  BMB ${p.bombs}  WNG ${p.wingmen}",
            modalLayout.headerRightX, modalLayout.headerStatsCenterY, SkyTalonTypography.HANGAR_STATS, GameUiPalette.TEXT_SECONDARY,
        )

        for (i in HangarTab.entries.indices) {
            val selected = HangarTab.entries[i] == activeTab
            GameUiPrimitives.drawCenteredText(
                batch, font, layout,
                HangarTab.entries[i].label,
                tabRects[i].centerX, tabRects[i].centerY + TAB_LABEL_OFFSET_Y, SkyTalonTypography.HANGAR_TAB,
                if (selected) GameUiPalette.BG_CANVAS else GameUiPalette.TEXT_PRIMARY,
            )
        }

        val textX = modalLayout.rowTextX
        for (i in 0 until rowCount) {
            val ry = rowRects[i].y
            val actLabelY = rowActionRects[i].centerY + ACTION_LABEL_OFFSET_Y
            when (activeTab) {
                HangarTab.ALWAYS_ON -> {
                    val item = AlwaysWeaponId.entries[i]
                    val tier = p.alwaysTiers[item] ?: 0
                    val nextCost = HangarShop.nextAlwaysWeaponCost(item, tier)
                    GameUiPrimitives.drawLeftText(
                        batch, font, layout,
                        "${item.title} (${item.layer.name})",
                        textX, ry + HangarModalLayout.ROW_TITLE_Y_OFFSET, SkyTalonTypography.HANGAR_ROW_TITLE, GameUiPalette.TEXT_PRIMARY,
                    )
                    GameUiPrimitives.drawLeftText(
                        batch, font, layout,
                        "TIER $tier / ${item.maxTier}",
                        textX, ry + HangarModalLayout.ROW_SUB_Y_OFFSET, SkyTalonTypography.HANGAR_ROW_SUB, GameUiPalette.ACCENT_PRIMARY,
                    )
                    GameUiPrimitives.drawCenteredText(
                        batch, font, layout,
                        if (nextCost == null) "MAX" else "$nextCost CR",
                        rowActionRects[i].centerX, actLabelY, SkyTalonTypography.HANGAR_ACTION,
                        if (nextCost != null && engine.credits >= nextCost) GameUiPalette.BG_CANVAS else GameUiPalette.TEXT_SECONDARY,
                    )
                }
                HangarTab.ORDNANCE -> {
                    val w = SelectableWeaponId.entries[i]
                    val owned = w in p.unlockedSelectable
                    val active = p.activeSelectableWeapon == w
                    GameUiPrimitives.drawLeftText(
                        batch, font, layout,
                        w.shortCode + " (" + w.layer.name + ")",
                        textX, ry + HangarModalLayout.ROW_TITLE_Y_OFFSET, SkyTalonTypography.HANGAR_ROW_TITLE, GameUiPalette.TEXT_PRIMARY,
                    )
                    GameUiPrimitives.drawLeftText(
                        batch, font, layout,
                        if (owned) "SELL +${HangarShop.sellBackRefund(w)} CR" else "COST ${w.cost} CR",
                        textX, ry + HangarModalLayout.ROW_SUB_Y_OFFSET, SkyTalonTypography.HANGAR_ROW_SUB, GameUiPalette.TEXT_SECONDARY,
                    )
                    if (owned) {
                        GameUiPrimitives.drawCenteredText(
                            batch, font, layout,
                            if (active) "ON" else "EQUIP",
                            rowActionRects[i].centerX, actLabelY, SkyTalonTypography.HANGAR_ACTION,
                            GameUiPalette.BG_CANVAS,
                        )
                        GameUiPrimitives.drawCenteredText(
                            batch, font, layout,
                            if (pendingSellConfirm == w) "SURE?" else "SELL",
                            rowSellRects[i].centerX, rowSellRects[i].centerY + ACTION_LABEL_OFFSET_Y, SkyTalonTypography.HANGAR_ACTION,
                            if (pendingSellConfirm == w) GameUiPalette.BG_CANVAS else GameUiPalette.TEXT_PRIMARY,
                        )
                    } else {
                        GameUiPrimitives.drawCenteredText(
                            batch, font, layout,
                            "BUY ${w.cost}",
                            rowActionRects[i].centerX, actLabelY, SkyTalonTypography.HANGAR_ACTION,
                            if (engine.credits >= w.cost) GameUiPalette.BG_CANVAS else GameUiPalette.TEXT_SECONDARY,
                        )
                    }
                }
                HangarTab.DEFENSE -> {
                    val item = DefenseItemId.entries[i]
                    val sub = when (item) {
                        DefenseItemId.HULL_REPAIR -> "ARMOR ${p.armor.toInt()}/${p.maxArmor.toInt()}"
                        DefenseItemId.PHASE_SHIELD -> "OWNED ${p.phaseShields}/${SkyTalonConstants.MAX_PHASE_SHIELDS}"
                        DefenseItemId.CBU_MEGABOMB -> "OWNED ${p.bombs}/${SkyTalonConstants.MAX_MEGABOMBS}"
                        DefenseItemId.FLANK_WINGMAN -> "OWNED ${p.wingmen}/${SkyTalonConstants.MAX_WINGMEN}"
                        DefenseItemId.ROLL_THRUSTER_COOLER -> "OWNED ${p.rollCoolers}/${SkyTalonConstants.MAX_ROLL_COOLERS}"
                    }
                    GameUiPrimitives.drawLeftText(
                        batch, font, layout,
                        item.title,
                        textX, ry + HangarModalLayout.ROW_TITLE_Y_OFFSET, SkyTalonTypography.HANGAR_ROW_TITLE, GameUiPalette.TEXT_PRIMARY,
                    )
                    GameUiPrimitives.drawLeftText(
                        batch, font, layout,
                        sub,
                        textX, ry + HangarModalLayout.ROW_SUB_Y_OFFSET, SkyTalonTypography.HANGAR_ROW_SUB, GameUiPalette.TEXT_SECONDARY,
                    )
                    GameUiPrimitives.drawCenteredText(
                        batch, font, layout,
                        "${item.cost} CR",
                        rowActionRects[i].centerX, actLabelY, SkyTalonTypography.HANGAR_ACTION,
                        if (isRowAffordable(i)) GameUiPalette.BG_CANVAS else GameUiPalette.TEXT_SECONDARY,
                    )
                }
            }
        }

        GameUiPrimitives.drawCenteredText(
            batch, font, layout,
            statusMessage,
            cx, modalLayout.statusCenterY, SkyTalonTypography.HANGAR_STATUS, GameUiPalette.ACCENT_WARN,
        )

        GameUiPrimitives.drawCenteredText(
            batch, font, layout,
            "LAUNCH SORTIE S${engine.currentSector}-M${engine.currentMission}",
            launchRect.centerX, launchRect.centerY, SkyTalonTypography.PRIMARY_BUTTON, GameUiPalette.BG_CANVAS,
        )
        GameUiPrimitives.drawLeftText(
            batch, font, layout,
            "SAVE & MAIN MENU",
            menuStartX + SkyTalonTypography.BUTTON_ICON_W + SkyTalonTypography.BUTTON_ICON_GAP,
            menuRect.centerY, SkyTalonTypography.SECONDARY_BUTTON, GameUiPalette.TEXT_PRIMARY,
        )
        batch.end()
    }

    fun handleTap(wx: Float, wy: Float): Boolean {
        for (i in HangarTab.entries.indices) {
            if (modalLayout.tabRects[i].contains(wx, wy)) {
                onPlayClickSfx()
                activeTab = HangarTab.entries[i]
                pendingSellConfirm = null
                return true
            }
        }

        val rowCount = when (activeTab) {
            HangarTab.ALWAYS_ON -> AlwaysWeaponId.entries.size
            HangarTab.ORDNANCE -> SelectableWeaponId.entries.size
            HangarTab.DEFENSE -> DefenseItemId.entries.size
        }

        for (i in 0 until rowCount) {
            if (activeTab == HangarTab.ORDNANCE && modalLayout.rowSellRects[i].w > 0f && modalLayout.rowSellRects[i].contains(wx, wy)) {
                onPlayClickSfx()
                val w = SelectableWeaponId.entries[i]
                if (pendingSellConfirm == w) {
                    val res = engine.shopSellSelectable(w)
                    pendingSellConfirm = null
                    applyResult(res)
                } else {
                    pendingSellConfirm = w
                    statusMessage = "TAP SELL AGAIN FOR +${HangarShop.sellBackRefund(w)} CR"
                }
                return true
            }
            if (modalLayout.rowActionRects[i].contains(wx, wy)) {
                onPlayClickSfx()
                pendingSellConfirm = null
                val res = when (activeTab) {
                    HangarTab.ALWAYS_ON -> engine.shopBuyAlways(AlwaysWeaponId.entries[i])
                    HangarTab.ORDNANCE -> engine.shopBuyOrEquipSelectable(SelectableWeaponId.entries[i])
                    HangarTab.DEFENSE -> engine.shopBuyDefense(DefenseItemId.entries[i])
                }
                applyResult(res)
                return true
            }
        }

        if (modalLayout.launchRect.contains(wx, wy)) {
            onPlayClickSfx()
            pendingSellConfirm = null
            engine.startMissionSortie()
            onSaveState()
            return true
        }

        if (modalLayout.menuRect.contains(wx, wy)) {
            onPlayClickSfx()
            pendingSellConfirm = null
            onSaveState()
            engine.returnToMenu()
            return true
        }
        return false
    }

    private fun applyResult(res: ShopActionResult) {
        statusMessage = when (res) {
            is ShopActionResult.Success -> {
                onSaveState()
                res.message
            }
            is ShopActionResult.Rejected -> res.reason
        }
    }

    private fun isRowAffordable(index: Int): Boolean {
        val p = engine.player
        return when (activeTab) {
            HangarTab.ALWAYS_ON -> {
                val id = AlwaysWeaponId.entries[index]
                val cost = HangarShop.nextAlwaysWeaponCost(id, p.alwaysTiers[id] ?: 0)
                cost != null && engine.credits >= cost
            }
            HangarTab.ORDNANCE -> {
                val w = SelectableWeaponId.entries[index]
                (w in p.unlockedSelectable) || engine.credits >= w.cost
            }
            HangarTab.DEFENSE -> {
                val item = DefenseItemId.entries[index]
                if (engine.credits < item.cost) return false
                when (item) {
                    DefenseItemId.HULL_REPAIR -> p.armor < p.maxArmor
                    DefenseItemId.PHASE_SHIELD -> p.phaseShields < SkyTalonConstants.MAX_PHASE_SHIELDS
                    DefenseItemId.CBU_MEGABOMB -> p.bombs < SkyTalonConstants.MAX_MEGABOMBS
                    DefenseItemId.FLANK_WINGMAN -> p.wingmen < SkyTalonConstants.MAX_WINGMEN
                    DefenseItemId.ROLL_THRUSTER_COOLER -> p.rollCoolers < SkyTalonConstants.MAX_ROLL_COOLERS
                }
            }
        }
    }

    companion object {
        const val TAB_ICON_OFFSET_Y = 13f
        const val TAB_LABEL_OFFSET_Y = -13f
        const val ACTION_ICON_OFFSET_Y = 12f
        const val ACTION_LABEL_OFFSET_Y = -12f
    }
}
