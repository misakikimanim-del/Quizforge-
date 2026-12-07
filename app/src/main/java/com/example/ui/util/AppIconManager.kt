package com.example.ui.util

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import com.example.data.local.AppSettings
import com.example.ui.theme.AppGradientTheme

/**
 * Synchronizes the Android launcher `<activity-alias>` icon with the active gradient theme.
 *
 * IMPORTANT: Disabling an active launcher component while the Activity is in the foreground causes
 * Android 12+ to immediately terminate the running task. Therefore, syncing MUST ONLY run when
 * the app moves to the background (e.g., `MainActivity.onStop()` when `!isChangingConfigurations`),
 * never during foreground Compose interactions or ViewModel initialization.
 */
object AppIconManager {

    private const val ALIAS_ORIGINAL = "com.example.LauncherOriginal"
    private const val ALIAS_WAVE = "com.example.LauncherWave"
    private const val ALIAS_SUNSET = "com.example.LauncherSunset"
    private const val ALIAS_STEEL = "com.example.LauncherSteel"
    private const val ALIAS_EMBER = "com.example.LauncherEmber"
    private const val ALIAS_AURORA = "com.example.LauncherAurora"
    private const val ALIAS_BOTANIC = "com.example.LauncherBotanic"
    private const val ALIAS_MIDNIGHT = "com.example.LauncherMidnight"
    private const val ALIAS_ROSEGOLD = "com.example.LauncherRosegold"

    fun allAliasClassNames(): List<String> = listOf(
        ALIAS_ORIGINAL,
        ALIAS_WAVE,
        ALIAS_SUNSET,
        ALIAS_STEEL,
        ALIAS_EMBER,
        ALIAS_AURORA,
        ALIAS_BOTANIC,
        ALIAS_MIDNIGHT,
        ALIAS_ROSEGOLD
    )

    fun aliasClassNameFor(theme: AppGradientTheme): String = when (theme) {
        AppGradientTheme.ORIGINAL -> ALIAS_ORIGINAL
        AppGradientTheme.WAVE -> ALIAS_WAVE
        AppGradientTheme.SUNSET -> ALIAS_SUNSET
        AppGradientTheme.STEEL -> ALIAS_STEEL
        AppGradientTheme.EMBER -> ALIAS_EMBER
        AppGradientTheme.AURORA -> ALIAS_AURORA
        AppGradientTheme.BOTANIC -> ALIAS_BOTANIC
        AppGradientTheme.MIDNIGHT -> ALIAS_MIDNIGHT
        AppGradientTheme.ROSEGOLD -> ALIAS_ROSEGOLD
    }

    fun effectiveThemeForIcon(appSettings: AppSettings): AppGradientTheme {
        return if (appSettings.useCustomTheme.value) {
            AppGradientTheme.ORIGINAL
        } else {
            appSettings.gradientTheme.value
        }
    }

    private fun isEffectivelyEnabled(
        pm: PackageManager,
        component: ComponentName,
        defaultEnabledInManifest: Boolean
    ): Boolean {
        return when (pm.getComponentEnabledSetting(component)) {
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED -> true
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED -> false
            else -> defaultEnabledInManifest
        }
    }

    fun isSyncNeeded(context: Context, theme: AppGradientTheme): Boolean {
        val pm = context.packageManager
        val pkg = context.packageName
        val targetAlias = aliasClassNameFor(theme)
        return allAliasClassNames().any { alias ->
            val component = ComponentName(pkg, alias)
            val currentlyEnabled = isEffectivelyEnabled(
                pm = pm,
                component = component,
                defaultEnabledInManifest = (alias == ALIAS_ORIGINAL)
            )
            val shouldBeEnabled = (alias == targetAlias)
            currentlyEnabled != shouldBeEnabled
        }
    }

    /**
     * Applies the launcher icon alias change if needed. Call ONLY from background lifecycle hooks
     * (`onStop` when not changing configurations) so the active task is never closed mid-use.
     */
    fun syncLauncherIcon(context: Context, theme: AppGradientTheme) {
        if (!isSyncNeeded(context, theme)) return
        val pm = context.packageManager
        val pkg = context.packageName
        val targetAlias = aliasClassNameFor(theme)

        try {
            // Enable the target alias first so there is always an active launcher component.
            pm.setComponentEnabledSetting(
                ComponentName(pkg, targetAlias),
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP
            )

            allAliasClassNames()
                .filter { it != targetAlias }
                .forEach { alias ->
                    val component = ComponentName(pkg, alias)
                    if (isEffectivelyEnabled(pm, component, defaultEnabledInManifest = (alias == ALIAS_ORIGINAL))) {
                        pm.setComponentEnabledSetting(
                            component,
                            PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                            PackageManager.DONT_KILL_APP
                        )
                    }
                }
        } catch (_: Throwable) {
            // Safe no-op on restricted/test PackageManager implementations
        }
    }

    fun syncPendingLauncherIcon(context: Context) {
        val settings = AppSettings.getInstance(context.applicationContext)
        syncLauncherIcon(context.applicationContext, effectiveThemeForIcon(settings))
    }
}
