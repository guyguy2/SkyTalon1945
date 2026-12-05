package com.happypuppy.skytalon1945.sim

/**
 * Playable aircraft archetype specs per DESIGN_PLAN.md Section 3.3.
 * Pure Kotlin (zero android.* / com.badlogic.gdx.* imports).
 */
data class AircraftSpec(
    val id: AircraftId,
    val displayName: String,
    val subtitle: String,
    val speed: Float,
    val baseArmor: Float,
    val hurtboxW: Float,
    val hurtboxH: Float,
    val mainPatternDesc: String,
    val chargeShotName: String,
    val chargeShotDesc: String,
    val megabombName: String,
    val megabombDesc: String,
    val baseFireInterval: Float,
    val baseBulletDamage: Float,
)

object AircraftCatalog {
    val VALKYRIE = AircraftSpec(
        id = AircraftId.P38_VALKYRIE,
        displayName = "P-38 VALKYRIE",
        subtitle = "Balanced Twin-Boom Fighter",
        speed = 310f,
        baseArmor = 100f,
        hurtboxW = 12f,
        hurtboxH = 14f,
        mainPatternDesc = "Twin Nose -> Quad Spread",
        chargeShotName = "TWIN-LOCK LASER BEAM",
        chargeShotDesc = "Sustained 1.1s piercing cyan beam + Wingmen (+35%/wing)",
        megabombName = "CARPET AIRSTRIKE",
        megabombDesc = "Heavy bomber flyover clearing bullets & air/ground targets",
        baseFireInterval = 0.125f,
        baseBulletDamage = 11f,
    )

    val CORSAIR = AircraftSpec(
        id = AircraftId.F4U_CORSAIR_X,
        displayName = "F4U CORSAIR-X",
        subtitle = "Heavy Armored Striker",
        speed = 275f,
        baseArmor = 125f,
        hurtboxW = 12f,
        hurtboxH = 14f,
        mainPatternDesc = "Wide 3-to-5-Way Heavy Flak",
        chargeShotName = "PIERCING PLASMA LANCE",
        chargeShotDesc = "High-damage amber rail slug punching armored hulls",
        megabombName = "ORBITAL EMP NOVA",
        megabombDesc = "Radial EMP clearing bullets & stunning ground turrets 2.2s",
        baseFireInterval = 0.155f,
        baseBulletDamage = 13.5f,
    )

    val TEMPEST = AircraftSpec(
        id = AircraftId.J7W_TEMPEST,
        displayName = "J7W TEMPEST",
        subtitle = "Agile Canard Interceptor",
        speed = 350f,
        baseArmor = 85f,
        hurtboxW = 12f,
        hurtboxH = 14f,
        mainPatternDesc = "High-RoF Twin Rapid Needles",
        chargeShotName = "SWARM HOMING SALVO",
        chargeShotDesc = "Fires 8 to 14 rapid homing micro-missiles at all targets",
        megabombName = "PHOENIX FIRESTORM",
        megabombDesc = "Sweeping crimson-gold flame wall scorching all layers",
        baseFireInterval = 0.095f,
        baseBulletDamage = 9.2f,
    )

    val ALL: List<AircraftSpec> = listOf(VALKYRIE, CORSAIR, TEMPEST)

    fun specFor(id: AircraftId): AircraftSpec = when (id) {
        AircraftId.P38_VALKYRIE -> VALKYRIE
        AircraftId.F4U_CORSAIR_X -> CORSAIR
        AircraftId.J7W_TEMPEST -> TEMPEST
    }
}
