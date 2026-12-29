@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.foundation.layout.ExperimentalLayoutApi::class,
)

package com.example.biblia.ui.crossref

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.biblia.R
import com.example.biblia.data.catalog.BookCatalog
import com.example.biblia.di.AppContainer
import com.example.biblia.domain.crossref.CrossRefSort
import com.example.biblia.domain.crossref.TestamentFilter
import com.example.biblia.domain.model.AppSettings
import com.example.biblia.domain.model.CrossRefFont
import com.example.biblia.ui.KeepAppLocale

/**
 * "Mga Kaugnay na Talata": the whole cross-reference table, 100 rows at a
 * time. Filters: sort (votes / canon), testament, source book, minimum votes,
 * and - when opened from the verse panel - a removable "from verse" chip.
 * Tapping a row opens its target verse in the reader.
 */
@Composable
fun ReferencesScreen(
    container: AppContainer,
    settings: AppSettings,
    sourceKey: Int?,
    onBack: () -> Unit,
    onOpenReader: () -> Unit,
) {
    val vm: ReferencesViewModel = viewModel(
        factory = viewModelFactory { initializer { ReferencesViewModel(container, settings.versionId, sourceKey) } },
    )
    val items = vm.items
    var bookPicker by rememberSaveable { mutableStateOf(false) }
    var votesMenu by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).statusBarsPadding()) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 6.dp)) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.action_back)) }
            Text(
                text = stringResource(R.string.references_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
            )
        }
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = vm.sort == CrossRefSort.TOP_VOTES,
                    onClick = { vm.selectSort(CrossRefSort.TOP_VOTES) },
                    label = { Text(stringResource(R.string.references_sort_votes)) },
                )
                FilterChip(
                    selected = vm.sort == CrossRefSort.CANON,
                    onClick = { vm.selectSort(CrossRefSort.CANON) },
                    label = { Text(stringResource(R.string.references_sort_canon)) },
                )
                TestamentFilter.entries.forEach { testament ->
                    FilterChip(
                        selected = vm.filter.testament == testament,
                        onClick = { vm.setTestament(testament) },
                        label = { Text(stringResource(testamentLabel(testament))) },
                    )
                }
                FilterChip(
                    selected = vm.filter.sourceBook != null,
                    onClick = { bookPicker = true },
                    label = {
                        Text(
                            vm.filter.sourceBook?.let { BookCatalog.book(it).displayName }
                                ?: stringResource(R.string.references_book_all),
                        )
                    },
                    leadingIcon = { Icon(Icons.AutoMirrored.Outlined.MenuBook, contentDescription = null, modifier = Modifier.size(FilterChipDefaults.IconSize)) },
                )
                Box {
                    FilterChip(
                        selected = vm.filter.minVotes > 0,
                        onClick = { votesMenu = true },
                        label = { Text(minVotesLabel(vm.filter.minVotes)) },
                        trailingIcon = { Icon(Icons.Outlined.ExpandMore, contentDescription = null, modifier = Modifier.size(FilterChipDefaults.IconSize)) },
                    )
                    DropdownMenu(expanded = votesMenu, onDismissRequest = { votesMenu = false }) {
                        listOf(0, 10, 50, 100).forEach { votes ->
                            DropdownMenuItem(
                                text = { Text(minVotesLabel(votes)) },
                                onClick = {
                                    votesMenu = false
                                    vm.setMinVotes(votes)
                                },
                            )
                        }
                    }
                }
                vm.fromVerseLabel?.let { label ->
                    InputChip(
                        selected = true,
                        onClick = { vm.clearSourceKey() },
                        label = { Text(stringResource(R.string.references_from_verse, label)) },
                        trailingIcon = {
                            Icon(
                                Icons.Outlined.Close,
                                contentDescription = stringResource(R.string.cd_references_clear_verse),
                                modifier = Modifier.size(FilterChipDefaults.IconSize),
                            )
                        },
                    )
                }
            }
        }
        when {
            !vm.ready -> CenteredMessage(stringResource(R.string.references_loading))
            vm.loading && items.isEmpty() -> Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            items.isEmpty() -> CenteredMessage(stringResource(R.string.references_empty))
            else -> ReferenceList(vm, items, settings.crossRefFont, { row -> vm.open(row, onOpenReader) }, Modifier.fillMaxWidth().weight(1f))
        }
    }
    if (bookPicker) {
        BookPickerSheet(
            selected = vm.filter.sourceBook,
            onSelect = { book ->
                bookPicker = false
                vm.setSourceBook(book)
            },
            onDismiss = { bookPicker = false },
        )
    }
}

