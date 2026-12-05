package com.happypuppy.skytalon1945.sim

/**
 * Mercenary Hangar Shop economy for Campaign Mode.
 * Supports Always-Equipped tiers, Selectable Heavy Ordnance (with 60% sell-back),
 * and Defense/Ordnance supplies.
 * Pure Kotlin (zero android.* / com.badlogic.gdx.* imports).
 */
enum class HangarTab(val label: String) {
    ALWAYS_ON("ALWAYS-ON"),
    ORDNANCE("ORDNANCE"),
    DEFENSE("DEFENSE"),
}

enum class DefenseItemId(
    val title: String,
    val description: String,
    val cost: Int,
) {
    HULL_REPAIR("HULL REPAIR (+35 HP)", "Restores 35 Armor up to aircraft max", 600),
    PHASE_SHIELD("PHASE SHIELD CHARGE", "Absorbs 1 hit + 0.9s i-frames (max 5)", 1400),
    CBU_MEGABOMB("CBU MEGABOMB", "Clears bullets & hits all layers (max 5)", 1200),
    FLANK_WINGMAN("FLANK WINGMAN DRONE", "+35% Super power & lethal rescue (max 2)", 1600),
    ROLL_THRUSTER_COOLER("ROLL THRUSTER COOLER", "Cuts Loop Roll cooldown by -0.75s (max 2)", 2000),
}

sealed interface ShopActionResult {
    data class Success(val message: String) : ShopActionResult
    data class Rejected(val reason: String) : ShopActionResult
}

object HangarShop {
    const val SELL_BACK_PERCENT = 60
    const val HULL_REPAIR_AMOUNT = 35f

    private val autocannonTierCosts = intArrayOf(0, 1200, 2800, 5200)
    private val microMissileTierCosts = intArrayOf(1800, 3400, 5600)
    private val plasmaTierCosts = intArrayOf(2400, 4200, 6800)

    fun nextAlwaysWeaponCost(id: AlwaysWeaponId, currentTier: Int): Int? {
        if (currentTier >= id.maxTier) return null
        return when (id) {
            AlwaysWeaponId.TWIN_AUTOCANNON -> autocannonTierCosts.getOrNull(currentTier)
            AlwaysWeaponId.WING_MICRO_MISSILES -> microMissileTierCosts.getOrNull(currentTier)
            AlwaysWeaponId.DUAL_PLASMA_BOLTS -> plasmaTierCosts.getOrNull(currentTier)
        }
    }

    fun sellBackRefund(weapon: SelectableWeaponId): Int =
        (weapon.cost * SELL_BACK_PERCENT) / 100

    fun buyAlwaysWeapon(
        player: PlayerState,
        credits: Int,
        id: AlwaysWeaponId,
    ): Pair<Int, ShopActionResult> {
        val current = player.alwaysTiers[id] ?: 0
        val cost = nextAlwaysWeaponCost(id, current)
            ?: return credits to ShopActionResult.Rejected("MAX TIER")
        if (credits < cost) {
            return credits to ShopActionResult.Rejected("NEED $cost CR")
        }
        player.alwaysTiers[id] = current + 1
        return (credits - cost) to ShopActionResult.Success("${id.title} T${current + 1}")
    }

    fun buyOrEquipSelectable(
        player: PlayerState,
        credits: Int,
        weapon: SelectableWeaponId,
    ): Pair<Int, ShopActionResult> {
        if (weapon in player.unlockedSelectable) {
            player.activeSelectableWeapon = weapon
            return credits to ShopActionResult.Success("EQUIPPED ${weapon.shortCode}")
        }
        if (credits < weapon.cost) {
            return credits to ShopActionResult.Rejected("NEED ${weapon.cost} CR")
        }
        player.unlockedSelectable.add(weapon)
        player.activeSelectableWeapon = weapon
        return (credits - weapon.cost) to ShopActionResult.Success("BOUGHT ${weapon.shortCode}")
    }

    fun sellSelectable(
        player: PlayerState,
        credits: Int,
        weapon: SelectableWeaponId,
    ): Pair<Int, ShopActionResult> {
        if (weapon !in player.unlockedSelectable) {
            return credits to ShopActionResult.Rejected("NOT OWNED")
        }
        player.unlockedSelectable.remove(weapon)
        if (player.activeSelectableWeapon == weapon) {
            player.activeSelectableWeapon = player.unlockedSelectable.firstOrNull()
        }
        val refund = sellBackRefund(weapon)
        return (credits + refund) to ShopActionResult.Success("SOLD +$refund CR")
    }

    fun buyDefenseItem(
        player: PlayerState,
        credits: Int,
        item: DefenseItemId,
    ): Pair<Int, ShopActionResult> {
        if (credits < item.cost) {
            return credits to ShopActionResult.Rejected("NEED ${item.cost} CR")
        }
        return when (item) {
            DefenseItemId.HULL_REPAIR -> {
                if (player.armor >= player.maxArmor) {
                    credits to ShopActionResult.Rejected("ARMOR FULL")
                } else {
                    player.armor = (player.armor + HULL_REPAIR_AMOUNT).coerceAtMost(player.maxArmor)
                    (credits - item.cost) to ShopActionResult.Success("ARMOR +35")
                }
            }
            DefenseItemId.PHASE_SHIELD -> {
                if (player.phaseShields >= SkyTalonConstants.MAX_PHASE_SHIELDS) {
                    credits to ShopActionResult.Rejected("SHIELDS MAX (5)")
                } else {
                    player.phaseShields += 1
                    (credits - item.cost) to ShopActionResult.Success("SHIELD ${player.phaseShields}/5")
                }
            }
            DefenseItemId.CBU_MEGABOMB -> {
                if (player.bombs >= SkyTalonConstants.MAX_MEGABOMBS) {
                    credits to ShopActionResult.Rejected("BOMBS MAX (5)")
                } else {
                    player.bombs += 1
                    (credits - item.cost) to ShopActionResult.Success("BOMBS ${player.bombs}/5")
                }
            }
            DefenseItemId.FLANK_WINGMAN -> {
                if (player.wingmen >= SkyTalonConstants.MAX_WINGMEN) {
                    credits to ShopActionResult.Rejected("WINGMEN MAX (2)")
                } else {
                    player.wingmen += 1
                    (credits - item.cost) to ShopActionResult.Success("WINGMEN ${player.wingmen}/2")
                }
            }
            DefenseItemId.ROLL_THRUSTER_COOLER -> {
                if (player.rollCoolers >= SkyTalonConstants.MAX_ROLL_COOLERS) {
                    credits to ShopActionResult.Rejected("COOLERS MAX (2)")
                } else {
                    player.rollCoolers += 1
                    (credits - item.cost) to ShopActionResult.Success("ROLL CD -0.75S")
                }
            }
        }
    }
}
