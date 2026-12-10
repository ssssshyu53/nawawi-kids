package com.nawawikids.app.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DonutLarge
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nawawikids.app.model.ChapterVisual
import com.nawawikids.app.model.Hadith
import com.nawawikids.app.model.HadithDataset
import com.nawawikids.app.model.HadithProgressRecord
import com.nawawikids.app.model.MapFilter
import com.nawawikids.app.model.StorybookChapters
import com.nawawikids.app.model.UserProgress
import com.nawawikids.app.ui.components.AssetImage
import com.nawawikids.app.ui.components.CandyButton
import com.nawawikids.app.ui.components.StorybookBackground
import com.nawawikids.app.ui.components.ToyCard
import com.nawawikids.app.ui.theme.StorybookColors
import com.nawawikids.app.util.ArabicUtils
import kotlin.math.roundToInt

/**
 * Vibrant, ultra-organized 4-Door World Adventure Hub:
 * 1) Spacious Hero Top Bar (Avatar + Name/Rank + Streak + Stars + Night Mode)
 * 2) Glossy "Continue Adventure" Spotlight Hero Card
 * 3) Colorful 2×2 "أبواب العوالم الأربعة" Illustrated World Doors Grid
 * 4) Selected World Summary & Crisp Stepping-Stone Adventure Path
 * 5) Clean Persistent Bottom Hub Dock (الرحلة • تقدّمي • المكتبة • الشهادة)
 */
