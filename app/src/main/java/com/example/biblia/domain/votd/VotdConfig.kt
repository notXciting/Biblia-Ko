package com.example.biblia.domain.votd

/** How the home-screen widgets are colored. */
enum class WidgetTheme { FOLLOW_APP, DARK, TRANSPARENT }

/** Device-only Verse of the Day reminder/widget state (never exported). */
data class VotdConfig(
    val enabled: Boolean = false,
    val hour: Int = 7,
    val minute: Int = 0,
    val lastNotifiedDay: Long = 0L,
    val widgetTheme: WidgetTheme = WidgetTheme.FOLLOW_APP,
)
