package `in`.evorez.executing.domain.engine

import `in`.evorez.executing.domain.model.BookCatalogItem
import `in`.evorez.executing.domain.model.ReaderThemeId

/**
 * Part 20 capability classification for EXECUTING Library.
 * Metadata-only preparation: does NOT activate restrictions, lock UI, or alter production billing.
 */
enum class LibraryCapabilityKey(val isProposedFreeTier: Boolean, val label: String) {
    CORE_READER(true, "Core Distraction-Free Reader"),
    INTRO_BOOKS(true, "Selected Introductory Books"),
    BASIC_THEMES(true, "Core Reading Themes (Snow, Paper, Sepia, AMOLED)"),
    BOOKMARKS(true, "Bookmarks & Reading Position"),
    BASIC_HIGHLIGHTS(true, "Basic Highlights"),
    EXTENDED_LIBRARY(false, "Extended Book Collection"),
    ADVANCED_CUSTOMIZATION(false, "Advanced Typography & Custom Reading Theme"),
    EXTRA_THEMES(false, "Extended Themes (Vintage, Obsidian, Midnight, Forest, Glow)"),
    KNOWLEDGE_CARDS(false, "Knowledge Share Cards"),
    CUSTOM_CHALLENGES(false, "Seven-Day Practical Learning Challenges")
}

object LibraryCapabilityPolicy {

    /**
     * While billing enforcement is inactive (pre-billing), all Library capabilities are
     * accessible without restriction. Classification remains inspectable for future tiers.
     */
    fun classifyTheme(themeId: ReaderThemeId): LibraryCapabilityKey = when (themeId) {
        ReaderThemeId.SNOW,
        ReaderThemeId.PAPER,
        ReaderThemeId.SEPIA,
        ReaderThemeId.AMOLED -> LibraryCapabilityKey.BASIC_THEMES
        ReaderThemeId.CUSTOM -> LibraryCapabilityKey.ADVANCED_CUSTOMIZATION
        ReaderThemeId.VINTAGE,
        ReaderThemeId.OBSIDIAN,
        ReaderThemeId.MIDNIGHT,
        ReaderThemeId.FOREST,
        ReaderThemeId.PINE,
        ReaderThemeId.GLOW -> LibraryCapabilityKey.EXTRA_THEMES
    }

    fun classifyBook(item: BookCatalogItem): LibraryCapabilityKey =
        if (item.isIntroFreeTierCandidate) LibraryCapabilityKey.INTRO_BOOKS
        else LibraryCapabilityKey.EXTENDED_LIBRARY

    fun isCapabilityAllowed(
        @Suppress("UNUSED_PARAMETER") capability: LibraryCapabilityKey,
        @Suppress("UNUSED_PARAMETER") entitlementState: EntitlementState = EntitlementState()
    ): Boolean {
        // Part 20: Preserve current pre-billing behavior; do not activate restrictions.
        return true
    }
}
