package `in`.evorez.executing.domain.engine

data class ProgramStageDefinition(
    val weekNumber: Int,
    val title: String,
    val focusTheme: String,
    val baseMinutes: Int,
    val dailyPrompts: List<String>,
    val stageDays: Int = 7
)

data class GuidedProgramDefinition(
    val id: String,
    val title: String,
    val summary: String,
    val category: String,
    val defaultDurationDays: Int,
    val supportedDurations: List<Int>,
    val estimatedDailyMinutes: Int,
    val stages: List<ProgramStageDefinition>,
    val completionAchievementTitle: String,
    val stageLabelPrefix: String = "Week"
) {
    private data class StageResolution(
        val stage: ProgramStageDefinition,
        val dayInStage: Int
    )

    private fun resolveStage(dayIndex: Int): StageResolution {
        val safeDay = dayIndex.coerceAtLeast(1)
        var cursor = 0
        for (stage in stages) {
            val span = stage.stageDays.coerceAtLeast(1)
            if (safeDay <= cursor + span) {
                return StageResolution(stage, (safeDay - cursor).coerceAtLeast(1))
            }
            cursor += span
        }
        val last = stages.last()
        return StageResolution(last, ((safeDay - 1) % last.stageDays.coerceAtLeast(1)) + 1)
    }

    fun stageForDay(dayIndex: Int): ProgramStageDefinition = resolveStage(dayIndex).stage

    fun isRecoveryDay(dayIndex: Int): Boolean {
        if (dayIndex <= 0) return false
        val resolved = resolveStage(dayIndex)
        return if (resolved.stage.stageDays == 7) {
            dayIndex % 7 == 0
        } else {
            resolved.dayInStage == resolved.stage.stageDays
        }
    }

    fun activityForDay(dayIndex: Int, scalePercent: Int = 100): String {
        val resolved = resolveStage(dayIndex)
        val stage = resolved.stage
        if (isRecoveryDay(dayIndex)) {
            return "$stageLabelPrefix ${stage.weekNumber} Recovery & Review: consolidate progress, adjust pace, and write a brief reflection."
        }
        val promptIndex = (resolved.dayInStage - 1).coerceAtLeast(0)
        val prompt = stage.dailyPrompts[promptIndex % stage.dailyPrompts.size]
        val scaledMin = ((stage.baseMinutes * scalePercent.coerceIn(50, 150)) / 100).coerceAtLeast(5)
        return "$prompt (~$scaledMin min)"
    }
}

object GuidedProgramCatalog {

