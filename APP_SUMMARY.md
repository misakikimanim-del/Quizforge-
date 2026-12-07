# QuizForge — Complete System & Subsystem Guide (Plain English)

> **Document Purpose:** An exhaustive, plain-English walkthrough of how **QuizForge** works from top to bottom—explaining every visible screen, user workflow, behind-the-scenes rule, mathematical formula, database relationship, and system service in the app.

---

## Table of Contents

1. [Executive Overview & App Philosophy](#1-executive-overview--app-philosophy)
2. [Navigation Shell, Screen Ecosystem & Back-Button Hierarchy](#2-navigation-shell-screen-ecosystem--back-button-hierarchy)
3. [Local Database & Offline Persistence Architecture](#3-local-database--offline-persistence-architecture)
4. [Spaced Repetition Engine (Per-Option FSRS)](#4-spaced-repetition-engine-per-option-fsrs)
5. [Active Recall Study Session Engine](#5-active-recall-study-session-engine)
6. [Gamification: XP Multipliers, Leveling Curve, Streaks & Trophies](#6-gamification-xp-multipliers-leveling-curve-streaks--trophies)
7. [Deck, Folder, Card & Tag Organization Subsystem](#7-deck-folder-card--tag-organization-subsystem)
8. [Search & Logical Tag Filtering Subsystem](#8-search--logical-tag-filtering-subsystem)
9. [CSV Bulk Import & AI Conversion Pipeline](#9-csv-bulk-import--ai-conversion-pipeline)
10. [Daily Study Reminders & Notification Subsystem](#10-daily-study-reminders--notification-subsystem)
11. [Audio Feedback, Haptics & Dynamic Theme System](#11-audio-feedback-haptics--dynamic-theme-system)
12. [End-to-End Walkthrough: What Happens When You Tap One Answer](#12-end-to-end-walkthrough-what-happens-when-you-tap-one-answer)

---

## 1. Executive Overview & App Philosophy

**QuizForge** is a **100% offline-first Android active-recall and medical board study application**. Everything—your flashcard decks, folders, custom questions, memory schedules, XP, levels, trophies, and study history—lives directly on your phone in a private local database. There is no cloud account requirement, no internet dependency for studying, and no external tracking.

QuizForge differs from traditional flashcard apps in three core ways:

1. **Two-Phase Active Recall:** When a question appears, the answer choices are hidden at first. You read the question, think of the answer in your head, and only then tap **Reveal Answers**. This prevents your brain from relying on passive recognition alone.
2. **Per-Option Spaced Repetition (FSRS):** Instead of treating an entire multiple-choice card as one memory item, QuizForge tracks a separate memory schedule for *every individual answer option* inside a question. Every choice you correctly select—and every distractor you correctly avoid—strengthens your memory score for that specific concept.
3. **Structured Two-Retry Learning Loop:** Making a mistake doesn't immediately end the question. You get one retry chance to self-correct. Only if you exhaust both chances is the question marked wrong and sent to the back of the current round so you see it again before finishing.

---

## 2. Navigation Shell, Screen Ecosystem & Back-Button Hierarchy

### How the App Opens and Renders
When QuizForge launches:
1. It tells Android to route the hardware volume buttons (`VOLUME_UP` / `VOLUME_DOWN`) directly to the **Media Audio Stream** (`STREAM_MUSIC`) so volume keys control quiz sound effects naturally.
2. It pre-loads the sound engine (`SoundEffects`) into memory for instant playback.
3. It draws edge-to-edge under the system status bar and gesture bar, automatically switching light/dark system icon contrast to match your Dark Mode setting.
4. On **Android 13 (API 33) and newer**, if notification permission has not yet been granted, it prompts you once for permission so daily study reminders can appear.
5. It wraps the entire app in a live theme container (`QuizForgeTheme`) that reacts immediately whenever you toggle Dark Mode or switch the Signature Gradient Theme.

### Top-Level Screen Hierarchy

```
┌──────────────────────────────────────────────────────────────────────────┐
│                         QuizForge App Shell                              │
├──────────────────────────────────────────────────────────────────────────┤
│  Priority Overlay Stack (Replaces Bottom Tabs when active):              │
│   1. Active Study Session Screen  ──► transitions into Session Summary   │
│   2. Settings Screen              ──► can open Upload Instructions       │
│   3. Deck Detail Screen           (Browse/edit/add/move cards in a deck) │
│   4. Folder Detail Screen         (Manage decks inside a folder)         │
│                                                                          │
│  Base Tab Navigation (Visible when no overlay above is open):            │
│   ├── [Home]    XP/Level card, Today's stats, Quick-launch Decks, CSV +  │
│   ├── [Decks]   "My decks" tab (CSV + FAB)  |  "Folders" tab (Create btn)│
│   ├── [Random]  Cross-library 10-question random sprint launcher         │
│   ├── [Search]  Keyword search + OR/AND Tag Chips + Inherited Results    │
│   └── [Profile] Detailed Stats tab  |  19-Trophy Showcase Room           │
└──────────────────────────────────────────────────────────────────────────┘
```

### How the Bottom Navigation Bar & Back Button Behave
- **Auto-Hiding Navigation Bar:** The 5-tab bottom bar (`Home`, `Decks`, `Random`, `Search`, `Profile`) only appears on the top-level tabs. As soon as you open a Deck, Folder, Settings, or a Study Session, the bottom bar disappears cleanly so the screen stays focused. Its soft background glow dynamically tints itself using the main color of your selected Gradient Theme.
- **Smart Android Back Button Stack:** Instead of accidentally exiting the app when pressing Back, QuizForge catches back presses in strict priority order:
  1. If inside a **Study Session** (or **Session Summary**), Back exits back to the Home tab cleanly.
  2. Else if inside **Upload Instructions**, Back returns to Settings.
  3. Else if inside **Settings**, Back closes Settings.
  4. Else if inside **Deck Detail**, Back returns to the screen underneath.
  5. Else if inside **Folder Detail**, Back returns to the screen underneath.
  6. Else if on **Decks, Random, Search, or Profile**, Back switches you to the **Home** tab.
  7. Only when you are already on the **Home** tab with no overlays open does pressing Back close the app.

### Screen-by-Screen Overview

| Screen | What You See & Do |
| :--- | :--- |
| **Home** | Branded **QUIZFORGE** header + Settings gear button; Level & XP progress card showing XP earned today; 4 stat tiles (*Daily Streak*, *Questions Today*, *Correct Streak*, *Streak Multiplier*); Quick-launch list of your top 3 decks with instant Play buttons; dark circular `+` button at bottom-right to import CSV files. |
| **Decks ("My decks" & "Folders")** | Collapsible search bar at the top; segmented pill switcher between **Decks** and **Folders** showing live counts. Each deck/folder displays a colored side capsule, item counts, a `%` due indicator (only shown once you've studied that item before), and a 3-dot (`⋮`) options menu. **My decks** shows a bottom-right circular CSV upload `+` button (and a floating batch toolbar if you select multiple decks); **Folders** shows a gradient rounded-rectangle **Create Folder** button at the bottom-right. |
| **Deck Detail** | Top bar with Merge, Edit, and Delete icons; Overview card showing deck color, total questions, "Due for Review" badge, attached tags, and **Start Quiz** button; Multi-select mode (`Select` / `Select All`) to batch-delete or move cards to another deck; Individual question cards showing `SINGLE-CHOICE` or `MULTI-CHOICE` badges, `Due` status, and a 3-dot menu (`Edit Question`, `Move to Another Deck...`, `Delete Question`); Gradient `+` button to author new questions manually. |
| **Folder Detail** | Top bar with Merge, Edit, and Delete icons; Overview card showing the folder's color swatch with one-tap hex copy, number of included decks, and **Start Combined Folder Quiz** button; **Add Decks** dialog with checkboxes to link/unlink decks; List of included decks with one-tap Play or Remove (`✕`). |
| **Random Study Mode** | Shows live count of total loaded decks and total questions across your entire library, with a **Launch Random Sprint** button that shuffles all cards and launches a 10-question quiz prioritizing due cards. |
| **Search & Tags** | Live keyword search input + `OR (Any)` / `AND (All)` tag toggle + clickable tag filter chips. Displays results in fixed order: matching **Folders**, matching **Decks**, and a collapsible **Matching Questions** list (collapsed by default so results stay clean). |
| **Profile** | Header showing avatar icon, current Level badge, and Total XP; two sub-tabs: **Statistics** (Level progression bar, Daily Streak + Record, Correct Streak + Record, Total Questions Answered + Correct count, Study Accuracy %, Mistakes count, Total Decks Loaded) and **Trophy Room** (unlocked count counter, tier filters `ALL` / `BRONZE` / `SILVER` / `GOLD` / `PLATINUM`, and visual cards showing locked gradient padlock cards with progress bars vs. unlocked trophy badges). |
| **Settings** | **Dark Theme** switch; **Main Gradient Theme** picker (`Original`, `Wave`, `Sunset`, `Steel`) with live swatch previews; **Chime Volume** slider (`0%–100%`) + **Test** button; **Upload Instructions** shortcut; informational cards explaining offline-first storage and per-option FSRS. |
| **Upload Instructions** | Explains bulk CSV import, provides a 1-tap **Copy Master Prompt** button (for pasting lecture notes into ChatGPT/Gemini/Claude to produce compatible CSVs), documents all 11 CSV columns, and provides a scrollable **CSV Sample Template** with its own 1-tap copy button. |

---

## 3. Local Database & Offline Persistence Architecture

QuizForge stores data in two complementary places on the device:

1. **Relational SQLite Database (`quizforge.db` via Android Room):** Stores all structured study content, scheduling math, statistics, and achievements.
2. **Settings Key-Value Store (`quizforge_settings` via SharedPreferences):** Stores instant UI and audio preferences (`isDarkMode`, `chimeVolume`, `gradientTheme`).

### All 13 Database Tables & How They Connect

```
┌──────────────┐       (many-to-many)       ┌──────────────┐
│   folders    │◄──────────────────────────►│    decks     │
│ id, name,    │   folder_deck_cross_ref    │ id, name,    │
│ colorHex     │                            │ colorHex,    │
└──────┬───────┘                            │ sourceFile   │
       │                                    └──────┬───────┘
       │ (folder_tags)                             │
       ▼                                           ▼ (one-to-many, CASCADE)
┌──────────────┐     (deck_tags)            ┌──────────────┐
│     tags     │◄───────────────────────────│    cards     │
│ id, name     │                            │ id, deckId,  │
│ (unique)     │◄───────────────────────────│ question,    │
└──────────────┘     (card_tags)            │ type,        │
                                            │ explanation  │
                                            └──────┬───────┘
                                                   │ (one-to-many, CASCADE)
                                                   ▼
                                            ┌──────────────┐
                                            │   options    │
                                            │ text,        │
                                            │ isCorrect,   │
                                            │ stability,   │
                                            │ difficulty,  │
                                            │ dueDate,     │
                                            │ lastReview,  │
                                            │ reps, lapses,│
                                            │ state        │
                                            └──────────────┘

Standalone Tracking Tables:
• user_profile    (Single-row ID=1 storing XP, level, streaks, lifetime totals)
• daily_stats     (Keyed by epoch day: questionsCompleted, xpEarned per calendar day)
• trophies        (19 pre-seeded achievement definitions + unlock progress)
• session_records (Completed quiz log: sourceType, sourceName, right/wrong, xpGained)
```

### Automatic Cascading Cleanup
Because foreign keys use `CASCADE` deletion:
- Deleting a **Deck** automatically deletes all its **Cards**, all **Options** inside those cards, and any folder/tag links pointing to it.
- Deleting a **Card** automatically deletes all of its **Options** and card-tag links.
- Deleting a **Folder** removes the folder and its link entries (`folder_deck_cross_ref` and `folder_tags`), **without** deleting the actual decks inside it! Your decks safely stay in your library.

### First-Launch Starter Data Seeding (`DatabaseSeeder`)
The very first time QuizForge creates `quizforge.db`, a background seeder automatically populates:
- **1 User Profile** initialized at Level 1 (`0 XP`).
- **19 Trophies** across 4 categories and 4 tiers (locked at `0` progress).
- **1 Starter Folder:** *"Internal Medicine"* (tagged `Cardiology` and `High-Yield`).
- **2 Starter Decks** inside that folder:
  - *"Cardiology High-Yield"* (10 board-style single and multi-choice cards, including clinical explanations and staggered realistic "last done" timestamps).
  - *"Cardiovascular Pharmacology"* (3 starter cards).
- All starter options start with `dueDate = now`, making starter decks immediately ready for review.

### Safe Database Upgrades
If a user upgraded from database Version 1 to Version 2, `MIGRATION_1_2` safely executes `ALTER TABLE cards ADD COLUMN explanation TEXT DEFAULT NULL` so existing user decks keep all their data while gaining support for post-answer explanations.

---

## 4. Spaced Repetition Engine (Per-Option FSRS)

Most flashcard apps only ask *"Did you get the whole card right?"* QuizForge uses a **per-option Free Spaced Repetition Scheduler (FSRS)** so the app learns how well you remember *each individual choice*.

### The 2×2 Answer Matrix
When you finish answering a question (either getting it right or exhausting your two mistakes), the engine evaluates **every option** on that card using this rule:

| Did You Tap This Option? | Is It Actually Correct? | Outcome Type | FSRS Rating | Memory Effect |
| :---: | :---: | :--- | :---: | :--- |
| **Yes** | **Yes** | True Positive | **GOOD** | Interval lengthens, difficulty drops |
| **No** | **No** | True Negative | **GOOD** | Correctly ignored distractor; interval lengthens |
| **Yes** | **No** | False Positive | **AGAIN** | You fell for a trap! Resets to relearning (`0.5 days`) |
| **No** | **Yes** | False Negative | **AGAIN** | You missed a valid answer! Resets to relearning (`0.5 days`) |

*Note:* If you solved a single-choice card on the first try, the 1 option you tapped gets **GOOD**, and all 3 distractors you didn't touch also get **GOOD**! If you made a mistake on Option A before picking Option B on your retry, Option A (selected wrong) gets **AGAIN**, Option B (selected right) gets **GOOD**, and the untouched distractors get **GOOD**.

### How Each Option's Next Due Date Is Calculated
Each option independently tracks five values in the `options` table:
- **State:** `0 = New`, `1 = Learning`, `2 = Review`, `3 = Relearning`.
- **Stability ($S$):** Roughly how many days you are expected to remember that option with 90% probability.
- **Difficulty ($D$):** A score from `1.0` (very easy) to `10.0` (very hard).
- **Reps & Lapses:** How many times you've reviewed it, and how many times you forgot it.

**First-Time Review (`reps == 0` or `stability <= 0`):**
- **GOOD:** Stability becomes `3.0 days`, Difficulty becomes `4.5`, State becomes `Review (2)` → Due again in **3 days**.
- **AGAIN:** Stability becomes `0.4 days`, Difficulty becomes `7.0`, Lapses = `1`, State becomes `Learning (1)` → Due again in **0.5 days (12 hours)**.

**Subsequent Reviews (`reps > 0`):**
1. The engine computes how many days passed since the last review (`elapsedDays`, minimum `0.01`) and estimates your current recall probability (**Retrievability $R$**) using FSRS forgetting-curve math:
   $$R = \left(1 + 0.23456 \times \frac{\text{elapsedDays}}{S}\right)^{-1}$$
2. **If rated GOOD:**
   - Memory stability grows by at least `1.3x` (and much more if you waited a long time and still remembered it!), capped at `3,650 days` (10 years).
   - Difficulty decreases by `0.4` (down to minimum `1.0`).
   - Next due date = `now + max(1.0, newStability)` days.
3. **If rated AGAIN:**
   - Stability drops sharply to `max(0.3, min(S * 0.25, 1.5))` days.
   - Difficulty increases by `+1.2` (up to maximum `10.0`).
   - Lapses increments by `+1`, State becomes `Relearning (3)`.
   - Next due date = `now + 0.5 days` (12 hours).

### How a Card's Overall "Due" Status Works
A question card is only as strong as its weakest option:
$$\text{Card Due Date} = \min(\text{dueDate of all options in the card})$$
- If *even one* option on a question has a due date $\le$ right now, the whole card counts as **Due** (`isDue = true`), triggering the **"Due Review (2x XP)"** gold badge!
- Meanwhile, the card's **"last done"** pill (e.g., *"never done"*, *"last done 15 minutes ago"*, *"last done 4 days ago"*) is computed from the **most recent** `lastReview` timestamp across its options.

---

## 5. Active Recall Study Session Engine

`StudySessionEngine` controls everything during an active quiz round—from building the question queue to scoring the final results screen.

### Step 1: Queue Construction (10-Question Sprint)
Whether you launch a quiz from a **Deck**, a **Folder** (combining all decks inside it), or **Random Mode** (shuffling all cards in your library):
1. Cards are split into **Due cards** (`isDue == true`) and **Non-Due cards**.
2. Due cards are placed at the front, followed by non-due cards.
3. The session queue is capped at **up to 10 cards** (`(dueCards + nonDueCards).take(10)`).
4. Whenever a question loads, its answer choices are **shuffled randomly** into a fresh display order so you don't memorize button positions like *"always the second choice"*.

### Step 2: Question State Machine

```
  ┌───────────────────┐
  │ AWAITING_REVEAL   │  Options are hidden behind "Reveal Answers" button
  └─────────┬─────────┘
            │ User taps "Reveal Answers"
            ▼
  ┌───────────────────┐
  │     ANSWERING     │◄─────────────────────────────────────────┐
  └─────────┬─────────┘                                          │
            │ User taps an option                                │
            ├───► Single-Choice Right OR All Multi-Choice Found: │
            │       • Award XP & Record Stats / FSRS             │
            │       • Transition to COMPLETED_CORRECT_*          │
            │       • Play Correct Chime                         │
            │                                                    │
            ├───► Multi-Choice Right, More Answers Remaining:    │
            │       • Highlight choice green, stay in ANSWERING ─┤
            │                                                    │
            ├───► Wrong Choice (1st Mistake):                    │
            │       • incorrectAttemptsCount = 1                 │
            │       • Breaks Correct Streak immediately          │
            │       • Show red X + "Try once more!"              │
            │       • Stay in ANSWERING ─────────────────────────┘
            │
            └───► Wrong Choice (2nd Mistake / Exhausted Chances):
                    • incorrectAttemptsCount = 2
                    • Award 0 XP, Apply FSRS Review
                    • Append card to END of activeQueue for retry
                    • Transition to COMPLETED_WRONG
```

### Key Rules Inside a Question
- **Single-Choice Questions:**
  - Tap the right answer on try #1 → `COMPLETED_CORRECT_FIRST_ATTEMPT` (full base XP + streak multiplier).
  - Tap a wrong answer on try #1 → `incorrectAttemptsCount` becomes `1`, your **Correct Streak resets to `0`** right away, and you get a message: *"Incorrect. Try once more!"*
  - Tap the right answer on try #2 → `COMPLETED_CORRECTED_SECOND_ATTEMPT` (reduced base XP, no streak multiplier).
  - Tap a second wrong answer → `COMPLETED_WRONG` (`0 XP`), FSRS updates all options, and **this card is appended to the end of the current session queue** so you must practice it again before the round ends!
- **Multi-Choice Questions ("Select all correct answers"):**
  - Tapping a valid option highlights it green and stays in `ANSWERING` until **all** correct options for that card are selected. (It also triggers a subtle haptic click!)
  - You share the same **1-mistake tolerance** across the whole question: 1 wrong tap gives *"Incorrect selection. You have one more opportunity to find the remaining answers."* A 2nd wrong tap ends the question as `COMPLETED_WRONG`, records `0 XP`, runs FSRS, and appends the card to the end of the queue.
- **Post-Answer Completion State:**
  - Once any `COMPLETED_*` phase is reached, all true options highlight green (even ones you missed on a failed card) so you visually learn the right answer.
  - If the card has an **Explanation**, a styled Explanation card appears right below the options.
  - The **Correct Chime** plays **only** when transitioning into `COMPLETED_CORRECT_FIRST_ATTEMPT` or `COMPLETED_CORRECTED_SECOND_ATTEMPT`.

### In-Session Editing & Deletion
While studying a question, the top-right bar gives you **Edit** and **Delete** icons:
- **Edit Card:** Opens a full editor letting you fix typos in the question or explanation, switch between Single/Multi-Choice, add/remove options, or change which options are marked correct. Saving writes directly to Room and reloads that card live in the session.
- **Delete Card:** Confirms and deletes the card from the database and removes it from the active queue immediately.

### End-of-Round Summary Scoring (`SessionSummaryScreen`)
Notice an important strictness rule in `finishSession()`:
- Even if you recovered on your second attempt after making 1 mistake, or failed twice and got it right when it looped back at the end of the queue, **only cards answered completely cleanly without any mistake (`firstAttemptSuccessCardIds - everIncorrectCardIds`) count as "Correct" on the Round Complete screen!**
- Any card where you made at least one wrong tap counts in the **"Wrong"** bucket out of the original round total (`questionsRight + questionsWrong == originalTotal`).
- Completing the round logs a `SessionRecordEntity`, cancels remaining daily reminders for today, and displays celebratory animated banners + a 60-particle **Confetti Explosion** if you leveled up or unlocked any trophies!

---

## 6. Gamification: XP Multipliers, Leveling Curve, Streaks & Trophies

All XP, leveling, streak, and trophy math lives in `GamificationEngine` so it behaves identically everywhere in the app.

### How XP Is Calculated Per Completed Question
$$\text{Total XP} = \text{round}\big(\text{Base XP} \times \text{Streak Multiplier} \times \text{Due Multiplier}\big)$$

1. **Base XP:**
   - **First-Attempt Clean Success:** `20 XP`
   - **Second-Attempt Recovery (after 1 mistake):** `10 XP`
   - **Failed (2 mistakes / `COMPLETED_WRONG`):** `0 XP` (multipliers do not apply)
2. **Correct Streak Multiplier** *(only applied on clean First-Attempt successes; recovering on attempt #2 resets your streak earlier so its streak multiplier is `1.0x`)*:
   - Streak `1`: **1.0x**
   - Streak `2–3`: **1.5x**
   - Streak `4–5`: **2.0x**
   - Streak `6–9`: **3.0x**
   - Streak `10+`: **6.0x**
3. **Due Review Bonus (`Due Multiplier`):**
   - If the card was **Due** (`isDue == true`) when loaded: **2.0x**
   - If not due yet: **1.0x**

**Worked XP Examples:**
- Clean first-attempt answer on a new/non-due card at streak `1`: `20 × 1.0 × 1.0 = 20 XP`
- Clean first-attempt answer on a **Due** card at a `10`-question streak: `20 × 6.0 × 2.0 = 240 XP`!
- Second-attempt recovery on a **Due** card: `10 × 1.0 × 2.0 = 20 XP`

### The Leveling System (Super-Quadratic Progression)
QuizForge uses a steep exponential-polynomial leveling curve so early levels feel rewarding while higher ranks require serious dedication:

$$\text{Cumulative XP Required for Level } L = \left\lfloor 350 \times (L - 1)^{2.35} + 150 \times (L - 1) \right\rfloor \quad (\text{Level } 1 = 0\text{ XP})$$

| Level | Total Cumulative XP Needed | XP Needed Just for This Level |
| :---: | :---: | :---: |
| **Level 1** | 0 XP | — |
| **Level 2** | 500 XP | +500 XP |
| **Level 3** | 2,084 XP | +1,584 XP |
| **Level 4** | 5,091 XP | +3,007 XP |
| **Level 5** | 9,697 XP | +4,606 XP |
| **Level 6** | 16,112 XP | +6,415 XP |
| **Level 7** | 24,504 XP | +8,392 XP |
| **Level 8** | 35,028 XP | +10,524 XP |
| **Level 9** | 47,817 XP | +12,789 XP |
| **Level 10** | 62,992 XP | +15,175 XP |

### Daily Streaks vs. Correct Streaks
- **Daily Streak:** Tracked by comparing `todayEpochDay` against `lastActiveEpochDay`:
  - Same day → streak stays the same (incremented only once per calendar day).
  - Yesterday (`todayEpochDay - 1`) → streak increments by `+1` and updates `longestDailyStreak` if beaten.
  - Missed 1+ days (or first ever day) → resets to `1`.
- **Correct Streak:** Increments by `+1` on every clean first-attempt question, updates `highestCorrectStreak`, and immediately resets to `0` on the very first wrong option tap.

### All 19 Unlockable Trophies
Every time a question outcome is recorded, `GamificationEngine.evaluateTrophies(...)` checks all 19 trophies against your updated stats and unlocks any newly reached milestones:

| Category | Stat Checked | Bronze | Silver | Gold | Platinum |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **Daily Streak** | `dailyStreak` | 7 days (*Week of Dedication*) | 30 days (*Monthly Master*) | 100 days (*Centurion Scholar*) | 365 days (*Legend of the Forge*) |
| **Correct Streak** | `highestCorrectStreak` | 10 (*Sharp Scalpel*) | 25 (*Clinical Precision*) | 50 (*Chief Diagnostician*) | 100 (*Infallible Clinician*) |
| **Player Level** | `currentLevel` | Lv 10 (*Resident Rank*) | Lv 25 (*Fellowship Attained*) | Lv 50 (*Consultant Authority*), Lv 100 (*Professor Emeritus*) | Lv 200 (*Grandmaster of Medicine*) |
| **Daily Questions** | `questionsCompleted` today | 25 (*Quick Rounds*) | 50 (*Active Call*), 100 (*Hospital Shift*) | 250 (*Board Exam Prep*), 500 (*Ironclad Stamina*) | 1,000 (*Medical Legend*) |

---

## 7. Deck, Folder, Card & Tag Organization Subsystem

QuizForge gives you flexible tools to structure, recolor, tag, and combine your study material:

### Decks & Folders
- **Creating & Editing:**
  - From the **Decks** tab (`My decks`), you can inspect any deck or edit its name and color.
  - From the **Folders** tab, the bottom-right gradient **Create Folder** button lets you name a new folder and pick its custom color.
  - Every color picker includes an interactive **HSV Color Wheel + Saturation/Brightness Picker** (`ColorWheelAndSaturationPicker`) as well as quick hex copy (`Copy Hex Color`).
- **Merging Decks (`mergeDecks`):** Combines a Source Deck into a Target Deck in 4 safe steps:
  1. Moves every card in the Source Deck into the Target Deck.
  2. Copies all deck-level tags onto the Target Deck.
  3. Transfers all parent folder memberships onto the Target Deck.
  4. Deletes the now-empty Source Deck.
- **Merging Folders (`mergeFolders`):** Transfers all decks and all folder-level tags from the Source Folder into the Target Folder, then deletes the empty Source Folder (cards and decks are preserved).
- **Deck Detail Card Tools:** Inside any deck, you can manually add cards (`+` FAB), edit any card, **move single or multiple selected cards** to another deck (`MoveCardsDialog`), or batch-delete selected cards.
- **Batch Multi-Select on Decks Tab:** Selecting one or more decks via their 3-dot menu (`Select`) reveals a bottom action bar with **Color** (recolor all selected decks at once), **Tag** (apply a tag to all selected decks at once), and **Clear**.

### Three-Level Tag Management & Inheritance
You can attach tags to **Folders**, **Decks**, and **Cards**:
- **On "My decks" and "Folders" screens:** Each item's 3-dot (`⋮`) menu includes **Tags** (label icon), which opens `ManageItemTagsDialog`. Inside, you can see currently assigned tags as removable chips (`✕`), type a new or existing tag name and tap **Add**, or tap suggested existing tags from across the app to attach them in one tap.
- **Tag Inheritance Hierarchy:** Tags cascade downward automatically:
  ```
  Folder Tags  ──(inherited by)──►  Decks inside that Folder  ──(inherited by)──►  All Cards in those Decks
  ```
  Specifically:
  - A **Deck's effective tags** = its direct deck tags + tags from all parent folders containing it.
  - A **Card's effective tags** = its direct card tags + its deck's tags + all parent folders' tags.

---

## 8. Search & Logical Tag Filtering Subsystem

The **Search** tab (`SearchScreen`) runs real-time filtering via `QuizForgeRepository.searchEntities(query, selectedTagIds, isAndMode)` whenever your search text, selected tag chips, or `OR / AND` mode changes:

1. **Keyword Matching (case-insensitive):**
   - Matches **Folders** whose name contains the search text.
   - Matches **Decks** whose name contains the search text.
   - Matches **Cards** where either the **question prompt** *or* **any answer option text** contains the search text.
2. **Tag Filtering Modes (using inherited effective tags):**
   - **`OR (Any)` mode (default):** Keeps items that have **at least one** of the selected tags.
   - **`AND (All)` mode:** Keeps only items that possess **every** selected tag (including tags inherited from a parent deck or folder!).
3. **Strict Result Ordering:**
   1. **Folders** section
   2. **Decks** section
   3. **Matching Questions** section (collapsible, **collapsed by default** so large card matches don't crowd out your folders and decks).

---

## 9. CSV Bulk Import & AI Conversion Pipeline

QuizForge includes a full **RFC-4180 compliant CSV importer** (`CsvImporter`) designed for importing dozens or hundreds of questions at once—even multiple files in one selection.

### How Importing Works
1. Tapping the dark `+` button (on Home or My decks) opens Android's multi-file picker (`OpenMultipleDocuments`). You can pick one or several `.csv` files at the same time.
2. **Automatic Deck Naming:** Each file automatically becomes a new deck named after its filename, with underscores `_` and hyphens `-` converted to spaces (e.g., `USMLE_Step1-Cardio.csv` → `"USMLE Step1 Cardio"`).
3. **Header Detection:** If cell 1 of row 1 is `"question"` (case-insensitive), row 1 is treated as the header and skipped.
4. **RFC-4180 Parsing:** Properly handles quoted fields containing commas, internal newlines, and escaped double quotes (`""`).

### Required 11-Column CSV Structure
`question,type,correct_answers,option_count,opt_1,opt_2,opt_3,opt_4,opt_5,opt_6,explanation`

- `question`: Question prompt or clinical vignette (cannot be blank).
- `type`: Must be `"single"` or `"multi"`.
- `correct_answers`: Comma-separated lowercase letters mapping to `a` (`opt_1`), `b` (`opt_2`), ..., up to `j` (`opt_10`). Single choice must have **exactly 1** letter; Multi choice must have **at least 2** letters.
- `option_count`: Integer between `2` and `10`.
- `opt_1` ... `opt_N`: Answer choice texts (none of the active `option_count` columns may be empty).
- `explanation` *(11th column, optional)*: Clinical explanation displayed after answering; older 10-column CSVs without it remain backwards-compatible.

### Validation & Summary Report
Invalid rows never crash an import—QuizForge validates each row individually, imports all valid questions into the new deck, skips malformed rows, and pops up a **CSV Import Summary** dialog listing per-file counts (*Rows processed*, *Imported cards*, *Skipped rows*, and exact row-by-row error messages).

### Built-in AI Master Prompt
Under **Settings → Upload Instructions**, you can view the column guide, copy a sample CSV, or tap **Copy Master Prompt** to copy a pre-engineered prompt for ChatGPT, Gemini, or Claude that turns raw lecture notes or PDFs into valid QuizForge CSV files.

---

## 10. Daily Study Reminders & Notification Subsystem

QuizForge schedules lightweight, streak-aware local reminders using Android's `AlarmManager` and `DailyReminderReceiver`—requiring zero background server push infrastructure.

### Daily Slots & Scheduling
Three daily reminder slots are registered whenever the app starts or the device finishes rebooting (`BOOT_COMPLETED` / `LOCKED_BOOT_COMPLETED`):
1. **Morning:** `10:00 AM`
2. **Afternoon:** `2:30 PM`
3. **Evening:** `7:30 PM`

*(If a time slot has already passed today when scheduled, it automatically targets tomorrow.)*

### Smart Suppression & Dynamic Messaging
When an alarm fires in `DailyReminderReceiver`:
1. It checks the database (`daily_stats` and `user_profile`) to see if you have already answered any question or finished a session today.
2. **If you already studied today:** It suppresses the notification, clears any active reminder in your notification drawer, and pushes all remaining slots for today to tomorrow (`cancelRemainingNotificationsForToday`).
3. **If you haven't studied yet today:**
   - **Active Streak (`dailyStreak > 0`):** Sends an encouraging streak-protection message (e.g., *"🔥 Keep your streak going! You're on a 5-day streak!"*).
   - **No Active Streak (`dailyStreak == 0`):** Sends a fresh-start encouragement message (e.g., *"⚡ Ready to forge knowledge?"*).
4. Tapping any notification opens `MainActivity`, and completing any study session automatically cancels remaining reminders for the rest of that day.

---

## 11. Audio Feedback, Haptics & Dynamic Theme System

### Sound & Haptic Feedback (`SoundEffects`)
- **Playback Pipeline:** Pre-loads `res/raw/correct_chime.wav` into a low-latency Android `SoundPool` configured with `USAGE_GAME` / `CONTENT_TYPE_SONIFICATION` (routing through Android's standard media stream `STREAM_MUSIC`). If `SoundPool` has not finished loading or isn't available, it falls back cleanly to Android's `MediaPlayer`.
- **When Sounds & Haptics Trigger:**
  - **Correct Answer Chime:** Plays whenever a question reaches `COMPLETED_CORRECT_FIRST_ATTEMPT` or `COMPLETED_CORRECTED_SECOND_ATTEMPT` (and when tapping **Test** in Settings). Volume equals `chimeVolume` (`0.0–1.0` slider in Settings) scaled proportionally by your device's hardware media volume.
  - **Haptic Pop:** Triggers a crisp tactile device click vibration (`VibrationEffect.EFFECT_CLICK` on Android Q+, or `30ms` fallback on older devices) when tapping a correct option during active recall.

### Dynamic Theme, Gradient & Typography Engine
- **Light & Dark Themes:** `QuizForgeTheme` switches between crisp high-contrast neutral Light Mode (`#F5F6F8` background, pure white `#FFFFFF` cards) and deep Slate-Plum Dark Mode (`#121018` background, `#1C1827` cards).
- **4 Signature Gradient Themes (`AppGradientTheme`):** Selectable in Settings and persisted in `AppSettings`. Changing it updates `LocalAppGradient` and `MaterialTheme.colorScheme.primary` simultaneously across:
  - The **QUIZ** wordmark, outlined **LEVEL** number, and **Primary / Create Folder / Add Card** buttons.
  - Progress bars, locked trophy gradient cards, Random Mode emblem, and the soft bottom navigation bar glow.
  - Themes available:
    1. **Original:** Pink → Purple (`#E91E63 → #8B3DFF`)
    2. **Wave:** Mint → Ocean Deep (`#5CDB95 → #05386B`)
    3. **Sunset:** Amber → Midnight Plum (`#CC5333 → #23074D`)
    4. **Steel:** Warm Sand → Slate Teal (`#CBCAA5 → #334D50`)
- **Custom Local Typography (`Type.kt`):** Uses bundled local fonts—`DelaGothicOne` for the **QUIZFORGE** brand logo, variable-weight `Antonio` for `LEVEL` badges and "last done" timestamps, `Anton` for celebratory reward banners, and `Roboto` across body UI text.

---

## 12. End-to-End Walkthrough: What Happens When You Tap One Answer

Imagine you are studying your **Cardiology High-Yield** deck, on Question 3 of 10—a **Due** multi-choice question—with a **4-question Correct Streak**, and you tap the final correct option:

1. **UI Touch & Haptic (`StudySessionScreen`):** Compose detects the tap, sees `option.isCorrect == true`, fires `SoundEffects.triggerHapticPop()`, and invokes `engine.onOptionSelected(option.id)`.
2. **Session Engine (`StudySessionEngine`):** Confirms all correct options on the card are now selected with `0` prior mistakes (`isFirstAttemptClean = true`). Calls `GamificationEngine.calculateXp(true, false, streak=4, isDue=true)`:
   - Base `20 XP` × `2.0x` (for streak `4`) × `2.0x` (for Due Review) = **`80 XP`**.
3. **Database & Progression Update (`QuizForgeRepository`):** Runs on `Dispatchers.IO`:
   - Increments `daily_stats.questionsCompleted` by `+1` and `xpEarned` by `+80`.
   - Checks/updates `dailyStreak`, increments `currentCorrectStreak` to `5`, adds `+80` to `totalXp`, and recalculates `currentLevel` via `GamificationEngine.getLevelInfo(...)`.
   - Evaluates all 19 `trophies` and unlocks any newly satisfied milestone.
4. **Per-Option Memory Scheduling (`FsrsEngine`):** Evaluates every option on that card as `GOOD` (both selected true positives and unselected true negatives), updates each option's `stability`, `difficulty`, `reps`, `lastReview`, and `dueDate`, and saves them to the `options` table.
5. **State Emission & Feedback (`StudySessionScreen`):** `StudySessionEngine` updates `_currentQuestionState` to `COMPLETED_CORRECT_FIRST_ATTEMPT` with `awardedXp = 80`. The UI highlights all correct choices green, reveals the **+80 XP Earned!** badge and **Explanation** card, displays **Next Question**, and a `LaunchedEffect` plays `SoundEffects.playCorrectChime()`.
6. **Live Screen Sync (`MainViewModel`):** Because Room `Flow`s power `userProfile`, `todayStat`, and `deckProgressMap`, your Home XP bar, Profile accuracy, Trophy counts, and Deck due percentages have already updated automatically by the time you finish the round.
