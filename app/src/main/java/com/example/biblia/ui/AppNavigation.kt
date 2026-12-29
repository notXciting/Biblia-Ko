package com.example.biblia.ui

import android.util.Log
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.biblia.BuildConfig
import com.example.biblia.di.AppContainer
import com.example.biblia.domain.backup.AutoBackupConfig
import com.example.biblia.domain.card.parseVerseCardArgs
import com.example.biblia.domain.card.verseCardVersesArg
import com.example.biblia.domain.model.AppSettings
import com.example.biblia.ui.bibles.ManageBiblesScreen
import com.example.biblia.ui.card.VerseCardScreen
import com.example.biblia.ui.crossref.ReferencesScreen
import com.example.biblia.ui.notes.StudyScreen
import com.example.biblia.ui.reader.ReaderScreen
import com.example.biblia.ui.selection.SelectionScreen
import com.example.biblia.ui.settings.LicensesScreen
import com.example.biblia.ui.settings.SettingsPage
import com.example.biblia.ui.settings.SettingsPageScreen
import com.example.biblia.ui.settings.SettingsScreen
import com.example.biblia.ui.votd.VerseOfDayScreen

private const val TAG = "VERSE_NAV"

/** Routes: reader <-> selection, reader -> settings / notes / bibles. */
object Routes {
    const val READER = "reader"
    const val SELECTION = "selection"
    const val SETTINGS = "settings"
    const val NOTES = "notes"
    const val BIBLES = "bibles"
    const val LICENSES = "licenses"
    const val VERSE_OF_DAY = "verse-of-day"
    const val REFERENCES = "cross-refs"
    const val VERSE_CARD = "verse-card/{book}/{chapter}/{verses}"

    /** Route to the verse card for [verses] of one chapter; "16,17". */
    fun verseCard(book: Int, chapter: Int, verses: Collection<Int>): String =
        "verse-card/$book/$chapter/" + verseCardVersesArg(verses)
}

/** Material "emphasized decelerate" / "accelerate" curves. */
private val Decelerate = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)
private val Accelerate = CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f)
private const val ENTER_MS = 280
private const val EXIT_MS = 180

/**
 * App navigation host. The reader is the base layer: it stays fully visible
 * underneath while Selection (slides up) and Settings (slides in from the
 * side) animate over it, so popping back after a verse pick reveals the
 * reader already positioned on the target verse.
 */
