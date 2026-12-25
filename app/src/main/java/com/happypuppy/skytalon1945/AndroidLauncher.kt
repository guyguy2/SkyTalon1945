package com.happypuppy.skytalon1945

import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.provider.Settings
import android.view.View
import android.view.WindowInsets
import android.view.WindowInsetsController
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.badlogic.gdx.backends.android.AndroidApplication
import com.badlogic.gdx.backends.android.AndroidApplicationConfiguration
import com.happypuppy.skytalon1945.sim.SafeInsets
import com.happypuppy.skytalon1945.ui.AppBuildInfo

class AndroidLauncher : AndroidApplication() {
    @Volatile
    private var firstFrameRendered: Boolean = false

    @Volatile
    private var cachedSystemReducedMotion: Boolean = false

    @Volatile
    private var safeInsetsPx: SafeInsets = SafeInsets()

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        val splashStartMs = SystemClock.uptimeMillis()
        splashScreen.setKeepOnScreenCondition {
            !firstFrameRendered && (SystemClock.uptimeMillis() - splashStartMs) < SPLASH_MAX_HOLD_MS
        }
        super.onCreate(savedInstanceState)
        cachedSystemReducedMotion = readSystemReducedMotion()
        configureEdgeToEdgeSystemBars()
        val config = AndroidApplicationConfiguration().apply {
            useAccelerometer = false
            useCompass = false
            useImmersiveMode = true
        }
        initialize(
            SkyTalonGdxGame(
                buildInfo = readBuildInfo(),
                safeInsetsPxProvider = { safeInsetsPx },
                onOpenPrivacyPolicy = { openExternalUrl(SkyTalonGdxGame.PRIVACY_POLICY_URL) },
                onRateApp = { openPlayStore() },
                onFirstFrameRendered = { firstFrameRendered = true },
            ),
            config,
        )
        window.decorView.setOnApplyWindowInsetsListener { view, insets ->
            updateSafeInsets(insets)
            view.onApplyWindowInsets(insets)
        }
        window.decorView.rootWindowInsets?.let(::updateSafeInsets)
        window.decorView.requestApplyInsets()
    }

    override fun onResume() {
        super.onResume()
        cachedSystemReducedMotion = readSystemReducedMotion()
        window.decorView.rootWindowInsets?.let(::updateSafeInsets)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            configureEdgeToEdgeSystemBars()
            window.decorView.rootWindowInsets?.let(::updateSafeInsets)
        }
    }

    private fun updateSafeInsets(insets: WindowInsets) {
        safeInsetsPx = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val cutoutAndBars = insets.getInsets(
                WindowInsets.Type.displayCutout() or WindowInsets.Type.systemBars(),
            )
            val mandatoryGestures = insets.getInsets(WindowInsets.Type.mandatorySystemGestures())
            SafeInsets(
                top = cutoutAndBars.top.toFloat(),
                bottom = maxOf(cutoutAndBars.bottom, mandatoryGestures.bottom).toFloat(),
                left = cutoutAndBars.left.toFloat(),
                right = cutoutAndBars.right.toFloat(),
            )
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            @Suppress("DEPRECATION")
            val cutout = insets.displayCutout
            @Suppress("DEPRECATION")
            SafeInsets(
                top = maxOf(insets.systemWindowInsetTop, cutout?.safeInsetTop ?: 0).toFloat(),
                bottom = maxOf(insets.systemWindowInsetBottom, cutout?.safeInsetBottom ?: 0).toFloat(),
                left = maxOf(insets.systemWindowInsetLeft, cutout?.safeInsetLeft ?: 0).toFloat(),
                right = maxOf(insets.systemWindowInsetRight, cutout?.safeInsetRight ?: 0).toFloat(),
            )
        } else {
            @Suppress("DEPRECATION")
            SafeInsets(
                top = insets.systemWindowInsetTop.toFloat(),
                bottom = insets.systemWindowInsetBottom.toFloat(),
                left = insets.systemWindowInsetLeft.toFloat(),
                right = insets.systemWindowInsetRight.toFloat(),
            )
        }
    }

    private fun configureEdgeToEdgeSystemBars() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            window.setDecorFitsSystemWindows(false)
            window.insetsController?.apply {
                setSystemBarsAppearance(
                    0,
                    WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS or
                        WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS,
                )
                systemBarsBehavior = WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                hide(WindowInsets.Type.statusBars() or WindowInsets.Type.navigationBars())
            }
        } else {
            @Suppress("DEPRECATION")
            window.decorView.systemUiVisibility = (
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
                    View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
                    View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
                    View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION or
                    View.SYSTEM_UI_FLAG_FULLSCREEN or
                    View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                )
        }
    }

    private fun openPlayStore() {
        runOnUiThread {
            val marketIntent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("market://details?id=$packageName"),
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try {
                startActivity(marketIntent)
            } catch (_: ActivityNotFoundException) {
                openExternalUrl("https://play.google.com/store/apps/details?id=$packageName")
            }
        }
    }

    private fun openExternalUrl(url: String) {
        runOnUiThread {
            val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try {
                startActivity(webIntent)
            } catch (_: ActivityNotFoundException) {
                // No browser installed; ignore safely.
            }
        }
    }

    private fun readBuildInfo(): AppBuildInfo {
        val pkgInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            packageManager.getPackageInfo(packageName, 0)
        }
        val vName = pkgInfo.versionName ?: "1.0.0"
        val vCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            pkgInfo.longVersionCode
        } else {
            @Suppress("DEPRECATION")
            pkgInfo.versionCode.toLong()
        }
        return AppBuildInfo(
            versionName = vName,
            versionCode = vCode,
            systemReducedMotion = cachedSystemReducedMotion,
            systemReducedMotionProvider = { cachedSystemReducedMotion },
        )
    }

    private fun readSystemReducedMotion(): Boolean {
        val animScale = try {
            Settings.Global.getFloat(
                contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1.0f,
            )
        } catch (_: Exception) {
            1.0f
        }
        return animScale == 0f
    }

    companion object {
        private const val SPLASH_MAX_HOLD_MS = 1_200L
    }
}
