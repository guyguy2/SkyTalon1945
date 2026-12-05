package com.happypuppy.skytalon1945.sim

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HangarShopEconomyTest {

    @Test
    fun alwaysEquippedWeaponsUpgradeToMaxTierAndRejectBeyondCap() {
        val player = PlayerState()
        var credits = 50_000

        // Twin Autocannon starts at Tier 1 -> 2 (1200) -> 3 (2800) -> 4 (5200)
        for (expectedTier in 2..4) {
            val (nextCr, res) = HangarShop.buyAlwaysWeapon(player, credits, AlwaysWeaponId.TWIN_AUTOCANNON)
            assertTrue(res is ShopActionResult.Success)
            credits = nextCr
            assertEquals(expectedTier, player.alwaysTiers[AlwaysWeaponId.TWIN_AUTOCANNON])
        }
        val (sameCr, capped) = HangarShop.buyAlwaysWeapon(player, credits, AlwaysWeaponId.TWIN_AUTOCANNON)
        assertTrue(capped is ShopActionResult.Rejected)
        assertEquals(credits, sameCr)
    }

    @Test
    fun selectableWeaponPurchaseAndSixtyPercentSellBackRefund() {
        val player = PlayerState()
        val startCr = 5000

        val (afterBuy, buyRes) = HangarShop.buyOrEquipSelectable(player, startCr, SelectableWeaponId.GROUND_ROCKETS)
        assertTrue(buyRes is ShopActionResult.Success)
        assertEquals(3500, afterBuy)
        assertEquals(SelectableWeaponId.GROUND_ROCKETS, player.activeSelectableWeapon)
        assertTrue(SelectableWeaponId.GROUND_ROCKETS in player.unlockedSelectable)

        val (afterSell, sellRes) = HangarShop.sellSelectable(player, afterBuy, SelectableWeaponId.GROUND_ROCKETS)
        assertTrue(sellRes is ShopActionResult.Success)
        assertEquals(3500 + 900, afterSell) // 60% of 1500 = 900
        assertFalse(SelectableWeaponId.GROUND_ROCKETS in player.unlockedSelectable)
        assertNull(player.activeSelectableWeapon)
    }

    @Test
    fun sellingActiveSelectableFallsBackToRemainingOwnedWeapon() {
        val player = PlayerState()
        var cr = 10_000
        cr = HangarShop.buyOrEquipSelectable(player, cr, SelectableWeaponId.GROUND_ROCKETS).first
        cr = HangarShop.buyOrEquipSelectable(player, cr, SelectableWeaponId.HOMING_AIR_MISSILES).first
        assertEquals(SelectableWeaponId.HOMING_AIR_MISSILES, player.activeSelectableWeapon)

        val (_, res) = HangarShop.sellSelectable(player, cr, SelectableWeaponId.HOMING_AIR_MISSILES)
        assertTrue(res is ShopActionResult.Success)
        assertEquals(SelectableWeaponId.GROUND_ROCKETS, player.activeSelectableWeapon)
    }

    @Test
    fun phaseShieldsMegabombsWingmenAndCoolersEnforceCaps() {
        val player = PlayerState(phaseShields = 4, bombs = 4, wingmen = 1, rollCoolers = 1)
        var cr = 20_000

        cr = HangarShop.buyDefenseItem(player, cr, DefenseItemId.PHASE_SHIELD).first
        assertEquals(5, player.phaseShields)
        assertTrue(HangarShop.buyDefenseItem(player, cr, DefenseItemId.PHASE_SHIELD).second is ShopActionResult.Rejected)

        cr = HangarShop.buyDefenseItem(player, cr, DefenseItemId.CBU_MEGABOMB).first
        assertEquals(5, player.bombs)
        assertTrue(HangarShop.buyDefenseItem(player, cr, DefenseItemId.CBU_MEGABOMB).second is ShopActionResult.Rejected)

        cr = HangarShop.buyDefenseItem(player, cr, DefenseItemId.FLANK_WINGMAN).first
        assertEquals(2, player.wingmen)
        assertTrue(HangarShop.buyDefenseItem(player, cr, DefenseItemId.FLANK_WINGMAN).second is ShopActionResult.Rejected)

        cr = HangarShop.buyDefenseItem(player, cr, DefenseItemId.ROLL_THRUSTER_COOLER).first
        assertEquals(2, player.rollCoolers)
        assertTrue(HangarShop.buyDefenseItem(player, cr, DefenseItemId.ROLL_THRUSTER_COOLER).second is ShopActionResult.Rejected)
    }

    @Test
    fun hullRepairRestoresUpToMaxArmorOnly() {
        val player = PlayerState(armor = 50f, maxArmor = 100f)
        val (cr1, res1) = HangarShop.buyDefenseItem(player, 2000, DefenseItemId.HULL_REPAIR)
        assertTrue(res1 is ShopActionResult.Success)
        assertEquals(85f, player.armor, 0.01f)
        assertEquals(1400, cr1)

        val (cr2, res2) = HangarShop.buyDefenseItem(player, cr1, DefenseItemId.HULL_REPAIR)
        assertTrue(res2 is ShopActionResult.Success)
        assertEquals(100f, player.armor, 0.01f)
        assertEquals(800, cr2)

        val (cr3, res3) = HangarShop.buyDefenseItem(player, cr2, DefenseItemId.HULL_REPAIR)
        assertTrue(res3 is ShopActionResult.Rejected)
        assertEquals(800, cr3)
    }

    @Test
    fun insufficientCreditsRejectsPurchaseWithoutMutatingState() {
        val player = PlayerState()
        val (cr, res) = HangarShop.buyOrEquipSelectable(player, 500, SelectableWeaponId.TWIN_RAIL_LASER)
        assertTrue(res is ShopActionResult.Rejected)
        assertEquals(500, cr)
        assertTrue(player.unlockedSelectable.isEmpty())
    }

    @Test
    fun rookieAndVeteranProtectHangarWeaponsWhileEliteCanDamageActiveSelectable() {
        val vetPlayer = PlayerState(
            armor = 40f,
            maxArmor = 100f,
            phaseShields = 0,
            powOverclock = 0,
            unlockedSelectable = linkedSetOf(SelectableWeaponId.GROUND_ROCKETS),
            activeSelectableWeapon = SelectableWeaponId.GROUND_ROCKETS,
        )
        CombatSystems.applyPlayerDamage(25f, vetPlayer, Difficulty.VETERAN, GameMode.CAMPAIGN, mutableListOf(), mutableListOf())
        assertTrue(SelectableWeaponId.GROUND_ROCKETS in vetPlayer.unlockedSelectable)

        val elitePlayer = PlayerState(
            armor = 40f,
            maxArmor = 100f,
            phaseShields = 0,
            powOverclock = 0,
            unlockedSelectable = linkedSetOf(SelectableWeaponId.GROUND_ROCKETS),
            activeSelectableWeapon = SelectableWeaponId.GROUND_ROCKETS,
        )
        val eliteEvents = mutableListOf<SimEvent>()
        CombatSystems.applyPlayerDamage(25f, elitePlayer, Difficulty.ELITE, GameMode.CAMPAIGN, mutableListOf(), eliteEvents)
        assertFalse(SelectableWeaponId.GROUND_ROCKETS in elitePlayer.unlockedSelectable)
        assertTrue(eliteEvents.any { it is SimEvent.EliteWeaponDamaged })
    }

    @Test
    fun eliteDifficultyAwardsFortyPercentCreditBonus() {
        assertEquals(1.40f, Difficulty.ELITE.creditMultiplier, 0.001f)
        val engine = SkyTalonEngine()
        engine.startNewGame(GameMode.CAMPAIGN, AircraftId.P38_VALKYRIE, Difficulty.ELITE)
        repeat(100) { engine.update(SkyTalonConstants.FIXED_STEP) }
        val startCr = engine.credits
        engine.pickups.add(PickupEntity(PickupKind.GOLD_BULLION, engine.player.x, engine.player.y, glintTimer = 0.05f))
        engine.update(SkyTalonConstants.FIXED_STEP)
        // 350 * 1.40 = 490 credits
        assertEquals(startCr + 490, engine.credits)
    }

    @Test
    fun hangarShopTransactionsUpdateSavedCampaignSlot() {
        val engine = SkyTalonEngine()
        engine.startNewGame(GameMode.CAMPAIGN, AircraftId.P38_VALKYRIE, Difficulty.VETERAN)
        engine.credits = 3000
        engine.phase = GamePhase.HANGAR_SHOP
        val res = engine.shopBuyOrEquipSelectable(SelectableWeaponId.GROUND_ROCKETS)
        assertTrue(res is ShopActionResult.Success)
        val slot = engine.toSavedState().activeCampaignSlot!!
        assertEquals(1500, slot.credits)
        assertEquals(SelectableWeaponId.GROUND_ROCKETS, slot.activeSelectableWeapon)
    }

    @Test
    fun phaseShieldAbsorbsHitAndEmitsBreakWhenDepleted() {
        val player = PlayerState(armor = 100f, maxArmor = 100f, phaseShields = 2)
        val events1 = mutableListOf<SimEvent>()
        CombatSystems.applyPlayerDamage(35f, player, Difficulty.VETERAN, GameMode.CAMPAIGN, mutableListOf(), events1)
        assertEquals(1, player.phaseShields)
        assertEquals(100f, player.armor, 0.01f)
        assertTrue(events1.contains(SimEvent.ShieldAbsorbed))

        player.invulnTimer = 0f
        val events2 = mutableListOf<SimEvent>()
        CombatSystems.applyPlayerDamage(35f, player, Difficulty.VETERAN, GameMode.CAMPAIGN, mutableListOf(), events2)
        assertEquals(0, player.phaseShields)
        assertEquals(100f, player.armor, 0.01f)
        assertTrue(events2.contains(SimEvent.ShieldBroken))
    }
}
