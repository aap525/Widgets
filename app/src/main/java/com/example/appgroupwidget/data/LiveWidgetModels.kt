package com.example.appgroupwidget.data

/**
 * A real, live Android widget (e.g. weather, calendar) that this app is hosting via
 * AppWidgetHost. appWidgetId is the id the OS assigned when we bound this widget —
 * it's what you pass to AppWidgetHost.createView() to actually render it.
 */
data class HostedWidget(
    val appWidgetId: Int,
    val providerPackage: String,
    val providerClassName: String,
    val label: String
)

/**
 * A named set of real widgets shown together on the live-widget dashboard, e.g.
 * "Morning" = weather widget + calendar widget stacked together.
 */
data class LiveWidgetGroup(
    val id: String,
    val name: String,
    val widgets: List<HostedWidget> = emptyList()
)

/**
 * Like Profile, but for the in-app live-widget dashboard instead of the home-screen
 * app-shortcut widget. Bundles groups of real widgets + switch rules (time/location)
 * + the currently active group.
 */
data class LiveWidgetProfile(
    val id: String,
    val name: String,
    val groups: List<LiveWidgetGroup> = emptyList(),
    val rules: List<SwitchRule> = emptyList(),
    val showManualButton: Boolean = true,
    val activeGroupId: String? = null,
    val manualOverride: Boolean = false
)
