@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.example.biblia.ui.votd

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.biblia.R
import com.example.biblia.di.AppContainer
import com.example.biblia.domain.model.AppSettings
import com.example.biblia.domain.model.HighlightColor
import com.example.biblia.domain.votd.VotdCalendar
import com.example.biblia.ui.KeepAppLocale
import com.example.biblia.ui.components.HighlightPickerRow
import com.example.biblia.ui.settings.SettingsTopBar
import java.text.DateFormat

@Composable
fun VerseOfDayScreen(
    container: AppContainer,
    settings: AppSettings,
    onBack: () -> Unit,
    onOpenBible: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val vm: VerseOfDayViewModel = viewModel(
        factory = viewModelFactory { initializer { VerseOfDayViewModel(container) } },
    )
    val reminder by vm.reminder.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    LaunchedEffect(vm.dayIndex, settings.versionId) { vm.load() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding(),
    ) {
        SettingsTopBar(stringResource(R.string.votd_title), onBack)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 28.dp),
        ) {
            val locale = LocalConfiguration.current.locales[0]
            val date = remember(vm.dayIndex, locale) {
                DateFormat.getDateInstance(DateFormat.LONG, locale)
                    .format(VotdCalendar.dateForDayIndex(vm.dayIndex))
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                IconButton(onClick = vm::previousDay) {
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = stringResource(R.string.votd_previous_day),
                    )
                }
                Text(
                    text = date,
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = vm::nextDay, enabled = !vm.isToday) {
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = stringResource(R.string.votd_next_day),
                    )
                }
            }
            Spacer(Modifier.height(10.dp))

            when {
                vm.loading -> CircularProgressIndicator(Modifier.padding(vertical = 32.dp))
                vm.verse == null -> {
                    Text(
                        text = stringResource(R.string.votd_error),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    TextButton(onClick = vm::load) {
                        Text(stringResource(R.string.action_retry))
                    }
                }
                else -> {
                    val verse = vm.verse
                    if (verse != null) {
                        val highlights by remember(verse.book, verse.chapter) {
                            container.highlightRepository.observeChapter(verse.book, verse.chapter)
                        }.collectAsStateWithLifecycle(initialValue = emptyMap<Int, HighlightColor>())
                        val currentColor = remember(highlights, verse) {
                            (verse.verse..verse.spanEnd).firstNotNullOfOrNull { highlights[it] }
                        }
                        val saved = currentColor != null
                        var showColorSheet by remember(verse) { mutableStateOf(false) }

                        VerseOfDayCard(
                            verse = verse,
                            settings = settings,
                            highlightColor = currentColor,
                            onToggleSaved = {
                                val nowSaved = currentColor == null
                                vm.setSaved(verse, nowSaved)
                                Toast.makeText(
                                    context,
                                    if (nowSaved) R.string.votd_saved_toast else R.string.votd_removed_toast,
                                    Toast.LENGTH_SHORT,
                                ).show()
                            },
                            onPickColor = { showColorSheet = true },
                        )
                        Spacer(Modifier.height(20.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Button(
                                onClick = { vm.openInBible(onOpenBible) },
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            ) {
                                Icon(Icons.AutoMirrored.Outlined.MenuBook, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.votd_open_in_bible),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(verse.shareText()))
                                    Toast.makeText(context, R.string.reader_copied_toast, Toast.LENGTH_SHORT).show()
                                },
                                contentPadding = PaddingValues(0.dp),
                                modifier = Modifier.size(48.dp),
                            ) {
                                Icon(
                                    Icons.Outlined.ContentCopy,
                                    contentDescription = stringResource(R.string.action_copy),
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    val send = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, verse.shareText())
                                    }
                                    context.startActivity(Intent.createChooser(send, null))
                                },
                                contentPadding = PaddingValues(0.dp),
                                modifier = Modifier.size(48.dp),
                            ) {
                                Icon(
                                    Icons.Outlined.Share,
                                    contentDescription = stringResource(R.string.action_share),
                                )
                            }
                        }

                        if (showColorSheet) {
                            ModalBottomSheet(
                                onDismissRequest = { showColorSheet = false },
                                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            ) {
                                KeepAppLocale {
                                    Column(
                                        Modifier
                                            .fillMaxWidth()
                                            .navigationBarsPadding()
                                            .padding(horizontal = 24.dp, vertical = 12.dp),
                                    ) {
                                        Text(
                                            text = stringResource(R.string.votd_highlight_color_title),
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                        Spacer(Modifier.height(16.dp))
                                        HighlightPickerRow(
                                            active = currentColor,
                                            anyHighlighted = saved,
                                            onHighlight = { color ->
                                                showColorSheet = false
                                                vm.setSaved(verse, true, color)
                                            },
                                            onRemove = {
                                                showColorSheet = false
                                                vm.setSaved(verse, false)
                                                Toast.makeText(
                                                    context,
                                                    R.string.votd_removed_toast,
                                                    Toast.LENGTH_SHORT,
                                                ).show()
                                            },
                                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                                        )
                                        Spacer(Modifier.height(8.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(28.dp))
            VotdReminderSection(
                config = reminder,
                onEnabledChange = vm::setReminderEnabled,
                onTimeChange = vm::setReminderTime,
                onTest = vm::testNotification,
                canTest = vm.verse != null,
            )
        }
    }
}
