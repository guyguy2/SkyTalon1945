package com.happypuppy.skytalon1945.sim

/**
 * 3-Sector x 4-Mission handcrafted campaign (12 missions) + Arcade 1945 stage schedules.
 * Pure Kotlin (zero android.* / com.badlogic.gdx.* imports).
 */
data class WaveSpawn(
    val triggerTime: Float,
    val kind: EnemyKind,
    val count: Int,
    val xStart: Float,
    val xStep: Float,
    val motion: EnemyMotionPattern,
    val dropsGold: Boolean = false,
    val squadId: Int = 0,
)

data class MissionDefinition(
    val missionNumber: Int, // 1..12
    val sector: Int,        // 1..3
    val sectorMission: Int, // 1..4
    val code: String,       // S1-M1..S3-M12
    val name: String,
    val sectorName: String,
    val terrainSpeed: Float,
    val waves: List<WaveSpawn>,
    val bossKind: BossKind? = null,
    val bossSpawnTime: Float = 0f,
    val completionBonusCredits: Int,
) {
    fun guaranteedCreditPool(): Int {
        var total = completionBonusCredits
        for (w in waves) {
            total += w.count * w.kind.creditValue
            if (w.dropsGold) {
                total += SkyTalonConstants.GOLD_OFF_GLINT_CR
            }
        }
        if (bossKind != null) {
            total += bossKind.creditValue
        }
        return total
    }
}

object MissionCatalog {
    fun sectorName(sector: Int): String = when (sector) {
        1 -> "CORAL ARCHIPELAGO"
        2 -> "IRON FOUNDRY CANYON"
        else -> "STRATOSPHERIC CITADEL"
    }

