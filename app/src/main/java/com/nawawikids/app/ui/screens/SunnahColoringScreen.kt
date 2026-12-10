package com.nawawikids.app.ui.screens

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint as AndroidPaint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FormatColorFill
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.nawawikids.app.model.Hadith
import com.nawawikids.app.model.HadithDataset
import com.nawawikids.app.model.SunnahBook
import com.nawawikids.app.model.SunnahBookIds
import com.nawawikids.app.model.UserProgress
import com.nawawikids.app.ui.components.AssetImage
import com.nawawikids.app.ui.components.ToyCard
import com.nawawikids.app.ui.theme.StorybookColors
import com.nawawikids.app.util.ArabicUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

private enum class ColoringTool(val label: String) {
    BUCKET("تعبئة"),
    BRUSH("فرشاة"),
    ERASER("ممحاة")
}

private data class ColoringPageItem(
    val bookId: String,
    val hadithId: Int,
    val numberLabel: String,
    val title: String,
    val benefit: String,
    val assetPath: String
)

private val CRAYON_COLORS = listOf(
    Color(0xFFFF476F), // Coral Pink
    Color(0xFFEF4444), // Bright Red
    Color(0xFFFF9800), // Sunny Orange
    Color(0xFFFFD600), // Bright Yellow
    Color(0xFF22C55E), // Leaf Green
    Color(0xFF00BFA5), // Turquoise
    Color(0xFF38BDF8), // Sky Blue
    Color(0xFF2563EB), // Royal Blue
    Color(0xFF8B5CF6), // Violet
    Color(0xFFEC4899), // Magenta
    Color(0xFFF6C6A5), // Warm Skin / Peach
    Color(0xFFD49A6A), // Tan / Warm Sand
    Color(0xFF8D5524), // Wood Brown
    Color(0xFF334155)  // Slate Dark
)

private const val WORK_SIZE = 512

/**
 * Interactive Hadith Coloring Book Studio ("مرسم السنة للتلوين"):
 * - Loads real custom B&W coloring pages for each Hadith in معجم الصغار (28) & الأربعين النووية (18+)
 * - Displays each Hadith's educational benefit ("فائدة الحديث") right beside the drawing
 * - Supports BOTH Tap-to-Fill Bucket (fast scanline Flood Fill) AND Smooth Crayon Brush + Eraser
 * - Keeps crisp black outlines cleanly multiplied on top so children never paint over the lines
 * - Undo history, clear, celebrate, and 1-tap Share artwork!
 */
