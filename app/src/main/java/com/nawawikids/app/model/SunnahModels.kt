package com.nawawikids.app.model

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import com.nawawikids.app.ui.theme.StorybookColors
import com.nawawikids.app.util.ArabicUtils
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

object SunnahBookIds {
    const val MOJAM_SIGHAR = "mojam_sighar"
    const val NAWAWI_40 = "nawawi_40"
    const val UMDAH_AHKAM = "umdah_ahkam"
    const val RIYAD_SALIHIN = "riyad_salihin"
    const val JAWAMI_AKHBAR = "jawami_akhbar"
}

enum class AppMainTab(val label: String) {
    STUDY("ادرس"),
    QUIZ_ARENA("المسابقات"),
    PRACTICE("طبّق"),
    COLORING("التلوين"),
    STORIES("الاستماع")
}

@Serializable
data class HadithDataset(
    val meta: DatasetMeta,
    val hadiths: List<Hadith>
)

@Serializable
data class DatasetMeta(
    val title: String,
    val subtitle: String,
    val total: Int,
    val stages: List<StageInfo>
)

@Serializable
data class StageInfo(
    val id: Int,
    val title: String,
    val range: String,
    val color: String
)

@Serializable
data class Hadith(
    val id: Int,
    @SerialName("number_ar") val numberAr: String,
    val header: String,
    val title: String,
    val stage: Int,
    val poster: String? = null,
    val audio: String,
    val duration: Double,
    @SerialName("hdr_time") val hdrTime: List<Double> = emptyList(),
    val paragraphs: List<String> = emptyList(),
    val words: List<WordTiming> = emptyList(),
    @SerialName("author_note") val authorNote: List<WordTiming> = emptyList(),
    val ghareeb: List<GhareebWord> = emptyList(),
    val meaning: String = "",
    val lessons: List<String> = emptyList(),
    val source: String = "",
    val exercises: List<Exercise> = emptyList()
) {
    val authorNoteText: String
        get() = authorNote
            .groupBy { it.p }
            .toSortedMap()
            .values
            .joinToString("\n") { para -> para.joinToString(" ") { it.t } }
}

@Serializable
data class WordTiming(
    val t: String,
    val p: Int,
    val s: Double,
    val e: Double
)

@Serializable
data class GhareebWord(
    val w: String,
    val m: String
)

@Serializable
data class Exercise(
    val type: String = "mcq",
    val badge: String,
    val q: String,
    val options: List<String>,
    val correct: Int,
    val feedback: String
)

data class SunnahBook(
    val id: String,
    val title: String,
    val author: String,
    val subtitle: String,
    val hadithCount: Int,
    val levelCount: Int,
    val assetDataPath: String?,
    val isAvailable: Boolean,
    val badgeLabel: String,
    val accentColor: Color,
    val accentDark: Color,
    val bgTint: Color,
    @DrawableRes val coverRes: Int
)

data class ChapterVisual(
    val id: Int,
    val ord: String,
    val name: String,
    val shortRange: String,
    val story: String,
    val sceneAsset: String,
    val guideAsset: String,
    val main: Color,
    val dark: Color,
    val light: Color,
    val ink: Color,
    val bg: Color,
    val border: Color
)

enum class AvatarChoice(val key: String, val displayName: String, val assetPath: String) {
    BOY_OMAR("boy", "عمر", "img/boy_guide.png"),
    GIRL_MARYAM("girl", "مريم", "img/girl_guide.png");

    companion object {
        fun fromKey(key: String?): AvatarChoice =
            entries.firstOrNull { it.key == key } ?: BOY_OMAR
    }
}

enum class StationTab {
    LISTEN,
    LEARN,
    MEMORIZE,
    QUIZ
}

enum class FontSizeOption(val key: String, val label: String, val spSize: Float) {
    SMALL("sm", "صغير", 20f),
    MEDIUM("md", "متوسط", 24f),
    LARGE("lg", "كبير", 29f);

    companion object {
        fun fromKey(key: String?): FontSizeOption =
            entries.firstOrNull { it.key == key } ?: MEDIUM
    }
}

enum class MemorizeMode {
    LIVE_VOICE,
    PROGRESSIVE_HIDE
}

enum class QuizMode {
    HERO_QUIZ,
    TRUE_FALSE,
    FILL_BLANK,
    WORD_PUZZLE,
    VOCAB_MATCH
}

enum class MapFilter(val label: String) {
    ALL("الكل"),
    IN_PROGRESS("مفتوحة"),
    COMPLETED("مكتملة"),
    NEEDS_RECITATION("تحتاج تسميع")
}

