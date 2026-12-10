package com.nawawikids.app.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.nawawikids.app.R
import com.nawawikids.app.model.SunnahBookIds
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Renders personalized Arabic completion certificates for BOTH:
 * 1) معجم الصغار -> assets/certificate_mojam.jpg (1600x1200, aspect ratio 4:3)
 * 2) الأربعون النووية -> assets/certificate_template.png (1451x1084)
 */
object CertificateRenderer {

    const val TEMPLATE_ASPECT_RATIO = 1451f / 1084f
    const val MOJAM_ASPECT_RATIO = 1600f / 1200f
    private const val SIGNATURE_LABEL = "منصة أبطال السنة"

    fun aspectRatioForBook(bookId: String): Float =
        if (bookId == SunnahBookIds.MOJAM_SIGHAR) MOJAM_ASPECT_RATIO else TEMPLATE_ASPECT_RATIO

    fun renderCertificateBitmap(
        context: Context,
        rawStudentName: String,
        bookId: String = SunnahBookIds.MOJAM_SIGHAR,
        dateString: String = SimpleDateFormat("yyyy/MM/dd", Locale.US).format(Date())
    ): Bitmap? {
        return if (bookId == SunnahBookIds.MOJAM_SIGHAR) {
            renderMojamCertificate(context, rawStudentName, dateString)
        } else {
            renderNawawiCertificate(context, rawStudentName, dateString)
        }
    }

    private fun renderMojamCertificate(
        context: Context,
        rawStudentName: String,
        dateString: String
    ): Bitmap? {
        val baseBitmap = try {
            context.assets.open("certificate_mojam.jpg").use { stream ->
                BitmapFactory.decodeStream(stream)
            }
        } catch (_: Exception) {
            null
        } ?: return null

        val mutable = baseBitmap.copy(Bitmap.Config.ARGB_8888, true)
        baseBitmap.recycle()

        val canvas = Canvas(mutable)
        val scaleX = mutable.width / 1600f
        val scaleY = mutable.height / 1200f

        // Blend out placeholder dots in the bottom Date & Signature clouds using exact sampled cream (#FFFAE7)
        val cloudMaskPaint = Paint().apply {
            color = Color.rgb(255, 250, 231)
            style = Paint.Style.FILL
        }
        // Date dotted line region (bottom-left cloud, left of "التاريخ:")
        canvas.drawRect(338f * scaleX, 1086f * scaleY, 580f * scaleX, 1114f * scaleY, cloudMaskPaint)
        // Signature dotted line region (bottom-right cloud, left of "التوقيع:")
        canvas.drawRect(928f * scaleX, 1086f * scaleY, 1172f * scaleX, 1114f * scaleY, cloudMaskPaint)

        val nameTypeface = loadNameTypeface(context)
        val detailTypeface = loadDetailTypeface(context, nameTypeface)

        val cleanName = rawStudentName.trim().take(50).ifBlank { "الطالب المتفوق" }
        val arabicDate = ArabicUtils.toArabicDigits(dateString)

        // 1. Student Name inside the central dashed blue pill (clear of pencil on left, y=342..424)
        drawFittedVerticallyCenteredText(
            canvas = canvas,
            text = cleanName,
            typeface = nameTypeface,
            centerX = 830f * scaleX,
            centerY = 382f * scaleY,
            maxWidth = 760f * scaleX,
            maxSizePx = 56f * scaleY,
            minSizePx = 24f * scaleY,
            color = Color.rgb(24, 52, 92)
        )

        // 2. Date inside bottom-left cloud
        drawFittedVerticallyCenteredText(
            canvas = canvas,
            text = arabicDate,
            typeface = detailTypeface,
            centerX = 458f * scaleX,
            centerY = 1096f * scaleY,
            maxWidth = 225f * scaleX,
            maxSizePx = 32f * scaleY,
            minSizePx = 16f * scaleY,
            color = Color.rgb(68, 45, 25)
        )

        // 3. Signature inside bottom-right cloud
        drawFittedVerticallyCenteredText(
            canvas = canvas,
            text = SIGNATURE_LABEL,
            typeface = detailTypeface,
            centerX = 1050f * scaleX,
            centerY = 1096f * scaleY,
            maxWidth = 230f * scaleX,
            maxSizePx = 31f * scaleY,
            minSizePx = 16f * scaleY,
            color = Color.rgb(15, 118, 110)
        )

        return mutable
    }