@Composable
fun SunnahColoringScreen(
    books: List<SunnahBook>,
    progress: UserProgress,
    mojamDataset: HadithDataset,
    nawawiDataset: HadithDataset,
    onPlaySparkleSfx: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // Discover available coloring assets dynamically from assets/coloring/
    val availableColoringFiles = remember {
        runCatching { context.assets.list("coloring")?.toSet() ?: emptySet() }.getOrDefault(emptySet())
    }

    val mojamPages = remember(mojamDataset, availableColoringFiles) {
        buildColoringPages(SunnahBookIds.MOJAM_SIGHAR, "m", mojamDataset.hadiths, availableColoringFiles)
    }
    val nawawiPages = remember(nawawiDataset, availableColoringFiles) {
        buildColoringPages(SunnahBookIds.NAWAWI_40, "n", nawawiDataset.hadiths, availableColoringFiles)
    }

    var selectedBookId by remember { mutableStateOf(SunnahBookIds.MOJAM_SIGHAR) }
    var lockedNotice by remember { mutableStateOf<String?>(null) }
    val effectiveBookId = if (progress.isBookUnlocked(selectedBookId)) selectedBookId else SunnahBookIds.MOJAM_SIGHAR

    val currentPages = if (effectiveBookId == SunnahBookIds.NAWAWI_40) nawawiPages else mojamPages
    var selectedPageIndex by remember(effectiveBookId) { mutableIntStateOf(0) }
    val activePage = currentPages.getOrNull(selectedPageIndex) ?: currentPages.firstOrNull()

    // Coloring tool state
    var activeTool by remember { mutableStateOf(ColoringTool.BUCKET) }
    var selectedColor by remember { mutableStateOf(CRAYON_COLORS[0]) }
    var brushSizePx by remember { mutableFloatStateOf(24f) }
    var showBravo by remember { mutableStateOf(false) }

    // Backing bitmaps for current page (lineArt = B&W lines, colorLayer = user colors)
    var lineArtBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var outlineMask by remember { mutableStateOf<BooleanArray?>(null) }
    var colorLayerBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var displayBitmap by remember { mutableStateOf<ImageBitmap?>(null) }
    var canvasPxSize by remember { mutableStateOf(IntSize(WORK_SIZE, WORK_SIZE)) }

    // Live drag preview points + Undo bitmap stack
    var activeDragPoints by remember { mutableStateOf<List<Offset>>(emptyList()) }
    val undoStack = remember { mutableStateListOf<Bitmap>() }

    fun rebuildDisplayBitmap(colorBmp: Bitmap, lineBmp: Bitmap): ImageBitmap {
        val composed = Bitmap.createBitmap(WORK_SIZE, WORK_SIZE, Bitmap.Config.ARGB_8888)
        val c = AndroidCanvas(composed)
        c.drawBitmap(colorBmp, 0f, 0f, null)
        val multiplyPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.MULTIPLY)
        }
        c.drawBitmap(lineBmp, 0f, 0f, multiplyPaint)
        return composed.asImageBitmap()
    }

    fun pushUndoSnapshot() {
        val current = colorLayerBitmap ?: return
        val copy = current.copy(Bitmap.Config.ARGB_8888, false)
        undoStack.add(copy)
        if (undoStack.size > 15) {
            undoStack.removeAt(0)
        }
    }

    // Load selected coloring page into working bitmaps
    LaunchedEffect(activePage?.assetPath) {
        val path = activePage?.assetPath ?: return@LaunchedEffect
        showBravo = false
        activeDragPoints = emptyList()
        undoStack.clear()

        val loaded = withContext(Dispatchers.IO) {
            runCatching {
                context.assets.open(path).use { stream ->
                    val raw = BitmapFactory.decodeStream(stream) ?: return@runCatching null
                    val scaled = Bitmap.createScaledBitmap(raw, WORK_SIZE, WORK_SIZE, true)
                    if (raw != scaled) raw.recycle()
                    val mask = buildOutlineMask(scaled)
                    val colorLayer = Bitmap.createBitmap(WORK_SIZE, WORK_SIZE, Bitmap.Config.ARGB_8888).apply {
                        eraseColor(android.graphics.Color.WHITE)
                    }
                    Triple(scaled, mask, colorLayer)
                }
            }.getOrNull()
        }
        if (loaded != null) {
            lineArtBitmap = loaded.first
            outlineMask = loaded.second
            colorLayerBitmap = loaded.third
            displayBitmap = rebuildDisplayBitmap(loaded.third, loaded.first)
        }
    }

    fun applyFloodFill(tapOffset: Offset) {
        val colorBmp = colorLayerBitmap ?: return
        val lineBmp = lineArtBitmap ?: return
        val mask = outlineMask ?: return
        if (canvasPxSize.width <= 0 || canvasPxSize.height <= 0) return

        val bx = ((tapOffset.x / canvasPxSize.width) * WORK_SIZE).toInt().coerceIn(0, WORK_SIZE - 1)
        val by = ((tapOffset.y / canvasPxSize.height) * WORK_SIZE).toInt().coerceIn(0, WORK_SIZE - 1)
        if (mask[by * WORK_SIZE + bx]) return // Tapped directly on a black outline

        val fillArgb = if (activeTool == ColoringTool.ERASER) {
            android.graphics.Color.WHITE
        } else {
            selectedColor.toArgb()
        }

        pushUndoSnapshot()
        showBravo = false
        scope.launch {
            val updated = withContext(Dispatchers.Default) {
                val next = colorBmp.copy(Bitmap.Config.ARGB_8888, true)
                scanlineFloodFill(next, mask, bx, by, fillArgb)
                next
            }
            colorLayerBitmap = updated
            displayBitmap = rebuildDisplayBitmap(updated, lineBmp)
        }
    }

    fun commitBrushStroke(points: List<Offset>) {
        if (points.isEmpty()) return
        val colorBmp = colorLayerBitmap ?: return
        val lineBmp = lineArtBitmap ?: return
        if (canvasPxSize.width <= 0 || canvasPxSize.height <= 0) return

        pushUndoSnapshot()
        val scaleX = WORK_SIZE.toFloat() / canvasPxSize.width.toFloat()
        val scaleY = WORK_SIZE.toFloat() / canvasPxSize.height.toFloat()
        val next = colorBmp.copy(Bitmap.Config.ARGB_8888, true)
        val c = AndroidCanvas(next)
        val paint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            color = if (activeTool == ColoringTool.ERASER) android.graphics.Color.WHITE else selectedColor.toArgb()
            style = AndroidPaint.Style.STROKE
            strokeWidth = brushSizePx * scaleX
            strokeCap = AndroidPaint.Cap.ROUND
            strokeJoin = AndroidPaint.Join.ROUND
        }
        val path = android.graphics.Path()
        val first = points.first()
        path.moveTo(first.x * scaleX, first.y * scaleY)
        if (points.size == 1) {
            path.lineTo(first.x * scaleX + 0.5f, first.y * scaleY + 0.5f)
        } else {
            for (i in 1 until points.size) {
                path.lineTo(points[i].x * scaleX, points[i].y * scaleY)
            }
        }
        c.drawPath(path, paint)
        colorLayerBitmap = next
        displayBitmap = rebuildDisplayBitmap(next, lineBmp)
    }

    fun shareCurrentArtwork() {
        val colorBmp = colorLayerBitmap ?: return
        val lineBmp = lineArtBitmap ?: return
        val page = activePage ?: return
        scope.launch {
            val uri = withContext(Dispatchers.IO) {
                runCatching {
                    val exportBmp = Bitmap.createBitmap(WORK_SIZE, WORK_SIZE, Bitmap.Config.ARGB_8888)
                    val c = AndroidCanvas(exportBmp)
                    c.drawColor(android.graphics.Color.WHITE)
                    c.drawBitmap(colorBmp, 0f, 0f, null)
                    val mp = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                        xfermode = PorterDuffXfermode(PorterDuff.Mode.MULTIPLY)
                    }
                    c.drawBitmap(lineBmp, 0f, 0f, mp)
                    val dir = File(context.cacheDir, "certificates").apply { mkdirs() }
                    val file = File(dir, "sunnah_art_${page.bookId}_${page.hadithId}.png")
                    FileOutputStream(file).use { out ->
                        exportBmp.compress(Bitmap.CompressFormat.PNG, 100, out)
                    }
                    FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                }.getOrNull()
            }
            if (uri != null) {
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "image/png"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_TEXT, "لوحتي من تطبيق السنة النبوية للأطفال: ${page.title} — ${page.benefit}")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(intent, "مشاركة لوحتك الجميلة"))
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 760.dp),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Header + Book Selector (respects sequential unlocking!)
        item(key = "coloring_header") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "مرسم السنة للتلوين",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Black,
                            color = StorybookColors.StoryNavy
                        )
                        Text(
                            text = "لوّن قصص الأحاديث باللمس أو الفرشاة وتعلّم فائدتها",
                            style = MaterialTheme.typography.bodySmall,
                            color = StorybookColors.StoryMuted
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(
                            shape = CircleShape,
                            color = StorybookColors.SkySoft,
                            border = BorderStroke(1.5.dp, StorybookColors.SkyAccent),
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { shareCurrentArtwork() }
                                .testTag("coloring_share_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = "مشاركة اللوحة", tint = StorybookColors.SkyDark, modifier = Modifier.size(16.dp))
                                Text("مشاركة", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Black, color = StorybookColors.SkyDark)
                            }
                        }
                        Surface(
                            shape = CircleShape,
                            color = StorybookColors.GoldSoft,
                            border = BorderStroke(1.5.dp, StorybookColors.GoldMain),
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable {
                                    showBravo = true
                                    onPlaySparkleSfx()
                                }
                                .testTag("coloring_celebrate_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = StorybookColors.GoldDeep, modifier = Modifier.size(16.dp))
                                Text("أنهيت", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Black, color = StorybookColors.GoldDeep)
                            }
                        }
                    }
                }

                // Book Switcher with Custom Book Covers & Sequential Lock
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    books.filter { it.isAvailable }.forEach { book ->
                        val unlocked = progress.isBookUnlocked(book.id)
                        val active = effectiveBookId == book.id && unlocked
                        val pageCount = if (book.id == SunnahBookIds.NAWAWI_40) nawawiPages.size else mojamPages.size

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
                                        lockedNotice = null
                                        selectedBookId = book.id
                                    } else {
                                        lockedNotice = "${book.title}: ${progress.bookUnlockHint(book.id)}"
                                    }
                                }
                                .testTag("coloring_book_${book.id}")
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
                                        text = if (unlocked) "${ArabicUtils.toArabicDigits(pageCount)} لوحة" else "مغلق مؤقتاً",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (active) Color.White.copy(alpha = 0.9f) else StorybookColors.StoryMuted
                                    )
                                }
                            }
                        }
                    }
                }

                AnimatedVisibility(visible = lockedNotice != null) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = StorybookColors.GoldSoft,
                        border = BorderStroke(1.5.dp, StorybookColors.GoldMain),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = lockedNotice.orEmpty(),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Black,
                            color = StorybookColors.GoldDeep,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }

        // 2. Illustrated Coloring Pages Gallery Strip
        item(key = "coloring_pages_strip") {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                items(currentPages.indices.toList(), key = { idx -> "${effectiveBookId}_$idx" }) { idx ->
                    val page = currentPages[idx]
                    val selected = idx == selectedPageIndex
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (selected) StorybookColors.CoralMain else StorybookColors.SurfaceWhite,
                        border = BorderStroke(
                            if (selected) 2.5.dp else 1.5.dp,
                            if (selected) StorybookColors.CoralDark else StorybookColors.SubtleBorder
                        ),
                        modifier = Modifier
                            .width(96.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { selectedPageIndex = idx }
                            .testTag("coloring_page_${page.bookId}_${page.hadithId}")
                    ) {
                        Column(
                            modifier = Modifier.padding(6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            AssetImage(
                                assetPath = page.assetPath,
                                contentDescription = page.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color.White)
                                    .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(12.dp))
                            )
                            Text(
                                text = "${ArabicUtils.toArabicDigits(page.hadithId)}. ${page.title}",
                                style = MaterialTheme.typography.labelSmall,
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

        // 3. Educational Idea & Benefit Card ("فائدة اللوحة والحديث")
        if (activePage != null) {
            item(key = "coloring_benefit_card") {
                ToyCard(
                    containerColor = StorybookColors.GoldSoft,
                    borderColor = StorybookColors.GoldMain,
                    lipColor = StorybookColors.GoldDark,
                    cornerRadius = 20.dp,
                    lipHeight = 4.dp,
                    contentPadding = PaddingValues(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(StorybookColors.GoldMain),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Lightbulb, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "${activePage.numberLabel}: ${activePage.title}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Black,
                                color = StorybookColors.StoryNavy
                            )
                            Text(
                                text = activePage.benefit,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = StorybookColors.GoldDeep
                            )
                        }
                    }
                }
            }
        }

        if (showBravo) {
            item(key = "coloring_bravo") {
                ToyCard(
                    containerColor = StorybookColors.EmeraldSoft,
                    borderColor = StorybookColors.EmeraldMain,
                    lipColor = StorybookColors.EmeraldDark,
                    contentPadding = PaddingValues(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = StorybookColors.EmeraldDark, modifier = Modifier.size(24.dp))
                        Text(
                            text = "ما شاء الله! لوحة رائعة ومليئة بالألوان الجميلة يا فنان السنة!",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Black,
                            color = StorybookColors.EmeraldDark
                        )
                    }
                }
            }
        }

        // 4. Interactive Real Coloring Canvas (Tap Flood-Fill + Smooth Brush with Crisp Multiply Outlines)
        item(key = "coloring_canvas") {
            ToyCard(
                containerColor = Color.White,
                borderColor = StorybookColors.SkyAccent,
                lipColor = StorybookColors.SkyDark,
                cornerRadius = 24.dp,
                lipHeight = 5.dp,
                contentPadding = PaddingValues(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color.White)
                        .border(1.5.dp, Color(0xFFE2E8F0), RoundedCornerShape(18.dp))
                        .onSizeChanged { canvasPxSize = it }
                        .pointerInput(activeTool, selectedColor, brushSizePx, activePage?.assetPath) {
                            detectTapGestures { offset ->
                                if (activeTool == ColoringTool.BUCKET) {
                                    applyFloodFill(offset)
                                } else {
                                    commitBrushStroke(listOf(offset))
                                    showBravo = false
                                }
                            }
                        }
                        .pointerInput(activeTool, selectedColor, brushSizePx, activePage?.assetPath) {
                            detectDragGestures(
                                onDragStart = { start ->
                                    if (activeTool != ColoringTool.BUCKET) {
                                        activeDragPoints = listOf(start)
                                        showBravo = false
                                    }
                                },
                                onDrag = { change, _ ->
                                    if (activeTool != ColoringTool.BUCKET) {
                                        change.consume()
                                        activeDragPoints = activeDragPoints + change.position
                                    }
                                },
                                onDragEnd = {
                                    if (activeTool != ColoringTool.BUCKET && activeDragPoints.isNotEmpty()) {
                                        commitBrushStroke(activeDragPoints)
                                        activeDragPoints = emptyList()
                                    }
                                },
                                onDragCancel = {
                                    activeDragPoints = emptyList()
                                }
                            )
                        }
                        .testTag("coloring_canvas_surface")
                ) {
                    val bmp = displayBitmap
                    if (bmp != null) {
                        Image(
                            bitmap = bmp,
                            contentDescription = activePage?.title ?: "لوحة التلوين",
                            contentScale = ContentScale.FillBounds,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    // Live preview of active brush stroke while dragging
                    if (activeDragPoints.size >= 2) {
                        val previewColor = if (activeTool == ColoringTool.ERASER) Color.White else selectedColor.copy(alpha = 0.72f)
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val path = Path().apply {
                                moveTo(activeDragPoints.first().x, activeDragPoints.first().y)
                                for (i in 1 until activeDragPoints.size) {
                                    lineTo(activeDragPoints[i].x, activeDragPoints[i].y)
                                }
                            }
                            drawPath(
                                path = path,
                                color = previewColor,
                                style = Stroke(width = brushSizePx, cap = StrokeCap.Round, join = StrokeJoin.Round)
                            )
                        }
                    }
                }
            }
        }

        // 5. Vibrant Crayon Palette + Fill Bucket / Brush / Eraser / Undo / Clear Tools
        item(key = "coloring_tools") {
            ToyCard(
                containerColor = StorybookColors.SurfaceWhite,
                borderColor = StorybookColors.SubtleBorder,
                lipColor = StorybookColors.SubtleBorder,
                cornerRadius = 22.dp,
                contentPadding = PaddingValues(12.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    // 14 Bright Kids Colors
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(CRAYON_COLORS) { col ->
                            val picked = activeTool != ColoringTool.ERASER && selectedColor == col
                            Box(
                                modifier = Modifier
                                    .size(if (picked) 42.dp else 36.dp)
                                    .clip(CircleShape)
                                    .background(col)
                                    .border(
                                        width = if (picked) 3.5.dp else 2.dp,
                                        color = if (picked) StorybookColors.GoldMain else Color.White,
                                        shape = CircleShape
                                    )
                                    .clickable {
                                        if (activeTool == ColoringTool.ERASER) {
                                            activeTool = ColoringTool.BUCKET
                                        }
                                        selectedColor = col
                                    }
                            )
                        }
                    }

                    // Primary Tools Row: Bucket Fill | Brush | Eraser | Undo | Clear
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            ToolPillChip(
                                icon = Icons.Rounded.FormatColorFill,
                                label = "تعبئة",
                                active = activeTool == ColoringTool.BUCKET,
                                accent = StorybookColors.VioletMain,
                                onClick = { activeTool = ColoringTool.BUCKET },
                                testTag = "coloring_tool_bucket"
                            )
                            ToolPillChip(
                                icon = Icons.Rounded.Brush,
                                label = "فرشاة",
                                active = activeTool == ColoringTool.BRUSH,
                                accent = StorybookColors.SkyAccent,
                                onClick = { activeTool = ColoringTool.BRUSH },
                                testTag = "coloring_tool_brush"
                            )
                            ToolPillChip(
                                icon = Icons.Rounded.CleaningServices,
                                label = "ممحاة",
                                active = activeTool == ColoringTool.ERASER,
                                accent = StorybookColors.CoralMain,
                                onClick = { activeTool = ColoringTool.ERASER },
                                testTag = "coloring_tool_eraser"
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            ToolIconCircle(
                                icon = Icons.AutoMirrored.Rounded.Undo,
                                description = "تراجع",
                                active = undoStack.isNotEmpty(),
                                onClick = {
                                    val lineBmp = lineArtBitmap ?: return@ToolIconCircle
                                    if (undoStack.isNotEmpty()) {
                                        val prev = undoStack.removeAt(undoStack.lastIndex)
                                        colorLayerBitmap = prev
                                        displayBitmap = rebuildDisplayBitmap(prev, lineBmp)
                                    }
                                }
                            )
                            ToolIconCircle(
                                icon = Icons.Rounded.DeleteOutline,
                                description = "مسح الكل",
                                active = false,
                                onClick = {
                                    val lineBmp = lineArtBitmap ?: return@ToolIconCircle
                                    pushUndoSnapshot()
                                    val fresh = Bitmap.createBitmap(WORK_SIZE, WORK_SIZE, Bitmap.Config.ARGB_8888).apply {
                                        eraseColor(android.graphics.Color.WHITE)
                                    }
                                    colorLayerBitmap = fresh
                                    displayBitmap = rebuildDisplayBitmap(fresh, lineBmp)
                                    showBravo = false
                                }
                            )
                        }
                    }

                    // Brush Size Selector (visible when Brush or Eraser is active)
                    AnimatedVisibility(visible = activeTool != ColoringTool.BUCKET) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "حجم الفرشاة:",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Black,
                                color = StorybookColors.StoryMuted
                            )
                            listOf(14f to "رفيع", 24f to "متوسط", 40f to "عريض").forEach { (sz, lbl) ->
                                val active = brushSizePx == sz
                                Surface(
                                    shape = CircleShape,
                                    color = if (active) StorybookColors.SkySoft else StorybookColors.SubtleSurface,
                                    border = BorderStroke(1.5.dp, if (active) StorybookColors.SkyAccent else StorybookColors.SubtleBorder),
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .clickable { brushSizePx = sz }
                                ) {
                                    Text(
                                        text = lbl,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = StorybookColors.StoryNavy,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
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

@Composable
private fun ToolPillChip(
    icon: ImageVector,
    label: String,
    active: Boolean,
    accent: Color,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        shape = CircleShape,
        color = if (active) accent else StorybookColors.SubtleSurface,
        border = BorderStroke(1.5.dp, if (active) accent else StorybookColors.SubtleBorder),
        modifier = Modifier
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = label, tint = if (active) Color.White else StorybookColors.StoryNavy, modifier = Modifier.size(16.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Black,
                color = if (active) Color.White else StorybookColors.StoryNavy
            )
        }
    }
}

@Composable
private fun ToolIconCircle(
    icon: ImageVector,
    description: String,
    active: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(if (active) StorybookColors.GoldSoft else StorybookColors.SubtleSurface)
            .border(1.5.dp, if (active) StorybookColors.GoldMain else StorybookColors.SubtleBorder, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = if (active) StorybookColors.GoldDeep else StorybookColors.StoryNavy,
            modifier = Modifier.size(19.dp)
        )
    }
}

private fun buildColoringPages(
    bookId: String,
    prefix: String,
    hadiths: List<Hadith>,
    availableFiles: Set<String>
): List<ColoringPageItem> {
    return hadiths.mapNotNull { h ->
        val filename = String.format("%s%02d.webp", prefix, h.id)
        if (!availableFiles.contains(filename)) return@mapNotNull null
        val benefit = h.lessons.firstOrNull()?.takeIf { it.isNotBlank() }
            ?: h.meaning.takeIf { it.isNotBlank() }
            ?: "لوّن واستمتع بتعلّم هذا الحديث النبوي الشريف!"
        ColoringPageItem(
            bookId = bookId,
            hadithId = h.id,
            numberLabel = h.numberAr,
            title = h.title,
            benefit = benefit,
            assetPath = "coloring/$filename"
        )
    }
}

/**
 * Builds a watertight binary barrier mask from the B&W coloring page so black outlines
 * stop flood-fill cleanly without leaking between closed shapes.
 */
private fun buildOutlineMask(lineArt: Bitmap): BooleanArray {
    val w = lineArt.width
    val h = lineArt.height
    val pixels = IntArray(w * h)
    lineArt.getPixels(pixels, 0, w, 0, 0, w, h)
    val mask = BooleanArray(w * h)
    for (i in pixels.indices) {
        val px = pixels[i]
        val r = (px shr 16) and 0xFF
        val g = (px shr 8) and 0xFF
        val b = px and 0xFF
        val lum = (r * 30 + g * 59 + b * 11) / 100
        mask[i] = lum < 170
    }
    return mask
}

/**
 * Fast iterative scanline Flood Fill (fills a 512x512 region in ~10ms without recursion overflow).
 */
private fun scanlineFloodFill(
    bitmap: Bitmap,
    outlineMask: BooleanArray,
    startX: Int,
    startY: Int,
    replacementColor: Int
) {
    val w = bitmap.width
    val h = bitmap.height
    val pixels = IntArray(w * h)
    bitmap.getPixels(pixels, 0, w, 0, 0, w, h)

    val startIdx = startY * w + startX
    if (outlineMask[startIdx]) return
    val targetColor = pixels[startIdx]
    if (targetColor == replacementColor) return

    val stackX = IntArray(w * h)
    val stackY = IntArray(w * h)
    var top = 0
    stackX[top] = startX
    stackY[top] = startY
    top++

    while (top > 0) {
        top--
        val x = stackX[top]
        val y = stackY[top]
        var lx = x
        val rowOffset = y * w

        while (lx >= 0 && !outlineMask[rowOffset + lx] && pixels[rowOffset + lx] == targetColor) {
            lx--
        }
        lx++

        var spanAbove = false
        var spanBelow = false
        var cx = lx
        while (cx < w && !outlineMask[rowOffset + cx] && pixels[rowOffset + cx] == targetColor) {
            pixels[rowOffset + cx] = replacementColor

            if (y > 0) {
                val upIdx = (y - 1) * w + cx
                val upMatch = !outlineMask[upIdx] && pixels[upIdx] == targetColor
                if (!spanAbove && upMatch) {
                    if (top < stackX.size) {
                        stackX[top] = cx
                        stackY[top] = y - 1
                        top++
                    }
                    spanAbove = true
                } else if (spanAbove && !upMatch) {
                    spanAbove = false
                }
            }

            if (y < h - 1) {
                val dnIdx = (y + 1) * w + cx
                val dnMatch = !outlineMask[dnIdx] && pixels[dnIdx] == targetColor
                if (!spanBelow && dnMatch) {
                    if (top < stackX.size) {
                        stackX[top] = cx
                        stackY[top] = y + 1
                        top++
                    }
                    spanBelow = true
                } else if (spanBelow && !dnMatch) {
                    spanBelow = false
                }
            }
            cx++
        }
    }

    bitmap.setPixels(pixels, 0, w, 0, 0, w, h)
}
