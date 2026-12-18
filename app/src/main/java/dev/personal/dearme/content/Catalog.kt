package dev.personal.dearme.content

import dev.personal.dearme.data.ALL_WEEKDAYS
import dev.personal.dearme.data.RepeatType
import dev.personal.dearme.data.TimeOfDay
import dev.personal.dearme.data.TimeOfDay.AFTERNOON
import dev.personal.dearme.data.TimeOfDay.ANYTIME
import dev.personal.dearme.data.TimeOfDay.EVENING
import dev.personal.dearme.data.TimeOfDay.MORNING
import dev.personal.dearme.data.WEEKEND_DAYS
import dev.personal.dearme.data.WORK_WEEKDAYS

/** A suggested habit used by the idea picker and routine templates. */
data class HabitIdea(
    val name: String,
    val emoji: String,
    val time: TimeOfDay = ANYTIME,
    val goal: Int = 1,
    val unit: String = "times",
    val color: Int = 0,
    val repeat: RepeatType = RepeatType.DAILY,
    val weekdays: Int = ALL_WEEKDAYS,
    val timesPerWeek: Int = 3,
    val subtasks: List<String> = emptyList(),
)

data class IdeaCategory(val name: String, val emoji: String, val ideas: List<HabitIdea>)

data class Routine(
    val id: String,
    val title: String,
    val emoji: String,
    val category: String,
    val gradient: Pair<Long, Long>,
    val tagline: String,
    val article: List<String>,
    val habits: List<HabitIdea>,
    val tags: Set<String> = emptySet(),
)

data class Article(val id: String, val title: String, val emoji: String, val minutes: Int, val body: List<String>, val gradient: Pair<Long, Long>)

data class QuizQuestion(val id: String, val question: String, val options: List<Pair<String, String>>, val multi: Boolean)

object Catalog {

