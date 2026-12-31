package com.dayflow.timetable.domain

import com.dayflow.timetable.data.model.ActivityLog
import com.dayflow.timetable.data.model.CircadianPhase
import com.dayflow.timetable.data.model.ScheduleTask
import com.dayflow.timetable.data.model.TaskCategory

data class ActivitySuggestion(
    val id: String,
    val title: String,
    val description: String,
    val category: TaskCategory,
    val recommendedPhase: CircadianPhase,
    val durationMinutes: Int,
    val suggestedAfterTaskId: Long?,
    val suggestedAfterLabel: String,
    val reason: String
) {
    fun formattedCircadianSlot(): String = "${recommendedPhase.displayName} • $suggestedAfterLabel"
}

object SuggestionEngine {

    private data class CandidateActivity(
        val id: String,
        val title: String,
        val description: String,
        val category: TaskCategory,
        val idealPhase: CircadianPhase,
        val durationMinutes: Int,
        val keywords: List<String>,
        val benefitTag: String
    )

    // 4 curated activities per life aspect (28 total), each aligned with its natural Circadian phase.
    private val catalog = listOf(
        // HEALTH (4)
        CandidateActivity(
            id = "brisk_walk",
            title = "20-Min Outdoor Brisk Walk",
            description = "Step outside without screens to reset posture, boost circulation, and clear mental fatigue.",
            category = TaskCategory.HEALTH,
            idealPhase = CircadianPhase.MIDDAY_DIP,
            durationMinutes = 20,
            keywords = listOf("walk", "jog", "run", "outdoor", "steps"),
            benefitTag = "Re-energizes your natural midday circadian dip"
        ),
        CandidateActivity(
            id = "stretch_mobility",
            title = "15-Min Stretch & Mobility Flow",
            description = "Loosen neck, shoulders, hips, and lower back with a guided mobility reset.",
            category = TaskCategory.HEALTH,
            idealPhase = CircadianPhase.WAKE_UP,
            durationMinutes = 15,
            keywords = listOf("stretch", "yoga", "mobility", "workout", "exercise", "gym"),
            benefitTag = "Wakes up joints and blood flow right after rising"
        ),
        CandidateActivity(
            id = "hydration_fuel",
            title = "Hydration & Whole-Food Fuel Break",
            description = "Drink 500ml water with electrolytes and prepare a clean, protein-rich snack.",
            category = TaskCategory.HEALTH,
            idealPhase = CircadianPhase.WAKE_UP,
            durationMinutes = 10,
            keywords = listOf("water", "hydrate", "snack", "nutrition", "electrolyte"),
            benefitTag = "Anchors metabolic rhythm and steady energy"
        ),
        CandidateActivity(
            id = "core_posture_circuit",
            title = "15-Min Bodyweight Core & Posture Set",
            description = "Do 3 quick rounds of planks, squats, and scapular squeezes to awaken strength.",
            category = TaskCategory.HEALTH,
            idealPhase = CircadianPhase.AFTERNOON_WAVE,
            durationMinutes = 15,
            keywords = listOf("plank", "squat", "pushup", "core", "strength"),
            benefitTag = "Matches peak afternoon physical coordination"
        ),

        // KNOWLEDGE (4)
        CandidateActivity(
            id = "book_reading",
            title = "Read 15 Pages of a Book",
            description = "Unplug from feeds and read a chapter of a non-fiction or classic book.",
            category = TaskCategory.KNOWLEDGE,
            idealPhase = CircadianPhase.WIND_DOWN,
            durationMinutes = 25,
            keywords = listOf("book", "read", "chapter", "novel"),
            benefitTag = "Calms the mind before sleep while compounding Knowledge"
        ),
        CandidateActivity(
            id = "micro_learning",
            title = "20-Min Skill Micro-Learning",
            description = "Watch a focused tutorial, study a new concept, or take concise notes on a topic.",
            category = TaskCategory.KNOWLEDGE,
            idealPhase = CircadianPhase.MORNING_PEAK,
            durationMinutes = 20,
            keywords = listOf("learn", "study", "course", "tutorial"),
            benefitTag = "Leverages high morning neuroplasticity"
        ),
        CandidateActivity(
            id = "podcast_deep_dive",
            title = "Listen to an Educational Podcast",
            description = "Queue a high-signal science, history, or technology episode and jot down 2 key takeaways.",
            category = TaskCategory.KNOWLEDGE,
            idealPhase = CircadianPhase.MIDDAY_DIP,
            durationMinutes = 25,
            keywords = listOf("podcast", "audio", "lecture", "talk"),
            benefitTag = "Effortless learning during low-intensity midday reset"
        ),
        CandidateActivity(
            id = "feynman_notes",
            title = "15-Min Concept Summary Note",
            description = "Explain one idea you learned this week in simple plain language in a personal note.",
            category = TaskCategory.KNOWLEDGE,
            idealPhase = CircadianPhase.AFTERNOON_WAVE,
            durationMinutes = 15,
            keywords = listOf("summary", "notes", "feynman", "write", "flashcard"),
            benefitTag = "Locks in retention through active recall"
        ),

        // CAREER (4)
        CandidateActivity(
            id = "career_roadmap",
            title = "15-Min Career Leverage Review",
            description = "Identify one high-impact skill, portfolio piece, or deliverable that accelerates your career.",
            category = TaskCategory.CAREER,
            idealPhase = CircadianPhase.MORNING_PEAK,
            durationMinutes = 15,
            keywords = listOf("career", "resume", "portfolio", "mentor", "promotion"),
            benefitTag = "Uses peak cognitive clarity for strategic Career thinking"
        ),
        CandidateActivity(
            id = "deep_work_prep",
            title = "Plan Tomorrow's Top Career Priority",
            description = "Define the single most valuable work outcome for tomorrow so you wake with zero friction.",
            category = TaskCategory.CAREER,
            idealPhase = CircadianPhase.WIND_DOWN,
            durationMinutes = 15,
            keywords = listOf("priority", "roadmap", "strategy", "plan"),
            benefitTag = "Closes work loops before evening wind-down"
        ),
        CandidateActivity(
            id = "industry_pulse",
            title = "15-Min Industry Trends Scan",
            description = "Read 2 curated articles or release notes in your field to stay ahead of the curve.",
            category = TaskCategory.CAREER,
            idealPhase = CircadianPhase.MIDDAY_DIP,
            durationMinutes = 15,
            keywords = listOf("industry", "trend", "newsletter", "article"),
            benefitTag = "Ideal light-focus block during midday"
        ),
        CandidateActivity(
            id = "peer_outreach",
            title = "Connect With a Peer or Mentor",
            description = "Share a thoughtful update or question with a respected colleague or industry contact.",
            category = TaskCategory.CAREER,
            idealPhase = CircadianPhase.AFTERNOON_WAVE,
            durationMinutes = 15,
            keywords = listOf("network", "linkedin", "colleague", "outreach"),
            benefitTag = "Great collaborative energy for the afternoon wave"
        ),

        // WEALTH (4)
        CandidateActivity(
            id = "expense_audit",
            title = "15-Min Expense & Budget Check",
            description = "Review recent spending, track savings progress, and cancel any unused subscriptions.",
            category = TaskCategory.WEALTH,
            idealPhase = CircadianPhase.AFTERNOON_WAVE,
            durationMinutes = 15,
            keywords = listOf("budget", "expense", "spending", "subscription"),
            benefitTag = "Strengthens Wealth habits missing from today's flow"
        ),
        CandidateActivity(
            id = "investing_study",
            title = "20-Min Personal Finance & Investing Study",
            description = "Review your financial goals, asset allocation, or read a concise investing insight.",
            category = TaskCategory.WEALTH,
            idealPhase = CircadianPhase.MORNING_PEAK,
            durationMinutes = 20,
            keywords = listOf("invest", "stock", "portfolio", "mutual", "sip"),
            benefitTag = "Sharp analytical focus for Wealth decisions"
        ),
        CandidateActivity(
            id = "income_brainstorm",
            title = "15-Min Value & Income Idea Sketch",
            description = "Brainstorm one way to increase earning power, automate savings, or build an asset.",
            category = TaskCategory.WEALTH,
            idealPhase = CircadianPhase.AFTERNOON_WAVE,
            durationMinutes = 15,
            keywords = listOf("income", "side", "asset", "wealth", "saving"),
            benefitTag = "Sparks creative Wealth-building ideas"
        ),
        CandidateActivity(
            id = "bills_networth_sync",
            title = "10-Min Bills & Financial Goals Sync",
            description = "Check upcoming bills, emergency fund target, and automatic transfer dates.",
            category = TaskCategory.WEALTH,
            idealPhase = CircadianPhase.MIDDAY_DIP,
            durationMinutes = 10,
            keywords = listOf("bill", "bank", "tax", "net worth", "finance"),
            benefitTag = "Quick admin win during midday reset"
        ),

        // RELATIONSHIP (4)
        CandidateActivity(
            id = "check_in_loved_one",
            title = "Call or Voice-Note a Loved One",
            description = "Reach out to family or a close friend with a thoughtful message or 10-minute catch-up call.",
            category = TaskCategory.RELATIONSHIP,
            idealPhase = CircadianPhase.WIND_DOWN,
            durationMinutes = 15,
            keywords = listOf("friend", "family", "call", "mom", "dad", "partner", "catch up"),
            benefitTag = "Nurtures warm Relationships as the day slows down"
        ),
        CandidateActivity(
            id = "gratitude_message",
            title = "Send an Appreciation Message",
            description = "Thank a colleague, mentor, or friend for something specific they helped you with recently.",
            category = TaskCategory.RELATIONSHIP,
            idealPhase = CircadianPhase.MIDDAY_DIP,
            durationMinutes = 10,
            keywords = listOf("thank", "appreciate", "message", "text"),
            benefitTag = "Lifts mood and deepens trust mid-day"
        ),
        CandidateActivity(
            id = "plan_quality_time",
            title = "Plan a Shared Meal or Outing",
            description = "Pick a day this week to share coffee, dinner, or a walk with someone you value.",
            category = TaskCategory.RELATIONSHIP,
            idealPhase = CircadianPhase.AFTERNOON_WAVE,
            durationMinutes = 15,
            keywords = listOf("dinner", "date", "outing", "hangout", "social"),
            benefitTag = "Turns good intentions into memorable shared moments"
        ),
        CandidateActivity(
            id = "active_listening_checkin",
            title = "15-Min Screen-Free Presence Check-In",
            description = "Put your phone in another room and have an unhurried conversation with someone close.",
            category = TaskCategory.RELATIONSHIP,
            idealPhase = CircadianPhase.WIND_DOWN,
            durationMinutes = 15,
            keywords = listOf("listen", "conversation", "talk", "presence"),
            benefitTag = "Screen-free connection that also protects melatonin"
        ),

        // SPIRITUALITY (4)
        CandidateActivity(
            id = "mindful_breathing",
            title = "10-Min Mindful Breathing & Stillness",
            description = "Sit quietly with 4-4-4-4 breathing or meditation to center your mind and inner calm.",
            category = TaskCategory.SPIRITUALITY,
            idealPhase = CircadianPhase.WAKE_UP,
            durationMinutes = 10,
            keywords = listOf("meditat", "breath", "pray", "mindful", "stillness"),
            benefitTag = "Grounds your nervous system right after waking"
        ),
        CandidateActivity(
            id = "gratitude_journal",
            title = "Evening Gratitude & Reflection Journal",
            description = "Write down 3 things you are grateful for today and 1 intention for tomorrow.",
            category = TaskCategory.SPIRITUALITY,
            idealPhase = CircadianPhase.WIND_DOWN,
            durationMinutes = 15,
            keywords = listOf("journal", "gratitude", "reflect", "diary"),
            benefitTag = "Transitions your mind peacefully toward sleep"
        ),
        CandidateActivity(
            id = "nature_silence",
            title = "15-Min Silent Sky / Nature Observation",
            description = "Step onto a balcony or outdoors and watch the sky, trees, or sunset in quiet awareness.",
            category = TaskCategory.SPIRITUALITY,
            idealPhase = CircadianPhase.AFTERNOON_WAVE,
            durationMinutes = 15,
            keywords = listOf("nature", "sunset", "sunrise", "silence", "spiritual"),
            benefitTag = "Evening sunlight cues melatonin onset naturally"
        ),
        CandidateActivity(
            id = "values_alignment",
            title = "10-Min Core Values & Purpose Check",
            description = "Reflect on whether today's actions aligned with the person you are becoming.",
            category = TaskCategory.SPIRITUALITY,
            idealPhase = CircadianPhase.WIND_DOWN,
            durationMinutes = 10,
            keywords = listOf("purpose", "values", "intention", "affirmation"),
            benefitTag = "Keeps daily flow anchored to deeper meaning"
        ),

        // LIFESTYLE (4)
        CandidateActivity(
            id = "space_declutter",
            title = "15-Min Workspace & Home Reset",
            description = "Tidy your desk, clear digital clutter, and refresh your living environment.",
            category = TaskCategory.LIFESTYLE,
            idealPhase = CircadianPhase.AFTERNOON_WAVE,
            durationMinutes = 15,
            keywords = listOf("clean", "tidy", "declutter", "organize", "home"),
            benefitTag = "Clears visual friction before evening relaxation"
        ),
        CandidateActivity(
            id = "creative_hobby",
            title = "20-Min Hobby or Creative Unwind",
            description = "Enjoy music, sketching, cooking something fresh, or a screen-free personal hobby.",
            category = TaskCategory.LIFESTYLE,
            idealPhase = CircadianPhase.AFTERNOON_WAVE,
            durationMinutes = 20,
            keywords = listOf("hobby", "music", "cook", "sketch", "creative"),
            benefitTag = "Taps into afternoon creative flow"
        ),
        CandidateActivity(
            id = "digital_sunset",
            title = "20-Min Digital Detox & Tea Break",
            description = "Put devices on airplane mode, brew herbal tea, and give your eyes a real break.",
            category = TaskCategory.LIFESTYLE,
            idealPhase = CircadianPhase.WIND_DOWN,
            durationMinutes = 20,
            keywords = listOf("detox", "tea", "coffee", "screen-free", "unwind"),
            benefitTag = "Reduces blue light so you fall asleep faster"
        ),
        CandidateActivity(
            id = "tomorrow_prep_lifestyle",
            title = "15-Min Tomorrow's Outfit & Space Prep",
            description = "Lay out clothes, pack essentials, and prep your morning space for an effortless sunrise.",
            category = TaskCategory.LIFESTYLE,
            idealPhase = CircadianPhase.WIND_DOWN,
            durationMinutes = 15,
            keywords = listOf("outfit", "pack", "prep", "lifestyle", "wardrobe"),
            benefitTag = "Sets up a frictionless Wake & Rise chain tomorrow"
        )
    )

