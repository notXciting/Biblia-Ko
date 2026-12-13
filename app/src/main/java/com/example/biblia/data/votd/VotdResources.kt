package com.example.biblia.data.votd

import android.annotation.SuppressLint
import android.content.Context
import android.content.res.Configuration
import java.util.Locale

/** A context whose resources resolve in the app's UI language (widgets/workers). */
@SuppressLint("AppBundleLocaleChanges") // In-app language; this app is not shipped as an App Bundle.
fun localizedContext(context: Context, localeTag: String): Context {
    val locale = Locale.forLanguageTag(localeTag)
    val config = Configuration(context.resources.configuration).apply { setLocale(locale) }
    return context.createConfigurationContext(config)
}
