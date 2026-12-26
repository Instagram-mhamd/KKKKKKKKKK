package com.abdulrahmandawood.quran.core.util

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.widget.Toast
import androidx.core.content.FileProvider
import com.abdulrahmandawood.quran.domain.model.Ayah
import java.io.File
import java.io.FileOutputStream

object ShareHelper {

    fun copyText(context: Context, label: String, text: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText(label, text))
        Toast.makeText(context, "تم النسخ إلى الحافظة", Toast.LENGTH_SHORT).show()
    }

    fun shareText(context: Context, text: String, chooserTitle: String = "مشاركة") {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, chooserTitle))
    }

    fun formatAyahForShare(surahName: String, ayah: Ayah): String {
        return "﴿${ayah.textUthmani}﴾\n— سورة $surahName، الآية ${ArabicNormalizer.toArabicDigits(ayah.ayah)}\n\nتطبيق القرآن الكريم — صدقة جارية من قبل ABDULRAHMAN DAWOOD"
    }

    /**
     * Generates an elegant portrait Quranic verse image card and shares it via FileProvider.
     */
    fun shareAyahAsImageCard(context: Context, surahName: String, ayah: Ayah) {
        val width = 1080
        val height = 1350
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Warm cream parchment background
        canvas.drawColor(Color.parseColor("#FBF5E6"))

        // Outer emerald frame
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = Color.parseColor("#0F5132")
            strokeWidth = 10f
        }
        canvas.drawRoundRect(RectF(48f, 48f, width - 48f, height - 48f), 28f, 28f, borderPaint)

        // Inner antique gold frame
        val innerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = Color.parseColor("#B8860B")
            strokeWidth = 3f
        }
        canvas.drawRoundRect(RectF(68f, 68f, width - 68f, height - 68f), 20f, 20f, innerPaint)

        // Surah title header
        val headerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F5132")
            textSize = 46f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        canvas.drawText("سورة $surahName", width / 2f, 175f, headerPaint)

        // Verse text centered
        val versePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E1A12")
            textSize = 54f
            typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
        }
        val textWidth = width - 210
        val verseContent = "﴿ ${ayah.textUthmani} ﴾"
        val layout = StaticLayout.Builder
            .obtain(verseContent, 0, verseContent.length, versePaint, textWidth)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setLineSpacing(24f, 1.35f)
            .build()

        canvas.save()
        val textTop = ((height - layout.height) / 2f).coerceAtLeast(240f)
        canvas.translate(105f, textTop)
        layout.draw(canvas)
        canvas.restore()

        // Ayah number footer
        val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#946811")
            textSize = 34f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText(
            "الآية ${ArabicNormalizer.toArabicDigits(ayah.ayah)}  •  الصفحة ${ArabicNormalizer.toArabicDigits(ayah.page)}",
            width / 2f,
            height - 175f,
            metaPaint
        )

        val creditPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#5F5646")
            textSize = 24f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            "تطبيق القرآن الكريم  •  صدقة جارية: ABDULRAHMAN DAWOOD",
            width / 2f,
            height - 110f,
            creditPaint
        )

        val cardsDir = File(context.cacheDir, "cards").apply { mkdirs() }
        val file = File(cardsDir, "ayah_${ayah.surah}_${ayah.ayah}.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
        }

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, formatAyahForShare(surahName, ayah))
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "مشاركة بطاقة الآية"))
    }
}
