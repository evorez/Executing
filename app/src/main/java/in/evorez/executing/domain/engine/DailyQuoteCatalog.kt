package `in`.evorez.executing.domain.engine

import androidx.compose.runtime.getValue
import java.util.Locale

/**
 * 376 original, copyright-free execution quotes across 8 categories (47 per category).
 * Quote IDs are deterministic content-derived hashes (>= 10,000) so saved/favorite quotes
 * remain stable across catalog additions or reordering, while legacy 1..N IDs remain resolvable.
 */
object DailyQuoteCatalog {

    private fun stableQuoteId(category: QuoteCategory, text: String): Int {
        val canonical = "${category.name}|${text.trim().lowercase(Locale.US)}"
        var hash = 0x811c9dc5.toInt()
        for (i in canonical.indices) {
            hash = hash xor canonical[i].code
            hash *= 0x01000193
        }
        val positive = hash and 0x7fffffff
        return (positive % 2_000_000_000) + 10_000
    }

    private fun block(category: QuoteCategory, lines: List<String>): List<DailyQuote> =
        lines.map { text ->
            DailyQuote(
                id = stableQuoteId(category, text),
                text = text,
                category = category
            )
        }

    val ALL_QUOTES: List<DailyQuote> = buildList {
        addAll(
            block(
                QuoteCategory.DISCIPLINE,
                listOf(
                    "Do the work scheduled for today before negotiating with tomorrow.",
                    "Standards hold only when convenience asks for an exception.",
                    "Keep the promises you make when nobody is keeping score.",
                    "A clean routine removes the tax of deciding every morning.",
                    "Start before readiness arrives; momentum builds the courage.",
                    "Order in the first hour steadies the rest of the day.",
                    "Execution is respect paid to your own intentions.",
                    "When energy dips, let structure carry the weight.",
                    "Finish the small duty cleanly so bigger work stays light.",
                    "Self-command begins where excuses sound most reasonable.",
                    "Do not bargain with the clock once the block begins.",
                    "Respect the minimum viable rep on hard days.",
                    "Clarity follows action more often than action follows clarity.",
                    "Honor the calendar you wrote with a clear mind.",
                    "Discipline turns vague ambition into dated proof.",
                    "Make the right habit the easiest path in the room.",
                    "Stop waiting for ideal weather to lay a single brick.",
                    "A hard edge in your schedule protects softness in your life.",
                    "Show up on time for the appointments you keep with yourself.",
                    "Trade dramatic bursts for quiet, repeatable follow-through.",
                    "Your standards are visible in what you refuse to postpone.",
                    "Act according to the plan, not the passing mood.",
                    "Clean beginnings prevent frantic endings.",
                    "Measure the day by completed commitments, not busy hours.",
                    "The easiest rep to skip is the one that guards the streak.",
                    "Keep your word to yourself with the same care you give a friend.",
                    "Put effort into motion before overthinking the outcome.",
                    "Strength grows quietly in unglamorous maintenance.",
                    "Choose deliberate effort now over avoidable regret later.",
                    "Structure is freedom wearing work boots.",
                    "Do what needs doing while the window is still open.",
                    "Never let an untidy minute steal an entire afternoon.",
                    "Real reliability is built in ordinary, unapplauded hours.",
                    "Treat your focus block like an unbreakable meeting.",
                    "Own the first move of the morning without checking the noise.",
                    "A written boundary outperforms a hopeful wish.",
                    "Leave less to willpower by designing better defaults.",
                    "Calm execution beats frantic compensation every time.",
                    "Hold the line on fundamentals even when complexity rises.",
                    "Make follow-through automatic instead of dramatic.",
                    "Close every loop you open before calling the day done.",
                    "Earn trust in yourself one checked box at a time.",
                    "Hard choices today create easy mornings next month.",
                    "Stay loyal to the process after novelty wears off.",
                    "Build a schedule your tired self can still respect.",
                    "Quietly outwork yesterday's hesitation.",
                    "True freedom is the ability to command your own attention."
                )
            )
        )
        addAll(
            block(
                QuoteCategory.CONSISTENCY,
                listOf(
                    "Small daily deposits outlast sporadic bursts of intensity.",
                    "Never miss twice is the simplest insurance for any habit.",
                    "A modest rep today keeps the chain unbroken for tomorrow.",
                    "Frequency teaches the brain faster than perfection ever could.",
                    "Ordinary days decide extraordinary results.",
                    "Water carves stone by returning, not by striking hard once.",
                    "Keep the streak alive with honesty, even on low-battery days.",
                    "Ten steady minutes daily beats two heroic hours once a month.",
                    "Consistency makes progress boring enough to become permanent.",
                    "Every return to the mat strengthens the identity behind it.",
                    "Protect the rhythm before trying to expand the load.",
                    "Repeatable beats impressive.",
                    "Momentum remembers what you did every Tuesday, not once in January.",
                    "Shrink the threshold before breaking the habit.",
                    "Show up at half speed rather than vanishing completely.",
                    "What you practice daily quietly becomes your default.",
                    "Consistency is compounding applied to daily behavior.",
                    "Long streaks are built from short, unremarkable mornings.",
                    "Let the calendar record your steadiness, not your excuses.",
                    "A steady drip fills vessels that storms overflow and waste.",
                    "Keep the floor high enough to matter and low enough to repeat.",
                    "The secret of longevity is rarely doing too much in one sitting.",
                    "Return to the routine swiftly after any disruption.",
                    "Reliability compounds faster than talent.",
                    "Steady pacing turns steep climbs into flat walks.",
                    "Judge a habit by thirty sessions, not by a single morning.",
                    "Daily contact keeps skills warm and friction low.",
                    "Stay present through the flat middle where most people quit.",
                    "Make continuity your primary metric for the first month.",
                    "Even a two-minute check-in preserves the neural groove.",
                    "Predictable effort removes drama from achievement.",
                    "Keep showing up until the resistance stops feeling personal.",
                    "Steady beats urgent.",
                    "Your baseline determines your ceiling far more than your peaks.",
                    "Honor the cadence even when results are still invisible.",
                    "A chain of ordinary efforts becomes an uncommon year.",
                    "Continuity turns fragile starts into solid architecture.",
                    "Build habits that survive busy weeks, not just quiet ones.",
                    "Show up today so tomorrow's version of you starts in stride.",
                    "Regularity softens effort into second nature.",
                    "Protect your daily minimum when life gets loud.",
                    "Great years are assembled from unskipped afternoons.",
                    "Let consistency do the heavy lifting while patience watches.",
                    "One honest check today keeps the whole week aligned.",
                    "Repeat what works long past the point of boredom.",
                    "Rhythm beats mood.",
                    "Stay in the game long enough for compounding to notice you."
                )
            )
        )
        addAll(
            block(
                QuoteCategory.FOCUS,
                listOf(
                    "One clear target receives full power; five blurred targets receive none.",
                    "Attention leaks fastest through unchecked tabs and open loops.",
                    "Depth begins five minutes after boredom tells you to switch.",
                    "Guard the first thirty minutes of deep work from every ping.",
                    "What earns your focus earns your future.",
                    "Silence unnecessary noise before blaming your motivation.",
                    "Single-tasking feels slow only until you see how fast it finishes.",
                    "Close the door on trivial urgency so meaningful work can breathe.",
                    "Where your eyes linger, your energy quietly moves.",
                    "A cluttered desk mirrors an undecided mind; pick one task.",
                    "Give this single block everything you have, then truly rest.",
                    "Do not divide prime hours among second-rate errands.",
                    "Concentration is a skill rebuilt every time you resist a glance.",
                    "Define the finish line before starting the timer.",
                    "Remove the distraction once instead of fighting it twenty times.",
                    "Shallow speed cannot replace deep accuracy.",
                    "Stay with one problem long enough for its real shape to appear.",
                    "Attention is scarce currency; spend it deliberately.",
                    "Finish the sentence before checking the message.",
                    "Clear priorities make saying no effortless.",
                    "Protect uninterrupted blocks like sacred territory.",
                    "Busyness mimics progress while stealing depth.",
                    "Notice the urge to switch tasks and let it pass untouched.",
                    "One hour of pure focus outproduces four hours of fractured effort.",
                    "Keep only today's vital work inside your line of sight.",
                    "Deep work feels quiet because nothing superfluous is invited.",
                    "Train your mind to stay seated until the bell rings.",
                    "Simplicity is the sharpest lens for high output.",
                    "Separate planning time from execution time so neither interrupts.",
                    "Stop grazing on information when it is time to build.",
                    "Your best work lives just past the first wave of restlessness.",
                    "Turn down the volume of everything that is merely loud.",
                    "Anchor each focus block to one concrete deliverable.",
                    "Resisting one distraction buys back ten minutes of flow.",
                    "Presence is simply refusing to be in two places at once.",
                    "Let unanswered pings wait until your timer closes.",
                    "Narrow the scope until execution feels crisp.",
                    "Focus turns scattered sparks into a clean beam.",
                    "Choose fewer projects and carry them all the way home.",
                    "Clean attention makes hard work strangely peaceful.",
                    "Guard your morning clarity against borrowed emergencies.",
                    "If everything feels urgent, nothing is truly prioritized.",
                    "Stay on the current step until it is cleanly complete.",
                    "Friction against distraction is the hidden engine of craft.",
                    "Zero notifications, one timer, one clear outcome.",
                    "Deep focus leaves behind satisfaction that scrolling never gives.",
                    "What you ignore today shapes what you build this year."
                )
            )
        )
        addAll(
            block(
                QuoteCategory.RESILIENCE,
                listOf(
                    "A rough morning does not own the remaining sixteen hours.",
                    "Reset cleanly after a miss instead of burning the whole week.",
                    "Setbacks test your system's shock absorbers, not your worth.",
                    "Stand back up quickly without dramatizing the fall.",
                    "Bad days require smaller steps, not abandonment.",
                    "Endurance means keeping composure when conditions turn messy.",
                    "Adapt the plan without surrendering the direction.",
                    "Let a stumble inform your design rather than end your streak.",
                    "Calm under friction is a quiet superpower.",
                    "The gap between falling off and climbing back defines your year.",
                    "Never let an imperfect Tuesday become an empty month.",
                    "Hard seasons forge confidence that easy wins never manufacture.",
                    "Keep moving even when your pace feels humble.",
                    "Recover without guilt; guilt wastes energy meant for the next rep.",
                    "Storms reveal which habits were anchored deep.",
                    "Treat fatigue as a signal to pace wisely, not quit permanently.",
                    "Every restart proves your commitment is stronger than embarrassment.",
                    "Bend your expectations for one day so you never break the habit.",
                    "Pressure clarifies what actually deserves your energy.",
                    "Survival days still count when you protect the core non-negotiables.",
                    "Outlast the discouragement; feelings shift faster than facts.",
                    "Do the next right task in front of you when the big picture blurs.",
                    "Failure is data wrapped in an uncomfortable envelope.",
                    "Keep your footing on uneven ground by shortening your stride.",
                    "A delayed milestone is not a canceled destination.",
                    "Strength is measured by recovery speed, not invincibility.",
                    "Meet resistance with steady breathing and one concrete step.",
                    "When plans fracture, preserve the essentials and rebuild calmly.",
                    "One missed session is a speed bump, never a verdict.",
                    "Difficult chapters carry the finest training.",
                    "Refuse all-or-nothing thinking; five percent beats zero every time.",
                    "Patience during recovery protects future velocity.",
                    "Carry lessons forward and leave self-blame at the door.",
                    "Steadiness in chaos comes from rehearsed basics.",
                    "Stay kind to yourself while remaining honest with your ledger.",
                    "Even broken chains can be welded back together today.",
                    "Let adversity shrink your excuses, not your standards.",
                    "The comeback begins the moment you log one small win.",
                    "Keep going quietly after the applause fades.",
                    "Tough stretches end; the character built inside them stays.",
                    "Choose constructive repair over dramatic quitting.",
                    "When overwhelmed, execute only the next ten minutes.",
                    "Your past misses have zero vote on today's decision.",
                    "Stay anchored to purpose when comfort vanishes.",
                    "Resilience is simply refusing to stay down longer than necessary.",
                    "Turn friction into calibration.",
                    "Every fresh dawn offers an unblemished page."
                )
            )
        )
        addAll(
            block(
                QuoteCategory.GROWTH,
                listOf(
                    "Stretch slightly past comfort each week and let time widen the gap.",
                    "Growth often hides inside work that initially feels clumsy.",
                    "Outgrow yesterday's excuses before chasing tomorrow's goals.",
                    "Upgrade your environment so your better habits feel natural.",
                    "Real improvement feels awkward before it feels effortless.",
                    "Audit your routines quarterly; what got you here may stall you next.",
                    "Raise the standard gently once the current level feels automatic.",
                    "Seek honest feedback before seeking loud praise.",
                    "Let measurable progress replace vague self-criticism.",
                    "Who you become matters more than the trophy at the finish.",
                    "Replace comparison with curiosity about your own trajectory.",
                    "Growth happens when reflection meets deliberate repetition.",
                    "Make your current ceiling next season's warm-up.",
                    "Small refinements repeated weekly reshape entire capabilities.",
                    "Keep shedding habits that belong to an older version of you.",
                    "Invest in skills that compound long after trends expire.",
                    "Discomfort at the edge of skill is the sound of expansion.",
                    "Track inputs faithfully; outputs eventually follow.",
                    "Become the kind of person who finishes what they sketch.",
                    "Let your calendar reflect who you are becoming, not just who you were.",
                    "Refine one weak link each week instead of overhauling everything at once.",
                    "Curiosity opens doors that pride keeps bolted.",
                    "True confidence grows from evidence you cannot fake.",
                    "Choose challenges that require a steadier version of you.",
                    "Subtract friction before adding more ambition.",
                    "Progress rarely arrives in straight lines; zoom out to see the climb.",
                    "Celebrate subtle gains in composure, not only numbers.",
                    "Make room for new strength by retiring stale obligations.",
                    "Measure yourself against last month's habits.",
                    "Potential stays theoretical until tested by daily execution.",
                    "Build depth in one craft rather than skimming ten.",
                    "Every honest review accelerates the next cycle.",
                    "Let humility keep you teachable and effort keep you sharp.",
                    "Growth accelerates when you stop hiding from weak spots.",
                    "Design your mornings for the person you plan to be in five years.",
                    "Improvement begins the second you tell yourself the plain truth.",
                    "Turn idle wishes into testable weekly experiments.",
                    "Hold high aims softly and daily standards firmly.",
                    "Better questions unlock better routines.",
                    "Never confuse familiarity with mastery.",
                    "Keep expanding your capacity to stay calm under larger goals.",
                    "Earn your next level by mastering the fundamentals of this one.",
                    "Let your quiet actions announce your evolution.",
                    "Growth is a series of intentional iterations, not a single leap.",
                    "Plant seeds today that you will thank yourself for next autumn.",
                    "Keep polishing the craft nobody else sees.",
                    "Become unstoppable by becoming endlessly adaptable."
                )
            )
        )
        addAll(
            block(
                QuoteCategory.LEARNING,
                listOf(
                    "Read slowly enough to test one idea in real life today.",
                    "Study builds power only when paired with deliberate practice.",
                    "Every mistake examined calmly saves ten future hours.",
                    "Ask simpler questions when complex answers feel foggy.",
                    "Write down what you learned before the insight evaporates.",
                    "Twenty focused pages daily turns into a private university each year.",
                    "Practice exposes gaps that passive reading politely hides.",
                    "Mastery lives in revisiting basics with fresh eyes.",
                    "Explain a concept plainly to discover how well you truly know it.",
                    "Treat confusion as the doorway to genuine understanding.",
                    "Review your notes weekly so lessons turn into instincts.",
                    "Skill grows fastest in tight loops of attempt, feedback, and adjustment.",
                    "Listen carefully before rushing to defend what you already think.",
                    "Curiosity keeps the mind young long after school ends.",
                    "Build projects slightly above your current skill level.",
                    "Do not collect highlights you never revisit.",
                    "Slow accuracy now builds rapid fluency later.",
                    "Observe what actually worked instead of relying on memory alone.",
                    "Keep a beginner's openness no matter how long you have practiced.",
                    "One deep lesson applied beats ten clever articles skimmed.",
                    "Learn from your own logs as carefully as from any book.",
                    "Every craft rewards patient attention to tiny details.",
                    "Test assumptions early while corrections are still cheap.",
                    "Synthesize what you consume into something concrete you create.",
                    "Respect the fundamentals; advanced work is just basics combined.",
                    "Schedule time for reflection or mistakes will repeat on autopilot.",
                    "Stay hungry for truth rather than validation.",
                    "Take clean notes for your future self who will forget the context.",
                    "Great learners treat friction as an invitation to dig deeper.",
                    "Replace passive consumption with active problem-solving.",
                    "Notice patterns across domains; wisdom travels well.",
                    "Give hard ideas time to settle between study sessions.",
                    "Ask what the data in your own life is trying to teach you.",
                    "Clarity is earned through rewriting, redoing, and refining.",
                    "Stay curious enough to verify rather than guess.",
                    "Small daily study compounds into rare expertise.",
                    "Teach what you know; teaching sharpens every edge.",
                    "Embrace looking clumsy at the start of any worthwhile skill.",
                    "Turn every project debrief into a playbook upgrade.",
                    "Read less frantically and think more deeply.",
                    "Keep sharpening your tools instead of swinging harder with dull ones.",
                    "Wisdom is knowledge tested against real experience.",
                    "Protect quiet reading time from urgent chatter.",
                    "Every skill looks magical until broken into small repeatable drills.",
                    "Seek root causes instead of memorizing surface fixes.",
                    "Document lessons while they are still vivid.",
                    "Stay a student of your own habits and craft."
                )
            )
        )
        addAll(
            block(
                QuoteCategory.PATIENCE,
                listOf(
                    "Leave a seed in the soil longer than a single week before inspecting its roots.",
                    "Compounding looks invisible right before it looks undeniable.",
                    "Give good systems enough runway to show their true slope.",
                    "Hurrying through foundations creates cracks you must repair later.",
                    "Let time work alongside effort instead of fighting the calendar.",
                    "Stay calm during the quiet season when results lag behind work.",
                    "Steady pacing carries you farther than frantic sprinting.",
                    "Trust well-chosen daily inputs even when today feels ordinary.",
                    "Big transformations are simply small routines given months to breathe.",
                    "Stay with a sound plan past the quiet flatness of week two.",
                    "Wait for the right pitch instead of swinging at every distraction.",
                    "Depth cannot be microwaved; let craft mature naturally.",
                    "Patience is active steadiness, never passive waiting.",
                    "Keep tending the garden while others chase overnight fireworks.",
                    "Allow hard skills the months they legitimately require.",
                    "Slow progress in the right direction beats fast progress in circles.",
                    "Breathe before reacting; five calm seconds save hours of cleanup.",
                    "Measure quarters and years, not only afternoons.",
                    "Endure the plateau; consolidation happens right before the climb.",
                    "Good timing grows from calm observation.",
                    "Avoid trading long-term health for short-term speed.",
                    "Let quiet consistency outlast impatient competition.",
                    "Respect recovery days as part of long-horizon strength.",
                    "Do the work today and release the obsession with instant results.",
                    "Steady water wears down the hardest ridge without rushing.",
                    "Stay grounded when others panic over short-term noise.",
                    "Real trust is built slowly and kept steadily.",
                    "Build things meant to last five years, not five days.",
                    "Patience turns anxiety about the finish line into care for today's step.",
                    "Give your new habit thirty honest days before redesigning it.",
                    "Great results rarely announce themselves in week one.",
                    "Keep calm hands on the wheel during long stretches of road.",
                    "Rushing invites avoidable errors that steal twice the time back.",
                    "Let your focus settle instead of forcing immediate perfection.",
                    "Wait calmly between action and outcome.",
                    "Honor the natural pace of meaningful change.",
                    "Keep stacking bricks while the blueprint slowly takes shape.",
                    "Calm persistence outlives impatient talent.",
                    "Leave space between impulse and response.",
                    "Nothing worthwhile blooms the afternoon it is planted.",
                    "Stay patient with your pace while staying firm with your direction.",
                    "Time rewards those who do not quit during the quiet middle.",
                    "Choose sustainable rhythm over dramatic burnout.",
                    "Let tomorrow bring its own work; tend this hour faithfully.",
                    "Steady roots first, tall branches later.",
                    "Patience is confidence with a long calendar.",
                    "Keep showing up calmly until the results catch up with your effort."
                )
            )
        )
        addAll(
            block(
                QuoteCategory.SELF_CONTROL,
                listOf(
                    "Pause for three breaths before answering an impulse.",
                    "Skip the cheap reward now to keep the deeper pride tonight.",
                    "Mastering your urges starts with designing a cleaner environment.",
                    "Say no once cleanly rather than half-saying yes all week.",
                    "Not every thought deserves action, and not every craving deserves a click.",
                    "Keep the phone out of reach when the evening winds down.",
                    "Self-control is quieter than rebellion and far more liberating.",
                    "Notice the trigger, name it neutrally, and choose the better path.",
                    "Outlast five minutes of boredom to keep an hour of deep focus alive.",
                    "Real strength refuses shortcuts that compromise self-respect.",
                    "Protect your sleep from midnight scrolling.",
                    "Choose what you want most over what flashes brightest right now.",
                    "Leave the table, desk, or screen while you still feel in charge.",
                    "Calm restraint keeps tomorrow's morning light and clear.",
                    "Replace mindless habits with deliberate friction.",
                    "Every time you wait out an urge, the urge loses authority.",
                    "Guard your speech and attention with the same care.",
                    "Freedom is being able to walk past what used to pull you.",
                    "Refuse to trade long-term peace for ten seconds of distraction.",
                    "Pause before reacting when irritation rises.",
                    "Keep your commitments even when boredom whispers for novelty.",
                    "Less impulse means more room for deliberate joy.",
                    "Rest intentionally instead of numbing out unintentionally.",
                    "Put boundaries around screens so real life stays wide.",
                    "A calm no creates space for an enthusiastic yes.",
                    "Master the small daily appetites and major challenges shrink.",
                    "Step back from comparison before it sours your focus.",
                    "Hold your tongue until anger cools into clarity.",
                    "Design friction for what drains you and ease for what builds you.",
                    "Self-command feels restrictive only from the outside; inside, it feels calm.",
                    "Stop checking metrics when it is time to do the work.",
                    "End the workday cleanly so rest stays guilt-free.",
                    "Practice leaving a little margin in your schedule and your speech.",
                    "Wait ten minutes before acting on sudden restlessness.",
                    "Protect your mornings from reactive outrage.",
                    "Choose nourishment over mere stimulation.",
                    "Keep promises made in calm moments when turbulent moments test them.",
                    "Do not let instant gratification write tomorrow's regret.",
                    "Quiet restraint is the backbone of lasting confidence.",
                    "Close the loop and step away from the feed.",
                    "Let principles steer when moods sway.",
                    "Say enough cleanly before excess steals the benefit.",
                    "Guard your energy by refusing pointless arguments.",
                    "Own your attention rather than renting it out to algorithms.",
                    "A disciplined pause is stronger than any hasty fix.",
                    "Stay steady in temptation and humble in victory.",
                    "Command yourself gently, consistently, and without drama."
                )
            )
        )
    }