@Composable
fun JourneyMapContent(
    dataset: HadithDataset,
    books: List<com.nawawikids.app.model.SunnahBook>,
    progress: UserProgress,
    selectedWorldId: Int,
    mapFilter: MapFilter,
    onSelectBook: (String) -> Unit,
    onSelectWorld: (Int) -> Unit,
    onSelectFilter: (MapFilter) -> Unit,
    onOpenStation: (Int) -> Unit,
    onOpenProfile: () -> Unit,
    onOpenCertificate: () -> Unit,
    onOpenLibrary: () -> Unit
) {
    val total = dataset.hadiths.size.coerceAtLeast(1)
    val doneCount = progress.completedIds.size
    val frontierId = progress.frontierId(total)
    val frontierHadith = remember(dataset, frontierId) {
        dataset.hadiths.firstOrNull { it.id == frontierId } ?: dataset.hadiths.first()
    }

    val activeWorld = StorybookChapters.byId(selectedWorldId, progress.activeBookId)
    val worldHadiths = remember(dataset, selectedWorldId) {
        dataset.hadiths.filter { it.stage == selectedWorldId }
    }
    val filteredHadiths = remember(worldHadiths, mapFilter, progress) {
        when (mapFilter) {
            MapFilter.ALL -> worldHadiths
            MapFilter.IN_PROGRESS -> worldHadiths.filter { progress.isUnlocked(it.id) && !progress.completedIds.contains(it.id) }
            MapFilter.COMPLETED -> worldHadiths.filter { progress.completedIds.contains(it.id) }
            MapFilter.NEEDS_RECITATION -> worldHadiths.filter { progress.isUnlocked(it.id) && !progress.recitedIds.contains(it.id) }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 760.dp),
        contentPadding = PaddingValues(
            start = 14.dp,
            end = 14.dp,
            top = 12.dp,
            bottom = 22.dp
        ),
        verticalArrangement = Arrangement.spacedBy(15.dp)
    ) {
        // 1. Sequential Illustrated Sunnah Books Shelf (each book with its own cover art, unlocks in order)
        item(key = "curriculum_book_switcher") {
            var lockedBookBanner by remember { mutableStateOf<String?>(null) }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "مسار كتب السنة النبوية",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Black,
                        color = StorybookColors.StoryNavy
                    )
                    Surface(
                        shape = CircleShape,
                        color = StorybookColors.VioletSoft,
                        border = BorderStroke(1.5.dp, StorybookColors.VioletBorder),
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable(onClick = onOpenLibrary)
                            .testTag("open_library_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                                contentDescription = "كل الكتب",
                                tint = StorybookColors.VioletDark,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "عرض الكل",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Black,
                                color = StorybookColors.VioletDark
                            )
                        }
                    }
                }

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    itemsIndexed(books, key = { _, b -> b.id }) { idx, book ->
                        val isUnlocked = progress.isBookUnlocked(book.id) && book.isAvailable
                        val selected = book.id == progress.activeBookId && isUnlocked
                        val bDone = if (book.isAvailable) progress.progressForBook(book.id).completedIds.size else 0

                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = when {
                                selected -> book.accentColor
                                isUnlocked -> StorybookColors.SurfaceWhite
                                else -> StorybookColors.SurfaceWhite.copy(alpha = 0.84f)
                            },
                            border = BorderStroke(
                                width = if (selected) 2.5.dp else 1.5.dp,
                                color = when {
                                    selected -> StorybookColors.GoldLight
                                    isUnlocked -> book.accentColor.copy(alpha = 0.55f)
                                    else -> StorybookColors.SubtleBorder
                                }
                            ),
                            shadowElevation = if (selected) 5.dp else 1.dp,
                            modifier = Modifier
                                .width(156.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .clickable {
                                    if (isUnlocked) {
                                        lockedBookBanner = null
                                        onSelectBook(book.id)
                                    } else {
                                        lockedBookBanner = "${book.title}: ${progress.bookUnlockHint(book.id)}"
                                    }
                                }
                                .testTag("switch_book_${book.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(50.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .border(
                                            1.5.dp,
                                            if (selected) Color.White else book.accentColor.copy(alpha = 0.45f),
                                            RoundedCornerShape(14.dp)
                                        )
                                ) {
                                    Image(
                                        painter = painterResource(id = book.coverRes),
                                        contentDescription = book.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .alpha(if (isUnlocked) 1f else 0.55f)
                                    )
                                    if (!isUnlocked) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(Color.Black.copy(alpha = 0.32f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Lock,
                                                contentDescription = "مغلق",
                                                tint = StorybookColors.GoldLight,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }

                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = "كتاب ${ArabicUtils.toArabicDigits(idx + 1)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) Color.White.copy(alpha = 0.85f) else StorybookColors.StoryMuted,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = book.title,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Black,
                                        color = if (selected) Color.White else StorybookColors.StoryNavy,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (isUnlocked) {
                                            "${ArabicUtils.toArabicDigits(bDone)}/${ArabicUtils.toArabicDigits(book.hadithCount)}"
                                        } else if (book.isAvailable) {
                                            "مغلق مؤقتاً"
                                        } else {
                                            "قريباً"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Black,
                                        color = when {
                                            selected -> StorybookColors.GoldLight
                                            isUnlocked -> book.accentDark
                                            else -> StorybookColors.StoryMuted
                                        },
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }

                AnimatedVisibility(visible = lockedBookBanner != null) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = StorybookColors.GoldSoft,
                        border = BorderStroke(1.5.dp, StorybookColors.GoldMain),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = StorybookColors.GoldDeep,
                                modifier = Modifier.size(17.dp)
                            )
                            Text(
                                text = lockedBookBanner.orEmpty(),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Black,
                                color = StorybookColors.GoldDeep
                            )
                        }
                    }
                }
            }
        }

        // 2. Glossy "Continue Adventure" Spotlight Card
        item(key = "hero_spotlight") {
            ContinueAdventureSpotlight(
                frontierHadith = frontierHadith,
                progress = progress,
                doneCount = doneCount,
                total = total,
                onOpenStation = onOpenStation,
                onOpenProfile = onOpenProfile,
                onOpenCertificate = onOpenCertificate
            )
        }

        // 3. 2×2 Illustrated World Doors Grid
        item(key = "world_doors_section") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = if (progress.activeBookId == com.nawawikids.app.model.SunnahBookIds.MOJAM_SIGHAR) {
                                "أبواب حروف معجم الصغار"
                            } else {
                                "أبواب العوالم الأربعة"
                            },
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Black,
                            color = StorybookColors.StoryNavy
                        )
                        Text(
                            text = "اختر باب عالمك لتستكشف محطاته الجميلة",
                            style = MaterialTheme.typography.bodySmall,
                            color = StorybookColors.StoryMuted
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = StorybookColors.VioletSoft,
                        border = BorderStroke(1.5.dp, StorybookColors.VioletBorder)
                    ) {
                        Text(
                            text = "${ArabicUtils.toArabicDigits(progress.totalXp)} XP",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Black,
                            color = StorybookColors.VioletDark,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                        )
                    }
                }

                WorldDoorsGrid(
                    dataset = dataset,
                    progress = progress,
                    selectedWorldId = selectedWorldId,
                    onSelectWorld = onSelectWorld
                )
            }
        }

        // 4. Selected World Banner + Crisp Filter Pills
        item(key = "selected_world_banner") {
            SelectedWorldSummaryCard(
                world = activeWorld,
                worldHadiths = worldHadiths,
                progress = progress,
                activeFilter = mapFilter,
                onSelectFilter = onSelectFilter
            )
        }

        // 5. Stepping-Stone Adventure Timeline Cards
        if (filteredHadiths.isEmpty()) {
            item(key = "empty_filter") {
                ToyCard(containerColor = StorybookColors.SurfaceWhite) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "لا توجد محطات في هذا التصنيف حالياً!",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = StorybookColors.StoryNavy
                        )
                        CandyButton(
                            onClick = { onSelectFilter(MapFilter.ALL) },
                            topColor = activeWorld.light,
                            bottomColor = activeWorld.main,
                            borderColor = activeWorld.dark,
                            lipColor = activeWorld.dark,
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                        ) {
                            Text("اعرض كل محطات الباب", color = Color.White, fontWeight = FontWeight.Black)
                        }
                    }
                }
            }
        } else {
            itemsIndexed(
                items = filteredHadiths,
                key = { _, h -> "milestone_${progress.activeBookId}_${h.id}" }
            ) { index, hadith ->
                val isFirst = index == 0
                val isLast = index == filteredHadiths.lastIndex
                val prevCompleted = if (index > 0) progress.completedIds.contains(filteredHadiths[index - 1].id) else false
                AdventureMilestoneRow(
                    hadith = hadith,
                    world = activeWorld,
                    record = progress.recordFor(hadith.id),
                    isUnlocked = progress.isUnlocked(hadith.id),
                    isCompleted = progress.completedIds.contains(hadith.id),
                    isFrontier = hadith.id == frontierId && !progress.completedIds.contains(hadith.id),
                    isFirst = isFirst,
                    isLast = isLast,
                    prevCompleted = prevCompleted,
                    onClick = { onOpenStation(hadith.id) }
                )
            }
        }

        // 6. Final Treasure Chest Reward Card
        item(key = "treasure_chest") {
            TreasureRewardBanner(
                heroName = progress.heroDisplayName,
                recitedCount = progress.recitedIds.size,
                total = total,
                onOpenCertificate = onOpenCertificate
            )
        }
    }
}