    val ideaCategories = listOf(
        IdeaCategory("Mindfulness", "🧘", listOf(
            HabitIdea("Keep a journal", "📓", EVENING, color = 4),
            HabitIdea("Meditate", "🧘", MORNING, 10, "minutes", 6),
            HabitIdea("Pray", "🙏", MORNING, color = 5),
            HabitIdea("Me time", "🛁", EVENING, 30, "minutes", 5),
            HabitIdea("Digital detox", "📵", EVENING, 1, "hours", 7),
            HabitIdea("Write 3 things I'm grateful for", "🙌", EVENING, 3, "things", 2),
            HabitIdea("Deep breathing", "🌬️", ANYTIME, 5, "minutes", 4),
            HabitIdea("Positive affirmations", "💬", MORNING, color = 5),
        )),
        IdeaCategory("Health", "💧", listOf(
            HabitIdea("Drink water", "💧", ANYTIME, 8, "glasses", 4),
            HabitIdea("Take supplements", "💊", MORNING, color = 6),
            HabitIdea("Eat a fruit", "🍎", AFTERNOON, color = 0),
            HabitIdea("Sleep 8 hours", "😴", EVENING, 8, "hours", 6),
            HabitIdea("Skincare", "🧴", EVENING, color = 5),
            HabitIdea("Floss", "🦷", EVENING, color = 7),
            HabitIdea("No sugar", "🍬", ANYTIME, color = 1),
            HabitIdea("Eat vegetables", "🥦", AFTERNOON, 3, "servings", 3),
        )),
        IdeaCategory("Fitness", "💪", listOf(
            HabitIdea("Go to the gym", "💪", AFTERNOON, 1, "hours", 6, RepeatType.WEEKDAYS, WORK_WEEKDAYS),
            HabitIdea("Morning run", "🏃", MORNING, 30, "minutes", 1),
            HabitIdea("Walk", "👟", ANYTIME, 8000, "steps", 3),
            HabitIdea("Stretch", "🤸", MORNING, 10, "minutes", 7),
            HabitIdea("Yoga", "🧘‍♀️", MORNING, 20, "minutes", 5),
            HabitIdea("Face yoga", "😊", MORNING, 5, "minutes", 5),
            HabitIdea("Push-ups", "🏋️", ANYTIME, 20, "reps", 0),
            HabitIdea("Cycling", "🚴", AFTERNOON, 30, "minutes", 3, RepeatType.TIMES_PER_WEEK, timesPerWeek = 3),
        )),
        IdeaCategory("House chores", "🏠", listOf(
            HabitIdea("Make bed", "🛏️", MORNING, color = 4),
            HabitIdea("Clean windows", "🪟", MORNING, color = 6, repeat = RepeatType.WEEKDAYS, weekdays = WEEKEND_DAYS),
            HabitIdea("Tidy clothes", "👕", MORNING, color = 1),
            HabitIdea("Do the dishes", "🍽️", EVENING, color = 7),
            HabitIdea("Wipe the sink", "🧽", EVENING, color = 2),
            HabitIdea("Laundry", "🧺", ANYTIME, color = 4, repeat = RepeatType.TIMES_PER_WEEK, timesPerWeek = 2),
            HabitIdea("Take out the trash", "🗑️", EVENING, color = 3),
            HabitIdea("Water the plants", "🪴", MORNING, color = 3, repeat = RepeatType.EVERY_N_DAYS),
            HabitIdea("Vacuum", "🧹", ANYTIME, color = 6, repeat = RepeatType.TIMES_PER_WEEK, timesPerWeek = 2),
        )),
        IdeaCategory("Productivity", "🚀", listOf(
            HabitIdea("Plan my day", "📝", MORNING, color = 2),
            HabitIdea("Read", "📚", ANYTIME, 20, "pages", 2),
            HabitIdea("Learn a language", "🗣️", ANYTIME, 15, "minutes", 4),
            HabitIdea("Inbox zero", "📧", AFTERNOON, color = 6, repeat = RepeatType.WEEKDAYS, weekdays = WORK_WEEKDAYS),
            HabitIdea("Study", "🎓", AFTERNOON, 2, "pomodoros", 0),
            HabitIdea("No phone the first hour", "📵", MORNING, color = 7),
            HabitIdea("Review my goals", "🎯", EVENING, color = 1, repeat = RepeatType.WEEKDAYS, weekdays = 0b1000000),
        )),
        IdeaCategory("Self-care", "💖", listOf(
            HabitIdea("Spend quality time with someone", "🥰", EVENING, color = 5),
            HabitIdea("Call family", "☎️", EVENING, color = 1, repeat = RepeatType.TIMES_PER_WEEK, timesPerWeek = 2),
            HabitIdea("Go outside", "🌳", AFTERNOON, 20, "minutes", 3),
            HabitIdea("Hobby time", "🎨", EVENING, 30, "minutes", 6),
            HabitIdea("Listen to music", "🎧", ANYTIME, color = 4),
            HabitIdea("Early bedtime", "🌙", EVENING, color = 6),
            HabitIdea("Take a bath", "🛀", EVENING, color = 5, repeat = RepeatType.WEEKDAYS, weekdays = WEEKEND_DAYS),
        )),
        IdeaCategory("Pets", "🐾", listOf(
            HabitIdea("Walk the dog", "🐕", MORNING, 2, "walks", 1),
            HabitIdea("Feed my pet", "🐾", MORNING, 2, "meals", 2),
            HabitIdea("Clean the litter box", "🐈", EVENING, color = 7),
            HabitIdea("Play with my pet", "🎾", AFTERNOON, 15, "minutes", 3),
            HabitIdea("Brush my pet", "🪮", ANYTIME, color = 5, repeat = RepeatType.TIMES_PER_WEEK, timesPerWeek = 2),
        )),
        IdeaCategory("Finance", "💰", listOf(
            HabitIdea("Track expenses", "💰", EVENING, color = 3),
            HabitIdea("No-spend day", "🛍️", ANYTIME, color = 0),
            HabitIdea("Save money", "🐷", ANYTIME, color = 5, repeat = RepeatType.WEEKDAYS, weekdays = 0b0000001),
        )),
    )

