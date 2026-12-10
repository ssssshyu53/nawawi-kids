package com.nawawikids.app.ui.screens

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.nawawikids.app.audio.AudioPlaybackState
import com.nawawikids.app.model.AppMainTab
import com.nawawikids.app.model.Exercise
import com.nawawikids.app.model.Hadith
import com.nawawikids.app.model.HadithDataset
import com.nawawikids.app.model.MapFilter
import com.nawawikids.app.model.SunnahBook
import com.nawawikids.app.model.SunnahBookIds
import com.nawawikids.app.model.UserProgress
import com.nawawikids.app.ui.components.AssetImage
import com.nawawikids.app.ui.components.StorybookBackground
import com.nawawikids.app.ui.theme.StorybookColors
import com.nawawikids.app.util.ArabicUtils
import kotlin.math.roundToInt

/**
 * Unified 5-Section Playful Hub for "السنة النبوية للأطفال":
 * - ادرس (Curriculum Journey: معجم الصغار -> الأربعون النووية)
 * - المسابقات (من سيربح مليون حسنة؟)
 * - طبّق (خطة الحفظ الـ ٧ اليومية + الأعمال الصالحة)
 * - التلوين (مرسم السنة للتلوين)
 * - الاستماع (واحة الاستماع والحكايات + حديث اليوم)
 */
@Composable
fun SunnahMainHubScreen(
    activeTab: AppMainTab,
    activeDataset: HadithDataset,
    mojamDataset: HadithDataset,
    nawawiDataset: HadithDataset,
    mojamIntroQuestions: List<Exercise>,
    books: List<SunnahBook>,
    progress: UserProgress,
    selectedWorldId: Int,
    mapFilter: MapFilter,
    audioState: AudioPlaybackState,
    theaterPlayingKey: Pair<String, Int>?,
    onSelectMainTab: (AppMainTab) -> Unit,
    onSelectBook: (String) -> Unit,
    onSelectWorld: (Int) -> Unit,
    onSelectFilter: (MapFilter) -> Unit,
    onOpenStation: (bookId: String, hadithId: Int) -> Unit,
    onOpenProfile: () -> Unit,
    onOpenDashboard: () -> Unit,
    onOpenCertificate: () -> Unit,
    onOpenLibrary: () -> Unit,
    onToggleDarkMode: () -> Unit,
    onQuizArenaReward: (levelKey: String?, hasanatEarned: Int, isDailyQuestion: Boolean) -> Unit,
    onTogglePlanStep: (Int) -> Unit,
    onToggleDeed: (Int) -> Unit,
    onPlayTheaterAudio: (bookId: String, hadith: Hadith) -> Unit,
    onCorrectSfx: () -> Unit,
    onWrongSfx: () -> Unit,
    onUnlockSfx: () -> Unit
) {
    val total = activeDataset.hadiths.size.coerceAtLeast(1)
    val doneCount = progress.completedIds.size
    val overallPct = ((doneCount.toFloat() / total.toFloat()) * 100f).roundToInt().coerceIn(0, 100)
    val statusPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    val frontierId = progress.frontierId(total)
    val todayHadith = activeDataset.hadiths.firstOrNull { it.id == frontierId } ?: activeDataset.hadiths.first()

    StorybookBackground {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Hero Bar across all main tabs
            SunnahHubTopBar(
                progress = progress,
                doneCount = doneCount,
                total = total,
                overallPct = overallPct,
                topInset = statusPadding,
                onOpenProfile = onOpenProfile,
                onOpenDashboard = onOpenDashboard,
                onOpenCertificate = onOpenCertificate,
                onToggleDarkMode = onToggleDarkMode
            )

            // Main Section Content
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.TopCenter
            ) {
                Crossfade(targetState = activeTab, label = "mainHubTab") { tab ->
                    when (tab) {
                        AppMainTab.STUDY -> {
                            JourneyMapContent(
                                dataset = activeDataset,
                                books = books,
                                progress = progress,
                                selectedWorldId = selectedWorldId,
                                mapFilter = mapFilter,
                                onSelectBook = onSelectBook,
                                onSelectWorld = onSelectWorld,
                                onSelectFilter = onSelectFilter,
                                onOpenStation = { id -> onOpenStation(progress.activeBookId, id) },
                                onOpenProfile = onOpenProfile,
                                onOpenCertificate = onOpenCertificate,
                                onOpenLibrary = onOpenLibrary
                            )
                        }

                        AppMainTab.QUIZ_ARENA -> {
                            SunnahQuizArenaScreen(
                                books = books,
                                mojamDataset = mojamDataset,
                                nawawiDataset = nawawiDataset,
                                mojamIntroQuestions = mojamIntroQuestions,
                                progress = progress,
                                onQuizReward = onQuizArenaReward,
                                onCorrectSfx = onCorrectSfx,
                                onWrongSfx = onWrongSfx
                            )
                        }

                        AppMainTab.PRACTICE -> {
                            DailyPracticeScreen(
                                todayHadith = todayHadith,
                                progress = progress,
                                onTogglePlanStep = onTogglePlanStep,
                                onToggleDeed = onToggleDeed,
                                onOpenTodayHadith = { id -> onOpenStation(progress.activeBookId, id) }
                            )
                        }

                        AppMainTab.COLORING -> {
                            SunnahColoringScreen(
                                books = books,
                                progress = progress,
                                mojamDataset = mojamDataset,
                                nawawiDataset = nawawiDataset,
                                onPlaySparkleSfx = onUnlockSfx
                            )
                        }

                        AppMainTab.STORIES -> {
                            SunnahStoriesScreen(
                                books = books,
                                progress = progress,
                                mojamDataset = mojamDataset,
                                nawawiDataset = nawawiDataset,
                                audioState = audioState,
                                theaterPlayingKey = theaterPlayingKey,
                                onPlayHadithAudio = onPlayTheaterAudio,
                                onOpenHadithStation = onOpenStation
                            )
                        }
                    }
                }
            }

            // Original Playful 5-Tab Sunnah Bottom Navigation Dock
            SunnahFiveTabDock(
                activeTab = activeTab,
                onSelectTab = onSelectMainTab
            )
        }
    }
}

