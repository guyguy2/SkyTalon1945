package com.happypuppy.skytalon1945.ui

import com.badlogic.gdx.graphics.g2d.BitmapFont
import com.badlogic.gdx.graphics.g2d.GlyphLayout
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import com.happypuppy.skytalon1945.sim.AlwaysWeaponId
import com.happypuppy.skytalon1945.sim.DefenseItemId
import com.happypuppy.skytalon1945.sim.HangarShop
import com.happypuppy.skytalon1945.sim.HangarTab
import com.happypuppy.skytalon1945.sim.SelectableWeaponId
import com.happypuppy.skytalon1945.sim.ShopActionResult
import com.happypuppy.skytalon1945.sim.SkyTalonConstants
import com.happypuppy.skytalon1945.sim.SkyTalonEngine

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

    private val cardRect = HitRect()
    private val tabRects = Array(3) { HitRect() }
    private val rowActionRects = Array(5) { HitRect() }
    private val rowSellRects = Array(5) { HitRect() }
    private val launchRect = HitRect()
    private val menuRect = HitRect()

    fun resetBanner() {
        statusMessage = "GEAR UP FOR NEXT SORTIE"
        pendingSellConfirm = null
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
    ) {
        val cx = leftX + worldW * 0.5f
        val cy = bottomY + worldH * 0.5f
        val cardW = 420f
        val cardH = 740f
        cardRect.set(cx - cardW * 0.5f, cy - cardH * 0.5f, cardW, cardH)

        GameUiPrimitives.drawModalBackdropAndCard(
            shapes = shapes,
            leftX = leftX,
            bottomY = bottomY,
            worldW = worldW,
            worldH = worldH,
            card = cardRect,
            accentBorder = GameUiPalette.ACCENT_WARN,
        )

        val tabW = (cardW - 48f - 16f) / 3f
        val tabY = cardRect.y + cardH - 134f
        for (i in HangarTab.entries.indices) {
            tabRects[i].set(cardRect.x + 24f + i * (tabW + 8f), tabY, tabW, 48f)
        }

        val listTop = tabY - 14f
        val rowCount = when (activeTab) {
            HangarTab.ALWAYS_ON -> AlwaysWeaponId.entries.size
            HangarTab.ORDNANCE -> SelectableWeaponId.entries.size
            HangarTab.DEFENSE -> DefenseItemId.entries.size
        }
        val rowH = 82f
        val rowGap = 10f

        launchRect.set(cardRect.x + 24f, cardRect.y + 78f, cardW - 48f, 54f)
        menuRect.set(cardRect.x + 24f, cardRect.y + 18f, cardW - 48f, 48f)

        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)

        // Tabs
        for (i in HangarTab.entries.indices) {
            val selected = HangarTab.entries[i] == activeTab
            val bg = if (selected) GameUiPalette.ACCENT_PRIMARY else GameUiPalette.SURFACE_ELEVATED
            GameUiPrimitives.drawButtonFilled(shapes, tabRects[i], bg, 10f)
        }

        // Item rows
        for (i in 0 until rowCount) {
            val ry = listTop - (i + 1) * rowH - i * rowGap
            GameUiPrimitives.drawRoundedRectFilled(
                shapes,
                cardRect.x + 24f,
                ry,
                cardW - 48f,
                rowH,
                12f,
                GameUiPalette.SURFACE_ELEVATED,
            )
            if (activeTab == HangarTab.ORDNANCE) {
                val w = SelectableWeaponId.entries[i]
                val owned = w in engine.player.unlockedSelectable
                if (owned) {
                    rowActionRects[i].set(cardRect.x + cardW - 196f, ry + 16f, 82f, 50f)
                    rowSellRects[i].set(cardRect.x + cardW - 108f, ry + 16f, 74f, 50f)
                    val active = engine.player.activeSelectableWeapon == w
                    GameUiPrimitives.drawButtonFilled(
                        shapes,
                        rowActionRects[i],
                        if (active) GameUiPalette.ACCENT_SUCCESS else GameUiPalette.ACCENT_PRIMARY,
                        10f,
                    )
                    GameUiPrimitives.drawButtonFilled(
                        shapes,
                        rowSellRects[i],
                        if (pendingSellConfirm == w) GameUiPalette.ACCENT_DANGER else GameUiPalette.BORDER_SUBTLE,
                        10f,
                    )
                } else {
                    rowActionRects[i].set(cardRect.x + cardW - 144f, ry + 16f, 110f, 50f)
                    rowSellRects[i].set(0f, 0f, 0f, 0f)
                    val canBuy = engine.credits >= w.cost
                    GameUiPrimitives.drawButtonFilled(
                        shapes,
                        rowActionRects[i],
                        if (canBuy) GameUiPalette.ACCENT_WARN else GameUiPalette.BORDER_SUBTLE,
                        10f,
                    )
                }
            } else {
                rowActionRects[i].set(cardRect.x + cardW - 144f, ry + 16f, 110f, 50f)
                rowSellRects[i].set(0f, 0f, 0f, 0f)
                val affordable = isRowAffordable(i)
                GameUiPrimitives.drawButtonFilled(
                    shapes,
                    rowActionRects[i],
                    if (affordable) GameUiPalette.ACCENT_PRIMARY else GameUiPalette.BORDER_SUBTLE,
                    10f,
                )
            }
        }

        // Bottom CTAs
        GameUiPrimitives.drawButtonFilled(shapes, launchRect, GameUiPalette.ACCENT_SUCCESS, 12f)
        GameUiPrimitives.drawButtonFilled(shapes, menuRect, GameUiPalette.SURFACE_ELEVATED, 12f)
        shapes.end()

        // Text layer
        batch.begin()
        GameUiPrimitives.drawCenteredText(
            batch, font, layout,
            "MERCENARY HANGAR",
            cx, cardRect.y + cardH - 34f, 0.72f, GameUiPalette.ACCENT_WARN,
        )
        val p = engine.player
        GameUiPrimitives.drawLeftText(
            batch, font, layout,
            "CR: ${engine.credits}",
            cardRect.x + 24f, cardRect.y + cardH - 64f, 0.56f, GameUiPalette.ACCENT_SUCCESS,
        )
        GameUiPrimitives.drawRightText(
            batch, font, layout,
            "HP ${p.armor.toInt()}/${p.maxArmor.toInt()}  SHD ${p.phaseShields}  BMB ${p.bombs}  WNG ${p.wingmen}",
            cardRect.x + cardW - 24f, cardRect.y + cardH - 64f, 0.42f, GameUiPalette.TEXT_SECONDARY,
        )

        for (i in HangarTab.entries.indices) {
            val selected = HangarTab.entries[i] == activeTab
            GameUiPrimitives.drawCenteredText(
                batch, font, layout,
                HangarTab.entries[i].label,
                tabRects[i].centerX, tabRects[i].centerY, 0.44f,
                if (selected) GameUiPalette.BG_CANVAS else GameUiPalette.TEXT_PRIMARY,
            )
        }

        for (i in 0 until rowCount) {
            val ry = listTop - (i + 1) * rowH - i * rowGap
            val textX = cardRect.x + 34f
            when (activeTab) {
                HangarTab.ALWAYS_ON -> {
                    val item = AlwaysWeaponId.entries[i]
                    val tier = p.alwaysTiers[item] ?: 0
                    val nextCost = HangarShop.nextAlwaysWeaponCost(item, tier)
                    GameUiPrimitives.drawLeftText(
                        batch, font, layout,
                        "${item.title} (${item.layer.name})",
                        textX, ry + 56f, 0.42f, GameUiPalette.TEXT_PRIMARY,
                    )
                    GameUiPrimitives.drawLeftText(
                        batch, font, layout,
                        "TIER $tier / ${item.maxTier}",
                        textX, ry + 26f, 0.42f, GameUiPalette.ACCENT_PRIMARY,
                    )
                    GameUiPrimitives.drawCenteredText(
                        batch, font, layout,
                        if (nextCost == null) "MAX" else "$nextCost CR",
                        rowActionRects[i].centerX, rowActionRects[i].centerY, 0.42f,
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
                        textX, ry + 56f, 0.44f, GameUiPalette.TEXT_PRIMARY,
                    )
                    GameUiPrimitives.drawLeftText(
                        batch, font, layout,
                        if (owned) "SELL +${HangarShop.sellBackRefund(w)} CR" else "COST ${w.cost} CR",
                        textX, ry + 26f, 0.39f, GameUiPalette.TEXT_SECONDARY,
                    )
                    if (owned) {
                        GameUiPrimitives.drawCenteredText(
                            batch, font, layout,
                            if (active) "ON" else "EQUIP",
                            rowActionRects[i].centerX, rowActionRects[i].centerY, 0.40f,
                            GameUiPalette.BG_CANVAS,
                        )
                        GameUiPrimitives.drawCenteredText(
                            batch, font, layout,
                            if (pendingSellConfirm == w) "SURE?" else "SELL",
                            rowSellRects[i].centerX, rowSellRects[i].centerY, 0.38f,
                            GameUiPalette.TEXT_PRIMARY,
                        )
                    } else {
                        GameUiPrimitives.drawCenteredText(
                            batch, font, layout,
                            "BUY ${w.cost}",
                            rowActionRects[i].centerX, rowActionRects[i].centerY, 0.40f,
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
                        textX, ry + 56f, 0.41f, GameUiPalette.TEXT_PRIMARY,
                    )
                    GameUiPrimitives.drawLeftText(
                        batch, font, layout,
                        sub,
                        textX, ry + 26f, 0.39f, GameUiPalette.TEXT_SECONDARY,
                    )
                    GameUiPrimitives.drawCenteredText(
                        batch, font, layout,
                        "${item.cost} CR",
                        rowActionRects[i].centerX, rowActionRects[i].centerY, 0.42f,
                        if (isRowAffordable(i)) GameUiPalette.BG_CANVAS else GameUiPalette.TEXT_SECONDARY,
                    )
                }
            }
        }

        GameUiPrimitives.drawCenteredText(
            batch, font, layout,
            statusMessage,
            cx, launchRect.y + launchRect.h + 18f, 0.42f, GameUiPalette.ACCENT_WARN,
        )

        val nextMissionNum = if (engine.currentMission < 12 && engine.lastDebrief.mission == engine.currentMission) {
            engine.currentMission + 1
        } else {
            engine.currentMission
        }
        val nextSec = ((nextMissionNum - 1) / 4) + 1
        GameUiPrimitives.drawCenteredText(
            batch, font, layout,
            "LAUNCH SORTIE S$nextSec-M$nextMissionNum",
            launchRect.centerX, launchRect.centerY, 0.54f, GameUiPalette.BG_CANVAS,
        )
        GameUiPrimitives.drawCenteredText(
            batch, font, layout,
            "SAVE & MAIN MENU",
            menuRect.centerX, menuRect.centerY, 0.46f, GameUiPalette.TEXT_PRIMARY,
        )
        batch.end()
    }

    fun handleTap(wx: Float, wy: Float): Boolean {
        for (i in HangarTab.entries.indices) {
            if (tabRects[i].contains(wx, wy)) {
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
            if (activeTab == HangarTab.ORDNANCE && rowSellRects[i].w > 0f && rowSellRects[i].contains(wx, wy)) {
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
            if (rowActionRects[i].contains(wx, wy)) {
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

        if (launchRect.contains(wx, wy)) {
            onPlayClickSfx()
            pendingSellConfirm = null
            if (engine.lastDebrief.mission == engine.currentMission) {
                engine.launchNextMissionFromShopOrDebrief()
            } else {
                engine.startMissionSortie()
            }
            onSaveState()
            return true
        }

        if (menuRect.contains(wx, wy)) {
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
}
