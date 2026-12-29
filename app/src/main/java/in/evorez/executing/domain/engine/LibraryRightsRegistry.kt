package `in`.evorez.executing.domain.engine

import `in`.evorez.executing.domain.model.RightsReviewStatus

/**
 * Separate content provenance and rights-review metadata stored outside the reader UI.
 * All copyrighted modern titles contain strictly original independent educational commentary,
 * structured exercises, and practical action plans without copying commercial text or cover art.
 */
data class BookProvenanceRecord(
    val bookId: String,
    val canonicalTitle: String,
    val verifiedAuthor: String,
    val originalPublicationYear: String,
    val editionOrTranslationNote: String,
    val rightsReviewStatus: RightsReviewStatus,
    val commercialDistributionAllowedWithoutReview: Boolean,
    val limitationsNote: String = ""
)

object LibraryRightsRegistry {

    val RECORDS: Map<String, BookProvenanceRecord> = listOf(
        // Category 1: DISCIPLINE AND HABITS
        BookProvenanceRecord(
            bookId = "atomic_habits",
            canonicalTitle = "Atomic Habits",
            verifiedAuthor = "James Clear",
            originalPublicationYear = "2018",
            editionOrTranslationNote = "Original independent educational commentary and applied habit exercises (Avery / Penguin Random House, 2018); zero full-text or copyrighted prose reproduction.",
            rightsReviewStatus = RightsReviewStatus.COPYRIGHTED_COMMENTARY_OWNER_REVIEW,
            commercialDistributionAllowedWithoutReview = false,
            limitationsNote = "Original independent commentary and exercises only — no copyrighted text, cover art or protected structure is reproduced."
        ),
        BookProvenanceRecord(
            bookId = "power_of_habit",
            canonicalTitle = "The Power of Habit",
            verifiedAuthor = "Charles Duhigg",
            originalPublicationYear = "2012",
            editionOrTranslationNote = "Original independent educational overview of cue-routine-reward habit loops (Random House, 2012); no copyrighted prose reproduced.",
            rightsReviewStatus = RightsReviewStatus.COPYRIGHTED_COMMENTARY_OWNER_REVIEW,
            commercialDistributionAllowedWithoutReview = false,
            limitationsNote = "Original independent commentary and exercises only — no copyrighted text, cover art or protected structure is reproduced."
        ),
        BookProvenanceRecord(
            bookId = "the_5_am_club",
            canonicalTitle = "The 5 AM Club",
            verifiedAuthor = "Robin Sharma",
            originalPublicationYear = "2018",
            editionOrTranslationNote = "Original independent educational summary and critique of early-morning routine design (HarperCollins, 2018).",
            rightsReviewStatus = RightsReviewStatus.COPYRIGHTED_COMMENTARY_OWNER_REVIEW,
            commercialDistributionAllowedWithoutReview = false,
            limitationsNote = "Original independent commentary and exercises only — no copyrighted text, cover art or protected structure is reproduced."
        ),
        BookProvenanceRecord(
            bookId = "make_your_bed",
            canonicalTitle = "Make Your Bed",
            verifiedAuthor = "William H. McRaven",
            originalPublicationYear = "2017",
            editionOrTranslationNote = "Original independent educational commentary on small daily wins, accountability, and resilience (Grand Central Publishing, 2017).",
            rightsReviewStatus = RightsReviewStatus.COPYRIGHTED_COMMENTARY_OWNER_REVIEW,
            commercialDistributionAllowedWithoutReview = false,
            limitationsNote = "Original independent commentary and exercises only — no copyrighted text, cover art or protected structure is reproduced."
        ),
        BookProvenanceRecord(
            bookId = "cant_hurt_me",
            canonicalTitle = "Can't Hurt Me",
            verifiedAuthor = "David Goggins",
            originalPublicationYear = "2018",
            editionOrTranslationNote = "Original independent educational commentary on adversity, voluntary challenge, and mental resilience (Lioncrest Publishing, 2018).",
            rightsReviewStatus = RightsReviewStatus.COPYRIGHTED_COMMENTARY_OWNER_REVIEW,
            commercialDistributionAllowedWithoutReview = false,
            limitationsNote = "Original independent commentary and exercises only — no copyrighted text, cover art or protected structure is reproduced."
        ),
        BookProvenanceRecord(
            bookId = "discipline_is_destiny",
            canonicalTitle = "Discipline Is Destiny",
            verifiedAuthor = "Ryan Holiday",
            originalPublicationYear = "2022",
            editionOrTranslationNote = "Original independent educational analysis of Stoic temperance and self-mastery (Portfolio / Penguin, 2022).",
            rightsReviewStatus = RightsReviewStatus.COPYRIGHTED_COMMENTARY_OWNER_REVIEW,
            commercialDistributionAllowedWithoutReview = false,
            limitationsNote = "Original independent commentary and exercises only — no copyrighted text, cover art or protected structure is reproduced."
        ),
        // Category 2: PRODUCTIVITY AND FOCUS
        BookProvenanceRecord(
            bookId = "deep_work",
            canonicalTitle = "Deep Work",
            verifiedAuthor = "Cal Newport",
            originalPublicationYear = "2016",
            editionOrTranslationNote = "Original independent educational analysis on focused cognition and distraction management (Grand Central Publishing, 2016).",
            rightsReviewStatus = RightsReviewStatus.COPYRIGHTED_COMMENTARY_OWNER_REVIEW,
            commercialDistributionAllowedWithoutReview = false,
            limitationsNote = "Original independent commentary and exercises only — no copyrighted text, cover art or protected structure is reproduced."
        ),
        BookProvenanceRecord(
            bookId = "eat_that_frog",
            canonicalTitle = "Eat That Frog!",
            verifiedAuthor = "Brian Tracy",
            originalPublicationYear = "2001",
            editionOrTranslationNote = "Original independent educational commentary on prioritization and anti-procrastination tactics (Berrett-Koehler, 2001 / 3rd ed. 2017).",
            rightsReviewStatus = RightsReviewStatus.COPYRIGHTED_COMMENTARY_OWNER_REVIEW,
            commercialDistributionAllowedWithoutReview = false,
            limitationsNote = "Original independent commentary and exercises only — no copyrighted text, cover art or protected structure is reproduced."
        ),
        BookProvenanceRecord(
            bookId = "the_one_thing",
            canonicalTitle = "The ONE Thing",
            verifiedAuthor = "Gary Keller and Jay Papasan",
            originalPublicationYear = "2013",
            editionOrTranslationNote = "Original independent educational synthesis on high-leverage prioritization and time blocking (Bard Press, 2013).",
            rightsReviewStatus = RightsReviewStatus.COPYRIGHTED_COMMENTARY_OWNER_REVIEW,
            commercialDistributionAllowedWithoutReview = false,
            limitationsNote = "Original independent commentary and exercises only — no copyrighted text, cover art or protected structure is reproduced."
        ),
        BookProvenanceRecord(
            bookId = "essentialism",
            canonicalTitle = "Essentialism",
            verifiedAuthor = "Greg McKeown",
            originalPublicationYear = "2014",
            editionOrTranslationNote = "Original independent educational commentary on deliberate trade-offs and disciplined subtraction (Crown Business, 2014).",
            rightsReviewStatus = RightsReviewStatus.COPYRIGHTED_COMMENTARY_OWNER_REVIEW,
            commercialDistributionAllowedWithoutReview = false,
            limitationsNote = "Original independent commentary and exercises only — no copyrighted text, cover art or protected structure is reproduced."
        ),
        BookProvenanceRecord(
            bookId = "indistractable",
            canonicalTitle = "Indistractable",
            verifiedAuthor = "Nir Eyal with Julie Li",
            originalPublicationYear = "2019",
            editionOrTranslationNote = "Original independent educational analysis of internal triggers, timeboxing, and precommitment pacts (BenBella Books, 2019).",
            rightsReviewStatus = RightsReviewStatus.COPYRIGHTED_COMMENTARY_OWNER_REVIEW,
            commercialDistributionAllowedWithoutReview = false,
            limitationsNote = "Original independent commentary and exercises only — no copyrighted text, cover art or protected structure is reproduced."
        ),
        BookProvenanceRecord(
            bookId = "getting_things_done",
            canonicalTitle = "Getting Things Done",
            verifiedAuthor = "David Allen",
            originalPublicationYear = "2001",
            editionOrTranslationNote = "Original independent educational overview of externalized capture-clarify-organize-reflect-engage workflow (Penguin Books, 2001 / rev. 2015).",
            rightsReviewStatus = RightsReviewStatus.COPYRIGHTED_COMMENTARY_OWNER_REVIEW,
            commercialDistributionAllowedWithoutReview = false,
            limitationsNote = "Original independent commentary and exercises only — no copyrighted text, cover art or protected structure is reproduced."
        ),
        // Category 3: PSYCHOLOGY AND MINDSET
        BookProvenanceRecord(
            bookId = "subtle_art",
            canonicalTitle = "The Subtle Art of Not Giving a F*ck",
            verifiedAuthor = "Mark Manson",
            originalPublicationYear = "2016",
            editionOrTranslationNote = "Original independent educational commentary on selective values, limits, and personal responsibility (HarperOne, 2016).",
            rightsReviewStatus = RightsReviewStatus.COPYRIGHTED_COMMENTARY_OWNER_REVIEW,
            commercialDistributionAllowedWithoutReview = false,
            limitationsNote = "Original independent commentary and exercises only — no copyrighted text, cover art or protected structure is reproduced."
        ),
        BookProvenanceRecord(
            bookId = "mindset",
            canonicalTitle = "Mindset",
            verifiedAuthor = "Carol S. Dweck",
            originalPublicationYear = "2006",
            editionOrTranslationNote = "Original independent educational synthesis of fixed vs growth belief research and post-2015 replication updates (Random House, 2006).",
            rightsReviewStatus = RightsReviewStatus.COPYRIGHTED_COMMENTARY_OWNER_REVIEW,
            commercialDistributionAllowedWithoutReview = false,
            limitationsNote = "Original independent commentary and exercises only — no copyrighted text, cover art or protected structure is reproduced."
        ),
        BookProvenanceRecord(
            bookId = "courage_to_be_disliked",
            canonicalTitle = "The Courage to Be Disliked",
            verifiedAuthor = "Ichiro Kishimi and Fumitake Koga",
            originalPublicationYear = "2013",
            editionOrTranslationNote = "Original independent educational synthesis of Adlerian dialogue concepts (Japan 2013; English 2017/2018).",
            rightsReviewStatus = RightsReviewStatus.COPYRIGHTED_COMMENTARY_OWNER_REVIEW,
            commercialDistributionAllowedWithoutReview = false,
            limitationsNote = "Original independent commentary and exercises only — no copyrighted text, cover art or protected structure is reproduced."
        ),
        BookProvenanceRecord(
            bookId = "thinking_fast_and_slow",
            canonicalTitle = "Thinking, Fast and Slow",
            verifiedAuthor = "Daniel Kahneman",
            originalPublicationYear = "2011",
            editionOrTranslationNote = "Original independent educational overview of judgment heuristics, prospect theory, and post-2017 replication notes (FSG, 2011).",
            rightsReviewStatus = RightsReviewStatus.COPYRIGHTED_COMMENTARY_OWNER_REVIEW,
            commercialDistributionAllowedWithoutReview = false,
            limitationsNote = "Original independent commentary and exercises only — no copyrighted text, cover art or protected structure is reproduced."
        ),
        BookProvenanceRecord(
            bookId = "mountain_is_you",
            canonicalTitle = "The Mountain Is You",
            verifiedAuthor = "Brianna Wiest",
            originalPublicationYear = "2020",
            editionOrTranslationNote = "Original independent educational commentary on emotional regulation and self-sabotage patterns (Thought Catalog Books, 2020).",
            rightsReviewStatus = RightsReviewStatus.COPYRIGHTED_COMMENTARY_OWNER_REVIEW,
            commercialDistributionAllowedWithoutReview = false,
            limitationsNote = "Original independent commentary and exercises only — no copyrighted text, cover art or protected structure is reproduced."
        ),
        BookProvenanceRecord(
            bookId = "power_of_now",
            canonicalTitle = "The Power of Now",
            verifiedAuthor = "Eckhart Tolle",
            originalPublicationYear = "1997",
            editionOrTranslationNote = "Original independent educational commentary on present-moment awareness vs compulsive thought (Namaste 1997 / New World Library 1999).",
            rightsReviewStatus = RightsReviewStatus.COPYRIGHTED_COMMENTARY_OWNER_REVIEW,
            commercialDistributionAllowedWithoutReview = false,
            limitationsNote = "Original independent commentary and exercises only — no copyrighted text, cover art or protected structure is reproduced."
        ),
        // Category 4: MONEY AND SUCCESS
        BookProvenanceRecord(
            bookId = "psychology_of_money",
            canonicalTitle = "The Psychology of Money",
            verifiedAuthor = "Morgan Housel",
            originalPublicationYear = "2020",
            editionOrTranslationNote = "Original independent educational synthesis of behavioral finance principles and personal stewardship (Harriman House, 2020).",
            rightsReviewStatus = RightsReviewStatus.COPYRIGHTED_COMMENTARY_OWNER_REVIEW,
            commercialDistributionAllowedWithoutReview = false,
            limitationsNote = "Original independent commentary and exercises only — no copyrighted text, cover art or protected structure is reproduced."
        ),
        BookProvenanceRecord(
            bookId = "think_and_grow_rich",
            canonicalTitle = "Think and Grow Rich",
            verifiedAuthor = "Napoleon Hill",
            originalPublicationYear = "1937",
            editionOrTranslationNote = "Commentary targets the 1937 original edition only (unrenewed US copyright); title trademarked by Napoleon Hill Foundation; post-1937 revised editions remain copyrighted.",
            rightsReviewStatus = RightsReviewStatus.PUBLIC_DOMAIN_VERIFY_EDITION,
            commercialDistributionAllowedWithoutReview = false,
            limitationsNote = "Requires owner edition-status confirmation and trademark clearance in target jurisdictions."
        ),
        BookProvenanceRecord(
            bookId = "rich_dad_poor_dad",
            canonicalTitle = "Rich Dad Poor Dad",
            verifiedAuthor = "Robert T. Kiyosaki and Sharon L. Lechter",
            originalPublicationYear = "1997",
            editionOrTranslationNote = "Original independent educational commentary on cash-flow literacy and widely documented factual/accounting critiques (1997 / Warner Books 2000).",
            rightsReviewStatus = RightsReviewStatus.COPYRIGHTED_COMMENTARY_OWNER_REVIEW,
            commercialDistributionAllowedWithoutReview = false,
            limitationsNote = "Original independent commentary and exercises only — no copyrighted text, cover art or protected structure is reproduced."
        ),
        BookProvenanceRecord(
            bookId = "richest_man_in_babylon",
            canonicalTitle = "The Richest Man in Babylon",
            verifiedAuthor = "George S. Clason",
            originalPublicationYear = "1926",
            editionOrTranslationNote = "Grounded in Clason's 1926 US public-domain edition; modern annotated reprints are excluded.",
            rightsReviewStatus = RightsReviewStatus.PUBLIC_DOMAIN_VERIFIED,
            commercialDistributionAllowedWithoutReview = true
        ),
        BookProvenanceRecord(
            bookId = "almanack_of_naval_ravikant",
            canonicalTitle = "The Almanack of Naval Ravikant",
            verifiedAuthor = "Eric Jorgenson",
            originalPublicationYear = "2020",
            editionOrTranslationNote = "Original independent educational synthesis of specific knowledge, leverage, and happiness themes (Magrathea Publishing, 2020; official free digital edition at navalmanack.com).",
            rightsReviewStatus = RightsReviewStatus.COPYRIGHTED_COMMENTARY_OWNER_REVIEW,
            commercialDistributionAllowedWithoutReview = false,
            limitationsNote = "Original independent commentary and exercises only — no copyrighted text, cover art or protected structure is reproduced."
        ),
        BookProvenanceRecord(
            bookId = "zero_to_one",
            canonicalTitle = "Zero to One",
            verifiedAuthor = "Peter Thiel with Blake Masters",
            originalPublicationYear = "2014",
            editionOrTranslationNote = "Original independent educational commentary on differentiated innovation and strategy (Crown Business, 2014).",
            rightsReviewStatus = RightsReviewStatus.COPYRIGHTED_COMMENTARY_OWNER_REVIEW,
            commercialDistributionAllowedWithoutReview = false,
            limitationsNote = "Original independent commentary and exercises only — no copyrighted text, cover art or protected structure is reproduced."
        ),
        // Category 5: PHILOSOPHY AND RELATIONSHIPS
        BookProvenanceRecord(
            bookId = "meditations",
            canonicalTitle = "Meditations",
            verifiedAuthor = "Marcus Aurelius",
            originalPublicationYear = "c. 161–180 CE",
            editionOrTranslationNote = "Grounded in George Long's 1862 public-domain English translation; modern translations are explicitly excluded.",
            rightsReviewStatus = RightsReviewStatus.PUBLIC_DOMAIN_VERIFIED,
            commercialDistributionAllowedWithoutReview = true
        ),
        BookProvenanceRecord(
            bookId = "art_of_war",
            canonicalTitle = "The Art of War",
            verifiedAuthor = "Sun Tzu",
            originalPublicationYear = "c. 5th century BCE",
            editionOrTranslationNote = "Grounded in Lionel Giles's 1910 public-domain English translation; modern annotated translations are excluded.",
            rightsReviewStatus = RightsReviewStatus.PUBLIC_DOMAIN_VERIFIED,
            commercialDistributionAllowedWithoutReview = true
        ),
        BookProvenanceRecord(
            bookId = "48_laws_of_power",
            canonicalTitle = "The 48 Laws of Power",
            verifiedAuthor = "Robert Greene",
            originalPublicationYear = "1998",
            editionOrTranslationNote = "Original independent educational analysis framing Greene & Elffers's historical power patterns defensively with ethical guardrails (Viking, 1998).",
            rightsReviewStatus = RightsReviewStatus.COPYRIGHTED_COMMENTARY_OWNER_REVIEW,
            commercialDistributionAllowedWithoutReview = false,
            limitationsNote = "Original independent commentary and exercises only — no copyrighted text, cover art or protected structure is reproduced."
        ),
        BookProvenanceRecord(
            bookId = "how_to_win_friends",
            canonicalTitle = "How to Win Friends and Influence People",
            verifiedAuthor = "Dale Carnegie",
            originalPublicationYear = "1936",
            editionOrTranslationNote = "Original independent educational overview of Carnegie's communication principles and critiques (Simon & Schuster, 1936).",
            rightsReviewStatus = RightsReviewStatus.COPYRIGHTED_COMMENTARY_OWNER_REVIEW,
            commercialDistributionAllowedWithoutReview = false,
            limitationsNote = "Original independent commentary and exercises only — no copyrighted text, cover art or protected structure is reproduced."
        ),
        BookProvenanceRecord(
            bookId = "ikigai",
            canonicalTitle = "Ikigai",
            verifiedAuthor = "Héctor García and Francesc Miralles",
            originalPublicationYear = "2017",
            editionOrTranslationNote = "Original independent educational synthesis on purpose, flow, community, and cultural context (Penguin Life, 2017).",
            rightsReviewStatus = RightsReviewStatus.COPYRIGHTED_COMMENTARY_OWNER_REVIEW,
            commercialDistributionAllowedWithoutReview = false,
            limitationsNote = "Original independent commentary and exercises only — no copyrighted text, cover art or protected structure is reproduced."
        ),
        BookProvenanceRecord(
            bookId = "ego_is_the_enemy",
            canonicalTitle = "Ego Is the Enemy",
            verifiedAuthor = "Ryan Holiday",
            originalPublicationYear = "2016",
            editionOrTranslationNote = "Original independent educational commentary on humility across aspiration, success, and failure (Portfolio / Penguin, 2016).",
            rightsReviewStatus = RightsReviewStatus.COPYRIGHTED_COMMENTARY_OWNER_REVIEW,
            commercialDistributionAllowedWithoutReview = false,
            limitationsNote = "Original independent commentary and exercises only — no copyrighted text, cover art or protected structure is reproduced."
        )
    ).associateBy { it.bookId }

    fun getRecord(bookId: String): BookProvenanceRecord? = RECORDS[bookId]

    fun validateAllBookIds(bookIds: Collection<String>): List<String> {
        val issues = mutableListOf<String>()
        bookIds.forEach { id ->
            val rec = RECORDS[id]
            if (rec == null) {
                issues += "Missing provenance record for bookId=$id"
            } else if (rec.rightsReviewStatus == RightsReviewStatus.PUBLIC_DOMAIN_VERIFIED &&
                !rec.commercialDistributionAllowedWithoutReview
            ) {
                issues += "Public domain verified book $id must allow distribution"
            }
        }
        return issues
    }
}
