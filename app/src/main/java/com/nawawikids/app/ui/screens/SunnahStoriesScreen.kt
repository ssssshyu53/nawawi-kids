package com.nawawikids.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nawawikids.app.audio.AudioPlaybackState
import com.nawawikids.app.model.Hadith
import com.nawawikids.app.model.HadithDataset
import com.nawawikids.app.model.SunnahBook
import com.nawawikids.app.model.SunnahBookIds
import com.nawawikids.app.model.UserProgress
import com.nawawikids.app.ui.components.AssetImage
import com.nawawikids.app.ui.components.CandyButton
import com.nawawikids.app.ui.components.ToyCard
import com.nawawikids.app.ui.theme.StorybookColors
import com.nawawikids.app.util.ArabicUtils
import java.time.LocalDate

/**
 * Original Sunnah Audio Theater & Illustrated Stories Hub ("واحة الاستماع والحكايات"):
 * - Featured "حديث اليوم" card with poster & lesson
 * - Mini audio player to listen through unlocked books sequentially
 * - Illustrated story cards with 1-tap audio preview or jump into Station to memorize!
 */
@Composable
fun SunnahStoriesScreen(
    books: List<SunnahBook>,
    progress: UserProgress,
    mojamDataset: HadithDataset,
    nawawiDataset: HadithDataset,
    audioState: AudioPlaybackState,
    theaterPlayingKey: Pair<String, Int>?,
    onPlayHadithAudio: (bookId: String, hadith: Hadith) -> Unit,
    onOpenHadithStation: (bookId: String, hadithId: Int) -> Unit
) {
    var selectedBookId by remember { mutableStateOf(SunnahBookIds.MOJAM_SIGHAR) }
    var lockedHint by remember { mutableStateOf<String?>(null) }
    val effectiveSelected = if (progress.isBookUnlocked(selectedBookId)) selectedBookId else SunnahBookIds.MOJAM_SIGHAR
    val activeDataset = if (effectiveSelected == SunnahBookIds.NAWAWI_40) nawawiDataset else mojamDataset

    val todayHadith = remember(mojamDataset) {
        val idx = LocalDate.now().dayOfYear % mojamDataset.hadiths.size.coerceAtLeast(1)
        mojamDataset.hadiths[idx]
    }

    val nowPlayingHadith = remember(theaterPlayingKey, mojamDataset, nawawiDataset) {
        val key = theaterPlayingKey ?: return@remember null
        val ds = if (key.first == SunnahBookIds.NAWAWI_40) nawawiDataset else mojamDataset
        ds.hadiths.firstOrNull { it.id == key.second }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 760.dp),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Hadith of the Day Illustrated Spotlight
        item(key = "hadith_of_day") {
            val isTodayPlaying = theaterPlayingKey == (SunnahBookIds.MOJAM_SIGHAR to todayHadith.id) && audioState.isPlaying
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFFB45309), RoundedCornerShape(28.dp))
                    .padding(bottom = 5.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFFFF9800), Color(0xFFFF5E62))
                        )
                    )
                    .border(1.5.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(28.dp))
                    .padding(16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        AssetImage(
                            assetPath = todayHadith.poster ?: "img/book_guide.png",
                            contentDescription = todayHadith.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(86.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .border(2.5.dp, Color.White, RoundedCornerShape(18.dp))
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Surface(shape = CircleShape, color = Color.White.copy(alpha = 0.22f)) {
                                Text(
                                    text = "حديث اليوم • معجم الصغار",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Black,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                )
                            }
                            Text(
                                text = todayHadith.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Black,
                                color = Color.White
                            )
                            Text(
                                text = todayHadith.meaning,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.92f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CandyButton(
                            onClick = { onPlayHadithAudio(SunnahBookIds.MOJAM_SIGHAR, todayHadith) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("stories_play_today_button"),
                            topColor = Color(0xFFFFEB55),
                            bottomColor = Color(0xFFFFA800),
                            borderColor = Color(0xFFFFF18C),
                            lipColor = Color(0xFFB56600),
                            contentPadding = PaddingValues(vertical = 10.dp)
                        ) {
                            Icon(
                                imageVector = if (isTodayPlaying) Icons.Rounded.Pause else Icons.Rounded.Headphones,
                                contentDescription = null,
                                tint = Color(0xFF451A03),
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (isTodayPlaying) "إيقاف مؤقت" else "استمع الآن",
                                fontWeight = FontWeight.Black,
                                color = Color(0xFF451A03)
                            )
                        }

                        CandyButton(
                            onClick = { onOpenHadithStation(SunnahBookIds.MOJAM_SIGHAR, todayHadith.id) },
                            modifier = Modifier.weight(1f),
                            topColor = Color(0xFF34D399),
                            bottomColor = Color(0xFF059669),
                            borderColor = Color(0xFF6EE7B7),
                            lipColor = Color(0xFF047857),
                            contentPadding = PaddingValues(vertical = 10.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.MenuBook, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                            Text("احفظه الآن", fontWeight = FontWeight.Black, color = Color.White)
                        }
                    }
                }
            }
        }

        // 2. Active Mini Audio Player Bar
        if (nowPlayingHadith != null && theaterPlayingKey != null) {
            item(key = "theater_now_playing") {
                val playBookId = theaterPlayingKey.first
                val playDs = if (playBookId == SunnahBookIds.NAWAWI_40) nawawiDataset else mojamDataset
                val pct = if (audioState.durationSec > 0.1) {
                    (audioState.currentSec / audioState.durationSec).toFloat().coerceIn(0f, 1f)
                } else 0f

                ToyCard(
                    containerColor = StorybookColors.SkySoft,
                    borderColor = StorybookColors.SkyAccent,
                    lipColor = StorybookColors.SkyDark,
                    cornerRadius = 22.dp,
                    contentPadding = PaddingValues(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(StorybookColors.SkyAccent)
                                .clickable { onPlayHadithAudio(playBookId, nowPlayingHadith) },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (audioState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = "تشغيل أو إيقاف",
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "جاري الاستماع: ${nowPlayingHadith.title}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Black,
                                color = StorybookColors.StoryNavy,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            LinearProgressIndicator(
                                progress = { pct },
                                color = StorybookColors.SkyAccent,
                                trackColor = StorybookColors.SurfaceWhite,
                                strokeCap = StrokeCap.Round,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(CircleShape)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(StorybookColors.SurfaceWhite)
                                .border(1.5.dp, StorybookColors.SkyAccent, CircleShape)
                                .clickable {
                                    val nextId = if (nowPlayingHadith.id < playDs.hadiths.size) nowPlayingHadith.id + 1 else 1
                                    playDs.hadiths.firstOrNull { it.id == nextId }?.let { nextH ->
                                        onPlayHadithAudio(playBookId, nextH)
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.SkipNext, contentDescription = "التالي", tint = StorybookColors.SkyDark, modifier = Modifier.size(22.dp))
                        }
                    }
                }
            }
        }

        // 3. Sequential Book Switcher with Custom Book Covers
        item(key = "stories_book_switcher") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    books.filter { it.isAvailable }.forEach { book ->
                        val unlocked = progress.isBookUnlocked(book.id)
                        val active = effectiveSelected == book.id && unlocked
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = if (active) book.accentColor else StorybookColors.SurfaceWhite,
                            border = BorderStroke(
                                1.8.dp,
                                if (active) book.accentDark else if (unlocked) book.accentColor.copy(alpha = 0.45f) else StorybookColors.SubtleBorder
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(18.dp))
                                .clickable {
                                    if (unlocked) {
                                        lockedHint = null
                                        selectedBookId = book.id
                                    } else {
                                        lockedHint = "${book.title}: ${progress.bookUnlockHint(book.id)}"
                                    }
                                }
                                .testTag("stories_book_${book.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                ) {
                                    Image(
                                        painter = painterResource(id = book.coverRes),
                                        contentDescription = book.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .alpha(if (unlocked) 1f else 0.5f)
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
                                        text = book.title,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Black,
                                        color = if (active) Color.White else StorybookColors.StoryNavy,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (unlocked) "${ArabicUtils.toArabicDigits(book.hadithCount)} حديثاً" else "مغلق مؤقتاً",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (active) Color.White.copy(alpha = 0.9f) else StorybookColors.StoryMuted
                                    )
                                }
                            }
                        }
                    }
                }
                AnimatedVisibility(visible = lockedHint != null) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = StorybookColors.GoldSoft,
                        border = BorderStroke(1.5.dp, StorybookColors.GoldMain),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = lockedHint.orEmpty(),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Black,
                            color = StorybookColors.GoldDeep,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }

        // 4. Illustrated Audio & Story Cards
        items(activeDataset.hadiths, key = { "story_${effectiveSelected}_${it.id}" }) { hadith ->
            val isThisPlaying = theaterPlayingKey == (effectiveSelected to hadith.id) && audioState.isPlaying
            ToyCard(
                containerColor = if (isThisPlaying) StorybookColors.TealSoft else StorybookColors.SurfaceWhite,
                borderColor = if (isThisPlaying) StorybookColors.TealMain else StorybookColors.SubtleBorder,
                lipColor = if (isThisPlaying) StorybookColors.TealDark else StorybookColors.SubtleBorder,
                cornerRadius = 22.dp,
                lipHeight = 4.dp,
                contentPadding = PaddingValues(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AssetImage(
                        assetPath = hadith.poster ?: "img/book_guide.png",
                        contentDescription = hadith.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(66.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .border(2.dp, if (isThisPlaying) StorybookColors.TealMain else StorybookColors.GoldBorder, RoundedCornerShape(16.dp))
                            .clickable { onOpenHadithStation(effectiveSelected, hadith.id) }
                    )

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onOpenHadithStation(effectiveSelected, hadith.id) },
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = hadith.header,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Black,
                            color = StorybookColors.CoralDark
                        )
                        Text(
                            text = hadith.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Black,
                            color = StorybookColors.StoryNavy,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = hadith.lessons.firstOrNull() ?: hadith.meaning,
                            style = MaterialTheme.typography.bodySmall,
                            color = StorybookColors.StoryMuted,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(if (isThisPlaying) StorybookColors.CoralMain else StorybookColors.TealMain)
                            .clickable { onPlayHadithAudio(effectiveSelected, hadith) }
                            .testTag("story_play_${effectiveSelected}_${hadith.id}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isThisPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = "استمع للحديث",
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }
        }
    }
}