@Serializable
data class HadithProgressRecord(
    val listened: Boolean = false,
    val learned: Boolean = false,
    val memorized: Boolean = false,
    val bestRecitationAccuracy: Int = 0,
    val quizCompleted: Boolean = false,
    val puzzleCompleted: Boolean = false,
    val vocabCompleted: Boolean = false
) {
    val completedStepsCount: Int
        get() = (if (listened) 1 else 0) +
            (if (learned) 1 else 0) +
            (if (memorized) 1 else 0) +
            (if (quizCompleted) 1 else 0)

    val masteryStars: Int
        get() = (if (listened && learned) 1 else 0) +
            (if (memorized) 1 else 0) +
            (if (quizCompleted) 1 else 0)

    val progressFraction: Float
        get() {
            var score = 0f
            if (listened) score += 0.20f
            if (learned) score += 0.20f
            if (memorized) score += 0.40f
            if (quizCompleted) score += 0.20f
            return score.coerceIn(0f, 1f)
        }
}

@Serializable
data class BookProgressState(
    val completedIds: Set<Int> = emptySet(),
    val recitedIds: Set<Int> = emptySet(),
    val puzzleSolvedIds: Set<Int> = emptySet(),
    val vocabSolvedIds: Set<Int> = emptySet(),
    val hadithRecords: Map<Int, HadithProgressRecord> = emptyMap(),
    val unlockedUpTo: Int = 1,
    val currentId: Int = 1
) {
    fun recordFor(hadithId: Int): HadithProgressRecord =
        hadithRecords[hadithId] ?: HadithProgressRecord(
            memorized = recitedIds.contains(hadithId),
            quizCompleted = completedIds.contains(hadithId),
            puzzleCompleted = puzzleSolvedIds.contains(hadithId),
            vocabCompleted = vocabSolvedIds.contains(hadithId)
        )
}

data class HeroRank(
    val title: String,
    val nextMilestoneStars: Int,
    val badgeColor: Color
)