    val CAMPAIGN_MISSIONS: List<MissionDefinition> = listOf(
        // ==================== SECTOR 1: CORAL ARCHIPELAGO ====================
        MissionDefinition(
            missionNumber = 1,
            sector = 1,
            sectorMission = 1,
            code = "S1-M1",
            name = "CORAL DAWN",
            sectorName = sectorName(1),
            terrainSpeed = 74f,
            completionBonusCredits = 450,
            waves = listOf(
                WaveSpawn(0.4f, EnemyKind.SCOUT, 4, 110f, 100f, EnemyMotionPattern.STRAIGHT_DOWN),
                WaveSpawn(2.2f, EnemyKind.GROUND_FLAK_TURRET, 2, 140f, 260f, EnemyMotionPattern.GROUND_SCROLL),
                WaveSpawn(4.2f, EnemyKind.RED_ACE, 5, 90f, 88f, EnemyMotionPattern.RED_ACE_SWEEP, squadId = 101),
                WaveSpawn(6.6f, EnemyKind.GROUND_DEPOT, 2, 165f, 210f, EnemyMotionPattern.GROUND_SCROLL, dropsGold = true),
                WaveSpawn(8.8f, EnemyKind.SCOUT, 5, 80f, 92f, EnemyMotionPattern.SINE_WEAVE),
                WaveSpawn(11.4f, EnemyKind.GROUND_GUNBOAT, 2, 130f, 280f, EnemyMotionPattern.GUNBOAT_WAKE, dropsGold = true),
                WaveSpawn(14.2f, EnemyKind.INTERCEPTOR, 3, 130f, 140f, EnemyMotionPattern.HOVER_STRAFE),
            ),
        ),
        MissionDefinition(
            missionNumber = 2,
            sector = 1,
            sectorMission = 2,
            code = "S1-M2",
            name = "ATOLL BLOCKADE",
            sectorName = sectorName(1),
            terrainSpeed = 78f,
            completionBonusCredits = 550,
            waves = listOf(
                WaveSpawn(0.5f, EnemyKind.SCOUT, 5, 76f, 95f, EnemyMotionPattern.SINE_WEAVE),
                WaveSpawn(2.4f, EnemyKind.GROUND_RADAR_DOME, 2, 120f, 300f, EnemyMotionPattern.GROUND_SCROLL),
                WaveSpawn(4.4f, EnemyKind.GROUND_GUNBOAT, 2, 160f, 220f, EnemyMotionPattern.GUNBOAT_WAKE, dropsGold = true),
                WaveSpawn(6.8f, EnemyKind.RED_ACE, 5, 88f, 90f, EnemyMotionPattern.RED_ACE_SWEEP, squadId = 201),
                WaveSpawn(9.6f, EnemyKind.HEAVY_BOMBER, 2, 165f, 210f, EnemyMotionPattern.STRAIGHT_DOWN),
                WaveSpawn(12.2f, EnemyKind.GROUND_FLAK_TURRET, 3, 100f, 170f, EnemyMotionPattern.GROUND_SCROLL),
                WaveSpawn(15.0f, EnemyKind.MIDBOSS_CLIPPER, 1, 270f, 0f, EnemyMotionPattern.HOVER_STRAFE, dropsGold = true),
            ),
        ),
        MissionDefinition(
            missionNumber = 3,
            sector = 1,
            sectorMission = 3,
            code = "S1-M3",
            name = "MIDWAY SQUALL",
            sectorName = sectorName(1),
            terrainSpeed = 82f,
            completionBonusCredits = 700,
            waves = listOf(
                WaveSpawn(0.4f, EnemyKind.INTERCEPTOR, 4, 96f, 116f, EnemyMotionPattern.SINE_WEAVE),
                WaveSpawn(2.4f, EnemyKind.GROUND_FUEL_SILO, 3, 110f, 160f, EnemyMotionPattern.GROUND_SCROLL, dropsGold = true),
                WaveSpawn(5.0f, EnemyKind.RED_ACE, 5, 86f, 92f, EnemyMotionPattern.RED_ACE_SWEEP, squadId = 301),
                WaveSpawn(7.8f, EnemyKind.GUNSHIP, 3, 120f, 150f, EnemyMotionPattern.HOVER_STRAFE),
                WaveSpawn(10.5f, EnemyKind.GROUND_GUNBOAT, 3, 96f, 172f, EnemyMotionPattern.GUNBOAT_WAKE, dropsGold = true),
                WaveSpawn(13.2f, EnemyKind.HEAVY_BOMBER, 3, 115f, 155f, EnemyMotionPattern.STRAIGHT_DOWN),
                WaveSpawn(16.0f, EnemyKind.RED_ACE, 5, 88f, 90f, EnemyMotionPattern.RED_ACE_SWEEP, squadId = 302),
            ),
        ),
        MissionDefinition(
            missionNumber = 4,
            sector = 1,
            sectorMission = 4,
            code = "S1-M4",
            name = "IRON LEVIATHAN",
            sectorName = sectorName(1),
            terrainSpeed = 80f,
            completionBonusCredits = 950,
            waves = listOf(
                WaveSpawn(0.5f, EnemyKind.SCOUT, 5, 76f, 96f, EnemyMotionPattern.SINE_WEAVE),
                WaveSpawn(2.6f, EnemyKind.GROUND_GUNBOAT, 2, 130f, 280f, EnemyMotionPattern.GUNBOAT_WAKE, dropsGold = true),
                WaveSpawn(5.0f, EnemyKind.RED_ACE, 5, 90f, 88f, EnemyMotionPattern.RED_ACE_SWEEP, squadId = 401),
                WaveSpawn(8.2f, EnemyKind.GROUND_FLAK_TURRET, 3, 100f, 170f, EnemyMotionPattern.GROUND_SCROLL),
            ),
            bossKind = BossKind.IRON_LEVIATHAN,
            bossSpawnTime = 11.5f,
        ),

        // ==================== SECTOR 2: IRON FOUNDRY CANYON ====================
        MissionDefinition(
            missionNumber = 5,
            sector = 2,
            sectorMission = 1,
            code = "S2-M5",
            name = "RUST GORGE",
            sectorName = sectorName(2),
            terrainSpeed = 88f,
            completionBonusCredits = 900,
            waves = listOf(
                WaveSpawn(0.4f, EnemyKind.INTERCEPTOR, 5, 78f, 96f, EnemyMotionPattern.SINE_WEAVE),
                WaveSpawn(2.4f, EnemyKind.GROUND_RAIL_CAR, 3, 120f, 150f, EnemyMotionPattern.GROUND_SCROLL, dropsGold = true),
                WaveSpawn(4.8f, EnemyKind.RED_ACE, 5, 88f, 90f, EnemyMotionPattern.RED_ACE_SWEEP, squadId = 501),
                WaveSpawn(7.6f, EnemyKind.GUNSHIP, 3, 125f, 145f, EnemyMotionPattern.HOVER_STRAFE),
                WaveSpawn(10.6f, EnemyKind.GROUND_FUEL_SILO, 3, 110f, 160f, EnemyMotionPattern.GROUND_SCROLL, dropsGold = true),
                WaveSpawn(13.4f, EnemyKind.HEAVY_BOMBER, 3, 118f, 150f, EnemyMotionPattern.STRAIGHT_DOWN),
                WaveSpawn(16.2f, EnemyKind.GROUND_DEPOT, 2, 165f, 210f, EnemyMotionPattern.GROUND_SCROLL, dropsGold = true),
            ),
        ),
        MissionDefinition(
            missionNumber = 6,
            sector = 2,
            sectorMission = 2,
            code = "S2-M6",
            name = "SLAG VIADUCT",
            sectorName = sectorName(2),
            terrainSpeed = 92f,
            completionBonusCredits = 1050,
            waves = listOf(
                WaveSpawn(0.5f, EnemyKind.GUNSHIP, 3, 120f, 150f, EnemyMotionPattern.HOVER_STRAFE),
                WaveSpawn(2.6f, EnemyKind.GROUND_FLAK_TURRET, 4, 84f, 124f, EnemyMotionPattern.GROUND_SCROLL),
                WaveSpawn(5.2f, EnemyKind.RED_ACE, 5, 90f, 88f, EnemyMotionPattern.RED_ACE_SWEEP, squadId = 601),
                WaveSpawn(8.2f, EnemyKind.GROUND_RAIL_CAR, 3, 110f, 160f, EnemyMotionPattern.GROUND_SCROLL, dropsGold = true),
                WaveSpawn(11.0f, EnemyKind.INTERCEPTOR, 5, 78f, 96f, EnemyMotionPattern.SINE_WEAVE),
                WaveSpawn(14.5f, EnemyKind.MIDBOSS_BLIMP, 1, 270f, 0f, EnemyMotionPattern.HOVER_STRAFE, dropsGold = true),
            ),
        ),
        MissionDefinition(
            missionNumber = 7,
            sector = 2,
            sectorMission = 3,
            code = "S2-M7",
            name = "FURNACE CONVOY",
            sectorName = sectorName(2),
            terrainSpeed = 95f,
            completionBonusCredits = 1200,
            waves = listOf(
                WaveSpawn(0.4f, EnemyKind.STEALTH, 4, 96f, 116f, EnemyMotionPattern.SINE_WEAVE),
                WaveSpawn(2.4f, EnemyKind.GROUND_DEPOT, 3, 115f, 155f, EnemyMotionPattern.GROUND_SCROLL, dropsGold = true),
                WaveSpawn(5.0f, EnemyKind.RED_ACE, 5, 86f, 92f, EnemyMotionPattern.RED_ACE_SWEEP, squadId = 701),
                WaveSpawn(8.0f, EnemyKind.HEAVY_BOMBER, 3, 118f, 150f, EnemyMotionPattern.STRAIGHT_DOWN),
                WaveSpawn(10.8f, EnemyKind.GROUND_RAIL_CAR, 4, 90f, 120f, EnemyMotionPattern.GROUND_SCROLL, dropsGold = true),
                WaveSpawn(13.6f, EnemyKind.GUNSHIP, 4, 96f, 116f, EnemyMotionPattern.HOVER_STRAFE),
                WaveSpawn(16.6f, EnemyKind.RED_ACE, 5, 88f, 90f, EnemyMotionPattern.RED_ACE_SWEEP, squadId = 702),
            ),
        ),
        MissionDefinition(
            missionNumber = 8,
            sector = 2,
            sectorMission = 4,
            code = "S2-M8",
            name = "VALKYRIE RAIL-TRAIN",
            sectorName = sectorName(2),
            terrainSpeed = 94f,
            completionBonusCredits = 1450,
            waves = listOf(
                WaveSpawn(0.5f, EnemyKind.INTERCEPTOR, 5, 78f, 96f, EnemyMotionPattern.SINE_WEAVE),
                WaveSpawn(2.8f, EnemyKind.GROUND_RAIL_CAR, 3, 118f, 150f, EnemyMotionPattern.GROUND_SCROLL, dropsGold = true),
                WaveSpawn(5.4f, EnemyKind.RED_ACE, 5, 88f, 90f, EnemyMotionPattern.RED_ACE_SWEEP, squadId = 801),
                WaveSpawn(8.6f, EnemyKind.GROUND_FLAK_TURRET, 4, 88f, 120f, EnemyMotionPattern.GROUND_SCROLL),
            ),
            bossKind = BossKind.VALKYRIE_RAIL_TRAIN,
            bossSpawnTime = 12.0f,
        ),

        // ==================== SECTOR 3: STRATOSPHERIC CITADEL ====================
        MissionDefinition(
            missionNumber = 9,
            sector = 3,
            sectorMission = 1,
            code = "S3-M9",
            name = "TWILIGHT ASCENT",
            sectorName = sectorName(3),
            terrainSpeed = 100f,
            completionBonusCredits = 1500,
            waves = listOf(
                WaveSpawn(0.4f, EnemyKind.STEALTH, 5, 76f, 96f, EnemyMotionPattern.SINE_WEAVE),
                WaveSpawn(2.4f, EnemyKind.GROUND_RADAR_DOME, 3, 110f, 160f, EnemyMotionPattern.GROUND_SCROLL),
                WaveSpawn(4.8f, EnemyKind.RED_ACE, 5, 88f, 90f, EnemyMotionPattern.RED_ACE_SWEEP, squadId = 901),
                WaveSpawn(7.6f, EnemyKind.GUNSHIP, 4, 96f, 116f, EnemyMotionPattern.HOVER_STRAFE),
                WaveSpawn(10.4f, EnemyKind.GROUND_DEPOT, 3, 115f, 155f, EnemyMotionPattern.GROUND_SCROLL, dropsGold = true),
                WaveSpawn(13.2f, EnemyKind.HEAVY_BOMBER, 4, 96f, 116f, EnemyMotionPattern.STRAIGHT_DOWN),
                WaveSpawn(16.2f, EnemyKind.INTERCEPTOR, 5, 78f, 96f, EnemyMotionPattern.SINE_WEAVE),
            ),
        ),
        MissionDefinition(
            missionNumber = 10,
            sector = 3,
            sectorMission = 2,
            code = "S3-M10",
            name = "IRON SKYWORKS",
            sectorName = sectorName(3),
            terrainSpeed = 104f,
            completionBonusCredits = 1650,
            waves = listOf(
                WaveSpawn(0.5f, EnemyKind.GUNSHIP, 4, 96f, 116f, EnemyMotionPattern.HOVER_STRAFE),
                WaveSpawn(2.6f, EnemyKind.GROUND_FLAK_TURRET, 4, 84f, 124f, EnemyMotionPattern.GROUND_SCROLL),
                WaveSpawn(5.2f, EnemyKind.RED_ACE, 5, 90f, 88f, EnemyMotionPattern.RED_ACE_SWEEP, squadId = 1001),
                WaveSpawn(8.2f, EnemyKind.GROUND_FUEL_SILO, 4, 90f, 120f, EnemyMotionPattern.GROUND_SCROLL, dropsGold = true),
                WaveSpawn(11.0f, EnemyKind.STEALTH, 5, 76f, 96f, EnemyMotionPattern.SINE_WEAVE),
                WaveSpawn(14.5f, EnemyKind.MIDBOSS_CRUISER, 1, 270f, 0f, EnemyMotionPattern.HOVER_STRAFE, dropsGold = true),
            ),
        ),
        MissionDefinition(
            missionNumber = 11,
            sector = 3,
            sectorMission = 3,
            code = "S3-M11",
            name = "CITADEL GAUNTLET",
            sectorName = sectorName(3),
            terrainSpeed = 108f,
            completionBonusCredits = 2050,
            waves = listOf(
                WaveSpawn(0.4f, EnemyKind.STEALTH, 5, 76f, 96f, EnemyMotionPattern.SINE_WEAVE),
                WaveSpawn(2.4f, EnemyKind.GROUND_DEPOT, 4, 90f, 120f, EnemyMotionPattern.GROUND_SCROLL, dropsGold = true),
                WaveSpawn(5.0f, EnemyKind.RED_ACE, 5, 86f, 92f, EnemyMotionPattern.RED_ACE_SWEEP, squadId = 1101),
                WaveSpawn(8.0f, EnemyKind.HEAVY_BOMBER, 4, 96f, 116f, EnemyMotionPattern.STRAIGHT_DOWN),
                WaveSpawn(11.0f, EnemyKind.GROUND_RADAR_DOME, 4, 88f, 120f, EnemyMotionPattern.GROUND_SCROLL),
                WaveSpawn(13.8f, EnemyKind.GUNSHIP, 4, 96f, 116f, EnemyMotionPattern.HOVER_STRAFE),
                WaveSpawn(16.8f, EnemyKind.RED_ACE, 5, 88f, 90f, EnemyMotionPattern.RED_ACE_SWEEP, squadId = 1102),
            ),
        ),
        MissionDefinition(
            missionNumber = 12,
            sector = 3,
            sectorMission = 4,
            code = "S3-M12",
            name = "AETHER FORTRESS",
            sectorName = sectorName(3),
            terrainSpeed = 106f,
            completionBonusCredits = 2400,
            waves = listOf(
                WaveSpawn(0.5f, EnemyKind.STEALTH, 5, 76f, 96f, EnemyMotionPattern.SINE_WEAVE),
                WaveSpawn(2.8f, EnemyKind.GROUND_FLAK_TURRET, 4, 86f, 122f, EnemyMotionPattern.GROUND_SCROLL),
                WaveSpawn(5.4f, EnemyKind.RED_ACE, 5, 88f, 90f, EnemyMotionPattern.RED_ACE_SWEEP, squadId = 1201),
                WaveSpawn(8.6f, EnemyKind.GUNSHIP, 4, 96f, 116f, EnemyMotionPattern.HOVER_STRAFE),
            ),
            bossKind = BossKind.AETHER_FORTRESS,
            bossSpawnTime = 12.2f,
        ),
    )

