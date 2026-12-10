package com.nawawikids.app.data

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.nawawikids.app.R
import com.nawawikids.app.model.AvatarChoice
import com.nawawikids.app.model.BookProgressState
import com.nawawikids.app.model.Exercise
import com.nawawikids.app.model.FontSizeOption
import com.nawawikids.app.model.HadithDataset
import com.nawawikids.app.model.HadithProgressRecord
import com.nawawikids.app.model.SunnahBook
import com.nawawikids.app.model.SunnahBookIds
import com.nawawikids.app.model.UserProgress
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.LocalDate
import java.time.temporal.ChronoUnit

private val Context.nawawiDataStore: DataStore<Preferences> by preferencesDataStore(name = "nawawi_kids_progress")

/**
 * Multi-book persistent repository for the unified Prophetic Sunnah for Kids curriculum:
 * Book 1: معجم الصغار (28 Hadiths) — default starting book
 * Book 2: الأربعون النووية (42 Hadiths) — preserves 100% of existing progress keys
 * Books 3-5: عمدة الأحكام، رياض الصالحين، جوامع الأخبار (ordered per sunnahnabawiyyah site)
 */
class SunnahRepository(private val context: Context) {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        encodeDefaults = true
    }

    private val cachedDatasets = mutableMapOf<String, HadithDataset>()
    private var cachedMojamIntroQuiz: List<Exercise>? = null

    val sunnahBooks: List<SunnahBook> = listOf(
        SunnahBook(
            id = SunnahBookIds.MOJAM_SIGHAR,
            title = "معجم الصغار",
            author = "الشيخ أحمد الجوهري عبد الجواد",
            subtitle = "٢٨ حديثاً نبوياً قصيراً مرتباً على حروف الهجاء (أ → ي) مع صور و١٦٧ سؤالاً وتسميع صوتي",
            hadithCount = 28,
            levelCount = 30,
            assetDataPath = "data/mojam_hadiths.json",
            isAvailable = true,
            badgeLabel = "الكتاب الأول • مفتوح الآن",
            accentColor = Color(0xFFFF476F),
            accentDark = Color(0xFFD81B4A),
            bgTint = Color(0xFFFFEBF0),
            coverRes = R.drawable.img_book_mojam_1796881614846
        ),
        SunnahBook(
            id = SunnahBookIds.NAWAWI_40,
            title = "الأربعون النووية",
            author = "الإمام يحيى بن شرف النووي",
            subtitle = "٤٢ حديثاً جامعاً لأصول الدين والأخلاق — يُفتح تلقائياً بعد إتمام معجم الصغار",
            hadithCount = 42,
            levelCount = 44,
            assetDataPath = "data/hadiths.json",
            isAvailable = true,
            badgeLabel = "الكتاب الثاني • بعد معجم الصغار",
            accentColor = Color(0xFF00BFA5),
            accentDark = Color(0xFF00796B),
            bgTint = Color(0xFFE5FBF7),
            coverRes = R.drawable.img_book_nawawi_1796881613011
        ),
        SunnahBook(
            id = SunnahBookIds.UMDAH_AHKAM,
            title = "عمدة الأحكام",
            author = "الإمام عبد الغني المقدسي",
            subtitle = "أحاديث الأحكام المختارة من صحيحي البخاري ومسلم بأسلوب ميسّر للصغار",
            hadithCount = 65,
            levelCount = 65,
            assetDataPath = null,
            isAvailable = false,
            badgeLabel = "الكتاب الثالث • قريباً",
            accentColor = Color(0xFFFF9800),
            accentDark = Color(0xFFD96B00),
            bgTint = Color(0xFFFFF4DC),
            coverRes = R.drawable.img_book_umdah_1796881616259
        ),
        SunnahBook(
            id = SunnahBookIds.RIYAD_SALIHIN,
            title = "رياض الصالحين",
            author = "الإمام يحيى بن شرف النووي",
            subtitle = "بستان الآداب والأخلاق والتربية النبوية للناشئة",
            hadithCount = 50,
            levelCount = 50,
            assetDataPath = null,
            isAvailable = false,
            badgeLabel = "الكتاب الرابع • قريباً",
            accentColor = Color(0xFF0099FF),
            accentDark = Color(0xFF0066B8),
            bgTint = Color(0xFFE3F4FF),
            coverRes = R.drawable.img_book_riyad_1796881616736
        ),
        SunnahBook(
            id = SunnahBookIds.JAWAMI_AKHBAR,
            title = "جوامع الأخبار",
            author = "الشيخ عبد الرحمن بن ناصر السعدي",
            subtitle = "٩٩ حديثاً من جوامع الكلم النبوي الشريف مرتبة ومشروحة للصغار",
            hadithCount = 99,
            levelCount = 101,
            assetDataPath = null,
            isAvailable = false,
            badgeLabel = "الكتاب الخامس • قريباً",
            accentColor = Color(0xFF8B5CF6),
            accentDark = Color(0xFF6D28D9),
            bgTint = Color(0xFFF3EDFF),
            coverRes = R.drawable.img_book_jawami_1796881618233
        )
    )

    suspend fun loadBookDataset(bookId: String = SunnahBookIds.MOJAM_SIGHAR): HadithDataset =
        withContext(Dispatchers.IO) {
            cachedDatasets[bookId]?.let { return@withContext it }
            val book = sunnahBooks.firstOrNull { it.id == bookId && it.assetDataPath != null }
                ?: sunnahBooks.first()
            val raw = context.assets.open(book.assetDataPath!!).bufferedReader(Charsets.UTF_8).use { it.readText() }
            val parsed = json.decodeFromString<HadithDataset>(raw)
            cachedDatasets[book.id] = parsed
            parsed
        }

    suspend fun loadMojamIntroQuiz(): List<Exercise> = withContext(Dispatchers.IO) {
        cachedMojamIntroQuiz?.let { return@withContext it }
        val parsed = try {
            val raw = context.assets.open("data/mojam_intro_quiz.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
            json.decodeFromString<List<Exercise>>(raw)
        } catch (_: Exception) {
            emptyList()
        }
        cachedMojamIntroQuiz = parsed
        parsed
    }

    private object Keys {
        val ACTIVE_BOOK_ID = stringPreferencesKey("active_book_id")

        // Existing Al-Arbaoon Al-Nawawiyyah keys (preserved 100% for backwards compatibility)
        val COMPLETED_IDS = stringSetPreferencesKey("completed_ids")
        val RECITED_IDS = stringSetPreferencesKey("recited_ids")
        val PUZZLE_IDS = stringSetPreferencesKey("puzzle_solved_ids")
        val VOCAB_IDS = stringSetPreferencesKey("vocab_solved_ids")
        val HADITH_RECORDS_JSON = stringPreferencesKey("hadith_records_json")
        val UNLOCKED_UP_TO = intPreferencesKey("unlocked_up_to")
        val CURRENT_ID = intPreferencesKey("current_id")

        // Mojam Al-Sighar dedicated keys
        val MOJAM_COMPLETED_IDS = stringSetPreferencesKey("mojam_completed_ids")
        val MOJAM_RECITED_IDS = stringSetPreferencesKey("mojam_recited_ids")
        val MOJAM_PUZZLE_IDS = stringSetPreferencesKey("mojam_puzzle_solved_ids")
        val MOJAM_VOCAB_IDS = stringSetPreferencesKey("mojam_vocab_solved_ids")
        val MOJAM_RECORDS_JSON = stringPreferencesKey("mojam_hadith_records_json")
        val MOJAM_UNLOCKED_UP_TO = intPreferencesKey("mojam_unlocked_up_to")
        val MOJAM_CURRENT_ID = intPreferencesKey("mojam_current_id")

        // Million Hasanah Quiz Arena & Daily Plan
        val HASANAT_POINTS = intPreferencesKey("hasanat_points")
        val COMPLETED_QUIZ_LEVELS = stringSetPreferencesKey("completed_quiz_levels")
        val DAILY_PLAN_DATE = stringPreferencesKey("daily_plan_date")
        val DAILY_PLAN_STEPS = stringSetPreferencesKey("daily_plan_steps")
        val DAILY_DEEDS_STEPS = stringSetPreferencesKey("daily_deeds_steps")
        val DAILY_QUESTION_DATE = stringPreferencesKey("daily_question_date")

        // Profile & Settings
        val TEACHER_MODE = booleanPreferencesKey("teacher_mode")
        val SFX_MUTED = booleanPreferencesKey("sfx_muted")
        val FONT_SIZE = stringPreferencesKey("font_size")
        val STUDENT_NAME = stringPreferencesKey("student_name")
        val STUDENT_AGE = intPreferencesKey("student_age")
        val AVATAR_CHOICE = stringPreferencesKey("avatar_choice")
        val STREAK_DAYS = intPreferencesKey("streak_days")
        val LAST_ACTIVE_DATE = stringPreferencesKey("last_active_date")
        val TOTAL_XP = intPreferencesKey("total_xp")
        val HAS_SEEN_ONBOARDING = booleanPreferencesKey("has_seen_onboarding")
        val DAILY_REMINDER_ENABLED = booleanPreferencesKey("daily_reminder_enabled")
        val REMINDER_HOUR = intPreferencesKey("reminder_hour")
        val REMINDER_MINUTE = intPreferencesKey("reminder_minute")
        val DARK_MODE = booleanPreferencesKey("dark_mode")
    }

    val progressFlow: Flow<UserProgress> = context.nawawiDataStore.data.map { prefs ->
        val todayStr = LocalDate.now().toString()
        val activeBook = prefs[Keys.ACTIVE_BOOK_ID] ?: SunnahBookIds.MOJAM_SIGHAR

        val nawawiState = BookProgressState(
            completedIds = prefs[Keys.COMPLETED_IDS]?.mapNotNull { it.toIntOrNull() }?.toSet() ?: emptySet(),
            recitedIds = prefs[Keys.RECITED_IDS]?.mapNotNull { it.toIntOrNull() }?.toSet() ?: emptySet(),
            puzzleSolvedIds = prefs[Keys.PUZZLE_IDS]?.mapNotNull { it.toIntOrNull() }?.toSet() ?: emptySet(),
            vocabSolvedIds = prefs[Keys.VOCAB_IDS]?.mapNotNull { it.toIntOrNull() }?.toSet() ?: emptySet(),
            hadithRecords = decodeRecords(prefs[Keys.HADITH_RECORDS_JSON]),
            unlockedUpTo = (prefs[Keys.UNLOCKED_UP_TO] ?: 1).coerceIn(1, 42),
            currentId = (prefs[Keys.CURRENT_ID] ?: 1).coerceIn(1, 42)
        )

        val mojamState = BookProgressState(
            completedIds = prefs[Keys.MOJAM_COMPLETED_IDS]?.mapNotNull { it.toIntOrNull() }?.toSet() ?: emptySet(),
            recitedIds = prefs[Keys.MOJAM_RECITED_IDS]?.mapNotNull { it.toIntOrNull() }?.toSet() ?: emptySet(),
            puzzleSolvedIds = prefs[Keys.MOJAM_PUZZLE_IDS]?.mapNotNull { it.toIntOrNull() }?.toSet() ?: emptySet(),
            vocabSolvedIds = prefs[Keys.MOJAM_VOCAB_IDS]?.mapNotNull { it.toIntOrNull() }?.toSet() ?: emptySet(),
            hadithRecords = decodeRecords(prefs[Keys.MOJAM_RECORDS_JSON]),
            unlockedUpTo = (prefs[Keys.MOJAM_UNLOCKED_UP_TO] ?: 1).coerceIn(1, 28),
            currentId = (prefs[Keys.MOJAM_CURRENT_ID] ?: 1).coerceIn(1, 28)
        )

        val sameDay = (prefs[Keys.DAILY_PLAN_DATE] ?: "") == todayStr
        val planSteps = if (sameDay) {
            prefs[Keys.DAILY_PLAN_STEPS]?.mapNotNull { it.toIntOrNull() }?.toSet() ?: emptySet()
        } else {
            emptySet()
        }
        val deedsSteps = if (sameDay) {
            prefs[Keys.DAILY_DEEDS_STEPS]?.mapNotNull { it.toIntOrNull() }?.toSet() ?: emptySet()
        } else {
            emptySet()
        }

        UserProgress(
            activeBookId = activeBook,
            mojamProgress = mojamState,
            nawawiProgress = nawawiState,
            teacherMode = prefs[Keys.TEACHER_MODE] ?: false,
            sfxMuted = prefs[Keys.SFX_MUTED] ?: false,
            fontSize = FontSizeOption.fromKey(prefs[Keys.FONT_SIZE]),
            studentName = prefs[Keys.STUDENT_NAME] ?: "",
            studentAge = prefs[Keys.STUDENT_AGE]?.takeIf { it in 1..120 },
            avatarChoice = AvatarChoice.fromKey(prefs[Keys.AVATAR_CHOICE]),
            streakDays = (prefs[Keys.STREAK_DAYS] ?: 1).coerceAtLeast(1),
            lastActiveDate = prefs[Keys.LAST_ACTIVE_DATE] ?: "",
            totalXp = (prefs[Keys.TOTAL_XP] ?: 0).coerceAtLeast(0),
            hasanatPoints = (prefs[Keys.HASANAT_POINTS] ?: 0).coerceAtLeast(0),
            completedQuizLevels = prefs[Keys.COMPLETED_QUIZ_LEVELS] ?: emptySet(),
            dailyPlanCheckedSteps = planSteps,
            dailyDeedsChecked = deedsSteps,
            dailyQuestionAnsweredDate = prefs[Keys.DAILY_QUESTION_DATE] ?: "",
            hasSeenOnboarding = prefs[Keys.HAS_SEEN_ONBOARDING] ?: false,
            dailyReminderEnabled = prefs[Keys.DAILY_REMINDER_ENABLED] ?: true,
            reminderHour = (prefs[Keys.REMINDER_HOUR] ?: 16).coerceIn(0, 23),
            reminderMinute = (prefs[Keys.REMINDER_MINUTE] ?: 0).coerceIn(0, 59),
            darkMode = prefs[Keys.DARK_MODE] ?: false
        )
    }

    suspend fun setActiveBook(bookId: String) {
        val valid = if (bookId == SunnahBookIds.NAWAWI_40) SunnahBookIds.NAWAWI_40 else SunnahBookIds.MOJAM_SIGHAR
        context.nawawiDataStore.edit { it[Keys.ACTIVE_BOOK_ID] = valid }
    }

    suspend fun touchDailyActivity() {
        val today = LocalDate.now()
        val todayStr = today.toString()
        context.nawawiDataStore.edit { prefs ->
            val lastStr = prefs[Keys.LAST_ACTIVE_DATE] ?: ""
            if (lastStr == todayStr) return@edit
            val currentStreak = (prefs[Keys.STREAK_DAYS] ?: 0).coerceAtLeast(0)
            val nextStreak = if (lastStr.isNotBlank()) {
                try {
                    val lastDate = LocalDate.parse(lastStr)
                    val diff = ChronoUnit.DAYS.between(lastDate, today)
                    when {
                        diff == 1L -> currentStreak + 1
                        diff <= 0L -> currentStreak.coerceAtLeast(1)
                        else -> 1
                    }
                } catch (_: Exception) {
                    1
                }
            } else {
                1
            }
            prefs[Keys.STREAK_DAYS] = nextStreak
            prefs[Keys.LAST_ACTIVE_DATE] = todayStr
        }
    }

    suspend fun saveStudentProfile(name: String, age: Int?, avatar: AvatarChoice) {
        context.nawawiDataStore.edit { prefs ->
            prefs[Keys.STUDENT_NAME] = name.trim().take(40)
            if (age != null && age in 1..120) {
                prefs[Keys.STUDENT_AGE] = age
            } else {
                prefs.remove(Keys.STUDENT_AGE)
            }
            prefs[Keys.AVATAR_CHOICE] = avatar.key
        }
    }

    suspend fun completeOnboarding(name: String, age: Int?, avatar: AvatarChoice) {
        context.nawawiDataStore.edit { prefs ->
            val cleanName = name.trim().take(40)
            if (cleanName.isNotEmpty()) {
                prefs[Keys.STUDENT_NAME] = cleanName
            }
            if (age != null && age in 1..120) {
                prefs[Keys.STUDENT_AGE] = age
            }
            prefs[Keys.AVATAR_CHOICE] = avatar.key
            prefs[Keys.HAS_SEEN_ONBOARDING] = true
        }
    }

    suspend fun markOnboardingSeen() {
        context.nawawiDataStore.edit { prefs ->
            prefs[Keys.HAS_SEEN_ONBOARDING] = true
        }
    }

    suspend fun saveStudentName(name: String) {
        context.nawawiDataStore.edit { it[Keys.STUDENT_NAME] = name.take(40) }
    }

    suspend fun setCurrentHadith(bookId: String, id: Int) {
        val maxId = if (bookId == SunnahBookIds.NAWAWI_40) 42 else 28
        val key = if (bookId == SunnahBookIds.NAWAWI_40) Keys.CURRENT_ID else Keys.MOJAM_CURRENT_ID
        context.nawawiDataStore.edit { it[key] = id.coerceIn(1, maxId) }
    }

    suspend fun setTeacherMode(enabled: Boolean) {
        context.nawawiDataStore.edit { it[Keys.TEACHER_MODE] = enabled }
    }

    suspend fun setSfxMuted(muted: Boolean) {
        context.nawawiDataStore.edit { it[Keys.SFX_MUTED] = muted }
    }

    suspend fun setFontSize(option: FontSizeOption) {
        context.nawawiDataStore.edit { it[Keys.FONT_SIZE] = option.key }
    }

    suspend fun setDailyReminder(enabled: Boolean, hour: Int, minute: Int) {
        context.nawawiDataStore.edit { prefs ->
            prefs[Keys.DAILY_REMINDER_ENABLED] = enabled
            prefs[Keys.REMINDER_HOUR] = hour.coerceIn(0, 23)
            prefs[Keys.REMINDER_MINUTE] = minute.coerceIn(0, 59)
        }
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.nawawiDataStore.edit { it[Keys.DARK_MODE] = enabled }
    }

    // ---- Million Hasanah Quiz Arena & Daily Practice Plan ----

    suspend fun recordQuizArenaReward(levelKey: String?, hasanatEarned: Int, markDailyQuestion: Boolean = false) {
        touchDailyActivity()
        context.nawawiDataStore.edit { prefs ->
            if (hasanatEarned > 0) {
                prefs[Keys.HASANAT_POINTS] = (prefs[Keys.HASANAT_POINTS] ?: 0) + hasanatEarned
                prefs[Keys.TOTAL_XP] = (prefs[Keys.TOTAL_XP] ?: 0) + (hasanatEarned / 100).coerceAtLeast(15)
            }
            if (!levelKey.isNullOrBlank()) {
                val cur = prefs[Keys.COMPLETED_QUIZ_LEVELS] ?: emptySet()
                prefs[Keys.COMPLETED_QUIZ_LEVELS] = cur + levelKey
            }
            if (markDailyQuestion) {
                prefs[Keys.DAILY_QUESTION_DATE] = LocalDate.now().toString()
            }
        }
    }

    suspend fun toggleDailyPlanStep(stepIndex: Int) {
        touchDailyActivity()
        val todayStr = LocalDate.now().toString()
        context.nawawiDataStore.edit { prefs ->
            val curSteps = if (prefs[Keys.DAILY_PLAN_DATE] == todayStr) {
                prefs[Keys.DAILY_PLAN_STEPS] ?: emptySet()
            } else {
                prefs[Keys.DAILY_DEEDS_STEPS] = emptySet()
                emptySet()
            }
            prefs[Keys.DAILY_PLAN_DATE] = todayStr
            val keyStr = stepIndex.toString()
            if (curSteps.contains(keyStr)) {
                prefs[Keys.DAILY_PLAN_STEPS] = curSteps - keyStr
            } else {
                prefs[Keys.DAILY_PLAN_STEPS] = curSteps + keyStr
                prefs[Keys.TOTAL_XP] = (prefs[Keys.TOTAL_XP] ?: 0) + 15
                prefs[Keys.HASANAT_POINTS] = (prefs[Keys.HASANAT_POINTS] ?: 0) + 250
            }
        }
    }

    suspend fun toggleDailyDeed(deedIndex: Int) {
        touchDailyActivity()
        val todayStr = LocalDate.now().toString()
        context.nawawiDataStore.edit { prefs ->
            val curDeeds = if (prefs[Keys.DAILY_PLAN_DATE] == todayStr) {
                prefs[Keys.DAILY_DEEDS_STEPS] ?: emptySet()
            } else {
                prefs[Keys.DAILY_PLAN_STEPS] = emptySet()
                emptySet()
            }
            prefs[Keys.DAILY_PLAN_DATE] = todayStr
            val keyStr = deedIndex.toString()
            if (curDeeds.contains(keyStr)) {
                prefs[Keys.DAILY_DEEDS_STEPS] = curDeeds - keyStr
            } else {
                prefs[Keys.DAILY_DEEDS_STEPS] = curDeeds + keyStr
                prefs[Keys.TOTAL_XP] = (prefs[Keys.TOTAL_XP] ?: 0) + 20
                prefs[Keys.HASANAT_POINTS] = (prefs[Keys.HASANAT_POINTS] ?: 0) + 500
            }
        }
    }

    // ---- Per-Book Hadith Progress ----

    suspend fun markStepVisited(bookId: String, hadithId: Int, listened: Boolean = false, learned: Boolean = false) {
        updateHadithRecord(bookId, hadithId) { rec ->
            var xpGain = 0
            val nextListened = rec.listened || listened
            val nextLearned = rec.learned || learned
            if (!rec.listened && nextListened) xpGain += 10
            if (!rec.learned && nextLearned) xpGain += 10
            rec.copy(listened = nextListened, learned = nextLearned) to xpGain
        }
    }

    suspend fun markHadithCompleted(bookId: String, hadithId: Int, totalHadiths: Int) {
        touchDailyActivity()
        val isNawawi = bookId == SunnahBookIds.NAWAWI_40
        val completedKey = if (isNawawi) Keys.COMPLETED_IDS else Keys.MOJAM_COMPLETED_IDS
        val unlockedKey = if (isNawawi) Keys.UNLOCKED_UP_TO else Keys.MOJAM_UNLOCKED_UP_TO
        val recordsKey = if (isNawawi) Keys.HADITH_RECORDS_JSON else Keys.MOJAM_RECORDS_JSON

        context.nawawiDataStore.edit { prefs ->
            val currentCompleted = prefs[completedKey] ?: emptySet()
            val isNew = !currentCompleted.contains(hadithId.toString())
            prefs[completedKey] = currentCompleted + hadithId.toString()
            val curUnlocked = prefs[unlockedKey] ?: 1
            val nextUnlock = (hadithId + 1).coerceAtMost(totalHadiths)
            if (nextUnlock > curUnlocked) {
                prefs[unlockedKey] = nextUnlock
            }

            val map = decodeRecords(prefs[recordsKey]).toMutableMap()
            val existing = map[hadithId] ?: HadithProgressRecord()
            map[hadithId] = existing.copy(quizCompleted = true)
            prefs[recordsKey] = json.encodeToString(map)
            if (isNew) {
                prefs[Keys.TOTAL_XP] = (prefs[Keys.TOTAL_XP] ?: 0) + 50
                prefs[Keys.HASANAT_POINTS] = (prefs[Keys.HASANAT_POINTS] ?: 0) + 1000
            }
        }
    }

    suspend fun markRecitationMastered(bookId: String, hadithId: Int, accuracyPercent: Int) {
        touchDailyActivity()
        val isNawawi = bookId == SunnahBookIds.NAWAWI_40
        val recitedKey = if (isNawawi) Keys.RECITED_IDS else Keys.MOJAM_RECITED_IDS
        val recordsKey = if (isNawawi) Keys.HADITH_RECORDS_JSON else Keys.MOJAM_RECORDS_JSON

        context.nawawiDataStore.edit { prefs ->
            val cur = prefs[recitedKey] ?: emptySet()
            val isNew = !cur.contains(hadithId.toString())
            prefs[recitedKey] = cur + hadithId.toString()

            val map = decodeRecords(prefs[recordsKey]).toMutableMap()
            val existing = map[hadithId] ?: HadithProgressRecord()
            map[hadithId] = existing.copy(
                memorized = true,
                bestRecitationAccuracy = maxOf(existing.bestRecitationAccuracy, accuracyPercent.coerceIn(0, 100))
            )
            prefs[recordsKey] = json.encodeToString(map)
            if (isNew) {
                prefs[Keys.TOTAL_XP] = (prefs[Keys.TOTAL_XP] ?: 0) + 40
                prefs[Keys.HASANAT_POINTS] = (prefs[Keys.HASANAT_POINTS] ?: 0) + 1500
            }
        }
    }

    suspend fun markPuzzleSolved(bookId: String, hadithId: Int) {
        touchDailyActivity()
        val isNawawi = bookId == SunnahBookIds.NAWAWI_40
        val puzzleKey = if (isNawawi) Keys.PUZZLE_IDS else Keys.MOJAM_PUZZLE_IDS
        val recordsKey = if (isNawawi) Keys.HADITH_RECORDS_JSON else Keys.MOJAM_RECORDS_JSON

        context.nawawiDataStore.edit { prefs ->
            val cur = prefs[puzzleKey] ?: emptySet()
            val isNew = !cur.contains(hadithId.toString())
            prefs[puzzleKey] = cur + hadithId.toString()

            val map = decodeRecords(prefs[recordsKey]).toMutableMap()
            val existing = map[hadithId] ?: HadithProgressRecord()
            map[hadithId] = existing.copy(puzzleCompleted = true)
            prefs[recordsKey] = json.encodeToString(map)
            if (isNew) {
                prefs[Keys.TOTAL_XP] = (prefs[Keys.TOTAL_XP] ?: 0) + 25
            }
        }
    }

    suspend fun markVocabSolved(bookId: String, hadithId: Int) {
        touchDailyActivity()
        val isNawawi = bookId == SunnahBookIds.NAWAWI_40
        val vocabKey = if (isNawawi) Keys.VOCAB_IDS else Keys.MOJAM_VOCAB_IDS
        val recordsKey = if (isNawawi) Keys.HADITH_RECORDS_JSON else Keys.MOJAM_RECORDS_JSON

        context.nawawiDataStore.edit { prefs ->
            val cur = prefs[vocabKey] ?: emptySet()
            val isNew = !cur.contains(hadithId.toString())
            prefs[vocabKey] = cur + hadithId.toString()

            val map = decodeRecords(prefs[recordsKey]).toMutableMap()
            val existing = map[hadithId] ?: HadithProgressRecord()
            map[hadithId] = existing.copy(vocabCompleted = true)
            prefs[recordsKey] = json.encodeToString(map)
            if (isNew) {
                prefs[Keys.TOTAL_XP] = (prefs[Keys.TOTAL_XP] ?: 0) + 25
            }
        }
    }

    private suspend fun updateHadithRecord(
        bookId: String,
        hadithId: Int,
        transform: (HadithProgressRecord) -> Pair<HadithProgressRecord, Int>
    ) {
        val recordsKey = if (bookId == SunnahBookIds.NAWAWI_40) Keys.HADITH_RECORDS_JSON else Keys.MOJAM_RECORDS_JSON
        context.nawawiDataStore.edit { prefs ->
            val map = decodeRecords(prefs[recordsKey]).toMutableMap()
            val existing = map[hadithId] ?: HadithProgressRecord()
            val (updated, xpGain) = transform(existing)
            if (updated != existing) {
                map[hadithId] = updated
                prefs[recordsKey] = json.encodeToString(map)
            }
            if (xpGain > 0) {
                prefs[Keys.TOTAL_XP] = (prefs[Keys.TOTAL_XP] ?: 0) + xpGain
            }
        }
    }

    private fun decodeRecords(raw: String?): Map<Int, HadithProgressRecord> {
        if (raw.isNullOrBlank()) return emptyMap()
        return try {
            json.decodeFromString(raw)
        } catch (_: Exception) {
            emptyMap()
        }
    }

    suspend fun resetProgress() {
        context.nawawiDataStore.edit { prefs ->
            val keepName = prefs[Keys.STUDENT_NAME] ?: ""
            val keepAge = prefs[Keys.STUDENT_AGE]
            val keepAvatar = prefs[Keys.AVATAR_CHOICE] ?: AvatarChoice.BOY_OMAR.key
            val keepSfx = prefs[Keys.SFX_MUTED] ?: false
            val keepFont = prefs[Keys.FONT_SIZE] ?: FontSizeOption.MEDIUM.key
            val keepOnboarding = prefs[Keys.HAS_SEEN_ONBOARDING] ?: true
            val keepReminderEnabled = prefs[Keys.DAILY_REMINDER_ENABLED] ?: true
            val keepReminderHour = prefs[Keys.REMINDER_HOUR] ?: 16
            val keepReminderMinute = prefs[Keys.REMINDER_MINUTE] ?: 0
            val keepDarkMode = prefs[Keys.DARK_MODE] ?: false
            val keepBook = prefs[Keys.ACTIVE_BOOK_ID] ?: SunnahBookIds.MOJAM_SIGHAR
            prefs.clear()
            prefs[Keys.ACTIVE_BOOK_ID] = keepBook
            prefs[Keys.STUDENT_NAME] = keepName
            if (keepAge != null && keepAge in 1..120) {
                prefs[Keys.STUDENT_AGE] = keepAge
            }
            prefs[Keys.AVATAR_CHOICE] = keepAvatar
            prefs[Keys.SFX_MUTED] = keepSfx
            prefs[Keys.FONT_SIZE] = keepFont
            prefs[Keys.HAS_SEEN_ONBOARDING] = keepOnboarding
            prefs[Keys.DAILY_REMINDER_ENABLED] = keepReminderEnabled
            prefs[Keys.REMINDER_HOUR] = keepReminderHour
            prefs[Keys.REMINDER_MINUTE] = keepReminderMinute
            prefs[Keys.DARK_MODE] = keepDarkMode
            prefs[Keys.UNLOCKED_UP_TO] = 1
            prefs[Keys.CURRENT_ID] = 1
            prefs[Keys.MOJAM_UNLOCKED_UP_TO] = 1
            prefs[Keys.MOJAM_CURRENT_ID] = 1
            prefs[Keys.STREAK_DAYS] = 1
            prefs[Keys.TOTAL_XP] = 0
            prefs[Keys.HASANAT_POINTS] = 0
        }
    }
}
