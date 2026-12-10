package com.nawawikids.app.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.nawawikids.app.ui.theme.StorybookColors
import com.nawawikids.app.util.ArabicUtils
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Bright, joyful storybook sky background with soft floating clouds & gentle twinkling stars
 * (clean & airy so saturated world cards and buttons pop cleanly).
 */
@Composable
fun StorybookBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = StorybookColors.isDarkMode
    val bgTop = StorybookColors.BgTop
    val bgMidTop = StorybookColors.BgMidTop
    val creamBg = StorybookColors.CreamBg
    val creamWarm = StorybookColors.CreamWarm
    val goldStar = StorybookColors.GoldMain
    val skyAccent = StorybookColors.SkyAccent
    val violetDot = StorybookColors.VioletMain

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to bgTop,
                        0.26f to bgMidTop,
                        0.68f to creamBg,
                        1.0f to creamWarm
                    )
                )
            )
            .drawBehind {
                // Soft luminous atmospheric orbs/clouds in corners
                val orbColor1 = if (isDark) skyAccent.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.65f)
                val orbColor2 = if (isDark) violetDot.copy(alpha = 0.08f) else Color(0xFFFFF3C4).copy(alpha = 0.45f)
                drawCircle(
                    color = orbColor1,
                    radius = size.width * 0.42f,
                    center = Offset(size.width * 0.12f, size.height * 0.08f)
                )
                drawCircle(
                    color = orbColor1,
                    radius = size.width * 0.34f,
                    center = Offset(size.width * 0.90f, size.height * 0.22f)
                )
                drawCircle(
                    color = orbColor2,
                    radius = size.width * 0.48f,
                    center = Offset(size.width * 0.85f, size.height * 0.86f)
                )

                // Subtle starry sparkles (sparse & calm)
                val sparkleColor = if (isDark) goldStar.copy(alpha = 0.24f) else goldStar.copy(alpha = 0.14f)
                val positions = listOf(
                    0.15f to 0.14f,
                    0.82f to 0.10f,
                    0.72f to 0.36f,
                    0.18f to 0.52f,
                    0.88f to 0.64f,
                    0.26f to 0.82f
                )
                positions.forEachIndexed { idx, (fx, fy) ->
                    val r = if (idx % 2 == 0) 3.5.dp.toPx() else 2.4.dp.toPx()
                    drawCircle(
                        color = sparkleColor,
                        radius = r,
                        center = Offset(size.width * fx, size.height * fy)
                    )
                }
            },
        content = content
    )
}

/**
 * Clean, glossy storybook card with crisp subtle border and soft 3D bottom lip.
 */
@Composable
fun ToyCard(
    modifier: Modifier = Modifier,
    containerColor: Color = StorybookColors.SurfaceWhite,
    borderColor: Color = StorybookColors.SubtleBorder,
    lipColor: Color = StorybookColors.SubtleBorder,
    cornerRadius: Dp = 26.dp,
    lipHeight: Dp = 4.dp,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val effectiveLip = if (StorybookColors.isDarkMode) StorybookColors.LockedLip else lipColor
    Box(
        modifier = modifier
            .background(color = effectiveLip, shape = shape)
            .padding(bottom = lipHeight)
    ) {
        Surface(
            modifier = Modifier,
            shape = shape,
            color = containerColor,
            border = BorderStroke(1.5.dp, borderColor),
            shadowElevation = 3.dp
        ) {
            Column(
                modifier = Modifier.padding(contentPadding),
                content = content
            )
        }
    }
}

/**
 * Crisp, luminous storybook reading parchment card for the Hadith Matn.
 */
@Composable
fun CloudMatnCard(
    modifier: Modifier = Modifier,
    accentColor: Color = StorybookColors.MatnBorder,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val outerShape = RoundedCornerShape(28.dp)
    val lip = if (StorybookColors.isDarkMode) StorybookColors.MatnLip else accentColor.copy(alpha = 0.55f)
    Box(
        modifier = modifier
            .background(color = lip, shape = outerShape)
            .padding(bottom = 5.dp)
    ) {
        Box(
            modifier = Modifier
                .clip(outerShape)
                .background(
                    Brush.verticalGradient(
                        listOf(StorybookColors.MatnTop, StorybookColors.MatnBottom)
                    )
                )
                .border(2.dp, accentColor, outerShape)
                .drawBehind {
                    // Subtle luminous top sheen strip
                    drawRoundRect(
                        color = accentColor.copy(alpha = if (StorybookColors.isDarkMode) 0.14f else 0.12f),
                        topLeft = Offset(18.dp.toPx(), 0f),
                        size = Size(size.width - 36.dp.toPx(), 5.dp.toPx()),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                    )
                }
                .padding(contentPadding)
        ) {
            Column(content = content)
        }
    }
}

