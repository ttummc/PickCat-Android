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
 */
object AppIconManager {
    val options = listOf(
        AppIconOption(
            id = "default",
            alias = ".IconDefault",
            label = "默认",
            preview = R.mipmap.ic_launcher_pickcat_default,
        ),
        AppIconOption(
            id = "transparent",
            alias = ".IconTransparent",
            label = "透明背景",
            preview = R.mipmap.ic_launcher_pickcat_transparent,
        ),
        AppIconOption(
            id = "white",
            alias = ".IconWhite",
            label = "纯白背景",
            preview = R.mipmap.ic_launcher_pickcat_white,
        ),
        AppIconOption(
            id = "grass",
            alias = ".IconGrass",
            label = "草地背景",
            preview = R.mipmap.ic_launcher_pickcat_grass,
        ),
        AppIconOption(
            id = "candy",
            alias = ".IconCandy",
            label = "糖果背景",
            preview = R.mipmap.ic_launcher_pickcat_candy,
        ),
    )

    fun normalize(raw: String): String =
        if (options.any { it.id == raw }) raw else options.first().id

    fun labelOf(raw: String): String =
        options.first { it.id == normalize(raw) }.label

    fun apply(context: Context, raw: String) {
        val selectedId = normalize(raw)
        val packageManager = context.packageManager
        val packageName = context.packageName
        options.forEach { option ->
            val component = ComponentName(packageName, packageName + option.alias)
            val shouldEnable = option.id == selectedId
            val currentEnabled = runCatching {
                packageManager.getActivityInfo(component, 0).enabled
            }.getOrNull()
            if (currentEnabled == shouldEnable) return@forEach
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
