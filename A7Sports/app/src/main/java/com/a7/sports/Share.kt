package com.a7.sports

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Draws the table onto a picture and hands it to the share sheet, so a member can send the standings
 * to a group chat where a CSV would be useless. No library and no network: plain Canvas drawing.
 */
object TableImage {

    private const val W = 1080
    private const val PAD = 32f
    private const val ROW = 56f
    private const val NUM_COL = 70f

    fun share(ctx: Context, title: String, rows: List<StandRow>) {
        val file = try { write(ctx, title, rows) } catch (e: Exception) { null } ?: return
        val uri = FileProvider.getUriForFile(ctx, ctx.packageName + ".fileprovider", file)
        val send = Intent(Intent.ACTION_SEND).setType("image/png")
            .putExtra(Intent.EXTRA_STREAM, uri)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        ctx.startActivity(Intent.createChooser(send, null))
    }

    private fun write(ctx: Context, title: String, rows: List<StandRow>): File {
        val head = 150f
        val foot = 70f
        val h = (head + ROW * (rows.size + 1) + foot).toInt()
        val bmp = Bitmap.createBitmap(W, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(0xFF0B1020.toInt())

        val white = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFF2F5FF.toInt() }
        val grey = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF9AA6C4.toInt() }
        val accent = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF4DA3FF.toInt() }

        white.textSize = 44f; white.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        c.drawText(title, PAD, 70f, white)
        grey.textSize = 26f
        val stamp = SimpleDateFormat("dd MMM yyyy", Locale.US).format(Date())
        c.drawText("A7 SPORTS  -  $stamp", PAD, 112f, grey)

        val numRight = FloatArray(6) { i -> W - PAD - i * NUM_COL }
        val labels = listOf("Pts", "GD", "L", "D", "W", "P")
        val headY = head + 30f
        val bold = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF9AA6C4.toInt(); textSize = 26f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD); textAlign = Paint.Align.RIGHT }
        labels.forEachIndexed { i, t -> c.drawText(t, numRight[i], headY, bold) }
        bold.textAlign = Paint.Align.LEFT
        c.drawText("#", PAD, headY, bold)

        val body = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFF2F5FF.toInt(); textSize = 30f }
        val bodyNum = Paint(body).apply { textAlign = Paint.Align.RIGHT; textSize = 28f }
        val line = Paint().apply { color = 0xFF1E2942.toInt(); strokeWidth = 1f }

        rows.forEachIndexed { i, x ->
            val y = head + ROW * (i + 1)
            if (i > 0) c.drawLine(PAD, y - ROW + 4f, W - PAD, y - ROW + 4f, line)
            val base = y + 26f
            grey.textSize = 26f
            c.drawText("${x.pos}", PAD + 4f, base, grey)
            val maxName = W - PAD - 6 * NUM_COL - 90f
            c.drawText(fit(x.team, body, maxName), PAD + 54f, base, if (x.pos <= 4) accent else body)
            val nums = listOf(x.pts, x.gd, x.lost, x.draw, x.won, x.played)
            nums.forEachIndexed { k, v -> c.drawText("$v", numRight[k], base, bodyNum) }
        }

        grey.textSize = 24f
        c.drawText("A7 SPORTS  -  a7med7ussein", PAD, h - 26f, grey)

        val dir = File(ctx.cacheDir, "share").apply { mkdirs() }
        val f = File(dir, "table.png")
        FileOutputStream(f).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bmp.recycle()
        return f
    }

    /** Shortens a long club name so it never runs into the numbers. */
    private fun fit(name: String, p: Paint, maxWidth: Float): String {
        if (p.measureText(name) <= maxWidth) return name
        var s = name
        while (s.length > 4 && p.measureText(s + "...") > maxWidth) s = s.dropLast(1)
        return s + "..."
    }
}
