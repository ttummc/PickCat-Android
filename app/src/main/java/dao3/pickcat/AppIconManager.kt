package dao3.pickcat

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import androidx.annotation.DrawableRes

data class AppIconOption(
    val id: String,
    val alias: String,
    val label: String,
    @DrawableRes val preview: Int,
)

/**
 * Switches the launcher icon by enabling one activity-alias and disabling the rest.
 * Exactly one launcher entry stays enabled after a switch, so the launcher shows
 * the selected icon instead of keeping the previous one around.
 *
 * Note: activity-alias class names are relative to the manifest package
 * (`dao3.pickcat`), not to the applicationId (`fun.dao3.pickcat`).
 */
object AppIconManager {
    private val componentPackage: String =
        MainActivity::class.java.name.substringBeforeLast('.')

    val options = listOf(
        AppIconOption("default", ".IconDefault", "默认", R.mipmap.ic_launcher_pickcat_default),
        AppIconOption("transparent", ".IconTransparent", "透明背景", R.mipmap.ic_launcher_pickcat_transparent),
        AppIconOption("white", ".IconWhite", "纯白背景", R.mipmap.ic_launcher_pickcat_white),
        AppIconOption("grass", ".IconGrass", "草地背景", R.mipmap.ic_launcher_pickcat_grass),
        AppIconOption("candy", ".IconCandy", "糖果背景", R.mipmap.ic_launcher_pickcat_candy),
        AppIconOption("logo_dark", ".IconLogoDark", "深色标志", R.mipmap.ic_launcher_pickcat_logo_dark),
        AppIconOption("logo_light", ".IconLogoLight", "浅色标志", R.mipmap.ic_launcher_pickcat_logo_light),
        AppIconOption("night", ".IconNight", "月夜背景", R.mipmap.ic_launcher_pickcat_night),
        AppIconOption("night_dark", ".IconNightDark", "夜间背景", R.mipmap.ic_launcher_pickcat_night_dark),
        AppIconOption("star_night", ".IconStarNight", "星空背景", R.mipmap.ic_launcher_pickcat_star_night),
        AppIconOption("rainbow", ".IconRainbow", "彩虹背景", R.mipmap.ic_launcher_pickcat_rainbow),
        AppIconOption("forest", ".IconForest", "森林背景", R.mipmap.ic_launcher_pickcat_forest),
        AppIconOption("underwater", ".IconUnderwater", "海底背景", R.mipmap.ic_launcher_pickcat_underwater),
    )

    fun normalize(raw: String): String =
        if (options.any { it.id == raw }) raw else options.first().id

    fun labelOf(raw: String): String =
        options.first { it.id == normalize(raw) }.label

    fun apply(context: Context, raw: String) {
        val selectedId = normalize(raw)
        val packageManager = context.packageManager
        options.forEach { option ->
            val component = ComponentName(
                context.packageName,
                componentPackage + option.alias,
            )
            val shouldEnable = option.id == selectedId
            // Always write the state. getActivityInfo().enabled reflects the manifest
            // value, not the component enabled setting, so it cannot be used to skip.
            runCatching {
                packageManager.setComponentEnabledSetting(
                    component,
                    if (shouldEnable) {
                        PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                    } else {
                        PackageManager.COMPONENT_ENABLED_STATE_DISABLED
                    },
                    PackageManager.DONT_KILL_APP,
                )
            }
        }
    }
}