@Composable
fun BibleNavHost(container: AppContainer, settings: AppSettings, modifier: Modifier = Modifier) {
    val navController = rememberNavController()
    // A notification or widget may ask for the Verse of the Day page.
    val verseOfDayRequested by container.navigationBus.verseOfDay.collectAsStateWithLifecycle()
    LaunchedEffect(verseOfDayRequested) {
        if (verseOfDayRequested) {
            navController.navigate(Routes.VERSE_OF_DAY) { launchSingleTop = true }
            container.navigationBus.consumeVerseOfDay()
        }
    }
    NavHost(
        navController = navController,
        startDestination = Routes.READER,
        modifier = modifier,
    ) {
        composable(
            Routes.READER,
            exitTransition = { ExitTransition.KeepUntilTransitionsFinished },
            popEnterTransition = { EnterTransition.None },
        ) {
            ReaderScreen(
                container = container,
                settings = settings,
                onOpenSelection = { navController.navigate(Routes.SELECTION) },
                onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                onOpenNotes = { navController.navigate(Routes.NOTES) },
                onOpenVerseOfDay = { navController.navigate(Routes.VERSE_OF_DAY) },
                onOpenBibles = { navController.navigate(Routes.BIBLES) },
                onOpenReferences = { sourceKey -> navController.navigate(Routes.REFERENCES + "?sourceKey=" + sourceKey) },
                onOpenCard = { book, chapter, verses -> navController.navigate(Routes.verseCard(book, chapter, verses)) },
            )
        }
        composable(
            Routes.SELECTION,
            enterTransition = {
                slideInVertically(tween(ENTER_MS, easing = Decelerate)) { it / 10 } +
                    fadeIn(tween(ENTER_MS / 2))
            },
            popExitTransition = {
                slideOutVertically(tween(EXIT_MS, easing = Accelerate)) { it / 10 } +
                    fadeOut(tween(EXIT_MS))
            },
        ) {
            SelectionScreen(
                container = container,
                settings = settings,
                onBack = { navController.popBackStack() },
                onVerseSelected = {
                    if (BuildConfig.DEBUG) Log.d(TAG, "Verse selected -> popBackStack to reader")
                    navController.popBackStack(Routes.READER, inclusive = false)
                },
                onChapterSelected = {
                    if (BuildConfig.DEBUG) Log.d(TAG, "Chapter selected -> popBackStack to reader")
                    navController.popBackStack(Routes.READER, inclusive = false)
                },
            )
        }
        composable(
            Routes.SETTINGS,
            enterTransition = {
                slideInHorizontally(tween(ENTER_MS, easing = Decelerate)) { it / 8 } +
                    fadeIn(tween(ENTER_MS / 2))
            },
            popExitTransition = {
                slideOutHorizontally(tween(EXIT_MS, easing = Accelerate)) { it / 8 } +
                    fadeOut(tween(EXIT_MS))
            },
        ) {
            val autoBackup by container.settingsRepository.autoBackup.config
                .collectAsStateWithLifecycle(initialValue = AutoBackupConfig())
            SettingsScreen(
                settings = settings,
                autoBackup = autoBackup,
                onBack = { navController.popBackStack() },
                onOpenPage = { navController.navigate(Routes.SETTINGS + "/" + it.name) },
            )
        }
        composable(
            Routes.SETTINGS + "/{page}",
            enterTransition = {
                slideInHorizontally(tween(ENTER_MS, easing = Decelerate)) { it / 8 } +
                    fadeIn(tween(ENTER_MS / 2))
            },
            popExitTransition = {
                slideOutHorizontally(tween(EXIT_MS, easing = Accelerate)) { it / 8 } +
                    fadeOut(tween(EXIT_MS))
            },
        ) { entry ->
            SettingsPageScreen(
                container = container,
                settings = settings,
                page = SettingsPage.of(entry.arguments?.getString("page")),
                onBack = { navController.popBackStack() },
                onOpenLicenses = { navController.navigate(Routes.LICENSES) },
            )
        }
        composable(
            Routes.LICENSES,
            enterTransition = {
                slideInHorizontally(tween(ENTER_MS, easing = Decelerate)) { it / 8 } +
                    fadeIn(tween(ENTER_MS / 2))
            },
            popExitTransition = {
                slideOutHorizontally(tween(EXIT_MS, easing = Accelerate)) { it / 8 } +
                    fadeOut(tween(EXIT_MS))
            },
        ) {
            LicensesScreen(onBack = { navController.popBackStack() })
        }
        composable(
            Routes.BIBLES,
            enterTransition = {
                slideInHorizontally(tween(ENTER_MS, easing = Decelerate)) { it / 8 } +
                    fadeIn(tween(ENTER_MS / 2))
            },
            popExitTransition = {
                slideOutHorizontally(tween(EXIT_MS, easing = Accelerate)) { it / 8 } +
                    fadeOut(tween(EXIT_MS))
            },
        ) {
            ManageBiblesScreen(container = container, settings = settings, onBack = { navController.popBackStack() })
        }
        composable(
            Routes.NOTES,
            enterTransition = {
                slideInHorizontally(tween(ENTER_MS, easing = Decelerate)) { it / 8 } +
                    fadeIn(tween(ENTER_MS / 2))
            },
            popExitTransition = {
                slideOutHorizontally(tween(EXIT_MS, easing = Accelerate)) { it / 8 } +
                    fadeOut(tween(EXIT_MS))
            },
        ) {
            StudyScreen(
                container = container,
                settings = settings,
                onBack = { navController.popBackStack() },
                // "Go to verse": the request is already on the bus, the reader applies it.
                onOpenReader = { navController.popBackStack(Routes.READER, inclusive = false) },
            )
        }
        composable(
            Routes.VERSE_OF_DAY,
            enterTransition = {
                slideInHorizontally(tween(ENTER_MS, easing = Decelerate)) { it / 8 } +
                    fadeIn(tween(ENTER_MS / 2))
            },
            popExitTransition = {
                slideOutHorizontally(tween(EXIT_MS, easing = Accelerate)) { it / 8 } +
                    fadeOut(tween(EXIT_MS))
            },
        ) {
            VerseOfDayScreen(
                container = container,
                settings = settings,
                onBack = { navController.popBackStack() },
                onOpenBible = { navController.popBackStack(Routes.READER, inclusive = false) },
            )
        }
        composable(
            Routes.REFERENCES + "?sourceKey={sourceKey}",
            enterTransition = {
                slideInHorizontally(tween(ENTER_MS, easing = Decelerate)) { it / 8 } +
                    fadeIn(tween(ENTER_MS / 2))
            },
            popExitTransition = {
                slideOutHorizontally(tween(EXIT_MS, easing = Accelerate)) { it / 8 } +
                    fadeOut(tween(EXIT_MS))
            },
        ) { entry ->
            ReferencesScreen(
                container = container,
                settings = settings,
                sourceKey = entry.arguments?.getString("sourceKey")?.toIntOrNull(),
                onBack = { navController.popBackStack() },
                onOpenReader = { navController.popBackStack(Routes.READER, inclusive = false) },
            )
        }
        composable(
            Routes.VERSE_CARD,
            enterTransition = {
                slideInHorizontally(tween(ENTER_MS, easing = Decelerate)) { it / 8 } +
                    fadeIn(tween(ENTER_MS / 2))
            },
            popExitTransition = {
                slideOutHorizontally(tween(EXIT_MS, easing = Accelerate)) { it / 8 } +
                    fadeOut(tween(EXIT_MS))
            },
        ) { entry ->
            VerseCardScreen(
                container = container,
                settings = settings,
                args = parseVerseCardArgs(
                    entry.arguments?.getString("book"),
                    entry.arguments?.getString("chapter"),
                    entry.arguments?.getString("verses"),
                ),
                onBack = { navController.popBackStack() },
            )
        }
    }
}
