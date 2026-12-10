package com.nawawikids.app.ui.screens

import android.content.Intent
import android.graphics.Bitmap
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.nawawikids.app.model.SunnahBookIds
import com.nawawikids.app.model.UserProgress
import com.nawawikids.app.ui.components.CandyButton
import com.nawawikids.app.ui.components.RibbonBadge
import com.nawawikids.app.ui.theme.StorybookColors
import com.nawawikids.app.util.ArabicUtils
import com.nawawikids.app.util.CertificateRenderer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun CertificateDialog(
    progress: UserProgress,
    onNameChange: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var selectedBookId by remember(progress.activeBookId) {
        mutableStateOf(progress.activeBookId)
    }

    val isMojam = selectedBookId == SunnahBookIds.MOJAM_SIGHAR
    val totalHadiths = if (isMojam) 28 else 42
    val bookProgress = progress.progressForBook(selectedBookId)
    val recitedCount = bookProgress.recitedIds.size
    val bookTitle = if (isMojam) "معجم الصغار" else "الأربعين النووية"
    val canIssue = recitedCount >= totalHadiths
    var renderedBitmap by remember { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(progress.studentName, selectedBookId, canIssue) {
        renderedBitmap = if (canIssue) {
            withContext(Dispatchers.IO) {
                CertificateRenderer.renderCertificateBitmap(
                    context = context,
                    rawStudentName = progress.studentName,
                    bookId = selectedBookId
                )
            }
        } else {
            null
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = StorybookColors.CreamBg,
            border = BorderStroke(3.dp, StorybookColors.GoldMain),
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .verticalScroll(rememberScrollState())
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    RibbonBadge(text = "شهادات أبطال السنة")
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_cert_dialog_button")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "إغلاق", tint = StorybookColors.CoralDark)
                    }
                }

                // Dual-Book Certificate Switcher: معجم الصغار | الأربعون النووية
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CertificateBookPill(
                        title = "معجم الصغار",
                        countLabel = "${ArabicUtils.toArabicDigits(progress.mojamProgress.recitedIds.size)}/${ArabicUtils.toArabicDigits(28)}",
                        unlocked = progress.mojamProgress.recitedIds.size >= 28,
                        selected = isMojam,
                        accent = StorybookColors.CoralMain,
                        onClick = { selectedBookId = SunnahBookIds.MOJAM_SIGHAR },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("cert_tab_mojam")
                    )
                    CertificateBookPill(
                        title = "الأربعون النووية",
                        countLabel = "${ArabicUtils.toArabicDigits(progress.nawawiProgress.recitedIds.size)}/${ArabicUtils.toArabicDigits(42)}",
                        unlocked = progress.nawawiProgress.recitedIds.size >= 42,
                        selected = !isMojam,
                        accent = StorybookColors.TealMain,
                        onClick = { selectedBookId = SunnahBookIds.NAWAWI_40 },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("cert_tab_nawawi")
                    )
                }

                if (!canIssue) {
                    val left = (totalHadiths - recitedCount).coerceAtLeast(0)
                    val pct = (recitedCount.toFloat() / totalHadiths.toFloat()).coerceIn(0f, 1f)

                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .background(StorybookColors.GoldSoft)
                            .border(2.5.dp, StorybookColors.GoldMain, RoundedCornerShape(22.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = StorybookColors.GoldDark,
                            modifier = Modifier.size(36.dp)
                        )
                    }

                    Text(
                        text = "شهادة إتمام $bookTitle",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Black,
                        color = StorybookColors.StoryNavy,
                        textAlign = TextAlign.Center
                    )

                    Text(
                        text = "أتممت تسميع ${ArabicUtils.toArabicDigits(recitedCount)} من ${ArabicUtils.toArabicDigits(totalHadiths)} حديثاً",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (isMojam) StorybookColors.CoralDark else StorybookColors.TealDark,
                        textAlign = TextAlign.Center
                    )

                    LinearProgressIndicator(
                        progress = { pct },
                        color = if (isMojam) StorybookColors.CoralMain else StorybookColors.TealMain,
                        trackColor = StorybookColors.GoldBorder.copy(alpha = 0.45f),
                        strokeCap = StrokeCap.Round,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(10.dp))
                    )

                    Text(
                        text = "بقي لك إتمام تسميع ${ArabicUtils.toArabicDigits(left)} حديثاً لتُفتح شهادة $bookTitle الرسمية باسمك!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = StorybookColors.StoryMuted,
                        textAlign = TextAlign.Center
                    )

                    if (progress.teacherMode) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = StorybookColors.SkySoft,
                            border = BorderStroke(1.5.dp, StorybookColors.SkyAccent.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Explore,
                                    contentDescription = null,
                                    tint = StorybookColors.SkyDark,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "وضع التصفح الحر يفتح الأحاديث للاستعراض فقط، وتصدر الشهادة بعد إتمام تسميع جميع أحاديث $bookTitle.",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = StorybookColors.SkyDark
                                )
                            }
                        }
                    }
                } else {
                    Text(
                        text = "اكتب اسم البطل كما تحب أن يظهر على شهادة $bookTitle:",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Black,
                        color = StorybookColors.SkyDark,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = progress.studentName,
                        onValueChange = onNameChange,
                        placeholder = { Text("الطالب المتفوق") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = StorybookColors.TealMain,
                            unfocusedBorderColor = StorybookColors.GoldBorder,
                            focusedContainerColor = StorybookColors.SurfaceWhite,
                            unfocusedContainerColor = StorybookColors.SurfaceWhite
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("certificate_name_input")
                    )

                    val bmp = renderedBitmap
                    if (bmp != null) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "شهادة التقدير",
                            contentScale = ContentScale.FillWidth,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(CertificateRenderer.aspectRatioForBook(selectedBookId))
                                .clip(RoundedCornerShape(18.dp))
                                .border(3.dp, StorybookColors.GoldMain, RoundedCornerShape(18.dp))
                        )

                        CandyButton(
                            onClick = {
                                val prefix = if (isMojam) "mojam_sighar_certificate" else "nawawi_40_certificate"
                                val uri = CertificateRenderer.saveAndGetShareUri(context, bmp, prefix)
                                if (uri != null) {
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "image/png"
                                        putExtra(Intent.EXTRA_STREAM, uri)
                                        putExtra(
                                            Intent.EXTRA_TEXT,
                                            "شهادة إتمام $bookTitle — منصة أبطال السنة — ${progress.heroDisplayName}"
                                        )
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, "مشاركة شهادة البطل"))
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("share_certificate_button"),
                            topColor = Color(0xFF34D399),
                            bottomColor = Color(0xFF059669),
                            borderColor = Color(0xFF047857),
                            lipColor = Color(0xFF064E3B),
                            contentPadding = PaddingValues(vertical = 13.dp)
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                            Text("حفظ ومشاركة شهادة $bookTitle", fontWeight = FontWeight.Black, color = Color.White)
                        }
                    } else {
                        Spacer(Modifier.height(24.dp))
                        Icon(
                            imageVector = Icons.Rounded.EmojiEvents,
                            contentDescription = null,
                            tint = StorybookColors.GoldMain,
                            modifier = Modifier.size(48.dp)
                        )
                        Text("نجهّز شهادتك الذهبية...", color = StorybookColors.GoldDeep)
                    }
                }
            }
        }
    }
}

@Composable
private fun CertificateBookPill(
    title: String,
    countLabel: String,
    unlocked: Boolean,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (selected) accent else StorybookColors.SurfaceWhite,
        border = BorderStroke(2.dp, if (selected) accent else StorybookColors.SubtleBorder),
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = if (unlocked) Icons.Rounded.CheckCircle else Icons.Rounded.EmojiEvents,
                    contentDescription = null,
                    tint = if (selected) Color.White else accent,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Black,
                    color = if (selected) Color.White else StorybookColors.StoryNavy
                )
            }
            Surface(
                shape = CircleShape,
                color = if (selected) Color.White.copy(alpha = 0.22f) else StorybookColors.SubtleSurface
            ) {
                Text(
                    text = "تسميع $countLabel",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (selected) Color.White else StorybookColors.StoryMuted,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        }
    }
}