    val allIdeas: List<HabitIdea> get() = ideaCategories.flatMap { it.ideas }

    private const val P = 0xFFFFD6E0
    private const val Y = 0xFFFFF1C1
    private const val B = 0xFFCDE8FF
    private const val G = 0xFFD5F5D0
    private const val V = 0xFFE6DAFF
    private const val O = 0xFFFFE0C7

    val routines = listOf(
        Routine(
            "perfect-morning", "Perfect Morning", "🌅", "Morning", Y to O,
            "Start slow, start strong.",
            listOf(
                "A good morning isn't about waking at 5am. It's about doing a few small things, in the same order, before the day starts pulling you in other directions.",
                "This routine keeps it short: get hydrated, move your body a little, and take two minutes to decide what actually matters today.",
                "Tip: put your phone out of reach at night so the first thing you see is not a feed.",
            ),
            listOf(
                HabitIdea("Drink a glass of water", "💧", MORNING, color = 4),
                HabitIdea("Make bed", "🛏️", MORNING, color = 5),
                HabitIdea("Stretch", "🤸", MORNING, 5, "minutes", 7),
                HabitIdea("No phone the first hour", "📵", MORNING, color = 6),
                HabitIdea("Plan my day", "📝", MORNING, color = 2),
            ),
            setOf("productivity", "health", "morning"),
        ),
        Routine(
            "relaxing-bedtime", "Relaxing Bedtime", "🌙", "Evening", V to B,
            "Wind down and sleep better.",
            listOf(
                "Your brain needs a runway before sleep. A predictable wind-down tells it the day is over.",
                "Dim the lights, step away from screens, and spend a few minutes reflecting. Most people fall asleep faster within a week.",
            ),
            listOf(
                HabitIdea("Digital detox", "📵", EVENING, 1, "hours", 7),
                HabitIdea("Skincare", "🧴", EVENING, color = 5),
                HabitIdea("Keep a journal", "📓", EVENING, color = 4),
                HabitIdea("Read", "📚", EVENING, 10, "pages", 2),
                HabitIdea("Lights off by 11pm", "😴", EVENING, color = 6),
            ),
            setOf("sleep", "mindfulness", "evening"),
        ),
        Routine(
            "declutter-7", "7-Day Simple Declutter Plan", "📦", "Home", O to Y,
            "One small area a day.",
            listOf(
                "Decluttering a whole home at once is exhausting. Pick one small zone each day and spend 15 minutes on it.",
                "Use three boxes: keep, donate, toss. Don't sort the donate box again — just take it out.",
            ),
            listOf(
                HabitIdea("Declutter one drawer", "🗄️", ANYTIME, 15, "minutes", 1, subtasks = listOf("Keep", "Donate", "Toss")),
                HabitIdea("Clear the kitchen counter", "🍳", EVENING, color = 2),
                HabitIdea("Sort the wardrobe", "👗", ANYTIME, color = 5, repeat = RepeatType.WEEKDAYS, weekdays = WEEKEND_DAYS),
                HabitIdea("Take out the donate box", "🎁", ANYTIME, color = 3, repeat = RepeatType.WEEKDAYS, weekdays = 0b1000000),
            ),
            setOf("home"),
        ),
        Routine(
            "always-clean", "Always Clean House", "🧼", "Home", B to G,
            "Little and often beats a weekend deep-clean.",
            listOf(
                "A clean home is mostly ten-minute resets done every day. Big jobs get one day each so nothing piles up.",
            ),
            listOf(
                HabitIdea("Make bed", "🛏️", MORNING, color = 4),
                HabitIdea("Wipe the sink", "🧽", EVENING, color = 2),
                HabitIdea("Do the dishes", "🍽️", EVENING, color = 7),
                HabitIdea("Wipe the counters", "✨", EVENING, color = 3),
                HabitIdea("Tidy clothes", "👕", MORNING, color = 1),
                HabitIdea("Empty the trash", "🗑️", EVENING, color = 6),
                HabitIdea("Deep clean kitchen", "🧽", ANYTIME, color = 0, repeat = RepeatType.WEEKDAYS, weekdays = 0b0100000),
                HabitIdea("Change bed linen", "🛏️", ANYTIME, color = 5, repeat = RepeatType.WEEKDAYS, weekdays = 0b1000000),
            ),
            setOf("home"),
        ),
        Routine(
            "adhd-focus", "ADHD Routine: Focus & Balance", "🧠", "Focus", P to V,
            "Simple anchors for busy brains.",
            listOf(
                "ADHD-friendly routines are short, visual and forgiving. Fewer habits, clear times, and no guilt when you miss one.",
                "Break big tasks into subtasks, use the focus timer for one thing at a time, and put body-care habits (water, food, movement) first — everything else is easier on top of them.",
                "If a day goes sideways, skip instead of quitting. A skipped day doesn't break your streak here.",
            ),
            listOf(
                HabitIdea("Drink water", "💧", ANYTIME, 6, "glasses", 4),
                HabitIdea("Eat a real breakfast", "🥣", MORNING, color = 1),
                HabitIdea("Take medication", "💊", MORNING, color = 6),
                HabitIdea("One focus session", "⏱️", AFTERNOON, 1, "pomodoros", 0),
                HabitIdea("Move for 10 minutes", "🚶", AFTERNOON, 10, "minutes", 3),
                HabitIdea("Brain dump before bed", "🗒️", EVENING, color = 2),
            ),
            setOf("focus", "productivity"),
        ),
        Routine(
            "dopamine-detox", "Dopamine Detox", "🧘", "Wellness", G to B,
            "Reset your attention.",
            listOf(
                "Quick hits — scrolling, snacking, notifications — make slow, meaningful things feel boring. A detox lowers the noise for a while so focus feels good again.",
                "Start with one screen-free hour and a walk with no headphones.",
            ),
            listOf(
                HabitIdea("No social media before noon", "📵", MORNING, color = 7),
                HabitIdea("Walk without headphones", "🚶", AFTERNOON, 20, "minutes", 3),
                HabitIdea("Read a real book", "📖", EVENING, 15, "minutes", 2),
                HabitIdea("Meditate", "🧘", MORNING, 10, "minutes", 6),
            ),
            setOf("focus", "mindfulness"),
        ),
        Routine(
            "beginner-strength", "Beginner Strength Training", "🏋️", "Fitness", O to P,
            "Three days a week, full body.",
            listOf(
                "You don't need a gym to start. Three short full-body sessions a week build real strength in a couple of months.",
                "Leave a rest day between sessions and add a few reps each week.",
            ),
            listOf(
                HabitIdea("Full-body workout", "🏋️", AFTERNOON, 30, "minutes", 0, RepeatType.WEEKDAYS, 0b0010101,
                    subtasks = listOf("Squats 3×10", "Push-ups 3×8", "Lunges 3×10", "Plank 3×30s")),
                HabitIdea("Stretch", "🤸", EVENING, 10, "minutes", 7),
                HabitIdea("Eat protein with every meal", "🍗", ANYTIME, 3, "meals", 1),
            ),
            setOf("fitness", "health"),
        ),
        Routine(
            "exercise-habit", "Making Exercise a Habit", "🏃", "Fitness", G to Y,
            "Start tiny, stay consistent.",
            listOf(
                "The best workout is the one you actually do. Begin with something so small it feels silly, then grow it.",
            ),
            listOf(
                HabitIdea("Put on workout clothes", "👟", MORNING, color = 3),
                HabitIdea("Walk", "🚶", ANYTIME, 6000, "steps", 3),
                HabitIdea("Morning run", "🏃", MORNING, 20, "minutes", 1, RepeatType.TIMES_PER_WEEK, timesPerWeek = 3),
            ),
            setOf("fitness"),
        ),
        Routine(
            "face-yoga", "Face Yoga Glow", "🌸", "Self-care", P to O,
            "Five minutes for a relaxed face.",
            listOf("Gentle facial exercises relax tension around your jaw and forehead. Pair them with skincare so they stick."),
            listOf(
                HabitIdea("Face yoga", "😊", MORNING, 5, "minutes", 5, subtasks = listOf("Forehead smoother", "Cheek lift", "Jaw release")),
                HabitIdea("Skincare", "🧴", EVENING, color = 5),
                HabitIdea("Drink water", "💧", ANYTIME, 8, "glasses", 4),
            ),
            setOf("selfcare"),
        ),
        Routine(
            "self-care-sunday", "Self-Care Sunday", "🛁", "Self-care", V to P,
            "Recharge for the week ahead.",
            listOf("Block a slow Sunday for yourself: rest, reflect and prepare, so Monday doesn't feel like a cliff."),
            listOf(
                HabitIdea("Take a bath", "🛀", EVENING, color = 5, repeat = RepeatType.WEEKDAYS, weekdays = 0b1000000),
                HabitIdea("Plan the week", "🗓️", AFTERNOON, color = 2, repeat = RepeatType.WEEKDAYS, weekdays = 0b1000000),
                HabitIdea("Meal prep", "🥗", AFTERNOON, color = 3, repeat = RepeatType.WEEKDAYS, weekdays = 0b1000000),
                HabitIdea("Call someone you love", "☎️", EVENING, color = 1, repeat = RepeatType.WEEKDAYS, weekdays = 0b1000000),
            ),
            setOf("selfcare", "mindfulness"),
        ),
        Routine(
            "study-sprint", "Productive Study Days", "🎓", "Focus", B to V,
            "Deep work, real breaks.",
            listOf("Study in focused blocks with planned breaks. Review what you learned at the end of the day — it's the fastest way to remember it."),
            listOf(
                HabitIdea("Study", "🎓", MORNING, 4, "pomodoros", 0, RepeatType.WEEKDAYS, WORK_WEEKDAYS),
                HabitIdea("Review notes", "🗂️", EVENING, 15, "minutes", 2),
                HabitIdea("Tidy my desk", "🧹", EVENING, color = 7),
            ),
            setOf("productivity", "focus"),
        ),
        Routine(
            "hydration", "Hydration Hero", "💧", "Wellness", B to G,
            "Drink enough, every day.",
            listOf("Most tiredness and headaches in the afternoon are just mild dehydration. Track glasses, not litres."),
            listOf(
                HabitIdea("Drink water", "💧", ANYTIME, 8, "glasses", 4),
                HabitIdea("Water before coffee", "☕", MORNING, color = 1),
            ),
            setOf("health"),
        ),
        Routine(
            "pet-care", "Happy Pet Routine", "🐶", "Home", Y to G,
            "Your best friend deserves a routine too.",
            listOf("Pets thrive on predictability. Same walk and meal times every day keep them calm."),
            listOf(
                HabitIdea("Walk the dog", "🐕", MORNING, 2, "walks", 1),
                HabitIdea("Feed my pet", "🐾", MORNING, 2, "meals", 2),
                HabitIdea("Fresh water bowl", "💧", MORNING, color = 4),
                HabitIdea("Play with my pet", "🎾", EVENING, 15, "minutes", 3),
            ),
            setOf("home"),
        ),
        Routine(
            "mindful-mind", "Calm Mind", "🍃", "Wellness", G to V,
            "Less stress, more presence.",
            listOf("A few minutes of stillness each day measurably lowers stress. Start with breathing, add gratitude, end with reflection."),
            listOf(
                HabitIdea("Meditate", "🧘", MORNING, 10, "minutes", 6),
                HabitIdea("Deep breathing", "🌬️", AFTERNOON, 3, "minutes", 4),
                HabitIdea("Write 3 things I'm grateful for", "🙌", EVENING, 3, "things", 2),
            ),
            setOf("mindfulness", "sleep"),
        ),
        Routine(
            "healthy-eating", "Eat Well", "🥗", "Wellness", G to O,
            "Simple food habits that last.",
            listOf("Forget strict diets. Add good things first — vegetables, protein, water — and the rest follows."),
            listOf(
                HabitIdea("Eat vegetables", "🥦", AFTERNOON, 3, "servings", 3),
                HabitIdea("Eat a fruit", "🍎", MORNING, color = 0),
                HabitIdea("No sugary drinks", "🥤", ANYTIME, color = 1),
                HabitIdea("Cook at home", "🍳", EVENING, color = 2, repeat = RepeatType.TIMES_PER_WEEK, timesPerWeek = 4),
            ),
            setOf("health"),
        ),
        Routine(
            "self-love", "Self-Love Rituals", "💖", "Self-care", P to Y,
            "Be kind to yourself, daily.",
            listOf("Self-love is a practice, not a feeling. Small promises you keep to yourself build trust in yourself."),
            listOf(
                HabitIdea("Positive affirmations", "💬", MORNING, color = 5),
                HabitIdea("Me time", "🛁", EVENING, 30, "minutes", 5),
                HabitIdea("Celebrate one win", "🎉", EVENING, color = 2),
            ),
            setOf("selfcare", "mindfulness"),
        ),
    )