@Composable
private fun SunnahHubTopBar(
    progress: UserProgress,
    doneCount: Int,
    total: Int,
    overallPct: Int,
    topInset: Dp,
    onOpenProfile: () -> Unit,
    onOpenDashboard: () -> Unit,
    onOpenCertificate: () -> Unit,
    onToggleDarkMode: () -> Unit
) {
    val activeBookTitle = if (progress.activeBookId == SunnahBookIds.NAWAWI_40) "الأربعون النووية" else "معجم الصغار"

    Surface(
        color = StorybookColors.TopBarSurface,
        shadowElevation = 4.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(top = topInset)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                // Hero Avatar + Name & Active Book Pill
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(22.dp))
                        .background(StorybookColors.SkySoft)
                        .border(1.5.dp, StorybookColors.SkyLight.copy(alpha = 0.7f), RoundedCornerShape(22.dp))
                        .clickable(onClick = onOpenProfile)
                        .padding(horizontal = 8.dp, vertical = 5.dp)
                        .testTag("open_profile_button"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AssetImage(
                        assetPath = progress.avatarChoice.assetPath,
                        contentDescription = "ملف البطل",
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                            .border(2.dp, StorybookColors.GoldMain, CircleShape)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = if (progress.hasSetProfileName) progress.heroDisplayName else "السنة للأطفال",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Black,
                                color = StorybookColors.StoryNavy,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "تعديل الملف",
                                tint = StorybookColors.SkyAccent,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                        Text(
                            text = "$activeBookTitle • ${progress.rank.title}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = StorybookColors.TealDark,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Streak Pill
                Surface(
                    shape = CircleShape,
                    color = StorybookColors.CoralSoft,
                    border = BorderStroke(1.5.dp, StorybookColors.CoralBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocalFireDepartment,
                            contentDescription = "أيام متتالية",
                            tint = StorybookColors.CoralMain,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = ArabicUtils.toArabicDigits(progress.streakDays),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Black,
                            color = StorybookColors.CoralDeep
                        )
                    }
                }

                // Stars Pill -> Dashboard
                Surface(
                    shape = CircleShape,
                    color = StorybookColors.GoldSoft,
                    border = BorderStroke(1.5.dp, StorybookColors.GoldMain),
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(onClick = onOpenDashboard)
                        .testTag("stars_open_dashboard_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = "النجوم ولوحة التقدّم",
                            tint = StorybookColors.GoldMain,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "${ArabicUtils.toArabicDigits(doneCount)}/${ArabicUtils.toArabicDigits(total)}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Black,
                            color = StorybookColors.GoldDeep
                        )
                    }
                }

                // Certificate Trophy Icon Button
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(StorybookColors.GoldSoft)
                        .border(1.5.dp, StorybookColors.GoldMain, CircleShape)
                        .clickable(onClick = onOpenCertificate)
                        .testTag("header_certificate_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EmojiEvents,
                        contentDescription = "شهادات البطل",
                        tint = StorybookColors.GoldDeep,
                        modifier = Modifier.size(20.dp)
                    )
                }

                // Night Mode Toggle
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(if (progress.darkMode) StorybookColors.GoldSoft else StorybookColors.VioletSoft)
                        .border(
                            1.5.dp,
                            if (progress.darkMode) StorybookColors.GoldMain else StorybookColors.VioletBorder,
                            CircleShape
                        )
                        .clickable(onClick = onToggleDarkMode)
                        .testTag("toggle_dark_mode_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (progress.darkMode) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                        contentDescription = if (progress.darkMode) "الوضع النهاري" else "الوضع الليلي",
                        tint = if (progress.darkMode) StorybookColors.GoldMain else StorybookColors.VioletDark,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }

            // Rainbow Journey Progress Line
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .background(StorybookColors.SubtleSurface)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth((overallPct / 100f).coerceAtLeast(if (doneCount > 0) 0.03f else 0f))
                        .fillMaxHeight()
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    StorybookColors.CoralMain,
                                    StorybookColors.GoldMain,
                                    StorybookColors.TealMain,
                                    StorybookColors.SkyAccent
                                )
                            )
                        )
                )
            }
        }
    }
}