    fun campaignMission(missionNumber: Int): MissionDefinition =
        CAMPAIGN_MISSIONS[(missionNumber - 1).coerceIn(0, CAMPAIGN_MISSIONS.lastIndex)]

    fun arcadeStage(arcadeStageNumber: Int): MissionDefinition {
        val zeroIdx = (arcadeStageNumber - 1).coerceAtLeast(0)
        val sector = (zeroIdx % 3) + 1
        val loop = (zeroIdx / 3) + 1
        val bossKind = when (sector) {
            1 -> BossKind.IRON_LEVIATHAN
            2 -> BossKind.VALKYRIE_RAIL_TRAIN
            else -> BossKind.AETHER_FORTRESS
        }
        val baseWaves = when (sector) {
            1 -> listOf(
                WaveSpawn(0.4f, EnemyKind.SCOUT, 5, 76f, 96f, EnemyMotionPattern.SINE_WEAVE),
                WaveSpawn(2.5f, EnemyKind.RED_ACE, 5, 88f, 90f, EnemyMotionPattern.RED_ACE_SWEEP, squadId = 5001 + arcadeStageNumber * 10),
                WaveSpawn(5.0f, EnemyKind.GROUND_GUNBOAT, 2, 140f, 260f, EnemyMotionPattern.GUNBOAT_WAKE, dropsGold = true),
                WaveSpawn(7.5f, EnemyKind.HEAVY_BOMBER, 2, 165f, 210f, EnemyMotionPattern.STRAIGHT_DOWN),
                WaveSpawn(10.0f, EnemyKind.RED_ACE, 5, 88f, 90f, EnemyMotionPattern.RED_ACE_SWEEP, squadId = 5002 + arcadeStageNumber * 10),
            )
            2 -> listOf(
                WaveSpawn(0.4f, EnemyKind.INTERCEPTOR, 5, 78f, 96f, EnemyMotionPattern.SINE_WEAVE),
                WaveSpawn(2.5f, EnemyKind.GROUND_RAIL_CAR, 3, 120f, 150f, EnemyMotionPattern.GROUND_SCROLL, dropsGold = true),
                WaveSpawn(5.0f, EnemyKind.RED_ACE, 5, 88f, 90f, EnemyMotionPattern.RED_ACE_SWEEP, squadId = 5001 + arcadeStageNumber * 10),
                WaveSpawn(7.8f, EnemyKind.GUNSHIP, 3, 120f, 150f, EnemyMotionPattern.HOVER_STRAFE),
                WaveSpawn(10.4f, EnemyKind.GROUND_DEPOT, 2, 165f, 210f, EnemyMotionPattern.GROUND_SCROLL, dropsGold = true),
            )
            else -> listOf(
                WaveSpawn(0.4f, EnemyKind.STEALTH, 5, 76f, 96f, EnemyMotionPattern.SINE_WEAVE),
                WaveSpawn(2.5f, EnemyKind.GROUND_FLAK_TURRET, 4, 86f, 122f, EnemyMotionPattern.GROUND_SCROLL),
                WaveSpawn(5.0f, EnemyKind.RED_ACE, 5, 88f, 90f, EnemyMotionPattern.RED_ACE_SWEEP, squadId = 5001 + arcadeStageNumber * 10),
                WaveSpawn(7.8f, EnemyKind.HEAVY_BOMBER, 3, 118f, 150f, EnemyMotionPattern.STRAIGHT_DOWN),
                WaveSpawn(10.4f, EnemyKind.GROUND_DEPOT, 3, 115f, 155f, EnemyMotionPattern.GROUND_SCROLL, dropsGold = true),
            )
        }
        return MissionDefinition(
            missionNumber = arcadeStageNumber,
            sector = sector,
            sectorMission = sector,
            code = "ARC S$sector-L$loop",
            name = "${sectorName(sector)} (LOOP $loop)",
            sectorName = sectorName(sector),
            terrainSpeed = 78f + sector * 8f,
            waves = baseWaves,
            bossKind = bossKind,
            bossSpawnTime = 13.5f,
            completionBonusCredits = 600 + sector * 250,
        )
    }
}