    /**
     * Suggests up to [count] (default 3) activities that are NOT in [scheduledTasks] and NOT already
     * logged in [activityLogs], placing each into its natural Circadian phase and predecessor link.
     */
    fun suggestActivities(
        scheduledTasks: List<ScheduleTask>,
        activityLogs: List<ActivityLog>,
        refreshSeed: Int = 0,
        selectedCategories: Set<TaskCategory> = emptySet(),
        count: Int = 3
    ): List<ActivitySuggestion> {
        val existingTexts = (scheduledTasks.map { "${it.title} ${it.notes}" } +
            activityLogs.map { "${it.title} ${it.notes}" })
            .map { it.lowercase() }

        val scheduledCategoryCounts = scheduledTasks.groupingBy { it.category }.eachCount()
        val loggedCategoryCounts = activityLogs.groupingBy { it.category }.eachCount()

        val categoryFilteredCatalog = if (selectedCategories.isEmpty()) {
            catalog
        } else {
            catalog.filter { it.category in selectedCategories }
        }

        val eligible = categoryFilteredCatalog.filter { candidate ->
            val titleLower = candidate.title.lowercase()
            val alreadyInScheduleOrLog = existingTexts.any { text ->
                text.contains(titleLower) ||
                    candidate.keywords.any { kw -> text.contains(kw) }
            }
            !alreadyInScheduleOrLog
        }

        val pool = if (eligible.size >= count) {
            eligible
        } else {
            val fallback = categoryFilteredCatalog.filter { candidate ->
                val titleLower = candidate.title.lowercase()
                existingTexts.none { it.contains(titleLower) }
            }
            if (fallback.size >= count) fallback else categoryFilteredCatalog
        }

        val ranked = pool.sortedWith(
            compareBy<CandidateActivity>(
                { scheduledCategoryCounts[it.category] ?: 0 },
                { loggedCategoryCounts[it.category] ?: 0 },
                { ((it.id.hashCode() and 0x7FFFFFFF) + refreshSeed * 31) % 97 }
            )
        )

        val selected = mutableListOf<CandidateActivity>()
        val usedCategories = mutableSetOf<TaskCategory>()

        val rotated = if (ranked.isNotEmpty() && refreshSeed > 0) {
            val shift = (refreshSeed * count) % ranked.size
            ranked.drop(shift) + ranked.take(shift)
        } else {
            ranked
        }

        for (candidate in rotated) {
            if (selected.size >= count) break
            if (candidate.category !in usedCategories) {
                selected.add(candidate)
                usedCategories.add(candidate.category)
            }
        }
        for (candidate in rotated) {
            if (selected.size >= count) break
            if (candidate !in selected) {
                selected.add(candidate)
            }
        }

        return selected.map { candidate ->
            val predecessor = findBestPredecessor(scheduledTasks, candidate.idealPhase)
            val afterLabel = if (predecessor == null) "After: Wake Up" else "After: ${predecessor.title}"
            val categoryMissing = (scheduledCategoryCounts[candidate.category] ?: 0) == 0
            val reason = when {
                selectedCategories.isNotEmpty() ->
                    "Picked for ${candidate.category.displayName} • ${candidate.benefitTag}"
                categoryMissing ->
                    "Missing ${candidate.category.displayName} today • ${candidate.benefitTag}"
                else ->
                    "${candidate.idealPhase.displayName} • ${candidate.benefitTag}"
            }
            ActivitySuggestion(
                id = candidate.id,
                title = candidate.title,
                description = candidate.description,
                category = candidate.category,
                recommendedPhase = candidate.idealPhase,
                durationMinutes = candidate.durationMinutes,
                suggestedAfterTaskId = predecessor?.id,
                suggestedAfterLabel = afterLabel,
                reason = reason
            )
        }
    }

    private fun findBestPredecessor(
        scheduledTasks: List<ScheduleTask>,
        targetPhase: CircadianPhase
    ): ScheduleTask? {
        if (scheduledTasks.isEmpty()) return null
        val ordered = scheduledTasks.sortedBy { it.orderIndex }
        // Place after the last task in the same or earlier circadian phase
        val matching = ordered.lastOrNull { it.circadianPhase.ordinal <= targetPhase.ordinal }
        return matching
    }
}