    private fun renderNawawiCertificate(
        context: Context,
        rawStudentName: String,
        dateString: String
    ): Bitmap? {
        val baseBitmap = try {
            context.assets.open("certificate_template.png").use { stream ->
                BitmapFactory.decodeStream(stream)
            }
        } catch (_: Exception) {
            null
        } ?: return null

        val mutable = baseBitmap.copy(Bitmap.Config.ARGB_8888, true)
        baseBitmap.recycle()

        val canvas = Canvas(mutable)
        val scaleX = mutable.width / 1451f
        val scaleY = mutable.height / 1084f

        val dateCloudMaskPaint = Paint().apply {
            color = Color.rgb(254, 250, 232)
            style = Paint.Style.FILL
        }
        canvas.drawRect(310f * scaleX, 993f * scaleY, 526f * scaleX, 1005f * scaleY, dateCloudMaskPaint)

        val signatureCloudMaskPaint = Paint().apply {
            color = Color.rgb(253, 248, 230)
            style = Paint.Style.FILL
        }
        canvas.drawRect(844f * scaleX, 993f * scaleY, 1066f * scaleX, 1005f * scaleY, signatureCloudMaskPaint)

        val nameTypeface = loadNameTypeface(context)
        val detailTypeface = loadDetailTypeface(context, nameTypeface)

        val cleanName = rawStudentName.trim().take(50).ifBlank { "الطالب المتفوق" }
        val arabicDate = ArabicUtils.toArabicDigits(dateString)

        drawFittedVerticallyCenteredText(
            canvas = canvas,
            text = cleanName,
            typeface = nameTypeface,
            centerX = 695f * scaleX,
            centerY = 345f * scaleY,
            maxWidth = 680f * scaleX,
            maxSizePx = 50f * scaleY,
            minSizePx = 22f * scaleY,
            color = Color.rgb(30, 58, 95)
        )

        drawFittedVerticallyCenteredText(
            canvas = canvas,
            text = arabicDate,
            typeface = detailTypeface,
            centerX = 418f * scaleX,
            centerY = 988f * scaleY,
            maxWidth = 196f * scaleX,
            maxSizePx = 29f * scaleY,
            minSizePx = 16f * scaleY,
            color = Color.rgb(68, 45, 25)
        )

        drawFittedVerticallyCenteredText(
            canvas = canvas,
            text = SIGNATURE_LABEL,
            typeface = detailTypeface,
            centerX = 955f * scaleX,
            centerY = 988f * scaleY,
            maxWidth = 206f * scaleX,
            maxSizePx = 28f * scaleY,
            minSizePx = 15f * scaleY,
            color = Color.rgb(15, 118, 110)
        )

        return mutable
    }

    private fun loadNameTypeface(context: Context): Typeface = try {
        ResourcesCompat.getFont(context, R.font.tajawal_extrabold)
            ?: ResourcesCompat.getFont(context, R.font.amiri_bold)
            ?: Typeface.DEFAULT_BOLD
    } catch (_: Exception) {
        Typeface.DEFAULT_BOLD
    }

    private fun loadDetailTypeface(context: Context, fallback: Typeface): Typeface = try {
        ResourcesCompat.getFont(context, R.font.tajawal_bold) ?: fallback
    } catch (_: Exception) {
        fallback
    }

    private fun drawFittedVerticallyCenteredText(
        canvas: Canvas,
        text: String,
        typeface: Typeface,
        centerX: Float,
        centerY: Float,
        maxWidth: Float,
        maxSizePx: Float,
        minSizePx: Float,
        color: Int
    ) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            this.typeface = typeface
            textAlign = Paint.Align.CENTER
        }
        var size = maxSizePx
        val bounds = Rect()
        while (size >= minSizePx) {
            paint.textSize = size
            paint.getTextBounds(text, 0, text.length, bounds)
            if (bounds.width() <= maxWidth) break
            size -= 1f
        }
        val fm = paint.fontMetrics
        val baselineY = centerY - (fm.ascent + fm.descent) / 2f
        canvas.drawText(text, centerX, baselineY, paint)
    }

    fun saveAndGetShareUri(context: Context, bitmap: Bitmap, filePrefix: String = "sunnah_certificate"): Uri? {
        return try {
            val dir = File(context.cacheDir, "certificates").apply { mkdirs() }
            val file = File(dir, "${filePrefix}.png")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
            }
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        } catch (_: Exception) {
            null
        }
    }
}
