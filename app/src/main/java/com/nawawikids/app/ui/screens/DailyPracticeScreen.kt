package com.nawawikids.app.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Create
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Hearing
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nawawikids.app.model.Hadith
import com.nawawikids.app.model.UserProgress
import com.nawawikids.app.ui.components.CandyButton
import com.nawawikids.app.ui.components.ToyCard
import com.nawawikids.app.ui.theme.StorybookColors
import com.nawawikids.app.util.ArabicUtils

private data class DailyMethodStep(
    val id: Int,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color
)

private data class DailySunnahDeed(
    val id: Int,
    val title: String,
    val hadithRef: String,
    val rewardLabel: String,
    val accent: Color
)

private val SEVEN_DAILY_STEPS = listOf(
    DailyMethodStep(
        1,
        "اكتبه له أو يكتبه هو بنفسه (وهو أفضل)",
        "الكتابة باليد تُثبّت الكلمات في ذهن البطل بسرعة وجمال.",
        Icons.Rounded.Create,
        Color(0xFF0099FF)
    ),
    DailyMethodStep(
        2,
        "اسمعه منه وتأكد من قراءته قراءة صحيحة",
        "شغّل التلاوة الصوتية في التطبيق وتأكد من التشكيل والنطق السليم.",
        Icons.Rounded.Hearing,
        Color(0xFF00BFA5)
    ),
    DailyMethodStep(
        3,
        "كرّره عليه واجعله يكرره حتى يحفظه",
        "استخدم زر تكرار المقطع وطور التسميع الصوتي في المحطة.",
        Icons.Rounded.Repeat,
        Color(0xFFFF9800)
    ),
    DailyMethodStep(
        4,
        "أعده عليه أو اسمعه منه طوال اليوم كلما جاءت مناسبة",
        "اربط الحديث بالمواقف اليومية كالوضوء أو الطعام أو بر الوالدين.",
        Icons.Rounded.WbSunny,
        Color(0xFFFF476F)
    ),
    DailyMethodStep(
        5,
        "اعمل مراجعة يومياً على ما فات غيباً",
        "خصّص ٣ دقائق لمراجعة الأحاديث السابقة حتى لا تُنسى.",
        Icons.Rounded.Psychology,
        Color(0xFF8B5CF6)
    ),
    DailyMethodStep(
        6,
        "احفظ معه وشاركه الرحلة",
        "أجمل حافز للطفل أن يرى والديه يحفظان الحديث معه بحماس!",
        Icons.Rounded.People,
        Color(0xFF10B981)
    ),
    DailyMethodStep(
        7,
        "شجّعه بهدية وكلمة جميلة",
        "كافئه بعناق أو نجمة أو هدية صغيرة تُحبّب إليه سنة النبي ﷺ.",
        Icons.Rounded.CardGiftcard,
        Color(0xFFF59E0B)
    )
)

private val DAILY_SUNNAH_DEEDS = listOf(
    DailySunnahDeed(1, "قبّل رأس والديك وساعدهما اليوم", "من حديث: الوالد أوسط أبواب الجنة", "+٥٠٠ نقطة", Color(0xFFFF476F)),
    DailySunnahDeed(2, "اقرأ سورة الإخلاص ٣ مرات بخشوع", "من حديث: قل هو الله أحد تعدل ثلث القرآن", "+٥٠٠ نقطة", Color(0xFF00BFA5)),
    DailySunnahDeed(3, "ألقِ السلام وابتسم لجارك أو صديقك", "من حديث: ما زال يوصيني جبريل بالجار", "+٥٠٠ نقطة", Color(0xFF0099FF)),
    DailySunnahDeed(4, "ضع ماءً أو طعاماً لطائر أو قطة برفق", "من حديث: في كل ذات كبد رطبة أجر", "+٥٠٠ نقطة", Color(0xFFFF9800)),
    DailySunnahDeed(5, "شارك طعامك مع إخوتك وسَمِّ الله", "من حديث: طعام الاثنين كافي الثلاثة", "+٥٠٠ نقطة", Color(0xFF8B5CF6)),
    DailySunnahDeed(6, "توضأ بإتقان وصلِّ في وقتها بنشاط", "من حديث: تبلغ الحلية حيث يبلغ الوضوء", "+٥٠٠ نقطة", Color(0xFF10B981))
)

/**
 * Original Sunnah Practice & Parent-Child Daily Memorization Plan ("طبّق واحفظ يومياً"):
 * Brings the exact 7-step "حفّظ ولدك حديثًا واحدًا كل يوم" checklist + actionable Daily Sunnah Deeds!
 */