@Composable
private fun ModernHeroTopBar(
    progress: UserProgress,
    doneCount: Int,
    total: Int,
    overallPct: Int,
    topInset: Dp,
    onOpenProfile: () -> Unit,
    onOpenDashboard: () -> Unit,
    onToggleDarkMode: () -> Unit
) {
    Surface(
        color = StorybookColors.TopBarSurface,
        shadowElevation = 4.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(top = topInset)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Spacious Tappable Hero Avatar & Rank Pill
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(22.dp))
                        .background(StorybookColors.SkySoft)
                        .border(1.5.dp, StorybookColors.SkyLight.copy(alpha = 0.7f), RoundedCornerShape(22.dp))
                        .clickable(onClick = onOpenProfile)
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                        .testTag("open_profile_button"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    AssetImage(
                        assetPath = progress.avatarChoice.assetPath,
                        contentDescription = "ملف البطل",
                        modifier = Modifier
                            .size(40.dp)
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
                                text = if (progress.hasSetProfileName) progress.heroDisplayName else "الأربعون النووية",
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
                            text = progress.rank.title,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = StorybookColors.TealDark,
                            maxLines = 1
                        )
                    }
                }

                // Vibrant Streak Pill
                Surface(
                    shape = CircleShape,
                    color = StorybookColors.CoralSoft,
                    border = BorderStroke(1.5.dp, StorybookColors.CoralBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocalFireDepartment,
                            contentDescription = "أيام متتالية",
                            tint = StorybookColors.CoralMain,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = ArabicUtils.toArabicDigits(progress.streakDays),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Black,
                            color = StorybookColors.CoralDeep
                        )
                    }
                }

                // Vibrant Stars Pill (opens Dashboard)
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
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = "النجوم ولوحة التقدّم",
                            tint = StorybookColors.GoldMain,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "${ArabicUtils.toArabicDigits(doneCount)}/${ArabicUtils.toArabicDigits(total)}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Black,
                            color = StorybookColors.GoldDeep
                        )
                    }
                }

                // Clean Night Study Toggle Button (42dp comfortable tap target)
                Box(
                    modifier = Modifier
                        .size(42.dp)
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
                        contentDescription = if (progress.darkMode) "التبديل للوضع النهاري" else "التبديل للوضع الليلي",
                        tint = if (progress.darkMode) StorybookColors.GoldMain else StorybookColors.VioletDark,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Vivid Rainbow-Gradient Journey Progress Line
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
                                    StorybookColors.SkyAccent,
                                    StorybookColors.TealMain,
                                    StorybookColors.GoldMain
                                )
                            )
                        )
                )
            }
        }
    }
}

