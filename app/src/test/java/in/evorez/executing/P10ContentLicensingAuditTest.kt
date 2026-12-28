package `in`.evorez.executing

import `in`.evorez.executing.domain.engine.LibraryRightsRegistry
import `in`.evorez.executing.domain.model.RightsReviewStatus
import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Test
import java.io.File

/**
 * P10 · content licensing audit, automated.
 *
 * The library ships 30 books. Three are verified public domain, one is a public-domain title whose
 * *edition* still needs checking, and 26 are modern copyrighted titles that ship **only** original
 * commentary. That distinction is worthless if it lives in a spreadsheet, so this test ties the
 * three places it can drift apart together:
 *
 *  - `assets/library/catalog.json` (what the reader shows),
 *  - `LibraryRightsRegistry` (the provenance record),
 *  - and the commercial-safety rule inside `RightsReviewStatus`.
 *
 * It fails if a book is added without provenance, if a status disagrees between catalog and
 * registry, or if a title flagged for owner review is marked as distributable.
 */
class P10ContentLicensingAuditTest {

    private val root: File = run {
        val cwd = File(System.getProperty("user.dir") ?: ".")
        if (File(cwd, "app/src/main").exists()) cwd else cwd.parentFile ?: cwd
    }

    private val catalog: List<JsonObject> by lazy {
        val raw = File(root, "app/src/main/assets/library/catalog.json").readText()
        Json.parseToJsonElement(raw).jsonArray.map { it.jsonObject }
    }

    private fun catalogId(book: JsonObject): String = book["id"]!!.jsonPrimitive.content
    private fun catalogStatus(book: JsonObject): String = book["rightsStatus"]!!.jsonPrimitive.content

    @Test
    fun `every book in the catalog has exactly one provenance record`() {
        val catalogIds = catalog.map { catalogId(it) }
        assertThat(catalogIds).hasSize(30)
        assertThat(catalogIds).containsNoDuplicates()

        val registryIds = LibraryRightsRegistry.RECORDS.keys
        assertThat(registryIds).hasSize(catalogIds.size)
        assertWithMessage("catalog books without provenance").that(catalogIds - registryIds).isEmpty()
        assertWithMessage("provenance records for books that do not exist").that(registryIds - catalogIds.toSet()).isEmpty()
    }

    @Test
    fun `catalog rights status agrees with the provenance record`() {
        catalog.forEach { book ->
            val id = catalogId(book)
            val record = LibraryRightsRegistry.RECORDS.getValue(id)
            assertWithMessage(id).that(catalogStatus(book)).isEqualTo(record.rightsReviewStatus.name)
        }
    }

    @Test
    fun `no title flagged for owner review is marked commercially distributable`() {
        LibraryRightsRegistry.RECORDS.forEach { (id, record) ->
            if (record.rightsReviewStatus.requiresOwnerReviewBeforeCommercial) {
                assertWithMessage(id).that(record.commercialDistributionAllowedWithoutReview).isFalse()
            } else {
                assertWithMessage(id).that(record.rightsReviewStatus)
                    .isEqualTo(RightsReviewStatus.PUBLIC_DOMAIN_VERIFIED)
            }
        }
    }

    @Test
    fun `every provenance record is complete enough to defend`() {
        LibraryRightsRegistry.RECORDS.forEach { (id, record) ->
            assertWithMessage(id).that(record.canonicalTitle.trim()).isNotEmpty()
            assertWithMessage(id).that(record.verifiedAuthor.trim()).isNotEmpty()
            assertWithMessage(id).that(record.originalPublicationYear.trim()).isNotEmpty()
            assertWithMessage(id).that(record.editionOrTranslationNote.trim().length).isAtLeast(20)
        }
    }

    @Test
    fun `modern copyrighted titles ship original commentary only`() {
        val copyrighted = LibraryRightsRegistry.RECORDS.filterValues {
            it.rightsReviewStatus == RightsReviewStatus.COPYRIGHTED_COMMENTARY_OWNER_REVIEW
        }
        assertThat(copyrighted).hasSize(26)

        copyrighted.forEach { (id, record) ->
            val note = record.editionOrTranslationNote.lowercase()
            assertWithMessage(id).that(note).contains("original")

            // Every modern title must carry an explicit limitation: what is *not* reproduced. A note
            // that only describes the commentary leaves the reader guessing how far the copy goes.
            val limitation = record.limitationsNote.lowercase()
            assertWithMessage(id).that(limitation.trim()).isNotEmpty()
            assertWithMessage(id).that(limitation.contains("no ")).isTrue()
        }
    }

    @Test
    fun `covers are original motif artwork, never third-party images`() {
        catalog.forEach { book ->
            val motif = book["coverSpec"]!!.jsonObject["motifKey"]!!.jsonPrimitive.content
            assertWithMessage(catalogId(book)).that(motif.trim()).isNotEmpty()
        }
        // No remote artwork anywhere in the catalog payload.
        val raw = File(root, "app/src/main/assets/library/catalog.json").readText().lowercase()
        assertThat(raw.contains("http://")).isFalse()
        assertThat(raw.contains("https://")).isFalse()
        assertThat(raw.contains(".jpg")).isFalse()
        assertThat(raw.contains(".png")).isFalse()
    }

    @Test
    fun `library assets stay inside the size budget the app promises`() {
        val assets = File(root, "app/src/main/assets")
        val bytes = assets.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        // The library is the biggest bundled asset group; keeping it under 2 MiB leaves the APK
        // ceiling (50 MB) and the download-size budget intact.
        assertThat(bytes).isLessThan(2L * 1024 * 1024)
    }
}