@Composable
fun DailyPracticeScreen(
    todayHadith: Hadith,
    progress: UserProgress,
    onTogglePlanStep: (Int) -> Unit,
    onToggleDeed: (Int) -> Unit,
    onOpenTodayHadith: (Int) -> Unit
) {
    val doneSteps = progress.dailyPlanCheckedSteps.size
    val doneDeeds = progress.dailyDeedsChecked.size

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 760.dp),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Hero Header Card: "حفّظ ولدك حديثًا واحدًا كل يوم"
        item(key = "plan_hero") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF047857), RoundedCornerShape(28.dp))
                    .padding(bottom = 5.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFF10B981), Color(0xFF00BFA5), Color(0xFF0EA5E9))
                        )
                    )
                    .border(1.5.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(28.dp))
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
                                text = "حفّظ ولدك حديثاً واحداً كل يوم",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Black,
                                color = Color.White
                            )
                            Text(
                                text = "خطة #معجم_الصغار الذهبية في ٧ خطوات ممتعة",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = StorybookColors.GoldLight
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.22f),
                            border = BorderStroke(1.5.dp, Color.White)
                        ) {
                            Text(
                                text = "${ArabicUtils.toArabicDigits(doneSteps)} / ٧",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Black,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }

                    LinearProgressIndicator(
                        progress = { (doneSteps / 7f).coerceIn(0f, 1f) },
                        color = StorybookColors.GoldLight,
                        trackColor = Color.White.copy(alpha = 0.28f),
                        strokeCap = StrokeCap.Round,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(CircleShape)
                    )

                    CandyButton(
                        onClick = { onOpenTodayHadith(todayHadith.id) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("open_today_hadith_from_plan"),
                        topColor = Color(0xFFFFEB55),
                        bottomColor = Color(0xFFFFA800),
                        borderColor = Color(0xFFFFF18C),
                        lipColor = Color(0xFFB56600),
                        contentPadding = PaddingValues(vertical = 11.dp)
                    ) {
                        Icon(Icons.Rounded.MenuBook, contentDescription = null, tint = Color(0xFF451A03), modifier = Modifier.size(20.dp))
                        Text(
                            text = "حديث اليوم: ${todayHadith.title}",
                            fontWeight = FontWeight.Black,
                            color = Color(0xFF451A03)
                        )
                    }
                }
            }
        }

        // 2. The 7 Interactive Daily Steps
        item(key = "steps_title") {
            Text(
                text = "خطوات الحفظ الـ ٧ لهذا اليوم",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Black,
                color = StorybookColors.StoryNavy
            )
        }

        itemsIndexed(SEVEN_DAILY_STEPS, key = { _, step -> "daily_step_${step.id}" }) { _, step ->
            val checked = progress.dailyPlanCheckedSteps.contains(step.id)
            ToyCard(
                containerColor = if (checked) StorybookColors.EmeraldSoft else StorybookColors.SurfaceWhite,
                borderColor = if (checked) StorybookColors.EmeraldMain else step.accent.copy(alpha = 0.45f),
                lipColor = if (checked) StorybookColors.EmeraldDark else step.accent.copy(alpha = 0.5f),
                cornerRadius = 20.dp,
                lipHeight = 4.dp,
                contentPadding = PaddingValues(13.dp),
                modifier = Modifier
                    .clickable { onTogglePlanStep(step.id) }
                    .testTag("daily_step_card_${step.id}")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (checked) StorybookColors.EmeraldMain else step.accent.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (checked) Icons.Rounded.Check else step.icon,
                            contentDescription = null,
                            tint = if (checked) Color.White else step.accent,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "${ArabicUtils.toArabicDigits(step.id)}. ${step.title}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Black,
                            color = StorybookColors.StoryNavy
                        )
                        Text(
                            text = step.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = StorybookColors.StoryMuted
                        )
                    }
                }
            }
        }

        if (doneSteps >= 7) {
            item(key = "all_seven_done") {
                ToyCard(
                    containerColor = StorybookColors.GoldSoft,
                    borderColor = StorybookColors.GoldMain,
                    lipColor = StorybookColors.GoldDark
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = StorybookColors.GoldDeep, modifier = Modifier.size(30.dp))
                        Text(
                            text = "ما شاء الله! أتممتم خطة اليوم كاملة — لا تنسوا الهدية والتشجيع الجميل!",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Black,
                            color = StorybookColors.GoldDeep
                        )
                    }
                }
            }
        }

        // 3. Actionable Daily Sunnah Deeds ("أعمال صالحة أطبّقها اليوم")
        item(key = "deeds_header") {
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "اصنع أثراً طيباً بالسنة اليوم",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Black,
                        color = StorybookColors.StoryNavy
                    )
                    Text(
                        text = "اضغط على كل عمل صالح طبّقته لتربح نقاطاً!",
                        style = MaterialTheme.typography.bodySmall,
                        color = StorybookColors.StoryMuted
                    )
                }
                Surface(shape = CircleShape, color = StorybookColors.CoralSoft) {
                    Text(
                        text = "${ArabicUtils.toArabicDigits(doneDeeds)} / ${ArabicUtils.toArabicDigits(DAILY_SUNNAH_DEEDS.size)}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Black,
                        color = StorybookColors.CoralDark,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }

        itemsIndexed(DAILY_SUNNAH_DEEDS, key = { _, deed -> "deed_${deed.id}" }) { _, deed ->
            val checked = progress.dailyDeedsChecked.contains(deed.id)
            ToyCard(
                containerColor = if (checked) StorybookColors.GoldSoft else StorybookColors.SurfaceWhite,
                borderColor = if (checked) StorybookColors.GoldMain else deed.accent.copy(alpha = 0.4f),
                lipColor = if (checked) StorybookColors.GoldDark else deed.accent.copy(alpha = 0.45f),
                cornerRadius = 20.dp,
                lipHeight = 4.dp,
                contentPadding = PaddingValues(12.dp),
                modifier = Modifier
                    .clickable { onToggleDeed(deed.id) }
                    .testTag("daily_deed_card_${deed.id}")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(if (checked) StorybookColors.GoldMain else deed.accent.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (checked) Icons.Rounded.Check else Icons.Rounded.Favorite,
                            contentDescription = null,
                            tint = if (checked) Color.White else deed.accent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = deed.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Black,
                            color = StorybookColors.StoryNavy
                        )
                        Text(
                            text = deed.hadithRef,
                            style = MaterialTheme.typography.labelSmall,
                            color = StorybookColors.StoryMuted
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = if (checked) StorybookColors.EmeraldMain else deed.accent.copy(alpha = 0.15f)
                    ) {
                        Text(
                            text = if (checked) "تم ✓" else deed.rewardLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Black,
                            color = if (checked) Color.White else deed.accent,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}
