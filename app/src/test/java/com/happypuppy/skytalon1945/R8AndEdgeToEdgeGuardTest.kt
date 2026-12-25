package com.happypuppy.skytalon1945

import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

class R8AndEdgeToEdgeGuardTest {
    private fun resolveAppDir(): File {
        val cwd = File(System.getProperty("user.dir") ?: ".")
        return if (File(cwd, "proguard-rules.pro").exists()) cwd else File(cwd, "app")
    }

    @Test
    fun proguardRulesAvoidBlanketLibgdxKeepWildcards() {
        val proguardRules = File(resolveAppDir(), "proguard-rules.pro").readText()
        val activeLines = proguardRules.lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("#") }
            .joinToString("\n")

        assertTrue(
            "proguard-rules.pro must not keep com.badlogic.gdx.backends.android.**",
            !activeLines.contains("com.badlogic.gdx.backends.android.**"),
        )
        assertTrue(
            "proguard-rules.pro must not keep com.badlogic.gdx.graphics.**",
            !activeLines.contains("com.badlogic.gdx.graphics.**"),
        )
        assertTrue(
            "proguard-rules.pro must not keep com.badlogic.gdx.utils.**",
            !activeLines.contains("com.badlogic.gdx.utils.**"),
        )
        assertTrue(
            "proguard-rules.pro must not suppress all libGDX warnings with -dontwarn com.badlogic.gdx.**",
            !activeLines.contains("-dontwarn com.badlogic.gdx.**"),
        )
        assertTrue(
            "proguard-rules.pro must preserve JNI native methods and descriptors",
            activeLines.contains("-keepclasseswithmembernames,includedescriptorclasses") &&
                activeLines.contains("native <methods>;"),
        )
    }

    @Test
    fun api35StylesOmitDeprecatedBarColorsAndUseAlwaysCutout() {
        val stylesV35File = File(resolveAppDir(), "src/main/res/values-v35/styles.xml")
        assertTrue("values-v35/styles.xml must exist", stylesV35File.exists())
        val stylesV35Xml = stylesV35File.readText()

        assertTrue(
            "values-v35/styles.xml must override SkyTalonTheme.Base",
            stylesV35Xml.contains("SkyTalonTheme.Base"),
        )
        assertTrue(
            "values-v35/styles.xml must set windowBackground",
            stylesV35Xml.contains("android:windowBackground"),
        )
        assertTrue(
            "values-v35/styles.xml must set always cutout mode",
            stylesV35Xml.contains("always"),
        )
        assertTrue(
            "values-v35/styles.xml must omit deprecated statusBarColor",
            !stylesV35Xml.contains("android:statusBarColor"),
        )
        assertTrue(
            "values-v35/styles.xml must omit deprecated navigationBarColor",
            !stylesV35Xml.contains("android:navigationBarColor"),
        )
    }

    @Test
    fun backupRulesAllowlistSkyTalonPrefsNotGalaxySwarm() {
        val backupXml = File(resolveAppDir(), "src/main/res/xml/backup_rules.xml").readText()
        val extractXml = File(resolveAppDir(), "src/main/res/xml/data_extraction_rules.xml").readText()

        assertTrue("backup_rules.xml must reference sky_talon_1945_prefs.xml", backupXml.contains("sky_talon_1945_prefs.xml"))
        assertTrue("backup_rules.xml must not reference galaxy_swarm_prefs.xml", !backupXml.contains("galaxy_swarm_prefs.xml"))
        assertTrue("data_extraction_rules.xml must reference sky_talon_1945_prefs.xml", extractXml.contains("sky_talon_1945_prefs.xml"))
        assertTrue("data_extraction_rules.xml must not reference galaxy_swarm_prefs.xml", !extractXml.contains("galaxy_swarm_prefs.xml"))
    }

    @Test
    fun androidLauncherCachesSystemReducedMotionAndReadsWindowInsets() {
        val launcherSrc = File(resolveAppDir(), "src/main/java/com/happypuppy/skytalon1945/AndroidLauncher.kt").readText()

        assertTrue(
            "AndroidLauncher must not pass ::readSystemReducedMotion directly for per-frame IPC",
            !launcherSrc.contains("systemReducedMotionProvider = ::readSystemReducedMotion"),
        )
        assertTrue(
            "AndroidLauncher must refresh cached reduced motion in onResume",
            launcherSrc.contains("override fun onResume()"),
        )
        assertTrue(
            "AndroidLauncher must listen for WindowInsets to pass safe areas",
            launcherSrc.contains("setOnApplyWindowInsetsListener") && launcherSrc.contains("displayCutout()"),
        )
    }

    @Test
    fun inAppPrivacyPolicyUrlMatchesRegisteredStoreListingUrl() {
        val repoRoot = resolveAppDir().parentFile ?: resolveAppDir()
        val listingText = File(repoRoot, "docs/store-assets/store_listing.md").readText()
        val match = Regex("""\*\*Privacy Policy URL:\*\*\s*`(https://[^`]+)`""").find(listingText)
        val registeredUrl = match?.groupValues?.get(1) ?: error("Privacy Policy URL not found in store_listing.md")

        assertTrue(
            "SkyTalonGdxGame.PRIVACY_POLICY_URL (${SkyTalonGdxGame.PRIVACY_POLICY_URL}) must equal $registeredUrl",
            SkyTalonGdxGame.PRIVACY_POLICY_URL == registeredUrl,
        )
    }

    @Test
    fun manifestDeclaresGameAppCategoryAndSmallestScreenSizeConfigChange() {
        val manifestXml = File(resolveAppDir(), "src/main/AndroidManifest.xml").readText()

        assertTrue(
            "AndroidManifest.xml must declare android:appCategory=\"game\" for Android 16 large-screen orientation",
            manifestXml.contains("android:appCategory=\"game\""),
        )
        assertTrue(
            "AndroidManifest.xml activity configChanges must include smallestScreenSize",
            manifestXml.contains("smallestScreenSize"),
        )
    }

    @Test
    fun inputControllerDoesNotCheckStaticPauseRectAndHudReadsSplashReveal() {
        val inputSrc = File(resolveAppDir(), "src/main/java/com/happypuppy/skytalon1945/input/SkyTalonInputController.kt").readText()
        val hudSrc = File(resolveAppDir(), "src/main/java/com/happypuppy/skytalon1945/ui/SkyTalonHudAndModals.kt").readText()

        assertTrue(
            "SkyTalonInputController must use live isPauseButtonHit instead of static PAUSE_BUTTON_RECT",
            !inputSrc.contains("PAUSE_BUTTON_RECT.contains"),
        )
        assertTrue(
            "SkyTalonHudAndModals must read splash.isRevealingUnderlying for smooth splash fade-out",
            hudSrc.contains("isRevealingUnderlying"),
        )
        assertTrue(
            "SkyTalonHudAndModals Pause RESTART MISSION must call engine.restartCurrentMission()",
            hudSrc.contains("engine.restartCurrentMission()"),
        )
    }

    @Test
    fun cameraShakeIsDecoupledFromHudAndPausedWhileGameIsPaused() {
        val gameSrc = File(resolveAppDir(), "src/main/java/com/happypuppy/skytalon1945/SkyTalonGdxGame.kt").readText()
        val backdropSrc = File(resolveAppDir(), "src/main/java/com/happypuppy/skytalon1945/render/SectorBackdropRenderer.kt").readText()

        assertTrue(
            "SkyTalonGdxGame must only update shake while PLAYING",
            gameSrc.contains("if (engine.phase == GamePhase.PLAYING)") && gameSrc.contains("audio.updateShake"),
        )
        assertTrue(
            "SkyTalonGdxGame must reset camera to unshaken position before ui.render",
            gameSrc.contains("cam.position.set(baseCamX, baseCamY, 0f)"),
        )
        assertTrue(
            "SectorBackdropRenderer must support overscan so shaken world never shows canvas edges",
            backdropSrc.contains("overscan: Float"),
        )
    }
}
