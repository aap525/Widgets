package com.example.appgroupwidget.data

/**
 * A single app shortcut inside a group.
 */
data class AppShortcut(
    val packageName: String,
    val activityClassName: String, // launch component
    val label: String
)

/**
 * A named group of app shortcuts, e.g. "Work", "Home", "Gym".
 */
data class AppGroup(
    val id: String,
    val name: String,
    val apps: List<AppShortcut>
)

enum class RuleType { TIME, LOCATION }

/**
 * A rule that says "when X happens, switch to group groupId".
 * Time rules use start/end minute-of-day + day-of-week bitmask.
 * Location rules use a geofence (lat/lng/radius).
 */
data class SwitchRule(
    val id: String,
    val type: RuleType,
    val targetGroupId: String,
    // TIME fields
    val startMinuteOfDay: Int = 0,   // 0-1439
    val endMinuteOfDay: Int = 0,     // 0-1439
    val daysOfWeek: Set<Int> = emptySet(), // 1=Sunday..7=Saturday (Calendar constants)
    // LOCATION fields
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val radiusMeters: Float = 150f,
    val locationLabel: String = "",
    val enabled: Boolean = true
)

enum class BackgroundType { TRANSPARENT, SOLID, GRADIENT }
enum class PatternType { NONE, DOTS, STRIPES, GRID }

/**
 * Visual customization for a profile's widgets.
 * Colors are stored as ARGB ints (as produced by android.graphics.Color).
 */
data class WidgetAppearance(
    val backgroundType: BackgroundType = BackgroundType.SOLID,
    val color1: Int = 0xFF1E1E2E.toInt(),
    val color2: Int = 0xFF3A3A5C.toInt(), // used when backgroundType == GRADIENT
    val opacityPercent: Int = 80,          // 0-100, applied to the background fill
    val pattern: PatternType = PatternType.NONE,
    val cornerRadiusDp: Int = 16
)

/**
 * A Profile bundles everything that defines "one widget concept": its groups, its
 * switch rules, its look, and its current state. Multiple home-screen widget instances
 * can be bound to the SAME profile (see WidgetBindingStore) so that they always show
 * the same active group and switch together — this is what powers "synced widgets".
 */
data class Profile(
    val id: String,
    val name: String,
    val groups: List<AppGroup> = emptyList(),
    val rules: List<SwitchRule> = emptyList(),
    val appearance: WidgetAppearance = WidgetAppearance(),
    val showManualButton: Boolean = true,
    val activeGroupId: String? = null,
    val manualOverride: Boolean = false
)