/**
 * Glossy 3D candy button with minimum 48dp touch target, soft highlight sheen, ripple feedback, and tactile lip.
 */
@Composable
fun CandyButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    topColor: Color = StorybookColors.TealMain,
    bottomColor: Color = StorybookColors.TealButtonBottom,
    borderColor: Color = StorybookColors.TealButtonBorder,
    lipColor: Color = StorybookColors.TealButtonBorder,
    contentColor: Color = Color.White,
    cornerRadius: Dp = 20.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    content: @Composable RowScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val alpha = if (enabled) 1f else 0.45f
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .background(color = lipColor.copy(alpha = alpha), shape = shape)
            .padding(bottom = 4.dp)
            .clip(shape)
            .background(
                brush = Brush.verticalGradient(
                    listOf(topColor.copy(alpha = alpha), bottomColor.copy(alpha = alpha))
                ),
                shape = shape
            )
            .drawBehind {
                // Subtle glossy cartoon highlight on upper edge
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.22f * alpha),
                    topLeft = Offset(10.dp.toPx(), 3.dp.toPx()),
                    size = Size((size.width - 20.dp.toPx()).coerceAtLeast(0f), size.height * 0.30f),
                    cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx())
                )
            }
            .border(1.5.dp, borderColor.copy(alpha = alpha), shape)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = ripple(color = Color.White),
                onClick = onClick
            )
            .padding(contentPadding),
        contentAlignment = Alignment.Center
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(7.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
            content = content
        )
    }
}

/**
 * Poster-inspired coral or custom ribbon header badge.
 */
@Composable
fun RibbonBadge(
    text: String,
    modifier: Modifier = Modifier,
    topColor: Color = Color(0xFFFB7185),
    bottomColor: Color = Color(0xFFE11D48),
    borderColor: Color = Color(0xFF881337),
    textColor: Color = Color.White
) {
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier = modifier
            .background(borderColor, shape)
            .padding(bottom = 3.dp)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(topColor, bottomColor)), shape)
            .border(2.dp, borderColor, shape)
            .padding(horizontal = 14.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = textColor,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Black
        )
    }
}

/**
 * Giant golden 5-point star medallion displaying the hadith number; pulses when Qari announces the hadith.
 */
@Composable
fun GoldenStarMedallion(
    number: Int,
    pulsing: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 74.dp
) {
    val infinite = rememberInfiniteTransition(label = "starPulse")
    val pulseScale by infinite.animateFloat(
        initialValue = 1f,
        targetValue = if (pulsing) 1.12f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(450),
            repeatMode = RepeatMode.Reverse
        ),
        label = "starScale"
    )

    Box(
        modifier = modifier
            .size(size)
            .scale(pulseScale),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = this.size.width / 2f
            val cy = this.size.height / 2f
            val outerR = this.size.minDimension * 0.46f
            val innerR = outerR * 0.46f
            val path = Path()
            for (i in 0 until 10) {
                val angle = -PI / 2.0 + i * PI / 5.0
                val r = if (i % 2 == 0) outerR else innerR
                val x = cx + (r * cos(angle)).toFloat()
                val y = cy + (r * sin(angle)).toFloat()
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close()
            if (pulsing) {
                drawCircle(
                    color = StorybookColors.GoldLight.copy(alpha = 0.55f),
                    radius = outerR * 1.12f,
                    center = Offset(cx, cy)
                )
            }
            drawPath(
                path = path,
                brush = Brush.verticalGradient(listOf(Color(0xFFFDE047), Color(0xFFF59E0B)))
            )
            drawPath(
                path = path,
                color = StorybookColors.GoldDark,
                style = Stroke(width = 3.dp.toPx(), join = StrokeJoin.Round)
            )
        }
        Text(
            text = ArabicUtils.toArabicDigits(number),
            color = Color(0xFF5C2C06),
            fontSize = 20.sp,
            fontWeight = FontWeight.Black,
            modifier = Modifier.padding(top = 3.dp)
        )
    }
}

/**
 * Loads bundled asset images (posters, Omar/Maryam avatars, stage scenes) via Coil.
 */
@Composable
fun AssetImage(
    assetPath: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val cleanPath = assetPath.removePrefix("assets/")
    val context = LocalContext.current
    AsyncImage(
        model = ImageRequest.Builder(context)
            .data("file:///android_asset/$cleanPath")
            .crossfade(true)
            .build(),
        contentDescription = contentDescription,
        contentScale = contentScale,
        modifier = modifier
    )
}
