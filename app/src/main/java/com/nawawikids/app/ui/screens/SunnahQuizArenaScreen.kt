package com.nawawikids.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nawawikids.app.model.Exercise
import com.nawawikids.app.model.HadithDataset
import com.nawawikids.app.model.SunnahBook
import com.nawawikids.app.model.SunnahBookIds
import com.nawawikids.app.model.UserProgress
import com.nawawikids.app.ui.components.CandyButton
import com.nawawikids.app.ui.components.ToyCard
import com.nawawikids.app.ui.theme.StorybookColors
import com.nawawikids.app.util.ArabicUtils
import java.time.LocalDate

/**
 * Native "من سيربح مليون حسنة؟" Arena Lobby:
 * - Preserves the beloved show title while scoring strictly in Points (نقطة / نقاط)
 * - Sequential book selector with custom generated book cover illustrations
 * - Launches authentic 15-tier Millionaire Game Stage with 4 real lifelines
 */
@Composable
fun SunnahQuizArenaScreen(
    books: List<SunnahBook>,
    mojamDataset: HadithDataset,
    nawawiDataset: HadithDataset,
    mojamIntroQuestions: List<Exercise>,
    progress: UserProgress,
    onQuizReward: (levelKey: String?, pointsEarned: Int, isDailyQuestion: Boolean) -> Unit,
    onCorrectSfx: () -> Unit,
    onWrongSfx: () -> Unit
) {
    var selectedBookId by remember { mutableStateOf(SunnahBookIds.MOJAM_SIGHAR) }
    var activeSession by remember { mutableStateOf<QuizSession?>(null) }

    if (activeSession != null) {
        BackHandler { activeSession = null }
        MillionaireGameStage(
            session = activeSession!!,
            friendAvatar = progress.avatarChoice,
            onCorrectSfx = onCorrectSfx,
            onWrongSfx = onWrongSfx,
            onComplete = { earnedPoints, completedFull ->
                val saveKey = if (completedFull) activeSession!!.levelKey else null
                onQuizReward(saveKey, earnedPoints, activeSession!!.isDailyQuestion)
            },
            onExit = { activeSession = null }
        )
        return
    }

    val todayStr = remember { LocalDate.now().toString() }
    val dailyAnswered = progress.dailyQuestionAnsweredDate == todayStr
    val allMojamQuestions = remember(mojamDataset, mojamIntroQuestions) {
        mojamIntroQuestions + mojamDataset.hadiths.flatMap { it.exercises }
    }
    val allNawawiQuestions = remember(nawawiDataset) {
        nawawiDataset.hadiths.flatMap { it.exercises }
    }
    val dailyQuestion = remember(allMojamQuestions, todayStr) {
        val pool = allMojamQuestions.ifEmpty { allNawawiQuestions }
        if (pool.isEmpty()) null else pool[(LocalDate.now().dayOfYear) % pool.size]
    }

    val currentBook = books.firstOrNull { it.id == selectedBookId } ?: books.first()
    val isCurrentBookUnlocked = progress.isBookUnlocked(currentBook.id) && currentBook.isAvailable

    val activePlayableBook = if (isCurrentBookUnlocked) currentBook else books.first()
    val activePlayablePool = if (activePlayableBook.id == SunnahBookIds.NAWAWI_40) allNawawiQuestions else allMojamQuestions

    val pointsRank = remember(progress.hasanatPoints) {
        when {
            progress.hasanatPoints >= 1_000_000 -> "مليونير النقاط 🏆"
            progress.hasanatPoints >= 250_000 -> "نجم المليون"
            progress.hasanatPoints >= 32_000 -> "فارس المسابقات"
            progress.hasanatPoints >= 5_000 -> "نجم المعرفة"
            progress.hasanatPoints >= 1_000 -> "طالب الحديث"
            else -> "متسابق جديد"
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 760.dp),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Vibrant "من سيربح مليون حسنة؟" Hero Scoreboard Banner (scored in Points!)
        item(key = "arena_hero") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF4C1D95), RoundedCornerShape(28.dp))
                    .padding(bottom = 5.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFF8B5CF6), Color(0xFF4F46E5), Color(0xFF00B4D8))
                        )
                    )
                    .border(2.dp, Color.White.copy(alpha = 0.40f), RoundedCornerShape(28.dp))
                    .padding(16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "من سيربح مليون حسنة؟",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Black,
                                color = Color.White
                            )
                            Text(
                                text = "١٥ سؤالاً • ٤ وسائل مساعدة • $pointsRank",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFFFE47A)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = Color.White.copy(alpha = 0.14f),
                            border = BorderStroke(1.5.dp, Color(0xFFFFC933))
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = formatArabicPoints(progress.hasanatPoints),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Black,
                                    color = Color(0xFFFFE47A)
                                )
                                Text(
                                    text = "نقطة",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                    }

                    // Lifelines Preview Strip
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("٥٠ : ٥٠", "رأي الجمهور", "اتصال بصديق", "تغيير السؤال").forEach { tag ->
                            Surface(
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, Color(0xFF4CC9F0).copy(alpha = 0.55f)),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = tag,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Black,
                                    color = Color.White,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    // Launch Full 15-Question Millionaire Show!
                    CandyButton(
                        onClick = {
                            val shuffled = activePlayablePool.shuffled()
                            val main15 = shuffled.take(15)
                            val reserves = shuffled.drop(15).take(5)
                            if (main15.isNotEmpty()) {
                                activeSession = QuizSession(
                                    levelKey = "mega_${activePlayableBook.id}",
                                    title = "من سيربح مليون حسنة؟",
                                    subtitle = "١٥ سؤالاً من ${activePlayableBook.title} إلى ١٬٠٠٠٬٠٠٠ نقطة",
                                    questions = main15,
                                    reserveQuestions = reserves,
                                    hintText = "تذكّر معاني أحاديث ${activePlayableBook.title} وثق بإجابتك!",
                                    isMillionShow = true
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("start_million_challenge_button"),
                        topColor = Color(0xFFFFEB55),
                        bottomColor = Color(0xFFFFA800),
                        borderColor = Color(0xFFFFF18C),
                        lipColor = Color(0xFFB56600),
                        contentPadding = PaddingValues(vertical = 12.dp)
                    ) {
                        Icon(Icons.Rounded.Bolt, contentDescription = null, tint = Color(0xFF451A03), modifier = Modifier.size(22.dp))
                        Text(
                            text = "ابدأ مسابقة المليون نقطة (${activePlayableBook.title})",
                            fontWeight = FontWeight.Black,
                            color = Color(0xFF451A03)
                        )
                    }
                }
            }
        }

        // 2. Daily Sunnah Question Card ("سؤال اليوم الذهبي")
        if (dailyQuestion != null) {
            item(key = "daily_question_card") {
                ToyCard(
                    containerColor = if (dailyAnswered) StorybookColors.EmeraldSoft else StorybookColors.GoldSoft,
                    borderColor = if (dailyAnswered) StorybookColors.EmeraldMain else StorybookColors.GoldMain,
                    lipColor = if (dailyAnswered) StorybookColors.EmeraldDark else StorybookColors.GoldDark,
                    cornerRadius = 24.dp,
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (dailyAnswered) StorybookColors.EmeraldMain else StorybookColors.GoldMain),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (dailyAnswered) Icons.Rounded.Verified else Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = if (dailyAnswered) "أحسنت! أتممت سؤال اليوم" else "سؤال اليوم الذهبي (+١٬٠٠٠ نقطة)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Black,
                                color = StorybookColors.StoryNavy
                            )
                            Text(
                                text = dailyQuestion.q,
                                style = MaterialTheme.typography.bodySmall,
                                color = StorybookColors.StoryMuted,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        CandyButton(
                            onClick = {
                                val reserve = allMojamQuestions.filter { it != dailyQuestion }.shuffled().take(2)
                                activeSession = QuizSession(
                                    levelKey = null,
                                    title = "سؤال اليوم الذهبي",
                                    subtitle = "أجب واربح +١٬٠٠٠ نقطة فورية",
                                    questions = listOf(dailyQuestion),
                                    reserveQuestions = reserve,
                                    hintText = "هذا السؤال من كنوز معجم الصغار!",
                                    isDailyQuestion = true
                                )
                            },
                            topColor = if (dailyAnswered) StorybookColors.EmeraldMain else StorybookColors.CoralMain,
                            bottomColor = if (dailyAnswered) StorybookColors.EmeraldDark else StorybookColors.CoralDark,
                            borderColor = if (dailyAnswered) StorybookColors.EmeraldDark else StorybookColors.CoralDark,
                            lipColor = if (dailyAnswered) StorybookColors.EmeraldDark else StorybookColors.CoralDeep,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            modifier = Modifier.testTag("play_daily_question_button")
                        ) {
                            Text(if (dailyAnswered) "أعده" else "أجب", fontWeight = FontWeight.Black, color = Color.White)
                        }
                    }
                }
            }
        }

        // 3. Sequential Book Selector Strip with Custom Book Covers
        item(key = "arena_books_strip") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "مستويات كتب السنة (تُفتح تباعاً)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Black,
                    color = StorybookColors.StoryNavy
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    itemsIndexed(books, key = { _, b -> b.id }) { idx, book ->
                        val unlocked = progress.isBookUnlocked(book.id) && book.isAvailable
                        val selected = book.id == selectedBookId

                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = when {
                                selected -> book.accentColor
                                unlocked -> StorybookColors.SurfaceWhite
                                else -> StorybookColors.SubtleSurface
                            },
                            border = BorderStroke(
                                2.dp,
                                when {
                                    selected -> StorybookColors.GoldLight
                                    unlocked -> book.accentColor.copy(alpha = 0.5f)
                                    else -> StorybookColors.SubtleBorder
                                }
                            ),
                            modifier = Modifier
                                .width(148.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .clickable { selectedBookId = book.id }
                                .testTag("arena_book_${book.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                ) {
                                    Image(
                                        painter = painterResource(id = book.coverRes),
                                        contentDescription = book.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .alpha(if (unlocked) 1f else 0.55f)
                                    )
                                    if (!unlocked) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(Color.Black.copy(alpha = 0.35f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Rounded.Lock, contentDescription = "مغلق", tint = StorybookColors.GoldLight, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "كتاب ${ArabicUtils.toArabicDigits(idx + 1)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) Color.White.copy(alpha = 0.85f) else StorybookColors.StoryMuted
                                    )
                                    Text(
                                        text = book.title,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Black,
                                        color = if (selected) Color.White else StorybookColors.StoryNavy,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. Locked Book Card OR Playable Levels Grid
        if (!isCurrentBookUnlocked) {
            item(key = "locked_book_card") {
                ToyCard(
                    containerColor = StorybookColors.SurfaceWhite,
                    borderColor = currentBook.accentColor.copy(alpha = 0.6f),
                    lipColor = currentBook.accentDark.copy(alpha = 0.5f)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(112.dp)
                                .clip(RoundedCornerShape(24.dp))
                                .border(3.dp, currentBook.accentColor, RoundedCornerShape(24.dp))
                        ) {
                            Image(
                                painter = painterResource(id = currentBook.coverRes),
                                contentDescription = currentBook.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .alpha(0.65f)
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = 0.28f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(StorybookColors.StoryNavy.copy(alpha = 0.9f))
                                        .border(2.dp, StorybookColors.GoldLight, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.Lock, contentDescription = "مغلق", tint = StorybookColors.GoldLight, modifier = Modifier.size(22.dp))
                                }
                            }
                        }

                        Text(
                            text = currentBook.title,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Black,
                            color = StorybookColors.StoryNavy
                        )
                        Text(
                            text = currentBook.author,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = currentBook.accentDark
                        )
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = StorybookColors.GoldSoft,
                            border = BorderStroke(1.5.dp, StorybookColors.GoldMain)
                        ) {
                            Text(
                                text = progress.bookUnlockHint(currentBook.id),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Black,
                                color = StorybookColors.GoldDeep,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        } else {
            val isMojam = currentBook.id == SunnahBookIds.MOJAM_SIGHAR
            val ds = if (isMojam) mojamDataset else nawawiDataset
            val bookQuestionPool = if (isMojam) allMojamQuestions else allNawawiQuestions

            if (isMojam && mojamIntroQuestions.isNotEmpty()) {
                item(key = "mojam_intro_level") {
                    val introKey = "mojam:0"
                    val introDone = progress.completedQuizLevels.contains(introKey)
                    QuizLevelTile(
                        badge = "المستوى ٠",
                        title = "المقدمة — تعرّف على معجم الصغار",
                        questionCount = mojamIntroQuestions.size,
                        completed = introDone,
                        accent = StorybookColors.VioletMain,
                        onClick = {
                            val reserves = bookQuestionPool.filterNot { mojamIntroQuestions.contains(it) }.shuffled().take(3)
                            activeSession = QuizSession(
                                levelKey = introKey,
                                title = "مقدمة معجم الصغار",
                                subtitle = "٦ أسئلة تعريفية ممتعة عن الكتاب",
                                questions = mojamIntroQuestions,
                                reserveQuestions = reserves,
                                hintText = "معجم الصغار يضم ٢٨ حديثاً قصيراً مرتباً على حروف الهجاء للشيخ أحمد الجوهري."
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("arena_level_mojam_intro")
                    )
                }
            }

            val rows = ds.hadiths.chunked(2)
            items(rows.size, key = { "lvl_row_${currentBook.id}_$it" }) { rowIdx ->
                val pair = rows[rowIdx]
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    pair.forEach { h ->
                        val levelKey = "${currentBook.id}:${h.id}"
                        val done = progress.completedQuizLevels.contains(levelKey) ||
                            progress.progressForBook(currentBook.id).completedIds.contains(h.id)
                        QuizLevelTile(
                            badge = h.numberAr,
                            title = h.title,
                            questionCount = h.exercises.size,
                            completed = done,
                            accent = currentBook.accentColor,
                            onClick = {
                                if (h.exercises.isNotEmpty()) {
                                    val reserves = bookQuestionPool.filterNot { h.exercises.contains(it) }.shuffled().take(3)
                                    activeSession = QuizSession(
                                        levelKey = levelKey,
                                        title = "${h.numberAr}: ${h.title}",
                                        subtitle = currentBook.title,
                                        questions = h.exercises,
                                        reserveQuestions = reserves,
                                        hintText = h.meaning.ifBlank { "تذكّر نص الحديث ومعناه الجميل!" }
                                    )
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("arena_level_${currentBook.id}_${h.id}")
                        )
                    }
                    if (pair.size == 1) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun QuizLevelTile(
    badge: String,
    title: String,
    questionCount: Int,
    completed: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    ToyCard(
        containerColor = if (completed) StorybookColors.EmeraldSoft else StorybookColors.SurfaceWhite,
        borderColor = if (completed) StorybookColors.EmeraldMain else accent.copy(alpha = 0.5f),
        lipColor = if (completed) StorybookColors.EmeraldDark else accent.copy(alpha = 0.6f),
        cornerRadius = 20.dp,
        lipHeight = 4.dp,
        contentPadding = PaddingValues(12.dp),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = if (completed) StorybookColors.EmeraldMain else accent.copy(alpha = 0.16f)
            ) {
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Black,
                    color = if (completed) Color.White else accent,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    maxLines = 1
                )
            }
            Icon(
                imageVector = if (completed) Icons.Rounded.CheckCircle else Icons.Rounded.PlayArrow,
                contentDescription = null,
                tint = if (completed) StorybookColors.EmeraldDark else accent,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Black,
            color = StorybookColors.StoryNavy,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "${ArabicUtils.toArabicDigits(questionCount)} مراحل",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = StorybookColors.StoryMuted
        )
    }
}
