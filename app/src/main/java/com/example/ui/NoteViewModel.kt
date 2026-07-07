package com.example.ui

import android.content.Context
import android.content.SharedPreferences
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.BlockEntity
import com.example.data.NoteEntity
import com.example.data.NoteRepository
import com.example.data.NoteWithBlocks
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class NoteViewModel(
    private val context: Context,
    private val repository: NoteRepository
) : ViewModel() {

    private val sharedPrefs: SharedPreferences = context.getSharedPreferences("notion_notes_settings", Context.MODE_PRIVATE)

    // Theme toggles: null = System preference, true = Force Dark Mode, false = Force Light Mode
    private val _themePreference = MutableStateFlow<Boolean?>(null)
    val themePreference: StateFlow<Boolean?> = _themePreference.asStateFlow()

    // Preset filters and configurations
    val categories = listOf("Ideas", "Personal", "Work", "Journal", "Projects", "Templates")
    val emojis = listOf("📝", "💡", "🚀", "✈️", "🏠", "📚", "🎨", "💼", "🧘", "🥑", "🎵", "👾", "❤️", "🎯")
    val banners = listOf(
        "#6C5CE7", // Deep Indigo
        "#FF7675", // Coral Red
        "#00B894", // Soft Mint
        "#0984E3", // Deep Cyan
        "#FD79A8", // Lavender Pink
        "#FDCB6E", // Amber Gold
        "#E17055", // Warm Orange
        "#2D3436"  // Dark Carbon
    )

    // Google Sign-In & Drive Cloud Sync state
    private val _googleAccount = MutableStateFlow<String?>(null)
    val googleAccount: StateFlow<String?> = _googleAccount.asStateFlow()

    private val _googleName = MutableStateFlow<String?>(null)
    val googleName: StateFlow<String?> = _googleName.asStateFlow()

    private val _googleAvatar = MutableStateFlow<String?>(null)
    val googleAvatar: StateFlow<String?> = _googleAvatar.asStateFlow()

    private val _syncStatus = MutableStateFlow("Local-only mode")
    val syncStatus: StateFlow<String> = _syncStatus.asStateFlow()

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow<String?>(null)
    val selectedCategory: StateFlow<String?> = _selectedCategory.asStateFlow()

    private val _isGridLayout = MutableStateFlow(true)
    val isGridLayout: StateFlow<Boolean> = _isGridLayout.asStateFlow()

    init {
        // Load persisted values from SharedPreferences
        val persistedEmail = sharedPrefs.getString("google_account_email", null)
        val persistedName = sharedPrefs.getString("google_account_name", null)
        val persistedAvatar = sharedPrefs.getString("google_account_avatar", null)
        _googleAccount.value = persistedEmail
        _googleName.value = persistedName
        _googleAvatar.value = persistedAvatar

        val themePrefString = sharedPrefs.getString("theme_preference", "system")
        _themePreference.value = when (themePrefString) {
            "dark" -> true
            "light" -> false
            else -> null
        }

        if (persistedEmail != null) {
            _syncStatus.value = "Synced with $persistedEmail"
        } else {
            _syncStatus.value = "Local-only mode"
        }
    }

    // Real-time Notes Query
    val notesList: StateFlow<List<NoteWithBlocks>> = combine(
        repository.allNotes,
        _searchQuery,
        _selectedCategory
    ) { notes, query, category ->
        notes.filter { noteWithBlocks ->
            val matchesCategory = category == null || noteWithBlocks.note.category == category
            val matchesQuery = query.isEmpty() || 
                noteWithBlocks.note.title.contains(query, ignoreCase = true) ||
                noteWithBlocks.blocks.any { it.content.contains(query, ignoreCase = true) }
            matchesCategory && matchesQuery
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // Template Library built-in presets (15 pre-made templates)
    val presetTemplates = listOf(
        NoteTemplatePreset(
            name = "Daily To-Do List (MDX)",
            emoji = "📅",
            category = "Templates",
            bannerColorHex = "#6C5CE7",
            customCss = """# Daily Focus Planner

> "Organize your day with clarity and intention."

---

## Morning Checklist
- [ ] Meditate & stretch
- [ ] Review today's schedule
- [ ] Hydrate & eat a healthy breakfast

## High-Priority Tasks
- [ ] Complete work presentation draft
- [ ] Respond to urgent emails

## Evening Reflection
- [ ] Review completed checklist items
- [ ] Plan tomorrow's top 3 priorities
- [ ] Read 10 pages of my book""",
            languageMode = "mdx",
            blocks = listOf(
                BlockEntity(type = "h1", content = "Daily Focus Planner"),
                BlockEntity(type = "quote", content = "\"Organize your day with clarity and intention.\""),
                BlockEntity(type = "divider", content = ""),
                BlockEntity(type = "h2", content = "Morning Checklist"),
                BlockEntity(type = "todo", content = "Meditate & stretch"),
                BlockEntity(type = "todo", content = "Review today's schedule"),
                BlockEntity(type = "todo", content = "Hydrate & eat a healthy breakfast"),
                BlockEntity(type = "h2", content = "High-Priority Tasks"),
                BlockEntity(type = "todo", content = "Complete work presentation draft"),
                BlockEntity(type = "todo", content = "Respond to urgent emails"),
                BlockEntity(type = "h2", content = "Evening Reflection"),
                BlockEntity(type = "todo", content = "Review completed checklist items"),
                BlockEntity(type = "todo", content = "Plan tomorrow's top 3 priorities")
            )
        ),
        NoteTemplatePreset(
            name = "Meeting Notes (MDX)",
            emoji = "🤝",
            category = "Templates",
            bannerColorHex = "#0984E3",
            customCss = """# Weekly Sync Meeting Notes

**Date:** Tuesday, July 7, 2026
**Attendees:** Alex, Sarah, Jordan, Taylor

---

## Agenda Items
- [x] Review Q2 Product Roadmap milestone progress
- [ ] Finalize marketing campaign copy
- [ ] Address feedback on beta user interface

## Discussion Notes
> Engineering team successfully deployed the sandbox compilation updates. The preview compiles flawlessly under 200ms.

- Sarah requested feedback on the dynamic banner cover graphics.
- Jordan will optimize the database schemas next sprint.

## Action Steps
- [ ] Sarah to publish updated cover photos
- [ ] Alex to schedule client review call""",
            languageMode = "mdx",
            blocks = listOf(
                BlockEntity(type = "h1", content = "Weekly Sync Meeting Notes"),
                BlockEntity(type = "paragraph", content = "Date: Tuesday, July 7, 2026 | Attendees: Alex, Sarah, Jordan, Taylor"),
                BlockEntity(type = "divider", content = ""),
                BlockEntity(type = "h2", content = "Agenda Items"),
                BlockEntity(type = "todo", content = "Review Q2 Product Roadmap milestone progress", isCompleted = true),
                BlockEntity(type = "todo", content = "Finalize marketing campaign copy"),
                BlockEntity(type = "todo", content = "Address feedback on beta user interface"),
                BlockEntity(type = "h2", content = "Discussion Notes"),
                BlockEntity(type = "quote", content = "Engineering team successfully deployed the sandbox compilation updates. The preview compiles flawlessly under 200ms."),
                BlockEntity(type = "paragraph", content = "Sarah requested feedback on the dynamic banner cover graphics."),
                BlockEntity(type = "paragraph", content = "Jordan will optimize the database schemas next sprint."),
                BlockEntity(type = "h2", content = "Action Steps"),
                BlockEntity(type = "todo", content = "Sarah to publish updated cover photos"),
                BlockEntity(type = "todo", content = "Alex to schedule client review call")
            )
        ),
        NoteTemplatePreset(
            name = "Weekly Habit Tracker (Tailwind)",
            emoji = "🌱",
            category = "Templates",
            bannerColorHex = "#00B894",
            customCss = """<div class="p-6 bg-green-500 rounded-lg text-white">
  <h1 class="text-2xl font-bold">Weekly Habits</h1>
  <p class="mt-1 opacity-90">Building consistency over intensity</p>
</div>
<div class="p-4 bg-slate-100 rounded-lg border">
  <h3 class="font-bold text-slate-900">Habit Checklist</h3>
  <p class="text-sm text-gray-500">Track your core metrics below:</p>
</div>
<button class="bg-indigo-600 text-white rounded-md p-2 m-2 w-auto font-semibold">Done for Today</button>""",
            languageMode = "html",
            blocks = listOf(
                BlockEntity(type = "h1", content = "Weekly Habit Tracker"),
                BlockEntity(type = "paragraph", content = "Building consistency over intensity."),
                BlockEntity(type = "divider", content = ""),
                BlockEntity(type = "h2", content = "Daily Routine Stats"),
                BlockEntity(type = "table", content = "Habit Name, Mon, Tue, Wed, Thu, Fri, Sat, Sun\nWorkout, Yes, Yes, Yes, No, Yes, No, No\nRead 15 Pages, Yes, Yes, No, Yes, Yes, Yes, Yes\nSleep 8 Hours, No, Yes, Yes, Yes, Yes, No, Yes", additionalData = "4x8")
            )
        ),
        NoteTemplatePreset(
            name = "Project Roadmap (Tailwind)",
            emoji = "🗺️",
            category = "Templates",
            bannerColorHex = "#FF7675",
            customCss = """<div class="p-6 bg-blue-500 rounded-lg text-white">
  <h1 class="text-2xl font-bold">Project Roadmap</h1>
  <p class="mt-1 opacity-90">Minimalist Kanban-style tracking</p>
</div>
<div class="p-4 bg-yellow-100 rounded-lg border border-purple-300">
  <h3 class="font-bold text-yellow-500 text-purple-700">To Do</h3>
  <p class="text-sm">Design cover selection modal</p>
</div>
<div class="p-4 bg-blue-100 rounded-lg border">
  <h3 class="font-bold text-blue-600">In Progress</h3>
  <p class="text-sm">Implement Unsplash photo picker widget</p>
</div>
<div class="p-4 bg-green-100 rounded-lg border">
  <h3 class="font-bold text-green-700">Done</h3>
  <p class="text-sm">Database migration for bannerImageUrl</p>
</div>""",
            languageMode = "html",
            blocks = listOf(
                BlockEntity(type = "h1", content = "Project Roadmap"),
                BlockEntity(type = "paragraph", content = "Kanban columns for tracking roadmap goals."),
                BlockEntity(type = "divider", content = ""),
                BlockEntity(type = "h2", content = "To Do Tasks"),
                BlockEntity(type = "todo", content = "Design cover selection modal"),
                BlockEntity(type = "h2", content = "In Progress"),
                BlockEntity(type = "todo", content = "Implement Unsplash photo picker widget"),
                BlockEntity(type = "h2", content = "Done"),
                BlockEntity(type = "todo", content = "Database migration for bannerImageUrl", isCompleted = true)
            )
        ),
        NoteTemplatePreset(
            name = "Personal Journal (MDX)",
            emoji = "✍️",
            category = "Templates",
            bannerColorHex = "#FD79A8",
            customCss = """# Personal Journal & Reflection

> "Writing is the painting of the voice." — Voltaire

---

## Daily Prompt
What is one thing that brought you joy today, and what is one lesson you learned?

## My Reflection
Today was an extraordinarily productive day. I designed the complete system cover banner system and local file templates. The UI is looking gorgeous and fully responsive.

## Daily Mood Checker
- [x] Grateful & Excited
- [ ] Balanced & Calm
- [ ] Tired but Content""",
            languageMode = "mdx",
            blocks = listOf(
                BlockEntity(type = "h1", content = "Personal Journal & Reflection"),
                BlockEntity(type = "quote", content = "\"Writing is the painting of the voice.\" — Voltaire"),
                BlockEntity(type = "divider", content = ""),
                BlockEntity(type = "h2", content = "Daily Prompt"),
                BlockEntity(type = "paragraph", content = "What is one thing that brought you joy today, and what is one lesson you learned?"),
                BlockEntity(type = "h2", content = "My Reflection"),
                BlockEntity(type = "paragraph", content = "Today was an extraordinarily productive day. I designed the complete system cover banner system and local file templates. The UI is looking gorgeous and fully responsive."),
                BlockEntity(type = "h2", content = "Mood Picker"),
                BlockEntity(type = "todo", content = "Grateful & Excited", isCompleted = true),
                BlockEntity(type = "todo", content = "Balanced & Calm"),
                BlockEntity(type = "todo", content = "Tired but Content")
            )
        ),
        NoteTemplatePreset(
            name = "YouTube Video Planner (MDX)",
            emoji = "🎥",
            category = "Templates",
            bannerColorHex = "#E17055",
            customCss = """# YouTube Video Planner

> Plan, structure, and optimize your video content before filming.

---

## Script & Structure
- **Hook (0-30s):** Dynamic demo of the template engine compiling in real-time.
- **Body (30s-5m):** Step-by-step breakdown of how to build custom Notion components.
- **Outro (5m-6m):** Call to action, subscribes, and likes.

## B-Roll Checklist
- [ ] Screen record the Unsplash API search and pick
- [ ] Record mobile vs tablet responsive layout
- [ ] Capture local import of .html files""",
            languageMode = "mdx",
            blocks = listOf(
                BlockEntity(type = "h1", content = "YouTube Video Planner"),
                BlockEntity(type = "quote", content = "Plan, structure, and optimize your video content before filming."),
                BlockEntity(type = "divider", content = ""),
                BlockEntity(type = "h2", content = "Script Hook"),
                BlockEntity(type = "paragraph", content = "Dynamic demo of the template engine compiling in real-time."),
                BlockEntity(type = "h2", content = "B-Roll Checklist"),
                BlockEntity(type = "todo", content = "Screen record the Unsplash API search and pick"),
                BlockEntity(type = "todo", content = "Record mobile vs tablet responsive layout"),
                BlockEntity(type = "todo", content = "Capture local import of .html files"),
                BlockEntity(type = "h2", content = "Metadata & Tags"),
                BlockEntity(type = "table", content = "Key Tag, Focus Metric, Target CTR\nNotion Clone, High search volume, 8.5%\nJetpack Compose, Niche developer, 10.2%\nTailwind CSS, Frontend, 6.1%", additionalData = "4x3")
            )
        ),
        NoteTemplatePreset(
            name = "Budget & Expense Tracker (Streamlit)",
            emoji = "💰",
            category = "Templates",
            bannerColorHex = "#2D3436",
            customCss = """st.title("Personal Budget Tracker")
st.write("Calculate your monthly remaining balance dynamically!")

st.header("Income & Expenses")
monthly_income = st.slider("Monthly Income ($)", 1000, 10000, 5000)
rent = st.slider("Rent & Housing ($)", 500, 4000, 1500)
food = st.slider("Groceries & Food ($)", 100, 1500, 500)
other = st.slider("Other Expenses ($)", 0, 2000, 300)

st.subheader("Remaining Balance")
st.success("Your remaining balance for the month is calculated!")
st.button("Reset Tracker")""",
            languageMode = "streamlit",
            blocks = listOf(
                BlockEntity(type = "h1", content = "Budget & Expense Tracker"),
                BlockEntity(type = "paragraph", content = "Calculate your monthly remaining balance dynamically using simulated Streamlit controls!"),
                BlockEntity(type = "divider", content = ""),
                BlockEntity(type = "table", content = "Category, Projected Cost, Actual Cost, Status\nHousing, 1500.00, 1500.00, Paid\nGroceries, 500.00, 485.50, Saved\nEntertainment, 300.00, 320.00, Over", additionalData = "4x4")
            )
        ),
        NoteTemplatePreset(
            name = "Workout Planner (Tailwind)",
            emoji = "💪",
            category = "Templates",
            bannerColorHex = "#0984E3",
            customCss = """<div class="p-6 bg-slate-800 rounded-lg text-white">
  <h1 class="text-2xl font-bold text-white">Workout Planner</h1>
  <p class="mt-1 opacity-90 text-gray-500">High-intensity split tracker</p>
</div>
<div class="p-4 bg-blue-100 rounded-lg border">
  <h2 class="text-blue-600 font-bold">Push Day (Chest/Shoulders/Triceps)</h2>
  <p class="text-sm">Incline Bench Press: 4 sets x 8-10 reps</p>
  <p class="text-sm">Overhead Shoulder Press: 3 sets x 10 reps</p>
</div>
<div class="p-4 bg-red-100 rounded-lg border">
  <h2 class="text-red-600 font-bold">Pull Day (Back/Biceps)</h2>
  <p class="text-sm">Deadlifts: 4 sets x 5 reps</p>
  <p class="text-sm">Pull-ups: 3 sets x max reps</p>
</div>""",
            languageMode = "html",
            blocks = listOf(
                BlockEntity(type = "h1", content = "Workout Planner"),
                BlockEntity(type = "quote", content = "\"Strength does not come from winning. Your struggles develop your strengths.\""),
                BlockEntity(type = "divider", content = ""),
                BlockEntity(type = "h2", content = "Push Day (Chest/Shoulders/Triceps)"),
                BlockEntity(type = "paragraph", content = "Incline Bench Press: 4 sets x 8-10 reps"),
                BlockEntity(type = "paragraph", content = "Overhead Shoulder Press: 3 sets x 10 reps"),
                BlockEntity(type = "h2", content = "Pull Day (Back/Biceps)"),
                BlockEntity(type = "paragraph", content = "Deadlifts: 4 sets x 5 reps"),
                BlockEntity(type = "paragraph", content = "Pull-ups: 3 sets x max reps")
            )
        ),
        NoteTemplatePreset(
            name = "Student Study Dashboard (Tailwind)",
            emoji = "🎓",
            category = "Templates",
            bannerColorHex = "#FDCB6E",
            customCss = """<div class="p-6 bg-purple-600 rounded-lg text-white">
  <h1 class="text-2xl font-bold">Student Dashboard</h1>
  <p class="mt-1 opacity-90">Class schedule, grades & assignments</p>
</div>
<div class="p-4 bg-purple-100 rounded-lg border border-purple-300">
  <h2 class="text-purple-700 font-bold">Upcoming Deadlines</h2>
  <p class="text-sm">Math Calculus Assignment: Friday at 11:59 PM</p>
  <p class="text-sm">Computer Science Project Milestone: Next Monday</p>
</div>
<div class="p-4 bg-slate-100 rounded-lg border">
  <h2 class="text-slate-900 font-bold">Useful Resources</h2>
  <button class="bg-purple-600 text-white rounded-md p-2 m-1 w-auto">University Portal</button>
</div>""",
            languageMode = "html",
            blocks = listOf(
                BlockEntity(type = "h1", content = "Student Study Dashboard"),
                BlockEntity(type = "paragraph", content = "Centralizing academic schedule, grades & assignments."),
                BlockEntity(type = "divider", content = ""),
                BlockEntity(type = "h2", content = "Upcoming Deadlines"),
                BlockEntity(type = "todo", content = "Math Calculus Assignment (Friday at 11:59 PM)"),
                BlockEntity(type = "todo", content = "Computer Science Project Milestone (Next Monday)")
            )
        ),
        NoteTemplatePreset(
            name = "Recipe Manager (MDX)",
            emoji = "🍳",
            category = "Templates",
            bannerColorHex = "#FF7675",
            customCss = """# Garlic Butter Salmon

> Prep Time: 10 mins | Cook Time: 15 mins | Servings: 2

---

## Ingredients Checklist
- [x] 2 fresh Salmon fillets
- [ ] 3 cloves Garlic, minced
- [ ] 2 tbsp Butter
- [ ] 1 fresh Lemon, sliced

## Preparation Instructions
1. Season salmon fillets with salt and pepper.
2. Cook garlic in butter, add salmon, squeeze lemon juice.""",
            languageMode = "mdx",
            blocks = listOf(
                BlockEntity(type = "h1", content = "Garlic Butter Salmon Recipe"),
                BlockEntity(type = "quote", content = "Prep Time: 10 mins | Cook Time: 15 mins | Servings: 2"),
                BlockEntity(type = "divider", content = ""),
                BlockEntity(type = "h2", content = "Ingredients"),
                BlockEntity(type = "todo", content = "2 fresh Salmon fillets", isCompleted = true),
                BlockEntity(type = "todo", content = "3 cloves Garlic, minced"),
                BlockEntity(type = "todo", content = "2 tbsp Butter"),
                BlockEntity(type = "todo", content = "1 fresh Lemon, sliced"),
                BlockEntity(type = "h2", content = "Steps"),
                BlockEntity(type = "paragraph", content = "1. Season salmon fillets with salt and pepper."),
                BlockEntity(type = "paragraph", content = "2. Cook garlic in butter, add salmon fillets, squeeze lemon juice.")
            )
        ),
        NoteTemplatePreset(
            name = "Interactive Goal Setter (Streamlit)",
            emoji = "🎯",
            category = "Templates",
            bannerColorHex = "#FD79A8",
            customCss = """st.title("Interactive Goal Setter")
st.write("Track and visualize your 1-Year Milestones!")

st.header("Aspirations & Progress")
career_pct = st.slider("Career Goal Progress (%)", 0, 100, 35)
health_pct = st.slider("Health Progress (%)", 0, 100, 60)
reading_count = st.slider("Books Read", 0, 50, 12)

st.subheader("Year-to-Date Visualization")
st.bar_chart([35, 60, 24])
st.success("Keep up the amazing momentum!")""",
            languageMode = "streamlit",
            blocks = listOf(
                BlockEntity(type = "h1", content = "Dynamic Goal Tracker"),
                BlockEntity(type = "paragraph", content = "Formulate and track long-term professional or personal goals."),
                BlockEntity(type = "divider", content = ""),
                BlockEntity(type = "table", content = "Goal Description, Start Date, Target Date, Target Value\nRead Books, Jan 1, Dec 31, 24 Books\nGym Consistency, Jan 1, Ongoing, 4 days/week\nSave Money, Jan 1, Nov 30, $10,000", additionalData = "4x4")
            )
        ),
        NoteTemplatePreset(
            name = "Book Reading Log (MDX)",
            emoji = "📖",
            category = "Templates",
            bannerColorHex = "#6C5CE7",
            customCss = """# Book Reading Log & Review Hub

> "A reader lives a thousand lives before he dies." — George R.R. Martin

---

## Currently Reading
- **Title:** "Atomic Habits" by James Clear
- **Rating:** 5 / 5 Stars

## Key Takeaways
- "You do not rise to the level of your goals. You fall to the level of your systems."
- Small 1% improvements every single day accumulate into massive changes over time.""",
            languageMode = "mdx",
            blocks = listOf(
                BlockEntity(type = "h1", content = "Book Reading Log & Reviews"),
                BlockEntity(type = "quote", content = "\"A reader lives a thousand lives before he dies.\" — George R.R. Martin"),
                BlockEntity(type = "divider", content = ""),
                BlockEntity(type = "h2", content = "Currently Reading"),
                BlockEntity(type = "paragraph", content = "Title: \"Atomic Habits\" by James Clear"),
                BlockEntity(type = "h2", content = "Key Takeaways"),
                BlockEntity(type = "paragraph", content = "\"You do not rise to the level of your goals. You fall to the level of your systems.\""),
                BlockEntity(type = "h2", content = "Reading Queue"),
                BlockEntity(type = "todo", content = "Deep Work by Cal Newport"),
                BlockEntity(type = "todo", content = "Clean Code by Robert C. Martin")
            )
        ),
        NoteTemplatePreset(
            name = "CRM & Contact Sheet (Tailwind)",
            emoji = "👥",
            category = "Templates",
            bannerColorHex = "#00B894",
            customCss = """<div class="p-6 bg-slate-800 rounded-lg text-white">
  <h1 class="text-2xl font-bold text-white">Professional CRM</h1>
  <p class="mt-1 opacity-90 text-gray-500">Manage key network connections</p>
</div>
<div class="p-4 bg-slate-100 rounded-lg border">
  <h3 class="font-bold text-slate-900">Primary Contacts</h3>
  <p class="text-sm">John Doe - VP of Sales at Stripe</p>
</div>""",
            languageMode = "html",
            blocks = listOf(
                BlockEntity(type = "h1", content = "Professional Networking Sheet"),
                BlockEntity(type = "paragraph", content = "Track business contacts and outreach actions."),
                BlockEntity(type = "divider", content = ""),
                BlockEntity(type = "contact", content = "John Doe", additionalData = "John Doe\n+1 (555) 123-4567\njohn.doe@stripe.com\nStripe HQ, San Francisco"),
                BlockEntity(type = "contact", content = "Jane Smith", additionalData = "Jane Smith\n+1 (555) 987-6543\njane.smith@google.com\nGoogleplex, Mountain View")
            )
        ),
        NoteTemplatePreset(
            name = "Brain Dump Page (MDX)",
            emoji = "🧠",
            category = "Templates",
            bannerColorHex = "#2D3436",
            customCss = """# Workspace Brain Dump

> A clean, spacious, completely blank slate optimized for rapid scratchpad note-taking.

---

## Quick Thoughts
- Build a Notion-style app in Jetpack Compose
- Set up beautiful adaptive covers for each note

## To Categorize Later
- [ ] Buy milk
- [ ] Check Room DB compilation errors""",
            languageMode = "mdx",
            blocks = listOf(
                BlockEntity(type = "h1", content = "Workspace Brain Dump"),
                BlockEntity(type = "quote", content = "A clean, spacious, completely blank slate optimized for rapid scratchpad note-taking."),
                BlockEntity(type = "divider", content = ""),
                BlockEntity(type = "paragraph", content = "Type your thoughts freely here...")
            )
        ),
        NoteTemplatePreset(
            name = "Content Calendar (Tailwind)",
            emoji = "📅",
            category = "Templates",
            bannerColorHex = "#E17055",
            customCss = """<div class="p-6 bg-red-500 rounded-lg text-white">
  <h1 class="text-2xl font-bold">Social Media Calendar</h1>
  <p class="mt-1 opacity-90">July 2026 scheduling overview</p>
</div>
<div class="p-4 bg-slate-100 rounded-lg border">
  <h3 class="font-bold text-red-600">This Week's Posts</h3>
  <p class="text-sm">Monday: "Jetpack Compose Animation tips"</p>
</div>""",
            languageMode = "html",
            blocks = listOf(
                BlockEntity(type = "h1", content = "Content Planner Calendar"),
                BlockEntity(type = "paragraph", content = "Month-view schedule mapping for upcoming social postings."),
                BlockEntity(type = "divider", content = ""),
                BlockEntity(type = "table", content = "Date, Day, Content Topic, Platform\nJuly 10, Monday, Jetpack Compose Animations, Twitter\nJuly 12, Wednesday, Streamlit Slider Tricks, YouTube\nJuly 14, Friday, Unsplash Banner Picker Demo, LinkedIn", additionalData = "4x4")
            )
        )
    )

    // Active Note being edited
    private val _activeNote = MutableStateFlow<NoteEntity?>(null)
    val activeNote: StateFlow<NoteEntity?> = _activeNote.asStateFlow()

    private val _activeBlocks = MutableStateFlow<List<BlockEntity>>(emptyList())
    val activeBlocks: StateFlow<List<BlockEntity>> = _activeBlocks.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    // Change app-wide theme
    fun toggleTheme() {
        val next = when (_themePreference.value) {
            null -> true // switch to dark
            true -> false // switch to light
            false -> null // back to system
        }
        _themePreference.value = next
        sharedPrefs.edit().putString("theme_preference", when (next) {
            true -> "dark"
            false -> "light"
            null -> "system"
        }).apply()
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setSelectedCategory(category: String?) {
        _selectedCategory.value = category
    }

    fun toggleLayout() {
        _isGridLayout.value = !_isGridLayout.value
    }

    // Google Sign In & Sync Simulation
    fun signInWithGoogle(email: String, name: String, avatarUrl: String) {
        viewModelScope.launch {
            _isSyncing.value = true
            _syncStatus.value = "Authenticating with Google secure portal..."
            delay(1500)
            
            _googleAccount.value = email
            _googleName.value = name
            _googleAvatar.value = avatarUrl
            
            sharedPrefs.edit()
                .putString("google_account_email", email)
                .putString("google_account_name", name)
                .putString("google_account_avatar", avatarUrl)
                .apply()
                
            _isSyncing.value = false
            _syncStatus.value = "Synced with $email"
            triggerBackgroundSync()
        }
    }

    fun signOutGoogle() {
        _googleAccount.value = null
        _googleName.value = null
        _googleAvatar.value = null
        
        sharedPrefs.edit()
            .remove("google_account_email")
            .remove("google_account_name")
            .remove("google_account_avatar")
            .apply()
            
        _syncStatus.value = "Local-only mode"
    }

    fun triggerBackgroundSync() {
        if (_googleAccount.value == null) return
        viewModelScope.launch {
            _isSyncing.value = true
            _syncStatus.value = "Uploading notes to Google Drive..."
            delay(2000)
            _isSyncing.value = false
            _syncStatus.value = "Real-time Synced"
        }
    }

    // Load active Note or Template
    fun loadNoteForEditing(noteId: Int) {
        _activeNote.value = null
        _activeBlocks.value = emptyList()
        if (noteId == 0) {
            // New blank note
            val newNote = NoteEntity(
                title = "",
                emoji = emojis.random(),
                bannerColorHex = banners.random(),
                category = categories.first(),
                isPinned = false,
                customCss = ""
            )
            _activeNote.value = newNote
            _activeBlocks.value = listOf(
                BlockEntity(type = "h1", content = ""),
                BlockEntity(type = "paragraph", content = "")
            )
        } else {
            viewModelScope.launch {
                repository.getNoteWithBlocksById(noteId).firstOrNull()?.let { noteWithBlocks ->
                    _activeNote.value = noteWithBlocks.note
                    _activeBlocks.value = noteWithBlocks.blocks.sortedBy { it.sortOrder }
                } ?: run {
                    loadNoteForEditing(0)
                }
            }
        }
    }

    // Apply a CSS design template
    fun applyPresetTemplate(preset: NoteTemplatePreset) {
        val currentNote = _activeNote.value ?: return
        _activeNote.value = currentNote.copy(
            title = preset.name,
            emoji = preset.emoji,
            bannerColorHex = preset.bannerColorHex,
            category = preset.category,
            customCss = preset.customCss,
            customClasses = preset.languageMode,
            updatedAt = System.currentTimeMillis()
        )
        // Set new blocks mapping over template
        _activeBlocks.value = preset.blocks.map { it.copy(id = 0) }
    }

    fun updateActiveNoteTitle(title: String) {
        _activeNote.value = _activeNote.value?.copy(title = title, updatedAt = System.currentTimeMillis())
    }

    fun updateActiveNoteEmoji(emoji: String) {
        _activeNote.value = _activeNote.value?.copy(emoji = emoji, updatedAt = System.currentTimeMillis())
    }

    fun updateActiveNoteCategory(category: String) {
        _activeNote.value = _activeNote.value?.copy(category = category, updatedAt = System.currentTimeMillis())
    }

    fun updateActiveNoteBanner(colorHex: String) {
        _activeNote.value = _activeNote.value?.copy(bannerColorHex = colorHex, bannerImageUrl = "", updatedAt = System.currentTimeMillis())
    }

    fun updateActiveNoteBannerImageUrl(url: String) {
        _activeNote.value = _activeNote.value?.copy(bannerImageUrl = url, updatedAt = System.currentTimeMillis())
    }

    // 30 Ultra-Premium, curated minimalist architecture, pattern and texture covers
    val curatedCovers = listOf(
        CuratedCover("https://images.unsplash.com/photo-1513694203232-719a280e022f?auto=format&fit=crop&w=1200&q=80", "Efe Kurnaz", listOf("architecture", "concrete", "gray", "minimal")),
        CuratedCover("https://images.unsplash.com/photo-1600585154340-be6161a56a0c?auto=format&fit=crop&w=1200&q=80", "Sora Sagano", listOf("pastel", "architecture", "warm", "minimal")),
        CuratedCover("https://images.unsplash.com/photo-1533090161767-e6ffed986c88?auto=format&fit=crop&w=1200&q=80", "Kari Shea", listOf("pattern", "terrazzo", "stone", "texture")),
        CuratedCover("https://images.unsplash.com/photo-1505691938895-1758d7feb511?auto=format&fit=crop&w=1200&q=80", "Nathan Dumlao", listOf("linen", "warm", "texture", "brown")),
        CuratedCover("https://images.unsplash.com/photo-1507525428034-b723cf961d3e?auto=format&fit=crop&w=1200&q=80", "Sean Oulashin", listOf("sand", "nature", "desert", "minimal")),
        CuratedCover("https://images.unsplash.com/photo-1486406146926-c627a92ad1ab?auto=format&fit=crop&w=1200&q=80", "Ryoji Iwata", listOf("architecture", "staircase", "modern", "lines")),
        CuratedCover("https://images.unsplash.com/photo-1588854337236-6889d631faa8?auto=format&fit=crop&w=1200&q=80", "Dan Smedley", listOf("stone", "beige", "marble", "texture")),
        CuratedCover("https://images.unsplash.com/photo-1499951360447-b19be8fe80f5?auto=format&fit=crop&w=1200&q=80", "Domenico Loia", listOf("office", "desk", "warm", "workspace")),
        CuratedCover("https://images.unsplash.com/photo-1475924156734-496f6cac6ec1?auto=format&fit=crop&w=1200&q=80", "Kalen Emsley", listOf("forest", "nature", "green", "mist")),
        CuratedCover("https://images.unsplash.com/photo-1518770660439-4636190af475?auto=format&fit=crop&w=1200&q=80", "Joel Filipe", listOf("blue", "dark", "gradient", "abstract")),
        CuratedCover("https://images.unsplash.com/photo-1513519245088-0e12902e5a38?auto=format&fit=crop&w=1200&q=80", "Patrick Tomasso", listOf("cozy", "room", "plant", "wood")),
        CuratedCover("https://images.unsplash.com/photo-1576085898323-218337e3343b?auto=format&fit=crop&w=1200&q=80", "Sven Brandsma", listOf("clay", "pink", "earth", "texture")),
        CuratedCover("https://images.unsplash.com/photo-1519501025264-65ba15a82390?auto=format&fit=crop&w=1200&q=80", "Alistair Dent", listOf("modern", "lines", "metal", "architecture")),
        CuratedCover("https://images.unsplash.com/photo-1506744038136-46273834b3fb?auto=format&fit=crop&w=1200&q=80", "Bailey Zindel", listOf("architecture", "geometric", "gray", "concrete")),
        CuratedCover("https://images.unsplash.com/photo-1505118380757-91f5f5632de0?auto=format&fit=crop&w=1200&q=80", "Ishara Kasthuriratne", listOf("ocean", "blue", "water", "minimal")),
        CuratedCover("https://images.unsplash.com/photo-1540555700478-4be289fbecef?auto=format&fit=crop&w=1200&q=80", "Sven Brandsma", listOf("green", "sage", "plant", "leaf")),
        CuratedCover("https://images.unsplash.com/photo-1528459801416-a9e53bbf4e17?auto=format&fit=crop&w=1200&q=80", "Sora Sagano", listOf("plaster", "pink", "wall", "texture")),
        CuratedCover("https://images.unsplash.com/photo-1517842645767-c639042777db?auto=format&fit=crop&w=1200&q=80", "Charles Deluvio", listOf("minimal", "yellow", "abstract", "modern")),
        CuratedCover("https://images.unsplash.com/photo-1495195129352-aeb325a55b65?auto=format&fit=crop&w=1200&q=80", "Sora Sagano", listOf("shadows", "light", "window", "white")),
        CuratedCover("https://images.unsplash.com/photo-1509316975850-ff9c5deb0cd9?auto=format&fit=crop&w=1200&q=80", "Federico Di Dio", listOf("cactus", "nature", "desert", "minimal")),
        CuratedCover("https://images.unsplash.com/photo-1464822759023-fed622ff2c3b?auto=format&fit=crop&w=1200&q=80", "Kal Visuals", listOf("mountain", "nature", "travel", "clouds")),
        CuratedCover("https://images.unsplash.com/photo-1510519138101-570d1dca3d66?auto=format&fit=crop&w=1200&q=80", "Kseniya Lapteva", listOf("prism", "light", "rainbow", "neon")),
        CuratedCover("https://images.unsplash.com/photo-1547234935-80c7145ec969?auto=format&fit=crop&w=1200&q=80", "Keith Hardy", listOf("dunes", "sand", "desert", "yellow")),
        CuratedCover("https://images.unsplash.com/photo-1523726491678-bf852e717f6a?auto=format&fit=crop&w=1200&q=80", "Sora Sagano", listOf("brick", "white", "wall", "minimal")),
        CuratedCover("https://images.unsplash.com/photo-1448375240586-882707db888b?auto=format&fit=crop&w=1200&q=80", "Lukasz Szmigiel", listOf("wood", "planks", "rustic", "nature")),
        CuratedCover("https://images.unsplash.com/photo-1531346878377-a5be20888e57?auto=format&fit=crop&w=1200&q=80", "Lukas Blazek", listOf("modern", "office", "minimalist", "architecture")),
        CuratedCover("https://images.unsplash.com/photo-1518156677180-95a2893f3e9f?auto=format&fit=crop&w=1200&q=80", "Simone Hutsch", listOf("architecture", "facade", "geometric", "pink")),
        CuratedCover("https://images.unsplash.com/photo-1473186578172-c141e6798cf4?auto=format&fit=crop&w=1200&q=80", "John Fowler", listOf("desert", "road", "minimal", "landscape")),
        CuratedCover("https://images.unsplash.com/photo-1502082553048-f009c37129b9?auto=format&fit=crop&w=1200&q=80", "Veeterzy", listOf("tree", "nature", "green", "minimalist")),
        CuratedCover("https://images.unsplash.com/photo-1490730141103-6cac27aaab94?auto=format&fit=crop&w=1200&q=80", "Harli Marten", listOf("sunset", "warm", "orange", "aesthetic"))
    )

    fun searchUnsplashPhotos(query: String, callback: (List<String>) -> Unit) {
        viewModelScope.launch {
            val localResults = if (query.isBlank()) {
                curatedCovers.map { it.url }
            } else {
                curatedCovers.filter { cover ->
                    cover.keywords.any { it.contains(query, ignoreCase = true) }
                }.map { it.url }
            }
            
            val apiKey = try {
                val key = com.example.BuildConfig.UNSPLASH_ACCESS_KEY
                if (key.isNotBlank() && key != "YOUR_UNSPLASH_ACCESS_KEY") key else null
            } catch (e: Exception) {
                null
            }

            if (apiKey != null && query.isNotBlank()) {
                val remoteUrls = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    try {
                        val url = java.net.URL("https://api.unsplash.com/search/photos?query=${java.net.URLEncoder.encode(query, "UTF-8")}&per_page=20")
                        val conn = url.openConnection() as java.net.HttpURLConnection
                        conn.requestMethod = "GET"
                        conn.setRequestProperty("Authorization", "Client-ID $apiKey")
                        conn.connectTimeout = 3000
                        conn.readTimeout = 3000
                        
                        if (conn.responseCode == 200) {
                            val response = conn.inputStream.bufferedReader().use { it.readText() }
                            val regex = """"(regular|raw)":"(https://[^"]+)"""".toRegex()
                            regex.findAll(response).map { it.groupValues[2].replace("\\u0026", "&") }.toList()
                        } else {
                            emptyList()
                        }
                    } catch (e: Exception) {
                        e.printStackTrace()
                        emptyList()
                    }
                }
                callback(remoteUrls + localResults)
            } else {
                callback(localResults)
            }
        }
    }

    fun updateActiveNoteCss(cssText: String) {
        _activeNote.value = _activeNote.value?.copy(customCss = cssText, updatedAt = System.currentTimeMillis())
    }

    fun updateActiveNoteClasses(classesText: String) {
        _activeNote.value = _activeNote.value?.copy(customClasses = classesText, updatedAt = System.currentTimeMillis())
    }

    fun toggleActiveNotePin() {
        val note = _activeNote.value ?: return
        val updated = note.copy(isPinned = !note.isPinned, updatedAt = System.currentTimeMillis())
        _activeNote.value = updated
        
        if (note.id != 0) {
            viewModelScope.launch {
                repository.saveNoteWithBlocks(updated, _activeBlocks.value)
                triggerBackgroundSync()
            }
        }
    }

    // Block interactions
    fun addBlock(type: String, insertAfterIndex: Int = -1) {
        val current = _activeBlocks.value.toMutableList()
        val defaultContent = when (type) {
            "table" -> "Header 1, Header 2\nRow 1 Col 1, Row 1 Col 2"
            "contact" -> "Contact Name\n+1 (555) 123-4567\nemail@workspace.com\nAddress location"
            "email" -> "Draft Subject\nrecipient@server.com\nHi, this is a beautiful draft compiled from my workspace blocks."
            else -> ""
        }
        val defaultData = when (type) {
            "table" -> "2x2"
            else -> ""
        }
        val newBlock = BlockEntity(type = type, content = defaultContent, additionalData = defaultData)
        if (insertAfterIndex in current.indices) {
            current.add(insertAfterIndex + 1, newBlock)
        } else {
            current.add(newBlock)
        }
        _activeBlocks.value = current
    }

    fun updateBlockContent(index: Int, content: String) {
        val current = _activeBlocks.value.toMutableList()
        if (index in current.indices) {
            current[index] = current[index].copy(content = content)
            _activeBlocks.value = current
        }
    }

    fun updateBlockAdditionalData(index: Int, data: String) {
        val current = _activeBlocks.value.toMutableList()
        if (index in current.indices) {
            current[index] = current[index].copy(additionalData = data)
            _activeBlocks.value = current
        }
    }

    fun updateBlockCompleted(index: Int, isCompleted: Boolean) {
        val current = _activeBlocks.value.toMutableList()
        if (index in current.indices) {
            current[index] = current[index].copy(isCompleted = isCompleted)
            _activeBlocks.value = current
        }
    }

    fun updateBlockCssClass(index: Int, className: String) {
        val current = _activeBlocks.value.toMutableList()
        if (index in current.indices) {
            current[index] = current[index].copy(cssClass = className)
            _activeBlocks.value = current
        }
    }

    fun deleteBlock(index: Int) {
        val current = _activeBlocks.value.toMutableList()
        if (index in current.indices) {
            current.removeAt(index)
            if (current.isEmpty()) {
                current.add(BlockEntity(type = "paragraph", content = ""))
            }
            _activeBlocks.value = current
        }
    }

    fun changeBlockType(index: Int, newType: String) {
        val current = _activeBlocks.value.toMutableList()
        if (index in current.indices) {
            current[index] = current[index].copy(type = newType)
            _activeBlocks.value = current
        }
    }

    // Save and Delete operations
    fun saveActiveNote(onComplete: (Int) -> Unit = {}) {
        val note = _activeNote.value ?: return
        val blocks = _activeBlocks.value
        
        _isSaving.value = true
        viewModelScope.launch {
            val savedId = repository.saveNoteWithBlocks(note, blocks)
            _isSaving.value = false
            triggerBackgroundSync()
            onComplete(savedId)
        }
    }

    fun deleteNoteById(noteId: Int, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            repository.getNoteById(noteId)?.let { note ->
                repository.deleteNote(note)
            }
            triggerBackgroundSync()
            onComplete()
        }
    }

    fun importTemplate(fileName: String, content: String) {
        viewModelScope.launch {
            val extension = fileName.substringAfterLast('.', "").lowercase()
            val cleanName = fileName.substringBeforeLast('.')
            val detectedLang = when (extension) {
                "md", "mdx" -> "mdx"
                "html", "htm" -> "html"
                "py" -> "streamlit"
                else -> {
                    if (content.contains("import streamlit") || content.contains("st.")) "streamlit"
                    else if (content.contains("<div") || content.contains("<html")) "html"
                    else "mdx"
                }
            }

            val emoji = when (detectedLang) {
                "streamlit" -> "🐍"
                "html" -> "🎨"
                "mdx" -> "📝"
                else -> "📝"
            }

            val importedNote = NoteEntity(
                title = cleanName,
                emoji = emoji,
                category = "Templates",
                isPinned = false,
                isTemplate = true,
                templateName = cleanName,
                customCss = content,
                customClasses = detectedLang
            )

            val blocks = listOf(
                BlockEntity(type = "h1", content = cleanName),
                BlockEntity(type = "paragraph", content = "Imported template layout ($detectedLang mode). Edit or run preview above.")
            )

            repository.saveNoteWithBlocks(importedNote, blocks)
            triggerBackgroundSync()
        }
    }

    fun saveActiveNoteAsTemplate(title: String, codeContent: String, languageMode: String, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            val emoji = when (languageMode) {
                "streamlit" -> "🐍"
                "html" -> "🎨"
                "mdx" -> "📝"
                else -> "📝"
            }

            val customTemplate = NoteEntity(
                title = title,
                emoji = emoji,
                category = "Templates",
                isPinned = false,
                isTemplate = true,
                templateName = title,
                customCss = codeContent,
                customClasses = languageMode
            )

            val blocks = listOf(
                BlockEntity(type = "h1", content = title),
                BlockEntity(type = "paragraph", content = "Saved reusable template ($languageMode mode). Use template button in the dashboard library to load.")
            )

            repository.saveNoteWithBlocks(customTemplate, blocks)
            triggerBackgroundSync()
            onComplete()
        }
    }
}

// Preset Template DTO helper
data class NoteTemplatePreset(
    val name: String,
    val emoji: String,
    val category: String,
    val bannerColorHex: String,
    val customCss: String,
    val languageMode: String = "mdx",
    val blocks: List<BlockEntity>
)

data class CuratedCover(
    val url: String,
    val author: String,
    val keywords: List<String>
)

class NoteViewModelFactory(
    private val context: Context,
    private val repository: NoteRepository
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(NoteViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return NoteViewModel(context, repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