    val articles = listOf(
        Article("two-minute", "The Two-Minute Rule", "⏱️", 2, listOf(
            "When you start a new habit, scale it down until it takes less than two minutes.",
            "\"Read before bed\" becomes \"read one page\". \"Run 5k\" becomes \"put on running shoes\".",
            "The point is to master showing up. Once the habit exists, improving it is easy.",
        ), Y to O),
        Article("stacking", "Habit Stacking", "🧱", 2, listOf(
            "Attach a new habit to something you already do every day: \"After I pour my coffee, I will write my plan for the day.\"",
            "Your existing habit becomes the reminder. Use the time-of-day sections in Today to group stacks together.",
        ), B to V),
        Article("chain", "Don't Break the Chain", "🔗", 2, listOf(
            "Every check-in adds a link to your chain. Seeing the streak grow makes you want to protect it.",
            "But life happens. Use Skip for sick days and travel — skipped days don't break your streak here.",
            "If you do miss, follow the never-miss-twice rule: get straight back on the next day.",
        ), G to Y),
        Article("obvious", "Make It Obvious", "👀", 2, listOf(
            "Design your space so the good habit is the easy one: book on your pillow, water bottle on your desk, gym bag by the door.",
            "Reminders help too — add one to any habit and tick it off straight from the notification.",
        ), O to P),
        Article("start-small", "Start With Fewer Habits", "🌱", 2, listOf(
            "It's tempting to add ten habits on day one. Most people who do quit by day ten.",
            "Pick two or three that matter most. Add one more only when the others feel automatic.",
        ), G to B),
        Article("reward", "Reward Yourself", "🎁", 2, listOf(
            "Habits stick when they feel good right away. Pair a habit you need with something you enjoy — a podcast only while walking, for example.",
            "Ticking a habit off and watching your progress fill up is a reward too.",
        ), P to V),
        Article("bad-days", "Plan for Bad Days", "🌧️", 2, listOf(
            "Decide in advance what the minimum version of each habit is. On bad days, do only that.",
            "A five-minute walk still counts. Lower the goal for a while instead of giving up.",
        ), V to B),
        Article("adhd-tips", "ADHD-Friendly Planning", "🧠", 3, listOf(
            "Keep the list short and visible — the home-screen widget helps.",
            "Split big tasks into subtasks so the first step is obvious.",
            "Use the focus timer for one task at a time and take the break when it rings.",
            "Body first: water, food and movement make everything else easier.",
        ), P to O),
    )

