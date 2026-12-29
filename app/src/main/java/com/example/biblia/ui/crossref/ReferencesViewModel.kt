package com.example.biblia.ui.crossref

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.sqlite.db.SimpleSQLiteQuery
import com.example.biblia.di.AppContainer
import com.example.biblia.di.openInReader
import com.example.biblia.domain.crossref.CrossRefCursor
import com.example.biblia.domain.crossref.CrossRefFilter
import com.example.biblia.domain.crossref.CrossRefParser
import com.example.biblia.domain.crossref.CrossRefQuery
import com.example.biblia.domain.crossref.CrossRefSort
import com.example.biblia.domain.crossref.TestamentFilter
import com.example.biblia.data.catalog.BookCatalog
import com.example.biblia.data.crossref.CrossRefEntity
import com.example.biblia.domain.model.Verse
import com.example.biblia.domain.reference.ReferenceFormatter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** One row of the references browser: source verse, resolved target and votes. */
data class ReferenceRow(
    val id: Long,
    val sourceKey: Int,
    val sourceLabel: String,
    val targetLabel: String,
    val text: String,
    val votes: Int,
    val book: Int,
    val chapter: Int,
    val verse: Int,
)

/**
 * References browser: keyset-paged over the whole cross-refs table, filtered
 * by sort, testament, source book, minimum votes and (when opened from the
 * verse panel) one source verse. Pages are resolved to the current version.
 */
class ReferencesViewModel(
    private val container: AppContainer,
    private val versionId: String,
    initialSourceKey: Int?,
) : ViewModel() {

    var sort by mutableStateOf(CrossRefSort.TOP_VOTES); private set
    var filter by mutableStateOf(CrossRefFilter(sourceKey = initialSourceKey)); private set
    var items by mutableStateOf<List<ReferenceRow>>(emptyList()); private set
    var ready by mutableStateOf(false); private set
    var loading by mutableStateOf(true); private set
    var loadingMore by mutableStateOf(false); private set
    var endReached by mutableStateOf(false); private set
    var total by mutableStateOf(0); private set

    /** "Juan 3:16" while the from-verse chip is active, else null. */
    var fromVerseLabel by mutableStateOf(sourceKeyLabel(initialSourceKey)); private set

    private val dao = container.crossRefDatabase.crossRefDao()
    private val repo = container.crossRefRepository
    private var cursor: CrossRefCursor? = null
    private var job: Job? = null
    private var countJob: Job? = null

    init {
        viewModelScope.launch {
            container.crossRefImporter.ready.collect { isReady ->
                ready = isReady
                if (isReady) {
                    reload()
                    countJob?.cancel()
                    countJob = viewModelScope.launch(Dispatchers.IO) { total = runCatching { dao.count() }.getOrDefault(0) }
                }
            }
        }
    }

    fun selectSort(value: CrossRefSort) {
        if (value != sort) {
            sort = value
            reload()
        }
    }

    fun setTestament(value: TestamentFilter) {
        if (value != filter.testament) update(filter.copy(testament = value))
    }

    fun setSourceBook(book: Int?) {
        if (book != filter.sourceBook) update(filter.copy(sourceBook = book))
    }

    fun setMinVotes(votes: Int) {
        if (votes != filter.minVotes) update(filter.copy(minVotes = votes))
    }

    fun clearSourceKey() {
        if (filter.sourceKey != null) update(filter.copy(sourceKey = null))
    }

    private fun update(next: CrossRefFilter) {
        filter = next
        fromVerseLabel = sourceKeyLabel(next.sourceKey)
        reload()
    }

    private fun sourceKeyLabel(key: Int?): String? {
        if (key == null) return null
        val (book, chapter, verse) = CrossRefParser.decode(key)
        return ReferenceFormatter.format(BookCatalog.book(book).displayName, chapter, listOf(verse))
    }

    /** Next page, called when the list nears its end. */
    fun loadMore() {
        if (loading || loadingMore || endReached || !ready) return
        loadPage(reset = false)
    }

    private fun reload() {
        job?.cancel()
        loadingMore = false
        items = emptyList()
        cursor = null
        endReached = false
        loading = true
        if (!ready) return
        loadPage(reset = true)
    }

    private fun loadPage(reset: Boolean) {
        val pageFilter = filter
        val pageSort = sort
        val startAfter = if (reset) null else cursor
        if (!reset) loadingMore = true
        job = viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                val chapters = HashMap<Pair<Int, Int>, List<Verse>>()
                val out = ArrayList<ReferenceRow>()
                var after = startAfter
                var fetched: List<CrossRefEntity>
                do {
                    val (sql, args) = CrossRefQuery.pageSql(pageFilter, pageSort, after, PAGE_SIZE)
                    fetched = dao.page(SimpleSQLiteQuery(sql, args.toTypedArray()))
                    for (entity in fetched) {
                        val item = repo.resolve(versionId, entity, chapters) ?: continue
                        val (book, chapter, verse) = CrossRefParser.decode(entity.sourceKey)
                        out += ReferenceRow(
                            id = entity.id,
                            sourceKey = entity.sourceKey,
                            sourceLabel = ReferenceFormatter.format(BookCatalog.book(book).displayName, chapter, listOf(verse)),
                            targetLabel = item.label,
                            text = item.text,
                            votes = entity.votes,
                            book = item.book,
                            chapter = item.chapter,
                            verse = item.verse,
                        )
                    }
                    fetched.lastOrNull()?.let { after = CrossRefCursor(it.votes, it.sourceKey, it.id) }
                } while (fetched.size == PAGE_SIZE && out.isEmpty())
                Triple(out, after, fetched.size < PAGE_SIZE)
            }
            // A filter/sort change cancels this job; ignore anything that slipped through.
            if (pageFilter != filter || pageSort != sort) return@launch
            val (rows, after, done) = result
            cursor = after
            endReached = done
            items = items + rows
            loading = false
            loadingMore = false
        }
    }

    /** Opens the target verse in the reader, then leaves this screen ([onOpened]). */
    fun open(row: ReferenceRow, onOpened: () -> Unit) {
        viewModelScope.launch {
            runCatching { container.openInReader(versionId, row.book, row.chapter, row.verse) }
            onOpened()
        }
    }

    private companion object {
        const val PAGE_SIZE = 100
    }
}