private data class DockTabSpec(
    val tab: AppMainTab,
    val icon: ImageVector,
    val accent: Color,
    val darkAccent: Color,
    val softTint: Color
)

/**
 * Playful rounded 5-tab floating bottom dock tailored originally to our Prophetic Sunnah app:
 * ادرس • المسابقات • طبّق • التلوين • الاستماع
 */
@Composable
private fun SunnahFiveTabDock(
    activeTab: AppMainTab,
    onSelectTab: (AppMainTab) -> Unit
) {
    val specs = listOf(
        DockTabSpec(AppMainTab.STUDY, Icons.AutoMirrored.Rounded.MenuBook, Color(0xFF0099FF), Color(0xFF0066B8), Color(0xFFE3F4FF)),
        DockTabSpec(AppMainTab.QUIZ_ARENA, Icons.Rounded.SportsEsports, Color(0xFF8B5CF6), Color(0xFF6D28D9), Color(0xFFF3EDFF)),
        DockTabSpec(AppMainTab.PRACTICE, Icons.Rounded.AutoAwesome, Color(0xFF10B981), Color(0xFF047857), Color(0xFFE6FAF3)),
        DockTabSpec(AppMainTab.COLORING, Icons.Rounded.Brush, Color(0xFFFF476F), Color(0xFFD81B4A), Color(0xFFFFEBF0)),
        DockTabSpec(AppMainTab.STORIES, Icons.Rounded.Headphones, Color(0xFFFF9800), Color(0xFFD96B00), Color(0xFFFFF4DC))
    )

    Surface(
        color = StorybookColors.TopBarSurface,
        shadowElevation = 14.dp,
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
        border = BorderStroke(1.5.dp, StorybookColors.SubtleBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            specs.forEach { spec ->
                val selected = spec.tab == activeTab
                val pillBg = when {
                    selected && StorybookColors.isDarkMode -> spec.accent.copy(alpha = 0.28f)
                    selected -> spec.softTint
                    else -> Color.Transparent
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(18.dp))
                        .background(pillBg)
                        .then(
                            if (selected) {
                                Modifier.border(1.8.dp, spec.accent, RoundedCornerShape(18.dp))
                            } else {
                                Modifier
                            }
                        )
                        .clickable { onSelectTab(spec.tab) }
                        .padding(vertical = 6.dp, horizontal = 2.dp)
                        .testTag("main_tab_${spec.tab.name}"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(if (selected) spec.accent else spec.accent.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = spec.icon,
                            contentDescription = spec.tab.label,
                            tint = if (selected) Color.White else spec.accent,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Text(
                        text = spec.tab.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (selected) FontWeight.Black else FontWeight.Bold,
                        color = if (selected) {
                            if (StorybookColors.isDarkMode) Color.White else spec.darkAccent
                        } else {
                            StorybookColors.StoryMuted
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