    val moods = listOf(
        1 to ("Awful" to "😫"),
        2 to ("Bad" to "😔"),
        3 to ("Okay" to "😐"),
        4 to ("Good" to "🙂"),
        5 to ("Great" to "😆"),
    )

    fun moodLabel(m: Int) = moods.firstOrNull { it.first == m }?.second?.first ?: "—"
    fun moodEmoji(m: Int) = moods.firstOrNull { it.first == m }?.second?.second ?: "🫥"

    val feelings = listOf(
        "😊 Happy", "🤩 Excited", "🙏 Grateful", "😌 Relaxed", "💪 Brave", "🥹 Proud", "🕊️ Calm", "🌈 Hopeful",
        "😴 Tired", "😰 Anxious", "😣 Stressed", "😢 Sad", "😠 Angry", "🥺 Lonely", "🥱 Bored", "🤯 Overwhelmed",
    )

    val reasons = listOf(
        "👨‍👩‍👧 Family", "🧑‍🤝‍🧑 Friends", "❤️ Love", "💼 Work", "🎓 School", "🏃 Exercise", "🩺 Health", "😴 Sleep",
        "🍽️ Food", "⛅ Weather", "💰 Finances", "🎨 Hobbies", "🛁 Self-care", "✈️ Travel", "🐾 Pets",
    )

