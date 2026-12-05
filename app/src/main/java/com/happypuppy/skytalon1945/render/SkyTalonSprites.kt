package com.happypuppy.skytalon1945.render

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.Texture.TextureFilter
import com.badlogic.gdx.graphics.g2d.BitmapFont
import com.badlogic.gdx.utils.Disposable
import com.happypuppy.skytalon1945.sim.AircraftId
import com.happypuppy.skytalon1945.sim.BossKind
import com.happypuppy.skytalon1945.sim.EnemyKind

/**
 * Centralized Texture & BitmapFont loader/disposer for Sky Talon 1945.
 */
class SkyTalonSprites : Disposable {
    private val textures = mutableListOf<Texture>()

    val font: BitmapFont = BitmapFont(Gdx.files.internal("fonts/arcade_ui.fnt")).apply {
        region.texture.setFilter(TextureFilter.Linear, TextureFilter.Linear)
        setUseIntegerPositions(false)
    }

    val happyPuppyLogo: Texture = loadTexture("images/happy_puppy_logo.png", TextureFilter.Linear)

    // 4 Portrait Backdrops
    val bgSectorPacific: Texture = loadTexture("sprites/bg_sector_pacific.png", TextureFilter.Linear)
    val bgSectorFoundry: Texture = loadTexture("sprites/bg_sector_foundry.png", TextureFilter.Linear)
    val bgSectorCitadel: Texture = loadTexture("sprites/bg_sector_citadel.png", TextureFilter.Linear)
    val bgCarrierDeck: Texture = loadTexture("sprites/bg_carrier_deck.png", TextureFilter.Linear)

    // 7 Player Aircraft & Wingman
    val playerValkyrie: Texture = loadTexture("sprites/player_valkyrie.png", TextureFilter.Linear)
    val playerValkyrieRoll: Texture = loadTexture("sprites/player_valkyrie_roll.png", TextureFilter.Linear)
    val playerCorsair: Texture = loadTexture("sprites/player_corsair.png", TextureFilter.Linear)
    val playerCorsairRoll: Texture = loadTexture("sprites/player_corsair_roll.png", TextureFilter.Linear)
    val playerTempest: Texture = loadTexture("sprites/player_tempest.png", TextureFilter.Linear)
    val playerTempestRoll: Texture = loadTexture("sprites/player_tempest_roll.png", TextureFilter.Linear)
    val allyWingman: Texture = loadTexture("sprites/ally_wingman.png", TextureFilter.Linear)

    // 7 Aerial Enemies
    val enemyScout: Texture = loadTexture("sprites/enemy_scout.png", TextureFilter.Linear)
    val enemyRedAce: Texture = loadTexture("sprites/enemy_red_ace.png", TextureFilter.Linear)
    val enemyInterceptor: Texture = loadTexture("sprites/enemy_interceptor.png", TextureFilter.Linear)
    val enemyHeavyBomber: Texture = loadTexture("sprites/enemy_heavy_bomber.png", TextureFilter.Linear)
    val enemyGunship: Texture = loadTexture("sprites/enemy_gunship.png", TextureFilter.Linear)
    val enemyStealth: Texture = loadTexture("sprites/enemy_stealth.png", TextureFilter.Linear)
    val enemyMidbossClipper: Texture = loadTexture("sprites/enemy_midboss_clipper.png", TextureFilter.Linear)

    // 6 Ground & Naval Targets
    val groundFlakTurret: Texture = loadTexture("sprites/ground_flak_turret.png", TextureFilter.Linear)
    val groundRadarDome: Texture = loadTexture("sprites/ground_radar_dome.png", TextureFilter.Linear)
    val groundFuelSilo: Texture = loadTexture("sprites/ground_fuel_silo.png", TextureFilter.Linear)
    val groundGunboat: Texture = loadTexture("sprites/ground_gunboat.png", TextureFilter.Linear)
    val groundRailCar: Texture = loadTexture("sprites/ground_rail_car.png", TextureFilter.Linear)
    val groundDepot: Texture = loadTexture("sprites/ground_depot.png", TextureFilter.Linear)