    private val BY_ID: Map<Int, DailyQuote> = ALL_QUOTES.associateBy { it.id }

    private val LEGACY_ID_TO_QUOTE: Map<Int, DailyQuote> = ALL_QUOTES
        .mapIndexed { idx, quote -> (idx + 1) to quote }
        .toMap()

    private val STABLE_TO_LEGACY_ID: Map<Int, Int> = ALL_QUOTES
        .mapIndexed { idx, quote -> quote.id to (idx + 1) }
        .toMap()

    fun resolveById(id: Int): DailyQuote? = BY_ID[id] ?: LEGACY_ID_TO_QUOTE[id]

    fun isFavorite(quote: DailyQuote, favoriteIds: Set<Int>): Boolean {
        if (quote.id in favoriteIds) return true
        val legacyId = STABLE_TO_LEGACY_ID[quote.id]
        return legacyId != null && legacyId in favoriteIds
    }

    fun resolveFavoriteQuotes(favoriteIds: Set<Int>): List<DailyQuote> {
        if (favoriteIds.isEmpty()) return emptyList()
        val resolvedIds = favoriteIds.mapNotNull { resolveById(it)?.id }.toSet()
        return ALL_QUOTES.filter { it.id in resolvedIds }
    }

    fun normalizeFavoriteIds(favoriteIds: Set<Int>): Set<Int> =
        favoriteIds.mapNotNull { resolveById(it)?.id ?: it.takeIf { id -> id >= 10_000 } }.toSet()

    fun toggleFavoriteIds(current: Set<Int>, quoteId: Int): Set<Int> {
        val resolved = resolveById(quoteId) ?: return current
        val legacyId = STABLE_TO_LEGACY_ID[resolved.id]
        val normalized = normalizeFavoriteIds(current)
        return if (resolved.id in normalized || (legacyId != null && legacyId in current)) {
            normalized - resolved.id
        } else {
            (normalized + resolved.id).toList().takeLast(200).toSet()
        }
    }

    fun removeFavoriteIds(current: Set<Int>, quoteId: Int): Set<Int> {
        val resolved = resolveById(quoteId)
        val legacyId = resolved?.let { STABLE_TO_LEGACY_ID[it.id] }
        return buildSet {
            current.forEach { existing ->
                val matchesTarget = existing == quoteId ||
                    (resolved != null && existing == resolved.id) ||
                    (legacyId != null && existing == legacyId)
                if (!matchesTarget) add(existing)
            }
        }
    }
}