    val journalPrompts = listOf(
        "What made you smile today?",
        "What's one thing you'd do differently?",
        "What are you looking forward to tomorrow?",
        "Who helped you today, and how?",
        "What drained your energy today?",
        "What did you learn about yourself?",
        "Describe today in three words.",
    )

    val quotes = listOf(
        "Small steps every day add up to big changes.",
        "You don't have to be perfect, just consistent.",
        "Done is better than perfect.",
        "Be proud of how far you've come.",
        "Today is a good day to start.",
        "Progress, not pressure.",
        "Your future self is watching. Make them proud.",
        "One habit at a time, one day at a time.",
        "Rest is part of the routine too.",
        "Showing up is the hardest part. You did it.",
    )

    val quiz = listOf(
        QuizQuestion("goals", "What would you like to work on?", listOf(
            "productivity" to "🚀 Getting more done",
            "health" to "💧 Health & energy",
            "fitness" to "💪 Fitness",
            "home" to "🏠 A tidy home",
            "mindfulness" to "🧘 Less stress",
            "sleep" to "🌙 Better sleep",
            "focus" to "🧠 Focus (ADHD-friendly)",
            "selfcare" to "💖 Self-care & self-love",
        ), multi = true),
        QuizQuestion("hardest", "Which part of the day is hardest for you?", listOf(
            "morning" to "🌅 Mornings",
            "afternoon" to "☀️ Afternoons",
            "evening" to "🌙 Evenings",
            "none" to "🙂 They're all fine",
        ), multi = false),
        QuizQuestion("pace", "How many habits do you want to start with?", listOf(
            "few" to "🌱 Just a few (1–3)",
            "some" to "🌿 Some (4–6)",
            "many" to "🌳 Lots (7+)",
        ), multi = false),
    )

    /** Routines that match the quiz answers, best match first. */
    fun recommend(answers: Map<String, Set<String>>): List<Routine> {
        val tags = (answers["goals"] ?: emptySet()) + (answers["hardest"] ?: emptySet())
        if (tags.isEmpty()) return routines.take(3)
        val scored = routines.map { r -> r to r.tags.count { it in tags } }.filter { it.second > 0 }
        return scored.sortedByDescending { it.second }.map { it.first }.take(4).ifEmpty { routines.take(3) }
    }

    fun quoteFor(epochDay: Long): String = quotes[(epochDay % quotes.size).toInt().let { if (it < 0) -it else it }]
    fun promptFor(epochDay: Long): String = journalPrompts[(epochDay % journalPrompts.size).toInt().let { if (it < 0) -it else it }]
}
