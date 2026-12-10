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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.nawawikids.app.model.SunnahBook
import com.nawawikids.app.model.UserProgress
import com.nawawikids.app.ui.components.RibbonBadge
import com.nawawikids.app.ui.components.ToyCard
import com.nawawikids.app.ui.theme.StorybookColors
import com.nawawikids.app.util.ArabicUtils

/**
 * Full Prophetic Sunnah Sequential Curriculum Library with bespoke book covers:
 * 1) معجم الصغار (مفتوح للبدء)
 * 2) الأربعون النووية (يفتح تلقائياً بعد إتمام معجم الصغار)
 * 3) عمدة الأحكام (قريباً — بعد الأربعين النووية)
 * 4) رياض الصالحين (قريباً — بعد عمدة الأحكام)
 * 5) جوامع الأخبار (قريباً — بعد رياض الصالحين)
 */
@Composable
fun SunnahLibraryDialog(
    books: List<SunnahBook>,
    progress: UserProgress,
    onSelectBook: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var lockedNotice by remember { mutableStateOf<String?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = StorybookColors.CreamBg,
            border = BorderStroke(3.dp, StorybookColors.TealMain),
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .verticalScroll(rememberScrollState())
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    RibbonBadge(
                        text = "مكتبة السنة المتدرّجة",
                        topColor = StorybookColors.TealMain,
                        bottomColor = StorybookColors.TealButtonBottom,
                        borderColor = StorybookColors.TealButtonBorder
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_library_dialog_button")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "إغلاق", tint = StorybookColors.CoralDark)
                    }
                }

                Text(
                    text = "تُفتح الكتب تباعاً خطوة بخطوة: أتمّ «معجم الصغار» أولاً ليُفتح لك كتاب «الأربعين النووية» ثم بقية السلسلة!",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color = StorybookColors.StoryMuted
                )

                AnimatedVisibility(visible = lockedNotice != null) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = StorybookColors.GoldSoft,
                        border = BorderStroke(1.5.dp, StorybookColors.GoldMain),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Lock, contentDescription = null, tint = StorybookColors.GoldDeep, modifier = Modifier.size(18.dp))
                            Text(
                                text = lockedNotice.orEmpty(),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Black,
                                color = StorybookColors.GoldDeep
                            )
                        }
                    }
                }

                books.forEachIndexed { index, book ->
                    val isUnlocked = progress.isBookUnlocked(book.id) && book.isAvailable
                    val isActive = book.id == progress.activeBookId && isUnlocked
                    val completedCount = if (book.isAvailable) {
                        progress.progressForBook(book.id).completedIds.size
                    } else {
                        0
                    }
                    val pct = if (book.hadithCount > 0) (completedCount.toFloat() / book.hadithCount).coerceIn(0f, 1f) else 0f

                    ToyCard(
                        containerColor = when {
                            !isUnlocked -> StorybookColors.SurfaceWhite.copy(alpha = 0.88f)
                            StorybookColors.isDarkMode -> StorybookColors.SurfaceWhite
                            else -> book.bgTint
                        },
                        borderColor = when {
                            isActive -> StorybookColors.GoldMain
                            isUnlocked -> book.accentColor
                            else -> StorybookColors.SubtleBorder
                        },
                        lipColor = when {
                            isActive -> StorybookColors.GoldDark
                            isUnlocked -> book.accentDark
                            else -> StorybookColors.SubtleBorder
                        },
                        cornerRadius = 22.dp,
                        lipHeight = if (isActive) 6.dp else 4.dp,
                        contentPadding = PaddingValues(13.dp),
                        modifier = Modifier
                            .clickable {
                                if (isUnlocked) {
                                    onSelectBook(book.id)
                                    onDismiss()
                                } else {
                                    lockedNotice = "${book.title}: ${progress.bookUnlockHint(book.id)}"
                                }
                            }
                            .testTag("library_book_${book.id}")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Dedicated Illustrated Book Cover with Sequential Lock Overlay
                            Box(
                                modifier = Modifier
                                    .size(76.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .border(
                                        2.5.dp,
                                        if (isActive) StorybookColors.GoldMain else if (isUnlocked) book.accentColor else StorybookColors.SubtleBorder,
                                        RoundedCornerShape(18.dp)
                                    )
                            ) {
                                Image(
                                    painter = painterResource(id = book.coverRes),
                                    contentDescription = book.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .alpha(if (isUnlocked) 1f else 0.58f)
                                )
                                // Step Order Badge
                                Surface(
                                    shape = CircleShape,
                                    color = if (isUnlocked) book.accentColor else StorybookColors.StoryNavy.copy(alpha = 0.85f),
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(4.dp)
                                ) {
                                    Text(
                                        text = ArabicUtils.toArabicDigits(index + 1),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Black,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                    )
                                }
                                if (!isUnlocked) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(Color.Black.copy(alpha = 0.28f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(32.dp)
                                                .clip(CircleShape)
                                                .background(StorybookColors.StoryNavy.copy(alpha = 0.9f))
                                                .border(1.5.dp, StorybookColors.GoldLight, CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Lock,
                                                contentDescription = "مغلق",
                                                tint = StorybookColors.GoldLight,
                                                modifier = Modifier.size(17.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    text = book.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Black,
                                    color = StorybookColors.StoryNavy
                                )
                                Text(
                                    text = "${book.author} • ${ArabicUtils.toArabicDigits(book.hadithCount)} حديثاً",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isUnlocked) book.accentDark else StorybookColors.StoryMuted
                                )
                                Text(
                                    text = book.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = StorybookColors.StoryMuted,
                                    maxLines = 2
                                )
                            }
                        }

                        if (isUnlocked) {
                            Spacer(Modifier.height(10.dp))
                            LinearProgressIndicator(
                                progress = { pct },
                                color = book.accentColor,
                                trackColor = StorybookColors.SubtleSurface,
                                strokeCap = StrokeCap.Round,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(CircleShape)
                            )
                        }

                        Spacer(Modifier.height(9.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = when {
                                    isActive -> StorybookColors.GoldSoft
                                    isUnlocked -> StorybookColors.EmeraldSoft
                                    else -> StorybookColors.SubtleSurface
                                },
                                border = BorderStroke(
                                    1.5.dp,
                                    when {
                                        isActive -> StorybookColors.GoldMain
                                        isUnlocked -> StorybookColors.EmeraldMain
                                        else -> StorybookColors.SubtleBorder
                                    }
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = when {
                                            isActive -> Icons.Rounded.CheckCircle
                                            isUnlocked -> Icons.Rounded.PlayArrow
                                            else -> Icons.Rounded.Lock
                                        },
                                        contentDescription = null,
                                        tint = when {
                                            isActive -> StorybookColors.GoldDeep
                                            isUnlocked -> StorybookColors.EmeraldDark
                                            else -> StorybookColors.StoryMuted
                                        },
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = when {
                                            isActive -> "الكتاب الحالي المفتوح"
                                            isUnlocked -> "مفتوح • اضغط للانتقال"
                                            else -> progress.bookUnlockHint(book.id)
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Black,
                                        color = when {
                                            isActive -> StorybookColors.GoldDeep
                                            isUnlocked -> StorybookColors.EmeraldDark
                                            else -> StorybookColors.StoryMuted
                                        }
                                    )
                                }
                            }

                            if (isUnlocked) {
                                Text(
                                    text = "${ArabicUtils.toArabicDigits(completedCount)} / ${ArabicUtils.toArabicDigits(book.hadithCount)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Black,
                                    color = book.accentDark
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
