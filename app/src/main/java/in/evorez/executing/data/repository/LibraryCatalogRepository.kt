package `in`.evorez.executing.data.repository

import android.content.Context
import `in`.evorez.executing.data.db.BookReadingStateEntity
import `in`.evorez.executing.domain.model.BookCategory
import `in`.evorez.executing.domain.model.BookCatalogItem
import `in`.evorez.executing.domain.model.BookContent
import `in`.evorez.executing.domain.model.LibrarySortOrder
import `in`.evorez.executing.domain.model.ReadingDepth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.InputStream
import kotlin.math.ceil

/**
 * Lazy offline catalog & book content loader backed by compressed APK assets (`assets/library/`).
 * Maintains a strictly bounded LRU cache (max 2 parsed books) so opening Home or scrolling the
 * Library never decodes the entire catalog into RAM.
 */
class LibraryCatalogRepository(
    private val assetOpener: (String) -> InputStream
) {
    constructor(context: Context) : this({ path -> context.applicationContext.assets.open(path) })

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    @Volatile
    private var cachedCatalog: List<BookCatalogItem>? = null

    private val bookCacheLock = Any()
    private val bookCache = object : LinkedHashMap<String, BookContent>(4, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, BookContent>?): Boolean =
            size > MAX_CACHED_BOOKS
    }

    suspend fun getCatalog(): List<BookCatalogItem> {
        cachedCatalog?.let { return it }
        return withContext(Dispatchers.IO) {
            cachedCatalog?.let { return@withContext it }
            val text = assetOpener("library/catalog.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
            val parsed = json.decodeFromString<List<BookCatalogItem>>(text)
            cachedCatalog = parsed
            parsed
        }
    }

    suspend fun getBook(bookId: String): BookContent? {
        if (!SAFE_BOOK_ID_REGEX.matches(bookId)) return null
        synchronized(bookCacheLock) {
            bookCache[bookId]?.let { return it }
        }
        return withContext(Dispatchers.IO) {
            synchronized(bookCacheLock) {
                bookCache[bookId]?.let { return@withContext it }
            }
            val parsed = runCatching {
                assetOpener("library/books/$bookId.json").bufferedReader(Charsets.UTF_8).use {
                    json.decodeFromString<BookContent>(it.readText())
                }
            }.getOrNull() ?: return@withContext null
            synchronized(bookCacheLock) {
                bookCache[bookId] = parsed
            }
            parsed
        }
    }

    fun clearBookCache() {
        synchronized(bookCacheLock) {
            bookCache.clear()
        }
    }

    fun cachedBookCount(): Int = synchronized(bookCacheLock) { bookCache.size }

    companion object {
        const val MAX_CACHED_BOOKS = 2
        const val AVERAGE_READING_WPM = 210
        private val SAFE_BOOK_ID_REGEX = Regex("^[a-z0-9_]{1,64}$")

        fun wordCountForDepth(item: BookCatalogItem, depth: ReadingDepth): Int = when (depth) {
            ReadingDepth.QUICK -> item.quickWordCount
            ReadingDepth.STANDARD -> item.standardWordCount
            ReadingDepth.DEEPER -> item.deeperWordCount
        }.coerceAtLeast(0)

        fun estimateReadingMinutes(wordCount: Int, wpm: Int = AVERAGE_READING_WPM): Int {
            if (wordCount <= 0) return 0
            return ceil(wordCount.toDouble() / wpm.coerceAtLeast(100)).toInt().coerceAtLeast(1)
        }

        fun estimateRemainingMinutes(totalWordCount: Int, progressFraction: Float): Int {
            val clamped = progressFraction.coerceIn(0f, 1f)
            val remainingWords = (totalWordCount * (1f - clamped)).toInt()
            if (remainingWords <= 0) return 0
            return estimateReadingMinutes(remainingWords)
        }

        fun filterAndSort(
            catalog: List<BookCatalogItem>,
            statesByBookId: Map<String, BookReadingStateEntity>,
            query: String,
            category: BookCategory?,
            sortOrder: LibrarySortOrder,
            favouritesOnly: Boolean = false,
            completedOnly: Boolean = false
        ): List<BookCatalogItem> {
            val q = query.trim().lowercase()
            val filtered = catalog.filter { book ->
                val state = statesByBookId[book.id]
                val matchesQuery = q.isEmpty() ||
                    book.title.lowercase().contains(q) ||
                    book.author.lowercase().contains(q) ||
                    book.category.label.lowercase().contains(q) ||
                    book.overview.lowercase().contains(q)
                val matchesCategory = category == null || book.category == category
                val matchesFav = !favouritesOnly || (state?.isFavourite == true)
                val matchesDone = !completedOnly || (state?.isCompleted == true)
                matchesQuery && matchesCategory && matchesFav && matchesDone
            }
            return when (sortOrder) {
                LibrarySortOrder.RECENTLY_OPENED -> filtered.sortedWith(
                    compareByDescending<BookCatalogItem> { statesByBookId[it.id]?.lastOpenedAtMillis ?: 0L }
                        .thenBy { it.title.lowercase() }
                )
                LibrarySortOrder.TITLE_ASC -> filtered.sortedBy { it.title.lowercase() }
                LibrarySortOrder.PROGRESS_DESC -> filtered.sortedWith(
                    compareByDescending<BookCatalogItem> { statesByBookId[it.id]?.progressPercent ?: 0f }
                        .thenBy { it.title.lowercase() }
                )
                LibrarySortOrder.DURATION_ASC -> filtered.sortedWith(
                    compareBy<BookCatalogItem> { it.standardWordCount }
                        .thenBy { it.title.lowercase() }
                )
            }
        }
    }
}
