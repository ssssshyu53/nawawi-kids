package com.nawawikids.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.nawawikids.app.model.AvatarChoice
import com.nawawikids.app.model.Exercise
import com.nawawikids.app.ui.components.AssetImage
import com.nawawikids.app.ui.components.CandyButton
import com.nawawikids.app.ui.components.ToyCard
import com.nawawikids.app.ui.theme.StorybookColors
import com.nawawikids.app.util.ArabicUtils
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

internal data class QuizSession(
    val levelKey: String?,
    val title: String,
    val subtitle: String,
    val questions: List<Exercise>,
    val reserveQuestions: List<Exercise> = emptyList(),
    val hintText: String,
    val isDailyQuestion: Boolean = false,
    val isMillionShow: Boolean = false
)

// Classic 15-tier "من سيربح المليون" Points Ladder
private val CLASSIC_MILLION_LADDER = listOf(
    100, 200, 300, 500, 1_000,
    2_000, 4_000, 8_000, 16_000, 32_000,
    64_000, 125_000, 250_000, 500_000, 1_000_000
)

private val OPTION_LETTERS = listOf("أ", "ب", "ج", "د", "هـ")

private enum class RoundOutcome {
    PLAYING,
    WON_ALL,
    WALKED_AWAY,
    WRONG_ANSWER
}

internal fun formatArabicPoints(points: Int): String {
    val raw = points.coerceAtLeast(0).toString()
    val grouped = buildString {
        raw.forEachIndexed { idx, ch ->
            append(ch)
            val remaining = raw.length - 1 - idx
            if (remaining > 0 && remaining % 3 == 0) append('٬')
        }
    }
    return ArabicUtils.toArabicDigits(grouped)
}

private fun buildLadderForSession(session: QuizSession): List<Int> {
    if (session.isDailyQuestion) return listOf(1_000)
    val count = session.questions.size.coerceAtLeast(1)
    if (count == 15) return CLASSIC_MILLION_LADDER
    if (count >= CLASSIC_MILLION_LADDER.size) return CLASSIC_MILLION_LADDER.take(count)
    return when (count) {
        1 -> listOf(1_000)
        2 -> listOf(500, 2_000)
        3 -> listOf(500, 1_000, 5_000)
        4 -> listOf(300, 1_000, 4_000, 16_000)
        5 -> listOf(200, 500, 1_000, 4_000, 16_000)
        6 -> listOf(200, 500, 1_000, 4_000, 16_000, 64_000)
        else -> {
            List(count) { i ->
                val idx = ((i.toFloat() / (count - 1).coerceAtLeast(1)) * (CLASSIC_MILLION_LADDER.lastIndex)).toInt()
                CLASSIC_MILLION_LADDER[idx.coerceIn(0, CLASSIC_MILLION_LADDER.lastIndex)]
            }
        }
    }
}

private fun safeHavenIndicesFor(size: Int): Set<Int> = when {
    size >= 15 -> setOf(4, 9) // Q5 (1,000) and Q10 (32,000)
    size >= 10 -> setOf(4)
    size >= 5 -> setOf(2)     // Q3 guaranteed checkpoint
    else -> emptySet()
}

/**
 * Vibrant, saturated Storybook-themed "من سيربح مليون حسنة؟" Game Stage:
 * - Matches the app's cheerful saturated identity (bright violet, sky, turquoise, sunny gold, coral, emerald)
 * - Authentic Millionaire mechanics: 15-tier points ladder, Safe Havens, Final Answer confirm,
 *   Walk-Away option, and 4 real lifelines (50:50, Ask the Audience, Phone a Friend, Switch Question).
 */
