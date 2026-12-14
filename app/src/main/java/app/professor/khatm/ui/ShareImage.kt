package app.professor.khatm.ui

import android.content.Context
import android.content.Intent
import android.graphics.*
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import app.professor.khatm.R
import app.professor.khatm.data.Ku
import app.professor.khatm.ui.Palettes
import app.professor.khatm.data.Quran
import java.io.File
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Renders ayat as a beautiful image card and opens the share sheet */
object ShareImage {
    private fun layout(text: String, paint: TextPaint, width: Int, spacing: Float): StaticLayout =
        StaticLayout.Builder.obtain(text, 0, text.length, paint, width)
            .setAlignment(Layout.Alignment.ALIGN_CENTER).setLineSpacing(0f, spacing).build()

    private fun star(c: Canvas, cx: Float, cy: Float, r: Float, inner: Float, p: Paint) {
        val path = Path()
        for (i in 0 until 16) {
            val a = -PI / 2 + i * PI / 8; val rr = if (i % 2 == 0) r else r * inner
            val x = cx + (rr * cos(a)).toFloat(); val y = cy + (rr * sin(a)).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close(); c.drawPath(path, p)
    }

    fun render(ctx: Context, from: Int, to: Int, translation: List<String>): Bitmap {
        val pal = Palettes.cur
        val w = 1080; val h = 1350
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val bg = Paint().apply { shader = LinearGradient(0f, 0f, 0f, h.toFloat(), intArrayOf(pal.primary.toArgb(), pal.deep.toArgb(), pal.night.toArgb()), null, Shader.TileMode.CLAMP) }
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bg)
        val gold = pal.gold.toArgb()
        val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 2f; color = gold; alpha = 22 }
        var y = 0f; var row = 0
        while (y < h + 120) { var x = if (row % 2 == 0) 0f else 60f; while (x < w + 120) { star(c, x, y, 40f, 0.72f, line); x += 120f }; y += 104f; row++ }
        val frame = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 4f; color = gold }
        c.drawRoundRect(RectF(40f, 40f, w - 40f, h - 40f), 48f, 48f, frame)
        frame.strokeWidth = 1.5f; frame.alpha = 120
        c.drawRoundRect(RectF(58f, 58f, w - 58f, h - 58f), 40f, 40f, frame)

        val amiri = ResourcesCompat.getFont(ctx, R.font.amiri_quran) ?: Typeface.SERIF
        val vazir = ResourcesCompat.getFont(ctx, R.font.vazir_medium) ?: Typeface.DEFAULT
        // medallion
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = gold }
        star(c, w / 2f, 150f, 62f, 0.8f, fill)
        fill.color = pal.deep.toArgb(); star(c, w / 2f, 150f, 50f, 0.8f, fill)
        val num = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = gold; textSize = 38f; typeface = vazir; textAlign = Paint.Align.CENTER }
        c.drawText(Ku.num(Quran.ayahOf(from)), w / 2f, 164f, num)
        val title = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = gold; textSize = 58f; typeface = amiri; textAlign = Paint.Align.CENTER }
        c.drawText("سُورَةُ " + Quran.name(Quran.surahOf(from)), w / 2f, 290f, title)

        val ar = Quran.ar(ctx)
        val arText = ayatText(ar, from, to)
        var arSize = 64f
        val arPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.WHITE; typeface = amiri }
        val tPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFF1E9D2.toInt(); typeface = vazir }
        val tText = translation.joinToString("\n")
        var arL: StaticLayout; var tL: StaticLayout
        val avail = h - 360 - 170
        do {
            arPaint.textSize = arSize; tPaint.textSize = (arSize * 0.5f).coerceAtLeast(26f)
            arL = layout(arText, arPaint, w - 200, 1.35f)
            tL = layout(tText, tPaint, w - 220, 1.25f)
            arSize -= 3f
        } while (arL.height + tL.height + 60 > avail && arSize > 26f)
        var top = 340f + ((avail - arL.height - tL.height - 60) / 2f).coerceAtLeast(0f)
        c.save(); c.translate(100f, top); arL.draw(c); c.restore()
        top += arL.height + 30f
        val div = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = gold; strokeWidth = 2f }
        c.drawLine(w / 2f - 160f, top, w / 2f + 160f, top, div)
        star(c, w / 2f, top, 10f, 0.5f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = gold })
        top += 30f
        c.save(); c.translate(110f, top); tL.draw(c); c.restore()

        val foot = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = gold; textSize = 30f; typeface = vazir; textAlign = Paint.Align.CENTER }
        c.drawText(Quran.ref(from) + (if (to > from) "–" + Ku.num(Quran.ayahOf(to)) else ""), w / 2f, h - 130f, foot)
        foot.alpha = 170; foot.textSize = 26f
        c.drawText("ختمی ئاسان · t.me/professorkurdish", w / 2f, h - 86f, foot)
        return bmp
    }

    fun share(ctx: Context, from: Int, to: Int = from) {
        try {
            val tr = Quran.tr(ctx)
            val bmp = render(ctx, from, to, (from..to).map { tr[it] })
            val dir = File(ctx.cacheDir, "share").apply { mkdirs() }
            val f = File(dir, "ayah.png")
            f.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
            val uri = FileProvider.getUriForFile(ctx, ctx.packageName + ".files", f)
            val i = Intent(Intent.ACTION_SEND).setType("image/png").putExtra(Intent.EXTRA_STREAM, uri)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            ctx.startActivity(Intent.createChooser(i, "ناردنی وێنەی ئایەت").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (e: Exception) {
            android.widget.Toast.makeText(ctx, "نەتوانرا وێنە دروست بکرێت", android.widget.Toast.LENGTH_SHORT).show()
        }
    }
}