    val ALL_PROGRAMS: List<GuidedProgramDefinition> = listOf(
        GuidedProgramDefinition(
            id = "study_reset",
            title = "Study Reset",
            summary = "Rebuild focused study blocks, active recall, and calm exam readiness.",
            category = "Learning",
            defaultDurationDays = 30,
            supportedDurations = listOf(30, 66),
            estimatedDailyMinutes = 25,
            completionAchievementTitle = "Scholar's Rhythm",
            stages = listOf(
                ProgramStageDefinition(1, "Clear the Desk", "Environment & friction removal", 15, listOf(
                    "Set up one quiet study space and study 1 topic phone-free",
                    "Write down your top 3 subjects and study the hardest first",
                    "Practice 15 minutes of active recall without notes",
                    "Close open tabs before starting and summarize 1 page",
                    "Review yesterday's errors and build a clean flashcard set",
                    "Teach one concept aloud in plain words"
                )),
                ProgramStageDefinition(2, "Recall Loops", "Spaced retrieval & focus blocks", 25, listOf(
                    "Run one 25-minute timer on your primary subject",
                    "Test yourself on weak chapters before re-reading",
                    "Solve 5 practice problems without checking solutions first",
                    "Condense a chapter into 5 bullet takeaways",
                    "Revisit spaced flashcards from Week 1",
                    "Complete a timed mini-quiz and log gaps"
                )),
                ProgramStageDefinition(3, "Deep Synthesis", "Connecting core concepts", 30, listOf(
                    "Connect two related topics in a single mind map",
                    "Complete two back-to-back study blocks with a 5-min walk",
                    "Drill your lowest-confidence subtopic first",
                    "Write 3 exam-style questions and answer them blind",
                    "Audit study notes and prune duplicate clutter",
                    "Complete a mixed-topic recall session"
                )),
                ProgramStageDefinition(4, "Sustainable Mastery", "Exam-ready calm execution", 30, listOf(
                    "Simulate real test pacing on one full section",
                    "Review only high-leverage weak points",
                    "Keep a clean evening shut-down so sleep consolidates memory",
                    "Run a calm morning recall sprint before anything else",
                    "Finalize your reusable study checklist",
                    "Review your 30-day learning curve"
                )),
                ProgramStageDefinition(5, "Final Consolidation", "Locking in study habits", 25, listOf(
                    "Complete one intentional recall session",
                    "Plan next month's learning rhythm",
                    "Review spaced cards from the full month",
                    "Clean up study notes into one index",
                    "Run a timed synthesis drill",
                    "Lock in your core study slot"
                )),
                ProgramStageDefinition(6, "Interleaved Practice", "Mix problem types deliberately", 30, listOf(
                    "Alternate between two distinct subjects in one block",
                    "Revisit your hardest chapter from Week 2 cold",
                    "Draft a one-page cheat sheet from memory",
                    "Solve mixed past questions under mild time pressure",
                    "Spot patterns across errors",
                    "Keep phone outside room for every study block"
                )),
                ProgramStageDefinition(7, "Endurance Conditioning", "Sustained two-block clarity", 35, listOf(
                    "Complete two focused 30-min blocks with a walk break",
                    "Teach a complex concept concisely in writing",
                    "Drill speed + accuracy on core fundamentals",
                    "Keep energy steady with hydration before studying",
                    "Audit weak topics honestly",
                    "Close Week 7 with zero skipped recall"
                )),
                ProgramStageDefinition(8, "Exam Simulation", "Perform calmly under realistic constraints", 40, listOf(
                    "Run a full timed simulation without notes",
                    "Analyze every mistake by root cause (concept vs speed)",
                    "Refine high-leverage summary sheets",
                    "Practice calm breathing before starting timed work",
                    "Eliminate last-minute cramming urges",
                    "Verify strong recall across all units"
                )),
                ProgramStageDefinition(9, "Precision Polish", "Sharpen edge cases", 30, listOf(
                    "Focus strictly on remaining 15% weak gaps",
                    "Review memory anchors before sleep",
                    "Keep blocks short, crisp, and distraction-free",
                    "Audit confidence vs actual quiz score",
                    "Organize reusable study system",
                    "Enter final week composed"
                )),
                ProgramStageDefinition(10, "Lifelong Learner", "66-day study mastery", 25, listOf(
                    "Execute your automatic morning study cue",
                    "Reflect on 66 days of consistent learning",
                    "Archive completed syllabus cleanly"
                ))
            )
        ),
        GuidedProgramDefinition(
            id = "fitness_foundations",
            title = "Fitness Foundations",
            summary = "Build durable daily movement, strength consistency, and recovery.",
            category = "Health",
            defaultDurationDays = 30,
            supportedDurations = listOf(30, 66),
            estimatedDailyMinutes = 30,
            completionAchievementTitle = "Iron Foundation",
            stages = listOf(
                ProgramStageDefinition(1, "Show Up Daily", "Low-friction movement habit", 15, listOf(
                    "Complete 15 minutes of brisk walking or mobility",
                    "Do 2 light bodyweight sets focusing on clean form",
                    "Stretch hips, shoulders, and spine for 15 minutes",
                    "Track hydration alongside an outdoor walk",
                    "Complete a gentle core and posture circuit",
                    "Lay out workout gear the night before and move 15 min"
                )),
                ProgramStageDefinition(2, "Base Strength", "Structured progressive sets", 25, listOf(
                    "Warm up 5 min, then complete 3 controlled strength sets",
                    "Hit a steady cardio pace for 25 minutes",
                    "Focus on eccentric control on push & squat patterns",
                    "Add 1 extra rep per set compared to Week 1",
                    "Prioritize protein + hydration after training",
                    "Complete a balanced full-body conditioning session"
                )),
                ProgramStageDefinition(3, "Momentum", "Consistent intensity & sleep", 30, listOf(
                    "Complete your scheduled training block at a fixed hour",
                    "Include 10 min mobility after main work",
                    "Push pace slightly on interval or hill work",
                    "Log energy level honestly before and after moving",
                    "Maintain strict form even on final reps",
                    "Pair morning sunlight with 20+ min movement"
                )),
                ProgramStageDefinition(4, "Resilience", "Handling busy days cleanly", 35, listOf(
                    "Execute full session or 10-min minimum floor on tight days",
                    "Track weekly total active minutes",
                    "Focus on breathing cadence during effort",
                    "Balance upper, lower, and mobility work",
                    "Celebrate consistency over single-day PRs",
                    "Finish Week 4 strong with zero skipped warmups"
                )),
                ProgramStageDefinition(5, "Identity Lock-In", "Automatic training rhythm", 35, listOf(
                    "Train at your anchor time without debating",
                    "Maintain progressive overload safely",
                    "Audit sleep & recovery quality",
                    "Keep joint prep sharp",
                    "Sustain effortless daily steps",
                    "Lock in your long-term weekly split"
                )),
                ProgramStageDefinition(6, "Work Capacity", "Expand aerobic & strength base", 35, listOf(
                    "Add 5 minutes of steady zone-2 cardio after strength work",
                    "Focus on crisp posture under fatigue",
                    "Keep hydration consistent across busy afternoons",
                    "Track weekly movement volume",
                    "Complete full mobility flow for ankles & hips",
                    "Prioritize 7+ hours sleep for recovery"
                )),
                ProgramStageDefinition(7, "Athletic Control", "Tempo, balance & core stability", 35, listOf(
                    "Slow down eccentric reps to 3 seconds",
                    "Include unilateral balance or single-leg work",
                    "Maintain nasal breathing during warmups",
                    "Never skip cool-down stretching",
                    "Adjust intensity cleanly if energy dips",
                    "Hit every scheduled movement window"
                )),
                ProgramStageDefinition(8, "Peak Consistency", "Zero missed weeks", 40, listOf(
                    "Train outdoors or in bright light when possible",
                    "Beat your Week 2 benchmark calmly",
                    "Keep rest days active with light walking",
                    "Log post-training mood honestly",
                    "Prepare workout gear ahead of time",
                    "Complete Week 8 strong"
                )),
                ProgramStageDefinition(9, "Deload & Refine", "Smart recovery before mastery", 30, listOf(
                    "Dial intensity to 80% with pristine technique",
                    "Address any tight joints with extra mobility",
                    "Review 60-day movement consistency",
                    "Keep daily step floor solid",
                    "Lock in sustainable weekly frequency",
                    "Prepare for final mastery week"
                )),
                ProgramStageDefinition(10, "Durable Mover", "66-day movement identity", 35, listOf(
                    "Complete benchmark workout cleanly",
                    "Celebrate 66 days of showing up for your body",
                    "Carry your minimum floor habit forward"
                ))
            )
        ),
        GuidedProgramDefinition(
            id = "deep_work",
            title = "Deep Work",
            summary = "Train sustained single-task concentration and distraction resistance.",
            category = "Focus",
            defaultDurationDays = 30,
            supportedDurations = listOf(30, 66),
            estimatedDailyMinutes = 45,
            completionAchievementTitle = "Deep Architect",
            stages = listOf(
                ProgramStageDefinition(1, "Distraction Audit", "Protect one clean block", 25, listOf(
                    "Run one 25-min Focus session with notifications silenced",
                    "Define a single concrete output before starting the timer",
                    "Place phone in another room for one work block",
                    "Note every urge to switch tabs without acting on it",
                    "Batch messages into two fixed windows today",
                    "Close day with tomorrow's #1 deep task written down"
                )),
                ProgramStageDefinition(2, "Extended Flow", "Stretch focus stamina", 40, listOf(
                    "Complete a 40-min uninterrupted Focus block",
                    "Start deep work within 30 minutes of waking/starting work",
                    "Avoid social feeds until your first block finishes",
                    "Take a screen-free 5-min break between blocks",
                    "Work on high-cognitive work before reactive admin",
                    "Track focus minutes vs planned output"
                )),
                ProgramStageDefinition(3, "Double Blocks", "Compounding meaningful output", 50, listOf(
                    "Complete two 25-min or one 50-min Focus session",
                    "Decline one low-value interruption today",
                    "Ship one tangible artifact before midday",
                    "Keep workspace minimal—only active task materials",
                    "Audit which hours give your sharpest clarity",
                    "Protect afternoon focus from context switching"
                )),
                ProgramStageDefinition(4, "Peak Craft", "Deep output as default", 60, listOf(
                    "Execute a 60-min deep block on your hardest problem",
                    "Maintain calm breath when stuck instead of escaping to feeds",
                    "Batch shallow tasks into a single 20-min cleanup",
                    "Review weekly deep-work hours in Insights",
                    "Refine your pre-focus ritual",
                    "Complete final deep sprint cleanly"
                )),
                ProgramStageDefinition(5, "Integration", "Permanent focus architecture", 45, listOf(
                    "Maintain daily deep anchor block",
                    "Document your optimal focus schedule",
                    "Eliminate one recurring notification source",
                    "Protect mornings for creation over reaction",
                    "Review total weekly deep minutes",
                    "Complete 30-day focus foundation"
                )),
                ProgramStageDefinition(6, "Cognitive Stamina", "Longer uninterrupted sprints", 55, listOf(
                    "Hold single-task attention for 55 minutes cleanly",
                    "Notice boredom impulses and return to the problem",
                    "Take analog breaks without touching feeds",
                    "Sequence deep work before meetings",
                    "Write crisp end-of-block next steps",
                    "Keep desk minimal and intentional"
                )),
                ProgramStageDefinition(7, "Deep Synthesis", "Tackle ambiguous hard problems", 60, listOf(
                    "Spend full block on high-uncertainty architecture or writing",
                    "Break complex problems into verifiable sub-deliverables",
                    "Protect a 2-hour calendar moat on two days",
                    "Avoid multitasking during any Focus timer",
                    "Review weekly output quality vs hours",
                    "Finish Week 7 with high-signal work"
                )),
                ProgramStageDefinition(8, "Distraction Immunity", "Calm environment mastery", 55, listOf(
                    "Run Focus Guard strict mode for peak blocks",
                    "Keep messaging apps closed until scheduled windows",
                    "Recover cleanly within 2 minutes after unavoidable interruptions",
                    "Audit energy curve across morning vs afternoon",
                    "Deliver one major milestone",
                    "Maintain steady shutdown ritual"
                )),
                ProgramStageDefinition(9, "High-Leverage Craft", "Less noise, deeper impact", 50, listOf(
                    "Say no to one low-leverage commitment",
                    "Double down on your highest-value skill block",
                    "Keep cognitive rest clean in evenings",
                    "Reflect on 60 days of focus gains",
                    "Fine-tune ideal block duration",
                    "Complete Week 9 cleanly"
                )),
                ProgramStageDefinition(10, "Master of Attention", "66-day deep work identity", 45, listOf(
                    "Execute your signature deep-work morning automatically",
                    "Document lessons from 66 days of single-task craft",
                    "Carry deep-work habits forward"
                ))
            )
        ),
        GuidedProgramDefinition(
            id = "digital_balance",
            title = "Digital Balance",
            summary = "Reclaim attention from impulsive scrolling and late-night screens.",
            category = "Mindfulness",
            defaultDurationDays = 30,
            supportedDurations = listOf(30, 66),
            estimatedDailyMinutes = 15,
            completionAchievementTitle = "Attention Sovereign",
            stages = listOf(
                ProgramStageDefinition(1, "Awareness", "Notice autopilot triggers", 10, listOf(
                    "Keep first 20 minutes after waking completely screen-free",
                    "Log screen time honestly without judgment",
                    "Disable 3 non-human notification badges",
                    "Leave phone out of reach during meals",
                    "Replace one evening scroll with 10 min reading",
                    "Notice what emotion triggers mindless unlocking"
                )),
                ProgramStageDefinition(2, "Boundaries", "Clean device friction", 15, listOf(
                    "Charge phone outside bedroom or across the room",
                    "Use grayscale or Focus Guard during peak work hours",
                    "Keep short-form video feeds off before noon",
                    "Set a hard digital sunset 45 min before sleep",
                    "Batch messaging checks to 3 intentional moments",
                    "Take a 30-min phone-free walk"
                )),
                ProgramStageDefinition(3, "Replacement", "Fill reclaimed hours well", 20, listOf(
                    "Spend 20 reclaimed minutes on an offline craft or book",
                    "Keep mornings analog: water, sunlight, plan",
                    "Mute noisy group chats permanently",
                    "Journal one insight gained from quiet boredom",
                    "Finish work without doomscrolling afterward",
                    "Enjoy one distraction-free conversation"
                )),
                ProgramStageDefinition(4, "Calm Default", "Intentional tech use", 15, listOf(
                    "Use apps with clear intent and exit immediately",
                    "Keep bedroom 100% scroll-free",
                    "Audit home screen—hide time-sink apps",
                    "Review 30-day screen-time shift",
                    "Protect weekend mornings offline",
                    "Write your personal digital boundary charter"
                )),
                ProgramStageDefinition(5, "Steady Presence", "Sustained calm attention", 15, listOf(
                    "Keep phone-free morning & evening bookends",
                    "Lock in your Focus Guard rules",
                    "Enjoy 20 minutes of quiet offline reading",
                    "Leave phone in bag during social time",
                    "Notice mental clarity after low-scroll days",
                    "Complete 30-day digital reset"
                )),
                ProgramStageDefinition(6, "Analog Evenings", "Reclaim late-day calm", 20, listOf(
                    "Keep screens off 60 minutes before sleep",
                    "Swap evening feeds for journaling or walking",
                    "Unsubscribe from 5 noisy newsletters or channels",
                    "Keep notifications strictly human-only",
                    "Practice waiting in line without reaching for your phone",
                    "Protect restful weekends"
                )),
                ProgramStageDefinition(7, "Single-Screen Rule", "One device, one purpose", 15, listOf(
                    "Watch or read intentionally—zero dual-screen scrolling",
                    "Keep work browser stripped to active project tabs",
                    "Use intentional search instead of algorithmic feeds",
                    "Log sleep quality after screen-free evenings",
                    "Spend 30 minutes outdoors phone-free",
                    "Audit weekly screen pickups"
                )),
                ProgramStageDefinition(8, "Mental Quiet", "Comfort with stillness", 20, listOf(
                    "Start day with 10 minutes of stillness before screens",
                    "Replace reactive scrolling breaks with 3-min walks",
                    "Keep bedroom permanently charger-free",
                    "Journal one creative idea born from boredom",
                    "Share uninterrupted attention with family or friends",
                    "Maintain calm boundaries effortlessly"
                )),
                ProgramStageDefinition(9, "Intentional Tooling", "Technology serves your goals", 15, listOf(
                    "Review app permissions and trim non-essential tools",
                    "Keep Focus Guard defaults active during deep blocks",
                    "Reflect on attention span gains over 60 days",
                    "Design your permanent weekend tech rhythm",
                    "Keep social media web-only or strictly timed",
                    "Complete Week 9 cleanly"
                )),
                ProgramStageDefinition(10, "Sovereign Attention", "66-day mindful tech identity", 15, listOf(
                    "Honor morning & night screen bookends automatically",
                    "Review your 66-day digital balance charter",
                    "Carry quiet focus forward"
                ))
            )
        ),
        GuidedProgramDefinition(
            id = "morning_discipline",
            title = "Morning Discipline",
            summary = "Win the first hour with deliberate hydration, planning, and action.",
            category = "Discipline",
            defaultDurationDays = 30,
            supportedDurations = listOf(30, 66),
            estimatedDailyMinutes = 20,
            completionAchievementTitle = "Dawn Commander",
            stages = listOf(
                ProgramStageDefinition(1, "Wake Anchor", "Consistent wake & first win", 10, listOf(
                    "Wake within your target 30-min window and hydrate immediately",
                    "Make your bed and open curtains for natural light",
                    "Review today's Top 3 Priorities before checking messages",
                    "Complete 5 minutes of quiet breathing or stretching",
                    "Prepare tomorrow's clothes & desk tonight",
                    "Avoid snoozing—feet on floor on first alarm"
                )),
                ProgramStageDefinition(2, "Clean Sequence", "Stack morning habits smoothly", 20, listOf(
                    "Run your Morning Routine in exact sequence",
                    "Add 10 min reading or journaling after hydration",
                    "Zero reactive news or social media in hour one",
                    "Eat a clean unhurried breakfast or fast intentionally",
                    "Start Priority #1 before mid-morning",
                    "Track wake time consistency across 6 days"
                )),
                ProgramStageDefinition(3, "Momentum Lock", "Effortless early execution", 25, listOf(
                    "Complete one meaningful task before 9 AM",
                    "Pair sunlight + movement within 45 min of waking",
                    "Keep evening wind-down steady so mornings feel natural",
                    "Refine routine order to eliminate dead transitions",
                    "Stay calm and execute even on low-sleep mornings",
                    "Verify all morning habits completed consecutively"
                )),
                ProgramStageDefinition(4, "Standard Set", "First-hour excellence", 25, listOf(
                    "Execute full morning stack without willpower friction",
                    "Protect your first hour from external requests",
                    "Journal a 2-sentence morning intention",
                    "Audit energy levels at noon vs Week 1",
                    "Keep weekend wake times within 45 min",
                    "Celebrate 30 days of intentional mornings"
                )),
                ProgramStageDefinition(5, "Automatic Dawn", "Identity-level morning standard", 20, listOf(
                    "Maintain consistent wake anchor",
                    "Execute Priority #1 effortlessly",
                    "Keep evening prep crisp",
                    "Refine seasonal light & hydration",
                    "Audit sleep duration",
                    "Carry morning discipline forward"
                )),
                ProgramStageDefinition(6, "Early Leverage", "Win before noon consistently", 25, listOf(
                    "Protect the first 60 minutes from reactive messages",
                    "Complete 15 minutes of mobility + sunlight outdoors",
                    "Review weekly goals calmly over morning water/tea",
                    "Keep breakfast clean and predictable",
                    "Start creative/deep work right after morning sequence",
                    "Audit morning energy vs Week 1"
                )),
                ProgramStageDefinition(7, "Weatherproof Routine", "Hold anchor on busy mornings", 20, listOf(
                    "Execute your 10-min express morning stack on tight days",
                    "Never trade morning clarity for snooze cycles",
                    "Keep clothes and desk staged every evening",
                    "Hydrate before caffeine",
                    "Maintain weekend wake consistency",
                    "Complete Week 7 cleanly"
                )),
                ProgramStageDefinition(8, "Calm Intensity", "Unhurried high-output mornings", 25, listOf(
                    "Wake 10 minutes earlier if rushed—prioritize margin",
                    "Log top 3 wins from yesterday before starting today",
                    "Move through routine steps with steady calm",
                    "Pair morning completion with Focus block #1",
                    "Keep evening shutdown strict",
                    "Hold 8 consecutive weeks of dawn momentum"
                )),
                ProgramStageDefinition(9, "Peak Rhythm", "Sleep + morning synergy", 20, listOf(
                    "Align evening lights-out with wake target",
                    "Eliminate friction in your first 15 minutes",
                    "Reflect on 60 days of structured mornings",
                    "Refine routine step timings",
                    "Enjoy effortless early execution",
                    "Enter final stretch strong"
                )),
                ProgramStageDefinition(10, "Dawn Standard", "66-day morning mastery", 20, listOf(
                    "Execute full morning anchor naturally",
                    "Celebrate 66 intentional mornings",
                    "Lock in your permanent wake ritual"
                ))
            )
        ),
        GuidedProgramDefinition(
            id = "consistency_builder",
            title = "Consistency Builder",
            summary = "66-day habit automation blueprint built around minimum floors and zero zero-days.",
            category = "Consistency",
            defaultDurationDays = 66,
            supportedDurations = listOf(30, 66),
            estimatedDailyMinutes = 15,
            completionAchievementTitle = "Unbroken Chain",
            stages = listOf(
                ProgramStageDefinition(1, "Frictionless Start", "Set tiny unbreakable floors", 10, listOf(
                    "Define a 2-minute minimum floor for your core habit",
                    "Attach your habit to an existing daily cue",
                    "Log completion immediately after finishing",
                    "Keep expectations realistic—never skip twice",
                    "Track triggers that make afternoon habits slip",
                    "Complete Week 1 with clean honest logs"
                )),
                ProgramStageDefinition(2, "Cue Anchoring", "Tie habits to time & place", 15, listOf(
                    "Perform your core habit in the same location",
                    "Use a clean reminder sound without snoozing",
                    "Practice the minimum floor on your busiest day",
                    "Pair habit completion with a brief breath of satisfaction",
                    "Eliminate one obstacle from your setup",
                    "Review your 14-day streak grid"
                )),
                ProgramStageDefinition(3, "The Dip", "Push past novelty fade", 15, listOf(
                    "Show up on a day you don't feel motivated",
                    "Use Focus Mode for 15 min when resistance hits",
                    "Keep promises small rather than breaking them",
                    "Note how fast resistance fades once you begin",
                    "Simplify any over-engineered routine step",
                    "Reflect on 3 weeks of steady proof"
                )),
                ProgramStageDefinition(4, "Automaticity", "Routine turns into reflex", 15, listOf(
                    "Notice cues triggering action with less debate",
                    "Scale target slightly only if energy feels steady",
                    "Protect rest days intentionally without guilt",
                    "Review Insights consistency trend",
                    "Encourage yourself with factual completion numbers",
                    "Cross the 28-day mark cleanly"
                )),
                ProgramStageDefinition(5, "Midpoint Resilience", "Handling disruptions gracefully", 20, listOf(
                    "Adapt schedule cleanly during travel or busy weeks",
                    "Keep one anchor habit non-negotiable",
                    "Use reflection instead of self-criticism after slips",
                    "Maintain honest logs—zero fabricated entries",
                    "Audit which time slot yields 90%+ completion",
                    "Stay steady through Day 35"
                )),
                ProgramStageDefinition(6, "Compounding", "Seeing quiet results", 20, listOf(
                    "Compare current month vs previous month in Insights",
                    "Refine habit notes with lessons learned",
                    "Keep minimum floor ready for unexpected days",
                    "Stack one tiny complementary action",
                    "Maintain calm pace without burnout",
                    "Celebrate crossing Day 42"
                )),
                ProgramStageDefinition(7, "Identity Shift", "From trying to being", 20, listOf(
                    "Act as someone who simply does the work",
                    "Protect evening planning for tomorrow",
                    "Prune any habit that no longer serves real goals",
                    "Stay consistent on weekends",
                    "Log mood alongside consistency",
                    "Pass Day 49 with steady momentum"
                )),
                ProgramStageDefinition(8, "Deep Groove", "Low effort, high reliability", 15, listOf(
                    "Execute daily stack with minimal friction",
                    "Review Rank progress honestly",
                    "Support focus with clean sleep",
                    "Keep environment supportive",
                    "Document what made this streak durable",
                    "Cross Day 56 cleanly"
                )),
                ProgramStageDefinition(9, "66-Day Mastery", "Habit wired for life", 15, listOf(
                    "Finalize your sustainable post-program cadence",
                    "Review full transformation across Weeks 1–9",
                    "Keep minimum floors intact",
                    "Select your next personal growth focus",
                    "Maintain honest daily logging",
                    "Close Week 9 with calm pride"
                )),
                ProgramStageDefinition(10, "Lifelong Reflex", "Automatic execution standard", 15, listOf(
                    "Execute core habit without negotiation",
                    "Celebrate Day 65 steady consistency",
                    "Finish Day 66 — true automaticity unlocked"
                ))
            )
        ),
        GuidedProgramDefinition(
            id = "developer_growth",
            title = "Developer Growth",
            summary = "Sharpen engineering craft through deliberate practice, reading, and shipping.",
            category = "Engineering",
            defaultDurationDays = 30,
            supportedDurations = listOf(30, 66),
            estimatedDailyMinutes = 40,
            completionAchievementTitle = "Craftsman Engineer",
            stages = listOf(
                ProgramStageDefinition(1, "Clean Fundamentals", "Focused coding & docs reading", 30, listOf(
                    "Read 15 pages of engineering docs/source code before coding",
                    "Write clean tests for one tricky edge case",
                    "Refactor one overly complex function into small clear units",
                    "Solve one systems or algorithm problem without hints",
                    "Document an architectural decision in clear prose",
                    "Review your own recent diff with fresh eyes"
                )),
                ProgramStageDefinition(2, "Deep Debugging", "Root-cause mastery", 40, listOf(
                    "Trace a bug to its root cause before touching code",
                    "Run a 40-min uninterrupted Focus block on core architecture",
                    "Profile memory or latency in a real project",
                    "Study one open-source pattern and summarize why it works",
                    "Practice keyboard-driven navigation & clean commits",
                    "Ship one self-contained improvement cleanly"
                )),
                ProgramStageDefinition(3, "System Design", "Think in boundaries & invariants", 45, listOf(
                    "Diagram data flow & failure modes for your current module",
                    "Eliminate one race condition or state inconsistency risk",
                    "Write thorough failure/recovery tests",
                    "Review security & input validation on boundaries",
                    "Pair deep work with clear TODO pruning",
                    "Publish or demo one small working milestone"
                )),
                ProgramStageDefinition(4, "Shipping Velocity", "Consistent high-craft output", 45, listOf(
                    "Deliver a clean feature end-to-end with tests",
                    "Mentor or write a crisp technical note explaining a concept",
                    "Audit technical debt and resolve one lingering paper-cut",
                    "Maintain strict zero-distraction coding blocks",
                    "Measure weekly deep engineering hours",
                    "Review 30-day code & learning growth"
                )),
                ProgramStageDefinition(5, "Staff Craft", "Long-term technical leverage", 40, listOf(
                    "Design resilient interfaces",
                    "Keep continuous reading + building cadence",
                    "Write clear design docs before large changes",
                    "Automate one repetitive workflow check",
                    "Review test coverage on critical paths",
                    "Complete 30-day craft sprint"
                )),
                ProgramStageDefinition(6, "Performance & Scale", "Measure before optimizing", 45, listOf(
                    "Benchmark real bottlenecks with reproducible metrics",
                    "Inspect SQLite/API query plans or memory allocations",
                    "Eliminate unnecessary state churn or re-renders",
                    "Document trade-offs clearly",
                    "Keep error paths explicit and observable",
                    "Ship one measurable optimization"
                )),
                ProgramStageDefinition(7, "Reliability & Security", "Harden boundaries", 45, listOf(
                    "Audit trust boundaries and untrusted inputs",
                    "Add regression tests for past bugs",
                    "Verify clean failure & rollback semantics",
                    "Simplify complex state machines",
                    "Review dependency hygiene",
                    "Close Week 7 with zero flaky tests"
                )),
                ProgramStageDefinition(8, "Architecture Clarity", "Simple, composable systems", 50, listOf(
                    "Untangle one tight coupling cleanly",
                    "Write concise module README or architecture notes",
                    "Read a classic systems paper or deep source module",
                    "Keep PRs small, focused, and easy to verify",
                    "Protect uninterrupted coding blocks",
                    "Deliver Week 8 milestone"
                )),
                ProgramStageDefinition(9, "Multiplier Mindset", "Elevate team & codebase", 40, listOf(
                    "Polish developer ergonomics & build speed",
                    "Share one crisp technical write-up",
                    "Audit open technical debt calmly",
                    "Reflect on 60 days of engineering practice",
                    "Sharpen estimation & scoping",
                    "Finish Week 9 cleanly"
                )),
                ProgramStageDefinition(10, "Master Builder", "66-day engineering craft", 40, listOf(
                    "Ship final capstone improvement with clean tests",
                    "Review 66 days of deliberate practice",
                    "Maintain permanent craft habits"
                ))
            )
        ),
        GuidedProgramDefinition(
            id = "creator_momentum",
            title = "Creator Momentum",
            summary = "Turn ideas into published work daily without perfectionism paralysis.",
            category = "Creation",
            defaultDurationDays = 30,
            supportedDurations = listOf(30, 66),
            estimatedDailyMinutes = 30,
            completionAchievementTitle = "Relentless Maker",
            stages = listOf(
                ProgramStageDefinition(1, "Capture & Sketch", "Generate raw material daily", 20, listOf(
                    "Capture 5 raw ideas into Inbox without judging them",
                    "Draft 300 words or 1 rough sketch in 20 minutes",
                    "Study one piece of work you admire and dissect why it works",
                    "Create before consuming anyone else's feed",
                    "Turn one raw Inbox thought into an outline",
                    "Review Week 1 drafts and pick one to finish"
                )),
                ProgramStageDefinition(2, "Finish Small", "Build the shipping muscle", 30, listOf(
                    "Complete one small creative piece from start to finish",
                    "Edit ruthlessly—cut 20% fluff for clarity",
                    "Run a 30-min creation Focus block with zero tabs",
                    "Collect feedback or self-critique objectively",
                    "Build a reusable template for your workflow",
                    "Publish or archive one finished artifact"
                )),
                ProgramStageDefinition(3, "Consistent Cadence", "Separate creating from editing", 35, listOf(
                    "Draft freely first, polish in a separate block",
                    "Create 3 variations of one hook or concept",
                    "Keep an idea bank so blank-page friction disappears",
                    "Ship despite minor imperfection—iterate in public",
                    "Guard creative mornings from admin chores",
                    "Review output volume across 3 weeks"
                )),
                ProgramStageDefinition(4, "Signature Voice", "Quality through volume & clarity", 35, listOf(
                    "Produce your strongest piece of the month",
                    "Synthesize recurring themes across your journal & drafts",
                    "Refine distribution or portfolio presentation",
                    "Keep creative energy fresh with offline walks",
                    "Plan next month's flagship project",
                    "Celebrate shipping consistently for 30 days"
                )),
                ProgramStageDefinition(5, "Studio Rhythm", "Sustainable creative life", 30, listOf(
                    "Keep create-before-consume anchor",
                    "Maintain weekly shipping cadence",
                    "Organize completed works in an archive",
                    "Capture 5 fresh prompts for next month",
                    "Polish one draft into shareable form",
                    "Complete 30-day creator sprint"
                )),
                ProgramStageDefinition(6, "Series Building", "Compound through connected work", 35, listOf(
                    "Plan a 4-part series around one clear theme",
                    "Draft Part 1 without self-editing",
                    "Tighten openings and concrete examples",
                    "Keep creative workspace clutter-free",
                    "Study one craft master's structure",
                    "Ship Part 1 cleanly"
                )),
                ProgramStageDefinition(7, "Deep Craft", "Raise the quality bar calmly", 40, listOf(
                    "Rework one older piece with fresh clarity",
                    "Spend 35 min on visual or structural polish",
                    "Cut anything that doesn't earn its place",
                    "Collect honest notes on what resonated",
                    "Keep daily capture habit light",
                    "Publish Part 2/3 on schedule"
                )),
                ProgramStageDefinition(8, "Creative Endurance", "Create even on ordinary days", 35, listOf(
                    "Show up for 20 minutes minimum even when uninspired",
                    "Walk offline when stuck—no feed scrolling",
                    "Batch distribution separately from creation",
                    "Maintain clean morning creation block",
                    "Reflect on creative output over 8 weeks",
                    "Finish Week 8 strong"
                )),
                ProgramStageDefinition(9, "Flagship Polish", "Bring your best piece home", 40, listOf(
                    "Refine your flagship project of the 66-day run",
                    "Verify every detail from title to closing line",
                    "Prepare clean presentation or release notes",
                    "Archive unused fragments without guilt",
                    "Review growth in voice and speed",
                    "Enter final week ready to ship"
                )),
                ProgramStageDefinition(10, "Prolific Maker", "66-day creative identity", 30, listOf(
                    "Publish or finalize your 66-day flagship work",
                    "Reflect on 66 days of showing up as a maker",
                    "Carry your create-first rhythm forward"
                ))
            )
        ),
        GuidedProgramDefinition(
            id = "digital_detox",
            title = "21-Day Digital Detox",
            summary = "Reclaim attention from compulsive feeds, mute noise, and build calm offline anchors.",
            category = "Mindfulness",
            defaultDurationDays = 21,
            supportedDurations = listOf(21),
            estimatedDailyMinutes = 20,
            completionAchievementTitle = "Digital Autonomy",
            stageLabelPrefix = "Week",
            stages = listOf(
                ProgramStageDefinition(1, "Awareness & Friction", "Expose triggers and raise scroll friction", 15, listOf(
                    "Audit your screen-time pickups and disable all non-human push badges",
                    "Keep phone out of the bedroom tonight and use an offline alarm",
                    "Delay first morning feed check until after water, sunlight, and priority action",
                    "Move every infinite-scroll app off your home screen into a deep folder",
                    "Switch display to grayscale during work hours to dull dopamine cues",
                    "Notice every boredom-triggered pickup for one full day without acting on three"
                ), stageDays = 7),
                ProgramStageDefinition(2, "Offline Substitution", "Replace scroll loops with tactile anchors", 20, listOf(
                    "Replace evening doomscrolling with 20 minutes of print or library reading",
                    "Take one 20-minute outdoor walk with zero audio, podcasts, or phone checks",
                    "Eat every meal today completely screen-free at a table",
                    "Batch all messaging & inbox checks into two calm 15-minute windows",
                    "Leave your phone in another room during one full 45-minute deep block",
                    "Spend 20 minutes on an offline craft, stretch, or face-to-face conversation"
                ), stageDays = 7),
                ProgramStageDefinition(3, "Intentional Autonomy", "Lock in calm permanent boundaries", 20, listOf(
                    "Run a 4-hour afternoon airplane-mode sprint on your hardest priority",
                    "Unsubscribe from 10 noisy newsletters, channels, or group feeds",
                    "Write explicit rules for when and why you open social or news apps",
                    "Protect the final 60 minutes before sleep completely screen-free",
                    "Practice sitting quietly for 10 minutes with zero stimulation or media",
                    "Finalize your reusable weekly digital Sabbath and screen boundary checklist"
                ), stageDays = 7)
            )
        ),
        GuidedProgramDefinition(
            id = "executor_90",
            title = "90-Day Executor Challenge",
            summary = "Six 15-day phases forging elite daily discipline, deep output, energy mastery, and identity.",
            category = "Mastery",
            defaultDurationDays = 90,
            supportedDurations = listOf(90),
            estimatedDailyMinutes = 45,
            completionAchievementTitle = "90-Day Executor",
            stageLabelPrefix = "Phase",
            stages = listOf(
                ProgramStageDefinition(1, "Foundation & Minimum Floors", "Eliminate zero-days with iron daily anchors", 25, listOf(
                    "Define your 3 non-negotiable daily anchors and hit all 3 before evening",
                    "Set up morning hydration, daylight, and zero-feed first 30 minutes",
                    "Write tomorrow's #1 priority on paper before shutting down tonight",
                    "Execute your minimum floor habit even on the busiest window today",
                    "Clear physical desk clutter so starting work takes under 10 seconds",
                    "Complete one uninterrupted 25-minute Focus block on your primary goal",
                    "Audit every recurring time leak and cut one low-value commitment",
                    "Pair an existing daily cue with your newest keystone habit",
                    "Track energy peak hours across morning, afternoon, and evening",
                    "Deliver one small unfinished task you procrastinated on all week",
                    "Protect sleep start window within 30 minutes of target bedtime",
                    "Review your 2-week consistency log with brutal honesty",
                    "Refine friction points on any anchor you nearly skipped",
                    "Lock in your permanent morning launch sequence"
                ), stageDays = 15),
                ProgramStageDefinition(2, "Deep Output & Elimination", "Protect long focus windows and prune noise", 40, listOf(
                    "Complete a 45-minute single-task Focus block before opening inbox",
                    "Say no to one optional request that dilutes your 90-day objective",
                    "Define exact concrete output before starting each deep work timer",
                    "Batch all messages into two fixed windows instead of constant checking",
                    "Work on your hardest intellectual problem during peak energy hours",
                    "Log every context-switch urge and stay with the task anyway",
                    "Complete two 30-minute deep blocks with a 5-minute offline walk between",
                    "Eliminate one recurring digital distraction permanently",
                    "Finish one meaningful deliverable 24 hours ahead of self-imposed deadline",
                    "Review output quality vs hours spent—optimize leverage, not busyness",
                    "Create a reusable checklist for your highest-value weekly workflow",
                    "Spend 25 minutes reading & extracting one actionable mental model",
                    "Audit calendar for fragmented blocks and consolidate open focus time",
                    "Close Phase 2 by shipping a tangible milestone artifact"
                ), stageDays = 15),
                ProgramStageDefinition(3, "Energy & Recovery Architecture", "Build physical stamina behind cognitive execution", 35, listOf(
                    "Hit 30 minutes of deliberate strength or zone-2 movement today",
                    "Cut caffeine 9 hours before sleep and observe next-morning clarity",
                    "Take a 15-minute brisk walk after your main meal for steady glucose",
                    "Run a 10-minute mobility & posture reset between afternoon blocks",
                    "Eat whole-food protein-forward meals with zero screen distraction",
                    "Practice 5 minutes of slow nasal box breathing before high-stakes work",
                    "Protect a full 60-minute digital sunset before bedtime",
                    "Hydrate consistently before noon and track afternoon focus stability",
                    "Notice the earliest signal of mental fatigue and take a clean 10-min reset",
                    "Train at scheduled time without negotiating with mood",
                    "Prep workout clothes and workspace the night before",
                    "Audit weekly sleep hours against daily focus completion rate",
                    "Replace one passive evening habit with restorative stillness or reading",
                    "Consolidate your high-energy daily recovery blueprint"
                ), stageDays = 15),
                ProgramStageDefinition(4, "Compounding Mastery & Calibration", "Sharpen skill depth and honest feedback loops", 45, listOf(
                    "Spend 40 minutes on deliberate skill drills right at your edge of difficulty",
                    "Seek objective feedback or test your work against real standards",
                    "Write a crisp 1-page post-mortem on your biggest recent bottleneck",
                    "Practice active recall or teach one complex concept from memory",
                    "Raise your primary Focus duration or training target by 10%",
                    "Review all active habits—prune dead weight and sharpen core anchors",
                    "Capture 3 asymmetric opportunities you have been avoiding",
                    "Execute one bold outreach or creative pitch you usually hesitate on",
                    "Document the system behind your most consistent habit so it survives travel",
                    "Run a 60-minute synthesis session connecting lessons from your Library",
                    "Audit financial, learning, and health metrics on one clean scoreboard",
                    "Eliminate one hidden excuse slowing down your primary craft",
                    "Double down on the top 20% actions producing 80% of your progress",
                    "Calibrate Phase 5 stretch goals with clear weekly metrics"
                ), stageDays = 15),
                ProgramStageDefinition(5, "Pressure-Tested Execution", "Sustain excellence when motivation dips", 50, listOf(
                    "Execute your full morning stack immediately without waiting to feel ready",
                    "Handle an unexpected schedule disruption using your minimum floor without breaking chain",
                    "Deliver two back-to-back deep blocks totaling 75+ focused minutes",
                    "Refuse perfectionism—ship a clean working draft under real time constraints",
                    "Stay composed through frustration on a hard problem for 30 straight minutes",
                    "Keep evening shutdown crisp even after a demanding workday",
                    "Revisit your original Day-1 commitment and measure real behavioral change",
                    "Mentor, encourage, or share a clear practical insight with one peer",
                    "Run an honest ego & blind-spot check in your reflection journal",
                    "Tackle the most avoided item on your backlog in the first hour",
                    "Maintain strict phone-outside-workspace boundary all day",
                    "Audit consistency across all 5 phases—spot any creeping complacency",
                    "Complete a high-output sprint followed by deliberate offline recovery",
                    "Enter the final 15-day stretch composed and locked in"
                ), stageDays = 15),
                ProgramStageDefinition(6, "Permanent Executor Identity", "Transition 90-day discipline into lifelong default", 40, listOf(
                    "Execute your keystone anchors automatically—notice zero internal debate",
                    "Synthesize your top 5 non-negotiable operating rules for the next year",
                    "Organize notes, templates, and library highlights into a permanent reference",
                    "Complete a flagship 60-minute deep creation or capstone session",
                    "Audit which habits feel effortless now vs Day 1",
                    "Design your anti-relapse comeback protocol for future busy weeks",
                    "Ship or finalize your primary 90-day outcome deliverable",
                    "Express genuine gratitude to someone who supported your focus",
                    "Review your 90-day transformation across mind, craft, and health",
                    "Set your next quarter's single most important breakthrough target",
                    "Keep humility high—treat mastery as a daily practice, not a finish line",
                    "Clean up open loops across inbox, planner, and workspace",
                    "Run one final peak-focus block with total presence",
                    "Write your Day-89 manifesto on who you have become through 90 days of action"
                ), stageDays = 15)
            )
        )
    )

    fun byId(id: String): GuidedProgramDefinition? = ALL_PROGRAMS.firstOrNull { it.id == id }
}