    // 6 Transforming Sector Bosses
    val bossLeviathanP1: Texture = loadTexture("sprites/boss_leviathan_p1.png", TextureFilter.Linear)
    val bossLeviathanP2: Texture = loadTexture("sprites/boss_leviathan_p2.png", TextureFilter.Linear)
    val bossRailtrainP1: Texture = loadTexture("sprites/boss_railtrain_p1.png", TextureFilter.Linear)
    val bossRailtrainP2: Texture = loadTexture("sprites/boss_railtrain_p2.png", TextureFilter.Linear)
    val bossCitadelP1: Texture = loadTexture("sprites/boss_citadel_p1.png", TextureFilter.Linear)
    val bossCitadelP2: Texture = loadTexture("sprites/boss_citadel_p2.png", TextureFilter.Linear)

    // 7 Pickups & Ordnance
    val pickupPow: Texture = loadTexture("sprites/pickup_pow.png", TextureFilter.Linear)
    val pickupGoldBar: Texture = loadTexture("sprites/pickup_gold_bar.png", TextureFilter.Linear)
    val pickupGoldGlint: Texture = loadTexture("sprites/pickup_gold_glint.png", TextureFilter.Linear)
    val pickupShield: Texture = loadTexture("sprites/pickup_shield.png", TextureFilter.Linear)
    val pickupBomb: Texture = loadTexture("sprites/pickup_bomb.png", TextureFilter.Linear)
    val pickupRepair: Texture = loadTexture("sprites/pickup_repair.png", TextureFilter.Linear)
    val propMissile: Texture = loadTexture("sprites/prop_missile.png", TextureFilter.Linear)

    // 5 Explosions & FX
    val fxExplosion1: Texture = loadTexture("sprites/fx_explosion_1.png", TextureFilter.Linear)
    val fxExplosion2: Texture = loadTexture("sprites/fx_explosion_2.png", TextureFilter.Linear)
    val fxExplosion3: Texture = loadTexture("sprites/fx_explosion_3.png", TextureFilter.Linear)
    val fxShieldBubble: Texture = loadTexture("sprites/fx_shield_bubble.png", TextureFilter.Linear)
    val fxCloudWisp: Texture = loadTexture("sprites/fx_cloud_wisp.png", TextureFilter.Linear)

    private fun loadTexture(path: String, filter: TextureFilter): Texture {
        val tex = Texture(Gdx.files.internal(path))
        tex.setFilter(filter, filter)
        textures.add(tex)
        return tex
    }

    fun backdropForSector(sector: Int): Texture = when (sector) {
        1 -> bgSectorPacific
        2 -> bgSectorFoundry
        else -> bgSectorCitadel
    }

    fun playerSprite(id: AircraftId, rolling: Boolean): Texture = when (id) {
        AircraftId.P38_VALKYRIE -> if (rolling) playerValkyrieRoll else playerValkyrie
        AircraftId.F4U_CORSAIR_X -> if (rolling) playerCorsairRoll else playerCorsair
        AircraftId.J7W_TEMPEST -> if (rolling) playerTempestRoll else playerTempest
    }

    fun enemySprite(kind: EnemyKind): Texture = when (kind) {
        EnemyKind.SCOUT -> enemyScout
        EnemyKind.RED_ACE -> enemyRedAce
        EnemyKind.INTERCEPTOR -> enemyInterceptor
        EnemyKind.HEAVY_BOMBER -> enemyHeavyBomber
        EnemyKind.GUNSHIP -> enemyGunship
        EnemyKind.STEALTH -> enemyStealth
        EnemyKind.MIDBOSS_CLIPPER, EnemyKind.MIDBOSS_BLIMP, EnemyKind.MIDBOSS_CRUISER -> enemyMidbossClipper
        EnemyKind.GROUND_FLAK_TURRET -> groundFlakTurret
        EnemyKind.GROUND_RADAR_DOME -> groundRadarDome
        EnemyKind.GROUND_FUEL_SILO -> groundFuelSilo
        EnemyKind.GROUND_GUNBOAT -> groundGunboat
        EnemyKind.GROUND_RAIL_CAR -> groundRailCar
        EnemyKind.GROUND_DEPOT -> groundDepot
    }

    fun bossSprite(kind: BossKind, phase: Int): Texture = when (kind) {
        BossKind.IRON_LEVIATHAN -> if (phase >= 2) bossLeviathanP2 else bossLeviathanP1
        BossKind.VALKYRIE_RAIL_TRAIN -> if (phase >= 2) bossRailtrainP2 else bossRailtrainP1
        BossKind.AETHER_FORTRESS -> if (phase >= 2) bossCitadelP2 else bossCitadelP1
    }

    override fun dispose() {
        font.dispose()
        textures.forEach { it.dispose() }
        textures.clear()
    }
}