data class UserProgress(
    val activeBookId: String = SunnahBookIds.MOJAM_SIGHAR,
    val mojamProgress: BookProgressState = BookProgressState(),
    val nawawiProgress: BookProgressState = BookProgressState(),
    val teacherMode: Boolean = false,
    val sfxMuted: Boolean = false,
    val fontSize: FontSizeOption = FontSizeOption.MEDIUM,
    val studentName: String = "",
    val studentAge: Int? = null,
    val avatarChoice: AvatarChoice = AvatarChoice.BOY_OMAR,
    val streakDays: Int = 1,
    val lastActiveDate: String = "",
    val totalXp: Int = 0,
    val hasanatPoints: Int = 0,
    val completedQuizLevels: Set<String> = emptySet(),
    val dailyPlanCheckedSteps: Set<Int> = emptySet(),
    val dailyDeedsChecked: Set<Int> = emptySet(),
    val dailyQuestionAnsweredDate: String = "",
    val hasSeenOnboarding: Boolean = false,
    val dailyReminderEnabled: Boolean = true,
    val reminderHour: Int = 16,
    val reminderMinute: Int = 0,
    val darkMode: Boolean = false
) {
    val activeBookProgress: BookProgressState
        get() = progressForBook(activeBookId)

    fun progressForBook(bookId: String): BookProgressState =
        when (bookId) {
            SunnahBookIds.NAWAWI_40 -> nawawiProgress
            else -> mojamProgress
        }

    // Active-book convenience properties so all Station / Map / Dashboard components stay clean
    val completedIds: Set<Int> get() = activeBookProgress.completedIds
    val recitedIds: Set<Int> get() = activeBookProgress.recitedIds
    val puzzleSolvedIds: Set<Int> get() = activeBookProgress.puzzleSolvedIds
    val vocabSolvedIds: Set<Int> get() = activeBookProgress.vocabSolvedIds
    val hadithRecords: Map<Int, HadithProgressRecord> get() = activeBookProgress.hadithRecords
    val unlockedUpTo: Int get() = activeBookProgress.unlockedUpTo
    val currentId: Int get() = activeBookProgress.currentId

    val totalCompletedAllBooks: Int
        get() = mojamProgress.completedIds.size + nawawiProgress.completedIds.size

    val totalRecitedAllBooks: Int
        get() = mojamProgress.recitedIds.size + nawawiProgress.recitedIds.size

    val heroDisplayName: String
        get() {
            val trimmed = studentName.trim()
            return if (trimmed.length >= 2) trimmed else "بطل"
        }

    val hasSetProfileName: Boolean
        get() = studentName.trim().length >= 2

    val rank: HeroRank
        get() = when {
            totalCompletedAllBooks >= 60 -> HeroRank("حافظ السنة", 70, Color(0xFFF59E0B))
            totalCompletedAllBooks >= 40 -> HeroRank("فارس الأربعين", 60, Color(0xFF8B5CF6))
            totalCompletedAllBooks >= 28 -> HeroRank("نجم المعجم", 40, Color(0xFFF43F5E))
            totalCompletedAllBooks >= 12 -> HeroRank("صاحب الهمة", 28, Color(0xFF0EA5E9))
            totalCompletedAllBooks >= 4 -> HeroRank("برعم السنة", 12, Color(0xFF10B981))
            else -> HeroRank("مُستكشف النور", 4, Color(0xFF14B8A6))
        }

    fun recordFor(hadithId: Int): HadithProgressRecord = activeBookProgress.recordFor(hadithId)

    fun isBookUnlocked(bookId: String): Boolean = when (bookId) {
        SunnahBookIds.MOJAM_SIGHAR -> true
        SunnahBookIds.NAWAWI_40 -> teacherMode || mojamProgress.completedIds.size >= 28
        else -> false
    }

    fun bookUnlockHint(bookId: String): String = when (bookId) {
        SunnahBookIds.MOJAM_SIGHAR -> "الكتاب الأول • مفتوح للبدء الآن"
        SunnahBookIds.NAWAWI_40 -> {
            if (isBookUnlocked(bookId)) {
                "مفتوح الآن — انطلق لحفظ الأربعين النووية!"
            } else {
                val rem = (28 - mojamProgress.completedIds.size).coerceAtLeast(1)
                "يفتح تلقائياً بعد إتمام معجم الصغار (تبقّى ${ArabicUtils.toArabicDigits(rem)} حديثاً)"
            }
        }
        SunnahBookIds.UMDAH_AHKAM -> "يفتح بعد إتمام الأربعين النووية • قريباً"
        SunnahBookIds.RIYAD_SALIHIN -> "يفتح بعد إتمام عمدة الأحكام • قريباً"
        SunnahBookIds.JAWAMI_AKHBAR -> "يفتح بعد إتمام رياض الصالحين • قريباً"
        else -> "قريباً إن شاء الله"
    }

    fun isUnlocked(hadithId: Int): Boolean {
        if (teacherMode) return true
        return hadithId <= unlockedUpTo || completedIds.contains(hadithId)
    }

    fun frontierId(total: Int = 28): Int {
        for (i in 1..total) {
            if (!completedIds.contains(i) && isUnlocked(i)) return i
        }
        return if (completedIds.size >= total) total else currentId.coerceIn(1, total)
    }
}

object StorybookChapters {
    private val nawawiLightChapters: List<ChapterVisual> = listOf(
        ChapterVisual(
            id = 1,
            ord = "الباب ١",
            name = "عالم الإخلاص",
            shortRange = "١ – ١٠",
            story = "تبدأ حكايتنا هنا: نتعلم أركان ديننا الجميل، وأن نجعل كل أعمالنا خالصةً لله.",
            sceneAsset = "img/scene_1.webp",
            guideAsset = "img/boy_guide.png",
            main = Color(0xFF00BFA5),
            dark = Color(0xFF008374),
            light = Color(0xFF4BE8D2),
            ink = Color(0xFF00695C),
            bg = Color(0xFFE2FBF7),
            border = Color(0xFF7BEFE0)
        ),
        ChapterVisual(
            id = 2,
            ord = "الباب ٢",
            name = "حديقة الأخلاق",
            shortRange = "١١ – ٢٠",
            story = "ندخل الحديقة لنزرع الرحمة والصدق وحب الخير لكل الناس.",
            sceneAsset = "img/scene_2.webp",
            guideAsset = "img/girl_guide.png",
            main = Color(0xFFFF476F),
            dark = Color(0xFFD81B4A),
            light = Color(0xFFFF8FAB),
            ink = Color(0xFFA60F37),
            bg = Color(0xFFFFE8EE),
            border = Color(0xFFFFADC2)
        ),
        ChapterVisual(
            id = 3,
            ord = "الباب ٣",
            name = "واحة الطاعات",
            shortRange = "٢١ – ٣١",
            story = "في الواحة نتعلم الاستقامة، ونكتشف أبواب الخير الكثيرة المفتوحة لنا.",
            sceneAsset = "img/scene_3.webp",
            guideAsset = "img/boy_guide.png",
            main = Color(0xFFFF9800),
            dark = Color(0xFFD96B00),
            light = Color(0xFFFFCE54),
            ink = Color(0xFF8C4200),
            bg = Color(0xFFFFF4DC),
            border = Color(0xFFFFD479)
        ),
        ChapterVisual(
            id = 4,
            ord = "الباب ٤",
            name = "سماء الآداب",
            shortRange = "٣٢ – ٤٢",
            story = "نطير إلى السماء الأخيرة لنتزيّن بآداب المسلم ونفرح بسعة رحمة الله.",
            sceneAsset = "img/scene_4.webp",
            guideAsset = "img/girl_guide.png",
            main = Color(0xFF0099FF),
            dark = Color(0xFF0066B8),
            light = Color(0xFF66C7FF),
            ink = Color(0xFF005194),
            bg = Color(0xFFE3F4FF),
            border = Color(0xFF8CD4FF)
        )
    )

