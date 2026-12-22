package me.capcom.smsgateway.helpers

/**
 * Where each manufacturer hides the switch that lets an app start itself again
 * after the phone killed it.
 *
 * Android has no standard intent for autostart: every skin ships its own
 * activity, and a phone that has renamed or removed it throws
 * ActivityNotFoundException, which the caller handles by falling back to the
 * app's own settings page. Keeping the table here, as plain data, is what makes
 * it unit-testable without a phone.
 */
object AutostartHelper {

    data class Target(val packageName: String, val className: String)

    private val targets: Map<String, Target> = mapOf(
        "xiaomi" to Target(
            "com.miui.securitycenter",
            "com.miui.permcenter.autostart.AutoStartManagementActivity",
        ),
        "redmi" to Target(
            "com.miui.securitycenter",
            "com.miui.permcenter.autostart.AutoStartManagementActivity",
        ),
        "poco" to Target(
            "com.miui.securitycenter",
            "com.miui.permcenter.autostart.AutoStartManagementActivity",
        ),
        "oppo" to Target(
            "com.coloros.safecenter",
            "com.coloros.safecenter.permission.startup.StartupAppListActivity",
        ),
        "realme" to Target(
            "com.coloros.safecenter",
            "com.coloros.safecenter.permission.startup.StartupAppListActivity",
        ),
        "vivo" to Target(
            "com.vivo.permissionmanager",
            "com.vivo.permissionmanager.activity.BgStartUpManagerActivity",
        ),
        "iqoo" to Target(
            "com.vivo.permissionmanager",
            "com.vivo.permissionmanager.activity.BgStartUpManagerActivity",
        ),
        "huawei" to Target(
            "com.huawei.systemmanager",
            "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity",
        ),
        "honor" to Target(
            "com.huawei.systemmanager",
            "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity",
        ),
        "samsung" to Target(
            "com.samsung.android.lool",
            "com.samsung.android.sm.ui.battery.BatteryActivity",
        ),
        "oneplus" to Target(
            "com.oneplus.security",
            "com.oneplus.security.chainlaunch.view.ChainLaunchAppListActivity",
        ),
        "asus" to Target(
            "com.asus.mobilemanager",
            "com.asus.mobilemanager.autostart.AutoStartActivity",
        ),
    )

    /** The autostart screen for this phone, or null when it needs none. */
    fun targetFor(manufacturer: String?): Target? =
        targets[manufacturer?.trim()?.lowercase()]

    /** True when this phone has a separate autostart switch worth pointing at. */
    fun needsAutostartHint(manufacturer: String?): Boolean =
        targetFor(manufacturer) != null
}