@Composable
internal fun MillionaireGameStage(
    session: QuizSession,
    friendAvatar: AvatarChoice,
    onCorrectSfx: () -> Unit,
    onWrongSfx: () -> Unit,
    onComplete: (pointsEarned: Int, completedFullLevel: Boolean) -> Unit,
    onExit: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val questions = remember(session) { mutableStateListOf<Exercise>().apply { addAll(session.questions) } }
    val reservePool = remember(session) { mutableStateListOf<Exercise>().apply { addAll(session.reserveQuestions) } }
    val ladder = remember(session) { buildLadderForSession(session) }
    val safeHavens = remember(ladder.size) { safeHavenIndicesFor(ladder.size) }

    var currentIndex by remember { mutableIntStateOf(0) }
    var earnedPoints by remember { mutableIntStateOf(0) }
    var safeHavenPoints by remember { mutableIntStateOf(0) }
    var correctCount by remember { mutableIntStateOf(0) }

    var pendingOption by remember { mutableStateOf<Int?>(null) }
    var isSuspensing by remember { mutableStateOf(false) }
    var revealedOption by remember { mutableStateOf<Int?>(null) }
    var outcome by remember { mutableStateOf(RoundOutcome.PLAYING) }
    var rewarded by remember { mutableStateOf(false) }
    var justHitSafeHaven by remember { mutableStateOf(false) }

    // 4 Classic Lifelines state
    var usedFiftyFifty by remember { mutableStateOf(false) }
    var usedAudience by remember { mutableStateOf(false) }
    var usedPhoneFriend by remember { mutableStateOf(false) }
    var usedSwitchQuestion by remember { mutableStateOf(false) }

    var eliminatedIndices by remember { mutableStateOf<Set<Int>>(emptySet()) }
    var audiencePoll by remember { mutableStateOf<List<Int>?>(null) }
    var phoneCallMessage by remember { mutableStateOf<String?>(null) }
    var phoneSecondsLeft by remember { mutableIntStateOf(30) }
    var showLadderDialog by remember { mutableStateOf(false) }
    var showWalkAwayConfirm by remember { mutableStateOf(false) }

    val total = questions.size.coerceAtLeast(1)
    val currentQ = questions.getOrNull(currentIndex)
    val currentTierPoints = ladder.getOrElse(currentIndex) { ladder.last() }
    val isCurrentSafeHaven = safeHavens.contains(currentIndex)

    LaunchedEffect(phoneCallMessage) {
        if (phoneCallMessage != null) {
            phoneSecondsLeft = 30
            while (phoneSecondsLeft > 0 && phoneCallMessage != null) {
                delay(1000)
                phoneSecondsLeft--
            }
        }
    }

    fun resetRound() {
        questions.clear()
        questions.addAll(session.questions)
        reservePool.clear()
        reservePool.addAll(session.reserveQuestions)
        currentIndex = 0
        earnedPoints = 0
        safeHavenPoints = 0
        correctCount = 0
        pendingOption = null
        isSuspensing = false
        revealedOption = null
        outcome = RoundOutcome.PLAYING
        rewarded = false
        justHitSafeHaven = false
        usedFiftyFifty = false
        usedAudience = false
        usedPhoneFriend = false
        usedSwitchQuestion = false
        eliminatedIndices = emptySet()
        audiencePoll = null
        phoneCallMessage = null
        showWalkAwayConfirm = false
    }

    fun lockAndRevealAnswer(choiceIdx: Int) {
        val q = currentQ ?: return
        if (isSuspensing || revealedOption != null) return
        scope.launch {
            isSuspensing = true
            delay(500)
            isSuspensing = false
            revealedOption = choiceIdx
            pendingOption = null
            if (choiceIdx == q.correct) {
                onCorrectSfx()
                correctCount++
                earnedPoints = currentTierPoints
                if (isCurrentSafeHaven) {
                    safeHavenPoints = currentTierPoints
                    justHitSafeHaven = true
                } else {
                    justHitSafeHaven = false
                }
            } else {
                onWrongSfx()
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 760.dp),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Vibrant Top Game Bar (Exit • Sunny Gold Prize Ladder • Coral Walk Away)
        item(key = "studio_top_bar") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = StorybookColors.SurfaceWhite,
                    border = BorderStroke(1.8.dp, StorybookColors.SubtleBorder),
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(onClick = onExit)
                        .testTag("exit_quiz_arena_game")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع", tint = StorybookColors.StoryNavy, modifier = Modifier.size(17.dp))
                        Text("خروج", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Black, color = StorybookColors.StoryNavy)
                    }
                }

                // Current Rung Prize & Interactive Ladder Button (Vibrant Gold)
                Surface(
                    shape = CircleShape,
                    color = Color.Transparent,
                    border = BorderStroke(2.dp, Color(0xFFE08E00)),
                    shadowElevation = 3.dp,
                    modifier = Modifier
                        .weight(1f)
                        .clip(CircleShape)
                        .background(Brush.horizontalGradient(listOf(Color(0xFFFFE45E), Color(0xFFFFB703))))
                        .clickable { showLadderDialog = true }
                        .testTag("open_prize_ladder_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Rounded.Leaderboard, contentDescription = null, tint = Color(0xFF4A2500), modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "${formatArabicPoints(currentTierPoints)} نقطة",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Black,
                            color = Color(0xFF4A2500)
                        )
                        if (isCurrentSafeHaven) {
                            Spacer(Modifier.width(4.dp))
                            Icon(Icons.Rounded.Shield, contentDescription = "محطة أمان", tint = Color(0xFFB45309), modifier = Modifier.size(15.dp))
                        }
                    }
                }

                // Walk Away with current points
                if (outcome == RoundOutcome.PLAYING && earnedPoints > 0 && revealedOption == null && !isSuspensing) {
                    Surface(
                        shape = CircleShape,
                        color = StorybookColors.CoralSoft,
                        border = BorderStroke(1.8.dp, StorybookColors.CoralMain),
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { showWalkAwayConfirm = true }
                            .testTag("walk_away_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ExitToApp, contentDescription = "انسحاب", tint = StorybookColors.CoralDeep, modifier = Modifier.size(16.dp))
                            Text("انسحاب", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Black, color = StorybookColors.CoralDeep)
                        }
                    }
                }
            }
        }

        // 2. Final Outcome Screen
        if (outcome != RoundOutcome.PLAYING || currentQ == null) {
            val finalPoints = when (outcome) {
                RoundOutcome.WON_ALL -> earnedPoints
                RoundOutcome.WALKED_AWAY -> earnedPoints
                RoundOutcome.WRONG_ANSWER -> safeHavenPoints
                RoundOutcome.PLAYING -> earnedPoints
            }
            val completedLevel = outcome == RoundOutcome.WON_ALL
            if (!rewarded) {
                rewarded = true
                onComplete(finalPoints, completedLevel)
            }

            item(key = "studio_result_card") {
                MillionaireOutcomeCard(
                    outcome = outcome,
                    finalPoints = finalPoints,
                    correctCount = correctCount,
                    total = total,
                    safeHavenPoints = safeHavenPoints,
                    onPlayAgain = ::resetRound,
                    onExit = onExit
                )
            }
        } else {
            // 3. Question Progress + Safe Haven Strip
            item(key = "studio_meta_strip") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = StorybookColors.VioletSoft,
                        border = BorderStroke(1.5.dp, StorybookColors.VioletBorder)
                    ) {
                        Text(
                            text = "السؤال ${ArabicUtils.toArabicDigits(currentIndex + 1)} من ${ArabicUtils.toArabicDigits(total)}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Black,
                            color = StorybookColors.VioletDark,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = StorybookColors.TealSoft,
                        border = BorderStroke(1.5.dp, StorybookColors.TealMain.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = if (safeHavenPoints > 0) {
                                "المضمون: ${formatArabicPoints(safeHavenPoints)} نقطة"
                            } else if (earnedPoints > 0) {
                                "رصيدك: ${formatArabicPoints(earnedPoints)} نقطة"
                            } else {
                                session.title
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Black,
                            color = StorybookColors.TealDark,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // 4. The 4 Classic Lifelines Bar in Vibrant Saturated Candy Colors
            item(key = "lifelines_bar") {
                val canUseLifeline = revealedOption == null && !isSuspensing
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    // 1. 50:50 (Sky Blue)
                    MillionaireLifelinePill(
                        label = "٥٠ : ٥٠",
                        icon = null,
                        bgColor = Color(0xFF0099FF),
                        borderColor = Color(0xFF0066B8),
                        used = usedFiftyFifty,
                        enabled = canUseLifeline && !usedFiftyFifty && currentQ.options.size > 2,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("lifeline_50_50"),
                        onClick = {
                            val wrongIndices = currentQ.options.indices.filter { it != currentQ.correct }
                            val toEliminate = if (currentQ.options.size >= 4) 2 else 1
                            eliminatedIndices = wrongIndices.shuffled().take(toEliminate).toSet()
                            if (pendingOption != null && eliminatedIndices.contains(pendingOption)) {
                                pendingOption = null
                            }
                            usedFiftyFifty = true
                        }
                    )

                    // 2. Ask the Audience (Royal Violet)
                    MillionaireLifelinePill(
                        label = "الجمهور",
                        icon = Icons.Rounded.Groups,
                        bgColor = Color(0xFF8B5CF6),
                        borderColor = Color(0xFF6D28D9),
                        used = usedAudience,
                        enabled = canUseLifeline && !usedAudience,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("lifeline_audience"),
                        onClick = {
                            audiencePoll = generateAudiencePoll(
                                optionCount = currentQ.options.size,
                                correctIdx = currentQ.correct,
                                eliminated = eliminatedIndices,
                                difficultyRatio = currentIndex.toFloat() / total.coerceAtLeast(1)
                            )
                            usedAudience = true
                        }
                    )

                    // 3. Phone a Friend (Vibrant Teal/Emerald)
                    MillionaireLifelinePill(
                        label = "صديق",
                        icon = Icons.Rounded.Call,
                        bgColor = Color(0xFF00BFA5),
                        borderColor = Color(0xFF00796B),
                        used = usedPhoneFriend,
                        enabled = canUseLifeline && !usedPhoneFriend,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("lifeline_phone_friend"),
                        onClick = {
                            val correctLetter = OPTION_LETTERS.getOrElse(currentQ.correct) { "أ" }
                            val correctText = currentQ.options.getOrElse(currentQ.correct) { "" }
                            val confidence = if (currentIndex < total / 2) "أنا متأكد جداً" else "أظن بنسبة كبيرة"
                            val clue = session.hintText.takeIf { it.isNotBlank() }?.let { "تذكّر أن: $it\n" } ?: ""
                            phoneCallMessage = "أهلاً يا بطل! $clue$confidence أن الإجابة الصحيحة هي ($correctLetter): «$correctText»!"
                            usedPhoneFriend = true
                        }
                    )

                    // 4. Switch the Question (Vibrant Coral-Orange)
                    val canSwitch = canUseLifeline && !usedSwitchQuestion && reservePool.isNotEmpty()
                    MillionaireLifelinePill(
                        label = "تغيير",
                        icon = Icons.Rounded.SwapHoriz,
                        bgColor = Color(0xFFFF6D00),
                        borderColor = Color(0xFFD84315),
                        used = usedSwitchQuestion || reservePool.isEmpty(),
                        enabled = canSwitch,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("lifeline_switch_question"),
                        onClick = {
                            val nextReserve = reservePool.removeAt(0)
                            questions[currentIndex] = nextReserve
                            eliminatedIndices = emptySet()
                            audiencePoll = null
                            phoneCallMessage = null
                            pendingOption = null
                            usedSwitchQuestion = true
                        }
                    )
                }
            }

            // Active Audience Poll Chart Card
            if (audiencePoll != null) {
                item(key = "audience_poll_card") {
                    AudiencePollPanel(
                        percentages = audiencePoll!!,
                        eliminated = eliminatedIndices,
                        onDismiss = { audiencePoll = null }
                    )
                }
            }

            // Active Phone a Friend Call Card
            if (phoneCallMessage != null) {
                item(key = "phone_friend_card") {
                    PhoneFriendPanel(
                        friendAvatar = friendAvatar,
                        secondsLeft = phoneSecondsLeft,
                        message = phoneCallMessage!!,
                        onDismiss = { phoneCallMessage = null }
                    )
                }
            }

            // 5. Saturated Vibrant Question Card (Royal Violet -> Sky Gradient with 3D Toy Lip)
            item(key = "studio_question_box") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF4C1D95), RoundedCornerShape(26.dp))
                        .padding(bottom = 5.dp)
                        .clip(RoundedCornerShape(26.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF7C3AED), Color(0xFF4F46E5), Color(0xFF0EA5E9))
                            )
                        )
                        .border(2.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(26.dp))
                        .padding(horizontal = 18.dp, vertical = 20.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (isCurrentSafeHaven) {
                            Surface(
                                shape = CircleShape,
                                color = Color(0xFFFFE45E),
                                border = BorderStroke(1.5.dp, Color.White)
                            ) {
                                Text(
                                    text = "★ سؤال محطة الأمان المضمونة (${formatArabicPoints(currentTierPoints)} نقطة) ★",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Black,
                                    color = Color(0xFF4A2500),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                        Text(
                            text = currentQ.q,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Black,
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            // 6. Vibrant ToyCard Answer Options (أ / ب / ج / د) with Final Answer Lock-In
            item(key = "studio_options_list") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    val letterBadgeColors = listOf(
                        Color(0xFFFF476F),
                        Color(0xFF00BFA5),
                        Color(0xFF0099FF),
                        Color(0xFF8B5CF6),
                        Color(0xFFFF9800)
                    )
                    currentQ.options.forEachIndexed { idx, opt ->
                        val isEliminated = eliminatedIndices.contains(idx)
                        val isPending = pendingOption == idx
                        val isRevealed = revealedOption != null
                        val isCorrect = idx == currentQ.correct
                        val isChosen = revealedOption == idx

                        val containerBg = when {
                            isEliminated -> StorybookColors.SubtleSurface
                            isRevealed && isCorrect -> StorybookColors.EmeraldSoft
                            isRevealed && isChosen && !isCorrect -> StorybookColors.CoralSoft
                            isPending -> Color(0xFFFFE066)
                            else -> StorybookColors.SurfaceWhite
                        }
                        val borderColor = when {
                            isEliminated -> StorybookColors.SubtleBorder
                            isRevealed && isCorrect -> StorybookColors.EmeraldMain
                            isRevealed && isChosen && !isCorrect -> StorybookColors.CoralMain
                            isPending -> Color(0xFFE08E00)
                            else -> StorybookColors.VioletBorder
                        }
                        val lipColor = when {
                            isEliminated -> StorybookColors.SubtleBorder
                            isRevealed && isCorrect -> StorybookColors.EmeraldDark
                            isRevealed && isChosen && !isCorrect -> StorybookColors.CoralDark
                            isPending -> Color(0xFFB45309)
                            else -> StorybookColors.VioletMain.copy(alpha = 0.55f)
                        }
                        val badgeColor = when {
                            isEliminated -> StorybookColors.LockedBg
                            isRevealed && isCorrect -> StorybookColors.EmeraldMain
                            isRevealed && isChosen && !isCorrect -> StorybookColors.CoralMain
                            isPending -> Color(0xFFD97706)
                            else -> letterBadgeColors.getOrElse(idx) { StorybookColors.VioletMain }
                        }

                        ToyCard(
                            containerColor = containerBg,
                            borderColor = borderColor,
                            lipColor = lipColor,
                            cornerRadius = 22.dp,
                            lipHeight = if (isPending || (isRevealed && isCorrect)) 5.dp else 4.dp,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .alpha(if (isEliminated) 0.42f else 1f)
                                .clickable(enabled = !isEliminated && !isRevealed && !isSuspensing) {
                                    if (pendingOption == idx) {
                                        lockAndRevealAnswer(idx)
                                    } else {
                                        pendingOption = idx
                                    }
                                }
                                .testTag("arena_option_$idx")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(badgeColor),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = OPTION_LETTERS.getOrElse(idx) { "${idx + 1}" },
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Black,
                                        color = Color.White
                                    )
                                }
                                Text(
                                    text = if (isEliminated) "— — —" else opt,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Black,
                                    color = if (isPending) Color(0xFF451A03) else StorybookColors.StoryNavy,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            // 7. Dramatic "جواب نهائي؟" Confirm Button
            item(key = "final_answer_bar") {
                AnimatedVisibility(visible = pendingOption != null && revealedOption == null) {
                    val chosenIdx = pendingOption ?: 0
                    val chosenLetter = OPTION_LETTERS.getOrElse(chosenIdx) { "أ" }
                    CandyButton(
                        onClick = { lockAndRevealAnswer(chosenIdx) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("confirm_final_answer_button"),
                        topColor = Color(0xFFFFEB55),
                        bottomColor = Color(0xFFFF9800),
                        borderColor = Color(0xFFE08E00),
                        lipColor = Color(0xFF9E4B00),
                        contentPadding = PaddingValues(vertical = 13.dp)
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = Color(0xFF3E1800), modifier = Modifier.size(20.dp))
                        Text(
                            text = if (isSuspensing) "جارٍ التحقق من الجواب..." else "تأكيد الجواب النهائي ($chosenLetter)!",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Black,
                            color = Color(0xFF3E1800)
                        )
                    }
                }
            }

            // 8. Post-Reveal Feedback + Next Rung CTA
            if (revealedOption != null) {
                val wasCorrect = revealedOption == currentQ.correct
                item(key = "post_reveal_card") {
                    ToyCard(
                        containerColor = if (wasCorrect) StorybookColors.EmeraldSoft else StorybookColors.CoralSoft,
                        borderColor = if (wasCorrect) StorybookColors.EmeraldMain else StorybookColors.CoralMain,
                        lipColor = if (wasCorrect) StorybookColors.EmeraldDark else StorybookColors.CoralDark,
                        cornerRadius = 24.dp,
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = when {
                                    wasCorrect && justHitSafeHaven -> "★ أحسنت! وصلت لمحطة الأمان المضمونة: ${formatArabicPoints(safeHavenPoints)} نقطة! ★"
                                    wasCorrect -> "إجابة صحيحة! رصيدك الآن ${formatArabicPoints(earnedPoints)} نقطة 🎉"
                                    else -> "للأسف إجابة خاطئة! تحتفظ بالرصيد المضمون (${formatArabicPoints(safeHavenPoints)} نقطة)"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Black,
                                color = if (wasCorrect) StorybookColors.EmeraldDark else StorybookColors.CoralDeep
                            )

                            if (currentQ.feedback.isNotBlank()) {
                                Text(
                                    text = currentQ.feedback,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = StorybookColors.StoryInk
                                )
                            }

                            CandyButton(
                                onClick = {
                                    if (!wasCorrect) {
                                        outcome = RoundOutcome.WRONG_ANSWER
                                    } else if (currentIndex + 1 >= total) {
                                        outcome = RoundOutcome.WON_ALL
                                    } else {
                                        currentIndex++
                                        revealedOption = null
                                        pendingOption = null
                                        eliminatedIndices = emptySet()
                                        audiencePoll = null
                                        phoneCallMessage = null
                                        justHitSafeHaven = false
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("arena_next_question_button"),
                                topColor = if (wasCorrect) Color(0xFF34D399) else Color(0xFFFFD84D),
                                bottomColor = if (wasCorrect) StorybookColors.EmeraldMain else StorybookColors.GoldMain,
                                borderColor = if (wasCorrect) StorybookColors.EmeraldDark else Color(0xFFE08E00),
                                lipColor = if (wasCorrect) Color(0xFF047857) else Color(0xFF9E5A00),
                                contentPadding = PaddingValues(vertical = 12.dp)
                            ) {
                                Text(
                                    text = when {
                                        !wasCorrect -> "عرض النتيجة النهائية"
                                        currentIndex + 1 >= total -> "استلام الجائزة الكبرى (${formatArabicPoints(earnedPoints)} نقطة) 🏆"
                                        else -> "السؤال التالي (${formatArabicPoints(ladder.getOrElse(currentIndex + 1) { earnedPoints })} نقطة)"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Black,
                                    color = if (wasCorrect) Color.White else Color(0xFF451A03)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Vibrant Prize Ladder Dialog
    if (showLadderDialog) {
        PrizeLadderDialog(
            ladder = ladder,
            currentIndex = currentIndex,
            safeHavens = safeHavens,
            onDismiss = { showLadderDialog = false }
        )
    }

    // Vibrant Walk Away Confirmation Dialog
    if (showWalkAwayConfirm) {
        Dialog(onDismissRequest = { showWalkAwayConfirm = false }) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = StorybookColors.CreamBg,
                border = BorderStroke(3.dp, StorybookColors.GoldMain),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(StorybookColors.GoldSoft)
                            .border(2.dp, StorybookColors.GoldMain, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = StorybookColors.GoldDark, modifier = Modifier.size(36.dp))
                    }
                    Text(
                        text = "انسحاب آمن بالنقاط؟",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Black,
                        color = StorybookColors.StoryNavy
                    )
                    Text(
                        text = "إذا انسحبت الآن ستحتفظ بكامل رصيدك الحالي (${formatArabicPoints(earnedPoints)} نقطة) وتُضاف مباشرةً إلى حسابك!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = StorybookColors.StoryMuted,
                        textAlign = TextAlign.Center
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CandyButton(
                            onClick = { showWalkAwayConfirm = false },
                            modifier = Modifier.weight(1f),
                            topColor = StorybookColors.SkyAccent,
                            bottomColor = StorybookColors.SkyDark,
                            borderColor = StorybookColors.SkyDark,
                            lipColor = StorybookColors.SkyDark
                        ) {
                            Text("أكمل اللعب", color = Color.White, fontWeight = FontWeight.Black)
                        }
                        CandyButton(
                            onClick = {
                                showWalkAwayConfirm = false
                                outcome = RoundOutcome.WALKED_AWAY
                            },
                            modifier = Modifier.weight(1f),
                            topColor = Color(0xFFFFEB55),
                            bottomColor = StorybookColors.GoldMain,
                            borderColor = Color(0xFFE08E00),
                            lipColor = Color(0xFF9E4B00)
                        ) {
                            Text("نعم، انسحب", color = Color(0xFF3E1800), fontWeight = FontWeight.Black)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MillionaireLifelinePill(
    label: String,
    icon: ImageVector?,
    bgColor: Color,
    borderColor: Color,
    used: Boolean,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = if (used) StorybookColors.SubtleSurface else bgColor,
        border = BorderStroke(
            2.dp,
            if (used) StorybookColors.SubtleBorder else borderColor
        ),
        shadowElevation = if (used) 0.dp else 3.dp,
        modifier = modifier
            .height(44.dp)
            .clip(RoundedCornerShape(50))
            .clickable(enabled = enabled, onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .padding(horizontal = 6.dp)
                    .alpha(if (used) 0.35f else 1f)
            ) {
                if (icon != null) {
                    Icon(icon, contentDescription = label, tint = if (used) StorybookColors.StoryMuted else Color.White, modifier = Modifier.size(16.dp))
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Black,
                    color = if (used) StorybookColors.StoryMuted else Color.White,
                    maxLines = 1
                )
            }
            if (used) {
                Canvas(modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 10.dp)) {
                    drawLine(
                        color = StorybookColors.CoralMain,
                        start = Offset(0f, 0f),
                        end = Offset(size.width, size.height),
                        strokeWidth = 5.5f,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = StorybookColors.CoralMain,
                        start = Offset(size.width, 0f),
                        end = Offset(0f, size.height),
                        strokeWidth = 5.5f,
                        cap = StrokeCap.Round
                    )
                }
            }
        }
    }
}

@Composable
private fun AudiencePollPanel(
    percentages: List<Int>,
    eliminated: Set<Int>,
    onDismiss: () -> Unit
) {
    val barGradients = listOf(
        listOf(Color(0xFFFF6B8B), Color(0xFFFF476F)),
        listOf(Color(0xFF2DD4BF), Color(0xFF00BFA5)),
        listOf(Color(0xFF38BDF8), Color(0xFF0099FF)),
        listOf(Color(0xFFA78BFA), Color(0xFF8B5CF6)),
        listOf(Color(0xFFFBBF24), Color(0xFFFF9800))
    )

    ToyCard(
        containerColor = StorybookColors.SurfaceWhite,
        borderColor = StorybookColors.VioletMain,
        lipColor = StorybookColors.VioletDark,
        cornerRadius = 22.dp,
        contentPadding = PaddingValues(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.Groups, contentDescription = null, tint = StorybookColors.VioletDark, modifier = Modifier.size(20.dp))
                    Text(
                        text = "نتائج تصويت الجمهور",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Black,
                        color = StorybookColors.VioletDark
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "إغلاق", tint = StorybookColors.CoralDark, modifier = Modifier.size(18.dp))
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.Bottom
            ) {
                percentages.forEachIndexed { idx, pct ->
                    val isElim = eliminated.contains(idx)
                    val colors = barGradients.getOrElse(idx) { barGradients.first() }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        Text(
                            text = if (isElim) "٠٪" else "${ArabicUtils.toArabicDigits(pct)}٪",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Black,
                            color = StorybookColors.StoryNavy
                        )
                        Spacer(Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .width(30.dp)
                                .fillMaxHeight((pct / 100f).coerceIn(0.06f, 0.72f))
                                .clip(RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp))
                                .background(Brush.verticalGradient(colors))
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = OPTION_LETTERS.getOrElse(idx) { "${idx + 1}" },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Black,
                            color = StorybookColors.StoryNavy
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PhoneFriendPanel(
    friendAvatar: AvatarChoice,
    secondsLeft: Int,
    message: String,
    onDismiss: () -> Unit
) {
    ToyCard(
        containerColor = StorybookColors.EmeraldSoft,
        borderColor = StorybookColors.EmeraldMain,
        lipColor = StorybookColors.EmeraldDark,
        cornerRadius = 22.dp,
        contentPadding = PaddingValues(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AssetImage(
                    assetPath = friendAvatar.assetPath,
                    contentDescription = friendAvatar.displayName,
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                        .border(2.dp, StorybookColors.EmeraldMain, CircleShape)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "اتصال مباشر مع ${friendAvatar.displayName}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Black,
                        color = StorybookColors.EmeraldDark
                    )
                    Surface(
                        shape = CircleShape,
                        color = StorybookColors.GoldSoft,
                        border = BorderStroke(1.dp, StorybookColors.GoldMain)
                    ) {
                        Text(
                            text = "الوقت المتبقي: ${ArabicUtils.toArabicDigits(secondsLeft)} ثانية",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Black,
                            color = StorybookColors.GoldDeep,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "إنهاء المكالمة", tint = StorybookColors.CoralDark, modifier = Modifier.size(18.dp))
                }
            }

            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = StorybookColors.StoryNavy
            )
        }
    }
}

@Composable
private fun PrizeLadderDialog(
    ladder: List<Int>,
    currentIndex: Int,
    safeHavens: Set<Int>,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = StorybookColors.CreamBg,
            border = BorderStroke(3.dp, StorybookColors.GoldMain),
            modifier = Modifier
                .fillMaxWidth(0.90f)
                .verticalScroll(rememberScrollState())
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "سُلَّم النقاط والجوائز",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Black,
                        color = StorybookColors.StoryNavy
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "إغلاق", tint = StorybookColors.CoralDark)
                    }
                }

                for (i in ladder.lastIndex downTo 0) {
                    val isCurrent = i == currentIndex
                    val isPassed = i < currentIndex
                    val isSafe = safeHavens.contains(i) || i == ladder.lastIndex

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = when {
                            isCurrent -> Color(0xFFFFD84D)
                            isPassed -> StorybookColors.EmeraldSoft
                            isSafe -> StorybookColors.VioletSoft
                            else -> StorybookColors.SurfaceWhite
                        },
                        border = BorderStroke(
                            width = if (isCurrent || isSafe) 1.8.dp else 1.dp,
                            color = when {
                                isCurrent -> Color(0xFFE08E00)
                                isPassed -> StorybookColors.EmeraldMain
                                isSafe -> StorybookColors.VioletMain
                                else -> StorybookColors.SubtleBorder
                            }
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = ArabicUtils.toArabicDigits(i + 1),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Black,
                                    color = when {
                                        isCurrent -> Color(0xFF451A03)
                                        isPassed -> StorybookColors.EmeraldDark
                                        isSafe -> StorybookColors.VioletDark
                                        else -> StorybookColors.StoryMuted
                                    }
                                )
                                if (safeHavens.contains(i)) {
                                    Icon(
                                        imageVector = Icons.Rounded.Shield,
                                        contentDescription = "محطة أمان",
                                        tint = if (isCurrent) Color(0xFF451A03) else StorybookColors.VioletDark,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                            Text(
                                text = "${formatArabicPoints(ladder[i])} نقطة",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Black,
                                color = when {
                                    isCurrent -> Color(0xFF451A03)
                                    isPassed -> StorybookColors.EmeraldDark
                                    isSafe -> StorybookColors.VioletDark
                                    else -> StorybookColors.StoryNavy
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MillionaireOutcomeCard(
    outcome: RoundOutcome,
    finalPoints: Int,
    correctCount: Int,
    total: Int,
    safeHavenPoints: Int,
    onPlayAgain: () -> Unit,
    onExit: () -> Unit
) {
    val isGrandWin = outcome == RoundOutcome.WON_ALL
    val isWalkAway = outcome == RoundOutcome.WALKED_AWAY

    ToyCard(
        containerColor = if (isGrandWin) StorybookColors.GoldSoft else if (isWalkAway) StorybookColors.EmeraldSoft else StorybookColors.SkySoft,
        borderColor = if (isGrandWin) StorybookColors.GoldMain else if (isWalkAway) StorybookColors.EmeraldMain else StorybookColors.SkyAccent,
        lipColor = if (isGrandWin) StorybookColors.GoldDark else if (isWalkAway) StorybookColors.EmeraldDark else StorybookColors.SkyDark,
        cornerRadius = 28.dp,
        contentPadding = PaddingValues(22.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(84.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.verticalGradient(
                            if (isGrandWin) listOf(Color(0xFFFFEB55), Color(0xFFFF9800))
                            else if (isWalkAway) listOf(Color(0xFF34D399), StorybookColors.EmeraldDark)
                            else listOf(StorybookColors.SkyAccent, StorybookColors.VioletMain)
                        )
                    )
                    .border(3.dp, Color.White, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isGrandWin || isWalkAway) Icons.Rounded.EmojiEvents else Icons.Rounded.Star,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(46.dp)
                )
            }

            Text(
                text = when {
                    isGrandWin && finalPoints >= 1_000_000 -> "مبارك يا مليونير النقاط! 🏆"
                    isGrandWin -> "علامة كاملة وبطولة رائعة!"
                    isWalkAway -> "قرار حكيم! انسحبت برصيدك بأمان"
                    else -> "انتهت الجولة — محاولة رائعة!"
                },
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Black,
                color = StorybookColors.StoryNavy,
                textAlign = TextAlign.Center
            )

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = StorybookColors.SurfaceWhite,
                border = BorderStroke(2.dp, StorybookColors.GoldMain)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "+${formatArabicPoints(finalPoints)} نقطة",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Black,
                        color = StorybookColors.GoldDeep
                    )
                    Text(
                        text = "أجبت على ${ArabicUtils.toArabicDigits(correctCount)} من ${ArabicUtils.toArabicDigits(total)} سؤالاً",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = StorybookColors.TealDark
                    )
                }
            }

            if (outcome == RoundOutcome.WRONG_ANSWER && safeHavenPoints == 0) {
                Text(
                    text = "تجاوز محطة الأمان الأولى لتحفظ نقاطك المضمونة في الجولة القادمة!",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color = StorybookColors.StoryMuted,
                    textAlign = TextAlign.Center
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CandyButton(
                    onClick = onPlayAgain,
                    modifier = Modifier.weight(1f),
                    topColor = StorybookColors.SkyAccent,
                    bottomColor = StorybookColors.SkyDark,
                    borderColor = StorybookColors.SkyDark,
                    lipColor = StorybookColors.SkyDark
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Text("جولة جديدة", color = Color.White, fontWeight = FontWeight.Black)
                }
                CandyButton(
                    onClick = onExit,
                    modifier = Modifier.weight(1f),
                    topColor = Color(0xFF34D399),
                    bottomColor = StorybookColors.EmeraldMain,
                    borderColor = StorybookColors.EmeraldDark,
                    lipColor = Color(0xFF047857)
                ) {
                    Text("المستويات", color = Color.White, fontWeight = FontWeight.Black)
                }
            }
        }
    }
}

private fun generateAudiencePoll(
    optionCount: Int,
    correctIdx: Int,
    eliminated: Set<Int>,
    difficultyRatio: Float
): List<Int> {
    val active = (0 until optionCount).filter { !eliminated.contains(it) }
    if (active.isEmpty()) return List(optionCount) { 0 }

    val baseCorrect = (74 - (difficultyRatio * 24).toInt()).coerceIn(48, 76)
    val correctShare = (baseCorrect + Random.nextInt(-6, 9)).coerceIn(44, 82)
    val wrongActive = active.filter { it != correctIdx }

    val result = MutableList(optionCount) { 0 }
    if (wrongActive.isEmpty()) {
        result[correctIdx] = 100
        return result
    }

    result[correctIdx] = correctShare
    var remaining = 100 - correctShare
    wrongActive.forEachIndexed { i, optIdx ->
        val share = if (i == wrongActive.lastIndex) {
            remaining
        } else {
            val maxPiece = (remaining - (wrongActive.size - 1 - i)).coerceAtLeast(1)
            val piece = Random.nextInt(1, maxPiece + 1)
            remaining -= piece
            piece
        }
        result[optIdx] = share.coerceAtLeast(0)
    }
    return result
}
