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
        val selected = options.first { it.id == selectedId }
        runCatching {
            packageManager.setComponentEnabledSetting(
                ComponentName(packageName, packageName + selected.alias),
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP,
            )
        }
        options.filter { it.id != selectedId }.forEach { option ->
            runCatching {
                packageManager.setComponentEnabledSetting(
                    ComponentName(packageName, packageName + option.alias),
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                    PackageManager.DONT_KILL_APP,
                )
            }
        }
    }
}
