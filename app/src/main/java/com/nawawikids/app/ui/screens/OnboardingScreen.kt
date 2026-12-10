package com.nawawikids.app.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import com.nawawikids.app.R
import com.nawawikids.app.model.AvatarChoice
import com.nawawikids.app.ui.components.AssetImage
import com.nawawikids.app.ui.components.CandyButton
import com.nawawikids.app.ui.components.StorybookBackground
import com.nawawikids.app.ui.theme.StorybookColors
import kotlinx.coroutines.launch

/**
 * First-launch interactive onboarding tour introducing «السنة النبوية للأطفال»
 * (معجم الصغار، الأربعين النووية، التسميع، المسابقات، خطة الحفظ، والتلوين)
 * and letting the student personalize their Hero profile before starting.
 */
@Composable
fun OnboardingScreen(
    initialName: String,
    initialAge: Int?,
    initialAvatar: AvatarChoice,
    onFinish: (String, Int?, AvatarChoice) -> Unit,
    onSkip: () -> Unit
) {
    val pagerState = rememberPagerState(pageCount = { 4 })
    val scope = rememberCoroutineScope()

    var nameInput by remember { mutableStateOf(initialName) }
    var ageText by remember { mutableStateOf(initialAge?.toString() ?: "") }
    var avatarInput by remember { mutableStateOf(initialAvatar) }

    val safeInsets = WindowInsets.safeDrawing.asPaddingValues()
    val safeTop = max(safeInsets.calculateTopPadding(), 20.dp) + 8.dp
    val safeBottom = max(safeInsets.calculateBottomPadding(), 12.dp) + 4.dp

    StorybookBackground {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = safeTop, bottom = safeBottom),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 620.dp)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top Row: Brand Pill + Skip Button
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(
                        shape = CircleShape,
                        color = StorybookColors.SurfaceWhite.copy(alpha = 0.96f),
                        border = BorderStroke(1.5.dp, StorybookColors.GoldBorder),
                        shadowElevation = 2.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = StorybookColors.GoldDark,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "السنة النبوية للأطفال",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = StorybookColors.StoryNavy
                            )
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = StorybookColors.TealSoft.copy(alpha = 0.92f),
                        border = BorderStroke(1.5.dp, StorybookColors.TealMain.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .clickable(onClick = onSkip)
                            .testTag("onboarding_skip_button")
                    ) {
                        Text(
                            text = "تخطّي",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = StorybookColors.TealDark,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                    }
                }

                // Main Horizontal Pager
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) { page ->
                    when (page) {
                        0 -> WelcomeOnboardingSlide()
                        1 -> ListenAndUnderstandSlide()
                        2 -> VoiceTestAndGamesSlide()
                        else -> SetupHeroSlide(
                            nameInput = nameInput,
                            onNameChange = { nameInput = it.take(40) },
                            ageText = ageText,
                            onAgeChange = { raw ->
                                ageText = normalizeDigitsOnly(raw).take(3)
                            },
                            avatarInput = avatarInput,
                            onAvatarChange = { avatarInput = it }
                        )
                    }
                }

                // Bottom Navigation Dock (Dots + Back/Next or Start CTA)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp, bottom = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Page Indicator Dots
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        repeat(4) { idx ->
                            val isSelected = pagerState.currentPage == idx
                            val width by animateDpAsState(
                                targetValue = if (isSelected) 28.dp else 9.dp,
                                label = "dot_width"
                            )
                            val color by animateColorAsState(
                                targetValue = if (isSelected) StorybookColors.TealMain else StorybookColors.GoldBorder,
                                label = "dot_color"
                            )
                            Box(
                                modifier = Modifier
                                    .height(9.dp)
                                    .width(width)
                                    .clip(CircleShape)
                                    .background(color)
                                    .clickable {
                                        scope.launch { pagerState.animateScrollToPage(idx) }
                                    }
                            )
                        }
                    }

                    // Action Buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (pagerState.currentPage > 0) {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = StorybookColors.SurfaceWhite,
                                border = BorderStroke(2.dp, StorybookColors.SubtleBorder),
                                modifier = Modifier
                                    .height(52.dp)
                                    .clickable {
                                        scope.launch {
                                            pagerState.animateScrollToPage(pagerState.currentPage - 1)
                                        }
                                    }
                                    .testTag("onboarding_prev_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                        contentDescription = "السابق",
                                        tint = StorybookColors.StoryNavy,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = "السابق",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = StorybookColors.StoryNavy
                                    )
                                }
                            }
                        }

                        val isLastPage = pagerState.currentPage == 3
                        CandyButton(
                            onClick = {
                                if (!isLastPage) {
                                    scope.launch {
                                        pagerState.animateScrollToPage(pagerState.currentPage + 1)
                                    }
                                } else {
                                    val parsedAge = parseOpenAge(ageText)
                                    onFinish(nameInput, parsedAge, avatarInput)
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag(if (isLastPage) "onboarding_start_button" else "onboarding_next_button"),
                            topColor = if (isLastPage) Color(0xFF2EE070) else Color(0xFFFFD84D),
                            bottomColor = if (isLastPage) StorybookColors.EmeraldMain else StorybookColors.GoldMain,
                            borderColor = if (isLastPage) StorybookColors.EmeraldDark else Color(0xFFE08E00),
                            lipColor = if (isLastPage) Color(0xFF065F33) else Color(0xFF9E5A00),
                            contentPadding = PaddingValues(vertical = 13.dp)
                        ) {
                            AnimatedContent(targetState = isLastPage, label = "cta_text") { last ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (last) {
                                        Icon(
                                            imageVector = Icons.Rounded.RocketLaunch,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Text(
                                            text = "ابدأ رحلة السنة!",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color.White
                                        )
                                    } else {
                                        Text(
                                            text = "التالي",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color(0xFF4A2500)
                                        )
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                            contentDescription = null,
                                            tint = Color(0xFF4A2500),
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WelcomeOnboardingSlide() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            shape = RoundedCornerShape(34.dp),
            color = Color(0xFFD7EEFC),
            border = BorderStroke(4.dp, Color.White),
            shadowElevation = 10.dp,
            modifier = Modifier.size(180.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_baraem_app_icon),
                contentDescription = "أيقونة تطبيق السنة النبوية للأطفال",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        Spacer(Modifier.height(18.dp))

        Text(
            text = "مرحباً بك في عالم\nالسنة النبوية للأطفال!",
            style = MaterialTheme.typography.displaySmall,
            fontWeight = FontWeight.Black,
            color = StorybookColors.StoryNavy,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(8.dp))

        Text(
            text = "تطبيق جامع ومتدرّج لحفظ وفهم أحاديث النبي ﷺ بالصوت والصور والألعاب التفاعلية، مع رفيقيك عمر ومريم.",
            style = MaterialTheme.typography.bodyLarge,
            color = StorybookColors.StoryMuted,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 8.dp)
        )

        Spacer(Modifier.height(16.dp))

        // Structured Sunnah Curriculum Path Card
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = StorybookColors.SurfaceWhite,
            border = BorderStroke(2.dp, StorybookColors.TealMain.copy(alpha = 0.4f)),
            shadowElevation = 3.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(StorybookColors.TealSoft),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MenuBook,
                            contentDescription = null,
                            tint = StorybookColors.TealDark,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "منهج السنة المتدرّج للأبطال",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Black,
                            color = StorybookColors.StoryNavy
                        )
                        Text(
                            text = "نبدأ بالأحاديث القصيرة ثم نرتقي خطوة بخطوة",
                            style = MaterialTheme.typography.labelSmall,
                            color = StorybookColors.StoryMuted
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CurriculumStepChip(
                        stepNumber = "١",
                        title = "معجم الصغار",
                        subtitle = "٢٨ حديثاً قصيراً",
                        bg = StorybookColors.EmeraldSoft,
                        accent = StorybookColors.EmeraldDark,
                        modifier = Modifier.weight(1f)
                    )
                    CurriculumStepChip(
                        stepNumber = "٢",
                        title = "الأربعون النووية",
                        subtitle = "٤٢ حديثاً جامعاً",
                        bg = StorybookColors.TealSoft,
                        accent = StorybookColors.TealDark,
                        modifier = Modifier.weight(1f)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = StorybookColors.GoldSoft.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, StorybookColors.GoldBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "ومسارات قادمة: عمدة الأحكام • رياض الصالحين • جوامع الأخبار",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = StorybookColors.GoldDeep,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CurriculumStepChip(
    stepNumber: String,
    title: String,
    subtitle: String,
    bg: Color,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = bg,
        border = BorderStroke(1.5.dp, accent.copy(alpha = 0.35f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(accent),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stepNumber,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Black,
                    color = Color.White
                )
            }
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Black,
                    color = StorybookColors.StoryNavy
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun ListenAndUnderstandSlide() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(26.dp))
                .background(
                    Brush.horizontalGradient(
                        listOf(StorybookColors.TealDark, StorybookColors.TealMain)
                    )
                )
                .padding(18.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                AssetImage(
                    assetPath = "img/boy_guide.png",
                    contentDescription = "عمر",
                    modifier = Modifier
                        .size(74.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "ادرس، استمع، وطبّق كل يوم",
                        style = MaterialTheme.typography.labelMedium,
                        color = StorybookColors.GoldLight,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "استمع للحديث وافهم معناه بسهولة",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Black,
                        color = Color.White
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        OnboardingFeatureCard(
            icon = Icons.Rounded.Headphones,
            iconBg = StorybookColors.TealSoft,
            iconTint = StorybookColors.TealDark,
            title = "استماع متزامن كلمة بكلمة وواحة صوتية",
            description = "استمع لتلاوة أحاديث معجم الصغار والأربعين النووية مع تلوين كل كلمة لحظة نطقها، أو شغّل واحة الاستماع المتواصل."
        )

        Spacer(Modifier.height(10.dp))

        OnboardingFeatureCard(
            icon = Icons.Rounded.Lightbulb,
            iconBg = StorybookColors.GoldSoft,
            iconTint = StorybookColors.GoldDark,
            title = "بوسترات مصورة ومعاني الكلمات",
            description = "لكل حديث بطاقة مصورة جميلة مع شرح مبسّط ومعاني المفردات وفوائد عملية سهلة الحفظ."
        )

        Spacer(Modifier.height(10.dp))

        OnboardingFeatureCard(
            icon = Icons.Rounded.CalendarMonth,
            iconBg = StorybookColors.EmeraldSoft,
            iconTint = StorybookColors.EmeraldDark,
            title = "خطة «حفّظ ولدك حديثاً كل يوم»",
            description = "٧ خطوات عملية يومية للوالدين والطفل: القراءة، التكرار، المراجعة غيباً، وتطبيق أخلاق الحديث."
        )
    }
}

@Composable
private fun VoiceTestAndGamesSlide() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(26.dp))
                .background(
                    Brush.horizontalGradient(
                        listOf(StorybookColors.VioletDark, StorybookColors.CoralMain)
                    )
                )
                .padding(18.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                AssetImage(
                    assetPath = "img/girl_guide.png",
                    contentDescription = "مريم",
                    modifier = Modifier
                        .size(74.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "سمّع، تسابق، ولوّن!",
                        style = MaterialTheme.typography.labelMedium,
                        color = StorybookColors.GoldLight,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "تسميع ذكي، مسابقات، وشهادات باسمك!",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Black,
                        color = Color.White
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        OnboardingFeatureCard(
            icon = Icons.Rounded.Mic,
            iconBg = StorybookColors.VioletSoft,
            iconTint = StorybookColors.VioletDark,
            title = "التسميع الفوري بصوتك",
            description = "اقرأ الحديث غيباً بصوتك لتظهر الكلمات تلقائياً واحدة تلو الأخرى، ويساعدك التطبيق فوراً إذا نسيت كلمة."
        )

        Spacer(Modifier.height(10.dp))

        OnboardingFeatureCard(
            icon = Icons.Rounded.Palette,
            iconBg = StorybookColors.CoralSoft,
            iconTint = StorybookColors.CoralDark,
            title = "مسابقة «من سيربح مليون حسنة؟» والتلوين",
            description = "تحدَّ نفسك بأكثر من ١٧٠ سؤالاً ممتعاً وألعاب ترتيب الكلمات، واستمتع بمرسم السنة للتلوين الحر."
        )

        Spacer(Modifier.height(10.dp))

        OnboardingFeatureCard(
            icon = Icons.Rounded.EmojiEvents,
            iconBg = StorybookColors.GoldSoft,
            iconTint = StorybookColors.GoldDark,
            title = "شهادتا إتمام فاخرتان باسمك",
            description = "اجمع النجوم والنقاط واحصل على شهادة معجم الصغار وشهادة الأربعين النووية باسمك جاهزة للمشاركة."
        )
    }
}

@Composable
private fun SetupHeroSlide(
    nameInput: String,
    onNameChange: (String) -> Unit,
    ageText: String,
    onAgeChange: (String) -> Unit,
    avatarInput: AvatarChoice,
    onAvatarChange: (AvatarChoice) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 10.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "جهّز بطاقة البطل",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Black,
            color = StorybookColors.StoryNavy,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "اختر رفيقك المفضل واكتب اسمك وعمرك ليظهر في رحلتك وشهاداتك (يمكنك التعديل لاحقاً في أي وقت).",
            style = MaterialTheme.typography.bodyMedium,
            color = StorybookColors.StoryMuted,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(16.dp))

        // Companion picker
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AvatarChoice.entries.forEach { choice ->
                val selected = avatarInput == choice
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = if (selected) StorybookColors.TealSoft else StorybookColors.SurfaceWhite,
                    border = BorderStroke(
                        width = if (selected) 3.dp else 1.5.dp,
                        color = if (selected) StorybookColors.TealMain else StorybookColors.SubtleBorder
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onAvatarChange(choice) }
                        .testTag("onboarding_avatar_${choice.key}")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(contentAlignment = Alignment.BottomEnd) {
                            AssetImage(
                                assetPath = choice.assetPath,
                                contentDescription = choice.displayName,
                                modifier = Modifier
                                    .size(68.dp)
                                    .clip(CircleShape)
                                    .background(Color.White)
                            )
                            if (selected) {
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(StorybookColors.TealMain),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = choice.displayName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (selected) StorybookColors.TealDark else StorybookColors.StoryInk
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        Surface(
            shape = RoundedCornerShape(24.dp),
            color = StorybookColors.SurfaceWhite,
            border = BorderStroke(2.dp, StorybookColors.SubtleBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = onNameChange,
                    label = { Text("اسم البطل (يظهر في الرحلة والشهادات)") },
                    placeholder = { Text("مثال: أيمن أو سارة") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = StorybookColors.TealMain,
                        unfocusedBorderColor = StorybookColors.GoldBorder,
                        focusedContainerColor = StorybookColors.CreamBg.copy(alpha = 0.4f),
                        unfocusedContainerColor = StorybookColors.CreamBg.copy(alpha = 0.25f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("onboarding_name_input")
                )

                OutlinedTextField(
                    value = ageText,
                    onValueChange = onAgeChange,
                    label = { Text("العمر بالسنوات (اختياري ومفتوح)") },
                    placeholder = { Text("اكتب عمرك هنا") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = StorybookColors.TealMain,
                        unfocusedBorderColor = StorybookColors.GoldBorder,
                        focusedContainerColor = StorybookColors.CreamBg.copy(alpha = 0.4f),
                        unfocusedContainerColor = StorybookColors.CreamBg.copy(alpha = 0.25f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("onboarding_age_input")
                )
            }
        }
    }
}

@Composable
private fun OnboardingFeatureCard(
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    title: String,
    description: String
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = StorybookColors.SurfaceWhite,
        border = BorderStroke(1.5.dp, iconTint.copy(alpha = 0.28f)),
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(24.dp)
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = StorybookColors.StoryNavy
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = StorybookColors.StoryMuted
                )
            }
        }
    }
}

internal fun normalizeDigitsOnly(raw: String): String {
    val sb = StringBuilder()
    for (ch in raw) {
        when (ch) {
            in '0'..'9' -> sb.append(ch)
            in '٠'..'٩' -> sb.append(('0'.code + (ch.code - '٠'.code)).toChar())
            in '۰'..'۹' -> sb.append(('0'.code + (ch.code - '۰'.code)).toChar())
        }
    }
    return sb.toString()
}

internal fun parseOpenAge(raw: String): Int? {
    val clean = normalizeDigitsOnly(raw)
    return clean.toIntOrNull()?.takeIf { it in 1..120 }
}