@Composable
private fun CenteredMessage(text: String) {
    Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
        Text(text, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
    }
}

@Composable
private fun ReferenceList(vm: ReferencesViewModel, items: List<ReferenceRow>, font: CrossRefFont, onOpen: (ReferenceRow) -> Unit, modifier: Modifier = Modifier) {
    val listState = rememberLazyListState()
    // Re-keyed on the item count: a plain remember would keep comparing against
    // the first page's size and keep requesting every remaining page at once.
    val itemCount = items.size
    val shouldLoadMore by remember(itemCount) {
        derivedStateOf {
            val last = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
            last >= itemCount - LOAD_MORE_DISTANCE
        }
    }
    LaunchedEffect(shouldLoadMore, items.size) {
        if (shouldLoadMore) vm.loadMore()
    }
    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(top = 4.dp, bottom = 12.dp),
        modifier = modifier.navigationBarsPadding(),
    ) {
        items(items, key = { it.id }) { row ->
            ReferenceRowView(row, font, onClick = { onOpen(row) })
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
        if (vm.loadingMore) {
            item {
                Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(Modifier.size(28.dp))
                }
            }
        }
        if (vm.endReached && vm.total > 0) {
            item {
                Text(
                    text = stringResource(R.string.references_credit, vm.total),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                )
            }
        }
    }
}

@Composable
private fun ReferenceRowView(row: ReferenceRow, font: CrossRefFont, onClick: () -> Unit) {
    val serif = font == CrossRefFont.SERIF_ITALIC
    Column(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = row.sourceLabel,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = stringResource(R.string.references_votes, row.votes),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(horizontal = 6.dp, vertical = 2.dp),
            )
        }
        Text(
            text = row.targetLabel,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(top = 2.dp),
        )
        Text(
            text = row.text,
            style = MaterialTheme.typography.bodyMedium,
            fontFamily = if (serif) FontFamily.Serif else FontFamily.SansSerif,
            fontStyle = if (serif) FontStyle.Italic else FontStyle.Normal,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 2.dp),
        )
    }
}

/** Source-book picker: "All books" plus every book in canonical order. */
@Composable
private fun BookPickerSheet(selected: Int?, onSelect: (Int?) -> Unit, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
        KeepAppLocale {
            Column(Modifier.fillMaxWidth().navigationBarsPadding()) {
                Text(
                    text = stringResource(R.string.references_book_picker_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                )
                LazyColumn(Modifier.fillMaxWidth().heightIn(max = 520.dp)) {
                    item(key = "all") {
                        BookOption(stringResource(R.string.references_book_all), selected == null) { onSelect(null) }
                    }
                    items(BookCatalog.books, key = { it.number }) { book ->
                        BookOption(book.displayName, selected == book.number) { onSelect(book.number) }
                    }
                }
            }
        }
    }
}

@Composable
private fun BookOption(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 12.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            modifier = Modifier.weight(1f),
        )
        if (selected) {
            Icon(Icons.Outlined.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun minVotesLabel(votes: Int): String =
    if (votes == 0) stringResource(R.string.references_min_votes_all)
    else stringResource(R.string.references_min_votes, votes)

private fun testamentLabel(testament: TestamentFilter): Int = when (testament) {
    TestamentFilter.ALL -> R.string.references_testament_all
    TestamentFilter.OLD -> R.string.references_testament_ot
    TestamentFilter.NEW -> R.string.references_testament_nt
}

private const val LOAD_MORE_DISTANCE = 20