    private val mojamLightChapters: List<ChapterVisual> = listOf(
        nawawiLightChapters[0].copy(
            ord = "أ – خ",
            name = "حروف النور",
            shortRange = "١ – ٧",
            story = "٧ أحاديث قصيرة جميلة من حرف الألف حتى الخاء: المسجد، الوضوء، الحياء، والقرآن!"
        ),
        nawawiLightChapters[1].copy(
            ord = "د – ص",
            name = "حروف الإيمان",
            shortRange = "٨ – ١٤",
            story = "نتذوق حلاوة الإيمان، وفضل الدعاء وركعتي الفجر، وحصن الصيام الجميل."
        ),
        nawawiLightChapters[2].copy(
            ord = "ض – ق",
            name = "حروف الرحمة",
            shortRange = "١٥ – ٢١",
            story = "نتعلم الأمانة ومشاركة الطعام والرحمة بالحيوان وفضل سورة الإخلاص!"
        ),
        nawawiLightChapters[3].copy(
            ord = "ك – ي",
            name = "حروف البشارة",
            shortRange = "٢٢ – ٢٨",
            story = "نختم المعجم بالصدق وإكرام الجار وبرّ الوالدين والتيسير والتبشير!"
        )
    )

    private fun toDark(list: List<ChapterVisual>): List<ChapterVisual> = listOf(
        list[0].copy(
            main = Color(0xFF12C7B0),
            dark = Color(0xFF0A8575),
            light = Color(0xFF1F4E54),
            ink = Color(0xFF7AF2E2),
            bg = Color(0xFF142A33),
            border = Color(0xFF24616A)
        ),
        list[1].copy(
            main = Color(0xFFFF5A7E),
            dark = Color(0xFFC2274C),
            light = Color(0xFF522337),
            ink = Color(0xFFFFA6B9),
            bg = Color(0xFF2B1B28),
            border = Color(0xFF692D47)
        ),
        list[2].copy(
            main = Color(0xFFFFA826),
            dark = Color(0xFFBD6D00),
            light = Color(0xFF4F381B),
            ink = Color(0xFFFFD785),
            bg = Color(0xFF2B2319),
            border = Color(0xFF694B1D)
        ),
        list[3].copy(
            main = Color(0xFF29ADFF),
            dark = Color(0xFF0F6FB3),
            light = Color(0xFF1F3E61),
            ink = Color(0xFF8CD6FF),
            bg = Color(0xFF162740),
            border = Color(0xFF295685)
        )
    )

    private val nawawiDarkChapters: List<ChapterVisual> = toDark(nawawiLightChapters)
    private val mojamDarkChapters: List<ChapterVisual> = toDark(mojamLightChapters)

    @Volatile
    var currentBookId: String = SunnahBookIds.MOJAM_SIGHAR

    val chapters: List<ChapterVisual>
        get() = chaptersForBook(currentBookId)

    fun chaptersForBook(bookId: String): List<ChapterVisual> {
        val dark = StorybookColors.isDarkMode
        return if (bookId == SunnahBookIds.NAWAWI_40) {
            if (dark) nawawiDarkChapters else nawawiLightChapters
        } else {
            if (dark) mojamDarkChapters else mojamLightChapters
        }
    }

    fun byId(stageId: Int, bookId: String = currentBookId): ChapterVisual =
        chaptersForBook(bookId).firstOrNull { it.id == stageId } ?: chaptersForBook(bookId).first()
}