@Composable
private fun ContinueAdventureSpotlight(
    frontierHadith: Hadith,
    progress: UserProgress,
    doneCount: Int,
    total: Int,
    onOpenStation: (Int) -> Unit,
    onOpenProfile: () -> Unit,
    onOpenCertificate: () -> Unit
) {
    val world = StorybookChapters.byId(frontierHadith.stage, progress.activeBookId)
    val bookLabel = if (progress.activeBookId == com.nawawikids.app.model.SunnahBookIds.NAWAWI_40) "الأربعين النووية" else "معجم الصغار"
    val record = progress.recordFor(frontierHadith.id)
    val allDone = doneCount >= total
    val isDark = StorybookColors.isDarkMode

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (isDark) Color(0xFF0B1426) else Color(0xFF005FA3), RoundedCornerShape(28.dp))
            .padding(bottom = 5.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(
                Brush.linearGradient(
                    if (isDark) listOf(Color(0xFF1A315E), Color(0xFF114B5C))
                    else listOf(Color(0xFF0095FF), Color(0xFF0077CC), Color(0xFF00BFA5))
                )
            )
            .drawBehind {
                // Playful floating light bubbles for vibrant cartoon depth
                drawCircle(
                    color = Color.White.copy(alpha = 0.12f),
                    radius = 74.dp.toPx(),
                    center = Offset(size.width * 0.92f, size.height * 0.15f)
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.08f),
                    radius = 48.dp.toPx(),
                    center = Offset(size.width * 0.08f, size.height * 0.88f)
                )
            }
            .border(
                1.5.dp,
                Color.White.copy(alpha = if (isDark) 0.18f else 0.35f),
                RoundedCornerShape(28.dp)
            )
            .padding(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (progress.hasSetProfileName) {
                            "أهلاً يا ${progress.heroDisplayName}! واصل مغامرتك"
                        } else {
                            "أهلاً بك في رحلة $bookLabel!"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Black,
                        color = Color.White
                    )
                    Text(
                        text = "${world.ord} • ${world.name}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = StorybookColors.GoldLight
                    )
                }

                if (!progress.hasSetProfileName) {
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.22f),
                        border = BorderStroke(1.2.dp, Color.White.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable(onClick = onOpenProfile)
                            .testTag("setup_profile_chip")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = null, tint = StorybookColors.GoldLight, modifier = Modifier.size(14.dp))
                            Text("سجّل اسمك", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Black, color = Color.White)
                        }
                    }
                }
            }

            // Inner Glass Card for Current Active Hadith
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color.White.copy(alpha = 0.16f))
                    .border(1.2.dp, Color.White.copy(alpha = 0.30f), RoundedCornerShape(20.dp))
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AssetImage(
                    assetPath = frontierHadith.poster ?: world.sceneAsset,
                    contentDescription = frontierHadith.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .border(2.dp, Color.White, RoundedCornerShape(16.dp))
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(shape = CircleShape, color = StorybookColors.GoldLight) {
                            Text(
                                text = frontierHadith.header,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Black,
                                color = StorybookColors.GoldButtonInk,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                        Text(
                            text = "المحطة ${ArabicUtils.toArabicDigits(frontierHadith.id)}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White.copy(alpha = 0.90f)
                        )
                    }
                    Text(
                        text = frontierHadith.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Black,
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        StepMiniDot("استمع", record.listened, lightMode = false)
                        StepMiniDot("افهم", record.learned, lightMode = false)
                        StepMiniDot("سمّع", record.memorized, lightMode = false)
                        StepMiniDot("العب", record.quizCompleted, lightMode = false)
                    }
                }
            }

            val allRecited = progress.recitedIds.size >= total
            // Juicy Sunny-Mango Primary CTA
            CandyButton(
                onClick = {
                    if (allDone && allRecited) onOpenCertificate() else onOpenStation(frontierHadith.id)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("continue_journey_button"),
                topColor = if (isDark) Color(0xFFFFCA42) else Color(0xFFFFEB55),
                bottomColor = if (isDark) Color(0xFFE09100) else Color(0xFFFFA800),
                borderColor = if (isDark) Color(0xFFFFC130) else Color(0xFFFFF18C),
                lipColor = Color(0xFFB56600),
                contentColor = StorybookColors.GoldButtonInk,
                contentPadding = PaddingValues(vertical = 13.dp)
            ) {
                Icon(
                    imageVector = if (allDone && allRecited) Icons.Rounded.EmojiEvents else Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = Color(0xFF451A03),
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = when {
                        allDone && allRecited -> "مبارك! افتح شهادة $bookLabel الآن"
                        allDone -> "أكمل تسميع الأحاديث لفتح الشهادة"
                        doneCount == 0 && frontierHadith.id == 1 -> "ابدأ الرحلة من الحديث الأول"
                        else -> "أكمل المحطة ${ArabicUtils.toArabicDigits(frontierHadith.id)}: ${frontierHadith.title}"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Black,
                    color = Color(0xFF451A03),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * 2×2 Colorful "أبواب العوالم الأربعة" Door Portal Grid (inspired by Mujtahid & Amira):
 * All 4 illustrated worlds are immediately visible, vibrant, color-coded, and easy for kids to tap.
 */
@Composable
private fun WorldDoorsGrid(
    dataset: HadithDataset,
    progress: UserProgress,
    selectedWorldId: Int,
    onSelectWorld: (Int) -> Unit
) {
    val rows = StorybookChapters.chaptersForBook(progress.activeBookId).chunked(2)
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        rows.forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                pair.forEach { world ->
                    val worldIds = remember(dataset, world.id) {
                        dataset.hadiths.filter { it.stage == world.id }.map { it.id }
                    }
                    val got = worldIds.count { progress.completedIds.contains(it) }
                    val isSelected = world.id == selectedWorldId
                    val isOpen = worldIds.firstOrNull()?.let { progress.isUnlocked(it) } ?: true

                    WorldDoorCard(
                        world = world,
                        completedCount = got,
                        totalInWorld = worldIds.size,
                        isSelected = isSelected,
                        isOpen = isOpen,
                        onClick = { onSelectWorld(world.id) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("world_card_${world.id}")
                    )
                }
            }
        }
    }
}

@Composable
private fun WorldDoorCard(
    world: ChapterVisual,
    completedCount: Int,
    totalInWorld: Int,
    isSelected: Boolean,
    isOpen: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(24.dp)
    val lipColor = if (StorybookColors.isDarkMode) StorybookColors.LockedLip else world.dark
    val borderCol = if (isSelected) StorybookColors.GoldLight else world.main

    Box(
        modifier = modifier
            .height(132.dp)
            .background(lipColor, shape)
            .padding(bottom = if (isSelected) 5.dp else 4.dp)
            .clip(shape)
            .border(
                width = if (isSelected) 3.dp else 2.dp,
                color = borderCol,
                shape = shape
            )
            .clickable(onClick = onClick)
    ) {
        AssetImage(
            assetPath = world.sceneAsset,
            contentDescription = world.name,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        // Rich color-tinted bottom scrim so world artwork stays vivid while text stays 100% readable
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to world.dark.copy(alpha = 0.12f),
                        0.45f to Color.Black.copy(alpha = 0.28f),
                        1.0f to world.dark.copy(alpha = 0.90f)
                    )
                )
        )

        // Top row: Door pill + Star counter
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = world.main,
                border = BorderStroke(1.2.dp, Color.White.copy(alpha = 0.75f))
            ) {
                Text(
                    text = world.ord,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Black,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }

            Surface(
                shape = CircleShape,
                color = if (StorybookColors.isDarkMode) Color(0xFF131D35).copy(alpha = 0.92f) else Color.White.copy(alpha = 0.95f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Icon(
                        imageVector = if (!isOpen) Icons.Rounded.Lock else Icons.Rounded.Star,
                        contentDescription = null,
                        tint = if (!isOpen) StorybookColors.LockedInk else StorybookColors.GoldMain,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "${ArabicUtils.toArabicDigits(completedCount)}/${ArabicUtils.toArabicDigits(totalInWorld)}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Black,
                        color = StorybookColors.StoryInk
                    )
                }
            }
        }

        // Bottom: World title, range & active indicator
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = world.name,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Black,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "الأحاديث ${world.shortRange}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = StorybookColors.GoldLight
                )
                if (isSelected) {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(StorybookColors.GoldLight),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "مختار",
                            tint = StorybookColors.GoldButtonInk,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SelectedWorldSummaryCard(
    world: ChapterVisual,
    worldHadiths: List<Hadith>,
    progress: UserProgress,
    activeFilter: MapFilter,
    onSelectFilter: (MapFilter) -> Unit
) {
    val got = worldHadiths.count { progress.completedIds.contains(it.id) }
    val pct = if (worldHadiths.isEmpty()) 0f else got.toFloat() / worldHadiths.size.toFloat()

    AnimatedContent(targetState = world, label = "worldSwitch") { w ->
        ToyCard(
            containerColor = w.bg,
            borderColor = w.border,
            lipColor = w.border,
            cornerRadius = 24.dp,
            lipHeight = 4.dp,
            contentPadding = PaddingValues(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AssetImage(
                    assetPath = w.guideAsset,
                    contentDescription = null,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(StorybookColors.SurfaceWhite)
                        .border(2.5.dp, w.main, CircleShape)
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = w.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Black,
                            color = w.ink
                        )
                        Surface(shape = CircleShape, color = w.main) {
                            Text(
                                text = "${ArabicUtils.toArabicDigits(got)} / ${ArabicUtils.toArabicDigits(worldHadiths.size)}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Black,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = w.story,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (StorybookColors.isDarkMode) StorybookColors.StoryMuted else w.ink.copy(alpha = 0.88f)
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            // World Progress Bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(CircleShape)
                    .background(StorybookColors.SurfaceWhite)
                    .border(1.5.dp, w.border, CircleShape)
                    .padding(2.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(pct.coerceAtLeast(if (got > 0) 0.05f else 0f))
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(Brush.horizontalGradient(listOf(w.main, w.light)))
                )
            }

            Spacer(Modifier.height(10.dp))

            // Quick Filter Chips
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(MapFilter.entries) { filter ->
                    val selected = filter == activeFilter
                    Surface(
                        shape = CircleShape,
                        color = if (selected) w.main else StorybookColors.SurfaceWhite,
                        border = BorderStroke(1.5.dp, if (selected) w.dark else w.border),
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { onSelectFilter(filter) }
                            .testTag("map_filter_${filter.name}")
                    ) {
                        Text(
                            text = filter.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Black,
                            color = if (selected) Color.White else StorybookColors.StoryInk,
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Crisp Stepping-Stone Adventure Milestone Row with vibrant color-coded node spine
 * and pure-white glossy Hadith cards.
 */
@Composable
private fun AdventureMilestoneRow(
    hadith: Hadith,
    world: ChapterVisual,
    record: HadithProgressRecord,
    isUnlocked: Boolean,
    isCompleted: Boolean,
    isFrontier: Boolean,
    isFirst: Boolean,
    isLast: Boolean,
    prevCompleted: Boolean,
    onClick: () -> Unit
) {
    val infinite = rememberInfiniteTransition(label = "beaconPulse")
    val beaconScale by infinite.animateFloat(
        initialValue = 1f,
        targetValue = if (isFrontier) 1.08f else 1f,
        animationSpec = infiniteRepeatable(tween(750), RepeatMode.Reverse),
        label = "beacon"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Vertical Glowing Spine + Medallion Node
        Box(
            modifier = Modifier
                .width(56.dp)
                .fillMaxHeight(),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val solidStroke = 6.dp.toPx()
                val dashEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 12f), 0f)

                if (!isFirst) {
                    drawLine(
                        color = if (prevCompleted || isCompleted) world.main else world.border,
                        start = Offset(cx, 0f),
                        end = Offset(cx, cy),
                        strokeWidth = if (prevCompleted || isCompleted) solidStroke else 4.dp.toPx(),
                        cap = StrokeCap.Round,
                        pathEffect = if (prevCompleted || isCompleted) null else dashEffect
                    )
                }
                if (!isLast) {
                    drawLine(
                        color = if (isCompleted) world.main else world.border,
                        start = Offset(cx, cy),
                        end = Offset(cx, size.height),
                        strokeWidth = if (isCompleted) solidStroke else 4.dp.toPx(),
                        cap = StrokeCap.Round,
                        pathEffect = if (isCompleted) null else dashEffect
                    )
                }
            }

            val nodeLip = when {
                !isUnlocked -> StorybookColors.LockedLip
                isCompleted -> StorybookColors.GoldLip
                else -> world.dark
            }
            val nodeBrush = when {
                !isUnlocked -> Brush.verticalGradient(listOf(StorybookColors.LockedBg, StorybookColors.LockedBg))
                isCompleted -> Brush.verticalGradient(listOf(StorybookColors.GoldLight, StorybookColors.GoldMain))
                isFrontier -> Brush.verticalGradient(
                    if (StorybookColors.isDarkMode) listOf(world.main, world.dark)
                    else listOf(world.light, world.main)
                )
                else -> Brush.verticalGradient(listOf(StorybookColors.SurfaceWhite, world.bg))
            }

            Box(
                modifier = Modifier
                    .size(if (isFrontier) 50.dp else 46.dp)
                    .scale(beaconScale)
                    .background(nodeLip, CircleShape)
                    .padding(bottom = 3.dp)
                    .clip(CircleShape)
                    .background(nodeBrush, CircleShape)
                    .border(
                        width = if (isFrontier) 2.5.dp else 2.dp,
                        color = if (isUnlocked) Color.White else StorybookColors.LockedBg,
                        shape = CircleShape
                    )
                    .clickable(enabled = isUnlocked, onClick = onClick),
                contentAlignment = Alignment.Center
            ) {
                when {
                    !isUnlocked -> Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = "مغلقة",
                        tint = StorybookColors.LockedInk,
                        modifier = Modifier.size(18.dp)
                    )
                    isCompleted -> Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = "مكتملة",
                        tint = StorybookColors.GoldButtonInk,
                        modifier = Modifier.size(24.dp)
                    )
                    else -> Text(
                        text = ArabicUtils.toArabicDigits(hadith.id),
                        color = if (isFrontier) Color.White else world.ink,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }
        }

        Spacer(Modifier.width(8.dp))

        // Crisp, Bright Station Milestone Card
        val cardBg = when {
            !isUnlocked -> StorybookColors.LockedBg
            else -> StorybookColors.SurfaceWhite
        }
        val cardBorder = when {
            !isUnlocked -> StorybookColors.SubtleBorder
            isFrontier -> world.main
            isCompleted -> StorybookColors.GoldMain
            else -> world.border
        }
        val cardLip = when {
            !isUnlocked -> StorybookColors.LockedLip
            StorybookColors.isDarkMode -> StorybookColors.LockedLip
            isFrontier -> world.dark
            isCompleted -> StorybookColors.GoldBorder
            else -> world.border.copy(alpha = 0.7f)
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .padding(vertical = 4.dp)
                .background(cardLip, RoundedCornerShape(22.dp))
                .padding(bottom = if (isUnlocked) 4.dp else 2.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(cardBg)
                .border(if (isFrontier) 2.dp else 1.5.dp, cardBorder, RoundedCornerShape(22.dp))
                .clickable(enabled = isUnlocked, onClick = onClick)
                .minimumInteractiveComponentSize()
                .testTag("station_node_${hadith.id}")
                .padding(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (!hadith.poster.isNullOrBlank()) {
                        AssetImage(
                            assetPath = hadith.poster,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(54.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .border(1.5.dp, cardBorder, RoundedCornerShape(14.dp))
                        )
                    }

                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = hadith.header,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Black,
                                color = if (isUnlocked) world.ink else StorybookColors.LockedInk
                            )
                            if (isFrontier) {
                                Surface(shape = CircleShape, color = world.main) {
                                    Text(
                                        text = "محطتك الآن",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Black,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            } else if (isCompleted) {
                                Surface(shape = CircleShape, color = StorybookColors.EmeraldSoft) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = StorybookColors.EmeraldDark, modifier = Modifier.size(12.dp))
                                        Text("مكتمل", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Black, color = StorybookColors.EmeraldDark)
                                    }
                                }
                            }
                        }

                        Text(
                            text = hadith.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Black,
                            color = if (isUnlocked) StorybookColors.StoryInk else StorybookColors.LockedInk,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (isUnlocked) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(if (isFrontier) world.main else world.bg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = "افتح الحديث",
                                tint = if (isFrontier) Color.White else world.dark,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                if (isUnlocked) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            StepMiniDot("استمع", record.listened, lightMode = true)
                            StepMiniDot("افهم", record.learned, lightMode = true)
                            StepMiniDot("سمّع", record.memorized, lightMode = true)
                            StepMiniDot("العب", record.quizCompleted, lightMode = true)
                        }

                        if (record.bestRecitationAccuracy > 0) {
                            Surface(
                                shape = CircleShape,
                                color = StorybookColors.VioletSoft,
                                border = BorderStroke(1.dp, StorybookColors.VioletBorder)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Icon(Icons.Rounded.Mic, contentDescription = null, tint = StorybookColors.VioletDark, modifier = Modifier.size(11.dp))
                                    Text(
                                        text = "${ArabicUtils.toArabicDigits(record.bestRecitationAccuracy)}٪",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Black,
                                        color = StorybookColors.VioletDark
                                    )
                                }
                            }
                        } else if (record.puzzleCompleted || record.vocabCompleted) {
                            Icon(
                                imageVector = Icons.Rounded.Extension,
                                contentDescription = "لعبة منجزة",
                                tint = StorybookColors.TealMain,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                } else {
                    Text(
                        text = "أكمل المحطة السابقة لفتح هذا الحديث",
                        style = MaterialTheme.typography.labelSmall,
                        color = StorybookColors.LockedInk
                    )
                }
            }
        }
    }
}

@Composable
private fun StepMiniDot(label: String, done: Boolean, lightMode: Boolean) {
    val bg = when {
        done && lightMode -> StorybookColors.EmeraldSoft
        done && !lightMode -> StorybookColors.EmeraldMain
        lightMode -> StorybookColors.SubtleSurface
        else -> Color.White.copy(alpha = 0.18f)
    }
    val textCol = when {
        done && lightMode -> StorybookColors.EmeraldDark
        done && !lightMode -> Color.White
        lightMode -> StorybookColors.StoryMuted
        else -> Color.White.copy(alpha = 0.85f)
    }

    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(bg)
            .padding(horizontal = 6.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        if (done) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = textCol,
                modifier = Modifier.size(10.dp)
            )
        }
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = textCol
        )
    }
}

@Composable
private fun TreasureRewardBanner(
    heroName: String,
    recitedCount: Int,
    total: Int,
    onOpenCertificate: () -> Unit
) {
    val left = (total - recitedCount).coerceAtLeast(0)
    ToyCard(
        containerColor = if (StorybookColors.isDarkMode) StorybookColors.GoldSoft else Color(0xFFFFF8DC),
        borderColor = StorybookColors.GoldMain,
        lipColor = StorybookColors.GoldBorder,
        contentPadding = PaddingValues(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Brush.verticalGradient(listOf(StorybookColors.GoldLight, StorybookColors.GoldMain)))
                    .border(2.dp, Color.White, RoundedCornerShape(18.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (left == 0) Icons.Rounded.AutoAwesome else Icons.Rounded.EmojiEvents,
                    contentDescription = "صندوق الكنز",
                    tint = StorybookColors.GoldButtonInk,
                    modifier = Modifier.size(30.dp)
                )
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = "صندوق الكنز وشهادة البطل",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Black,
                    color = StorybookColors.GoldDeep
                )
                Text(
                    text = if (left <= 0) {
                        "مبارك يا $heroName! أتممت تسميع الـ ${ArabicUtils.toArabicDigits(total)} حديثاً — خذ شهادتك الآن!"
                    } else {
                        "بقي لك تسميع ${ArabicUtils.toArabicDigits(left)} حديثاً لفتح شهادتك الرسمية باسمك."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = StorybookColors.StoryMuted
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        CandyButton(
            onClick = onOpenCertificate,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("treasure_certificate_button"),
            topColor = Color(0xFFFF6B8B),
            bottomColor = StorybookColors.CoralMain,
            borderColor = StorybookColors.CoralDark,
            lipColor = StorybookColors.CoralDeep,
            contentPadding = PaddingValues(vertical = 11.dp)
        ) {
            Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = StorybookColors.GoldLight, modifier = Modifier.size(18.dp))
            Text("عرض شهادة البطل", fontWeight = FontWeight.Black, color = Color.White)
        }
    }
}

/**
 * Clean, colorful 4-tab Home Navigation Dock (الرحلة • تقدّمي • المكتبة • الشهادة)
 * replacing cramped top-bar icon clutter with joyful, child-friendly 48dp+ touch targets.
 */
@Composable
private fun HomeHubBottomBar(
    memorizedCount: Int,
    total: Int,
    onOpenDashboard: () -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenCertificate: () -> Unit
) {
    Surface(
        color = StorybookColors.TopBarSurface,
        shadowElevation = 12.dp,
        border = BorderStroke(1.dp, StorybookColors.SubtleBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            HomeHubDockItem(
                label = "الرحلة",
                icon = Icons.Rounded.Explore,
                accent = StorybookColors.SkyAccent,
                darkAccent = StorybookColors.SkyDark,
                selected = true,
                badge = null,
                onClick = {},
                modifier = Modifier
                    .weight(1f)
                    .testTag("home_nav_journey")
            )
            HomeHubDockItem(
                label = "تقدّمي",
                icon = Icons.Rounded.DonutLarge,
                accent = StorybookColors.VioletMain,
                darkAccent = StorybookColors.VioletDark,
                selected = false,
                badge = if (memorizedCount > 0) "${ArabicUtils.toArabicDigits(memorizedCount)}/${ArabicUtils.toArabicDigits(total)}" else null,
                onClick = onOpenDashboard,
                modifier = Modifier
                    .weight(1f)
                    .testTag("open_dashboard_button")
            )
            HomeHubDockItem(
                label = "المكتبة",
                icon = Icons.AutoMirrored.Rounded.MenuBook,
                accent = StorybookColors.TealMain,
                darkAccent = StorybookColors.TealDark,
                selected = false,
                badge = null,
                onClick = onOpenLibrary,
                modifier = Modifier
                    .weight(1f)
                    .testTag("open_library_button")
            )
            HomeHubDockItem(
                label = "الشهادة",
                icon = Icons.Rounded.EmojiEvents,
                accent = StorybookColors.CoralMain,
                darkAccent = StorybookColors.CoralDark,
                selected = false,
                badge = null,
                onClick = onOpenCertificate,
                modifier = Modifier
                    .weight(1f)
                    .testTag("header_certificate_button")
            )
        }
    }
}

@Composable
private fun HomeHubDockItem(
    label: String,
    icon: ImageVector,
    accent: Color,
    darkAccent: Color,
    selected: Boolean,
    badge: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg = if (selected) accent else accent.copy(alpha = if (StorybookColors.isDarkMode) 0.16f else 0.10f)
    val contentCol = if (selected) Color.White else darkAccent

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(18.dp))
            .background(bg)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) darkAccent else accent.copy(alpha = 0.25f),
                shape = RoundedCornerShape(18.dp)
            )
            .clickable(enabled = !selected, onClick = onClick)
            .padding(vertical = 7.dp, horizontal = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Box {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = contentCol,
                    modifier = Modifier.size(21.dp)
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Black,
                    color = contentCol,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!badge.isNullOrBlank()) {
                    Text(
                        text = badge,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = accent,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
