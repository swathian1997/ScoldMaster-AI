package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.model.ComedyMode
import java.io.File
import java.io.FileOutputStream

enum class RoastCardStyle(
    val label: String,
    val accentColorInt: Int,
    val bgColorInt: Int,
    val badgeBgColorInt: Int
) {
    ROAST_RED(
        label = "Vintage Teal",
        accentColorInt = Color.parseColor("#6AB0AF"),
        bgColorInt = Color.parseColor("#FFEFD2"),
        badgeBgColorInt = Color.parseColor("#F5A89A")
    ),
    COMIC_GOLD(
        label = "Coral Blush",
        accentColorInt = Color.parseColor("#F5A89A"),
        bgColorInt = Color.parseColor("#FFFFFF"),
        badgeBgColorInt = Color.parseColor("#FFF2A5")
    ),
    COBALT_POP(
        label = "Butter Cream",
        accentColorInt = Color.parseColor("#FFF2A5"),
        bgColorInt = Color.parseColor("#FFEFD2"),
        badgeBgColorInt = Color.parseColor("#6AB0AF")
    )
}

object RoastCardRenderer {

    fun renderCardBitmap(
        context: Context,
        userPrompt: String,
        roastText: String,
        mode: ComedyMode,
        style: RoastCardStyle
    ): Bitmap {
        val width = 1080
        val height = 1350
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val inkColor = Color.parseColor("#1E2D2F")
        val mutedInkColor = Color.parseColor("#4A5F61")
        val leafAccentText = Color.parseColor("#2B6F6E")
        val tinos = ResourcesCompat.getFont(context, R.font.tinos) ?: Typeface.SERIF
        val carlito = ResourcesCompat.getFont(context, R.font.carlito) ?: Typeface.SANS_SERIF

        // 1. Background
        canvas.drawColor(style.accentColorInt)

        // 2. Halftone dots on outer border
        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(34, 30, 45, 47)
        }
        var y = 24f
        while (y < height) {
            var x = 24f
            while (x < width) {
                canvas.drawCircle(x, y, 6f, dotPaint)
                x += 36f
            }
            y += 36f
        }

        // 3. Outer soft card shadow + main panel
        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(38, 43, 111, 110) }
        val cardRect = RectF(56f, 56f, width - 72f, height - 72f)
        val shadowRect = RectF(cardRect.left + 10f, cardRect.top + 12f, cardRect.right + 10f, cardRect.bottom + 12f)
        canvas.drawRoundRect(shadowRect, 36f, 36f, shadowPaint)

        val panelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = style.bgColorInt }
        canvas.drawRoundRect(cardRect, 36f, 36f, panelPaint)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#5F9C9B")
            this.style = Paint.Style.STROKE
            strokeWidth = 6f
        }
        canvas.drawRoundRect(cardRect, 36f, 36f, borderPaint)

        // 4. Header strip with mascot badge
        val mascotRaw = BitmapFactory.decodeResource(context.resources, R.drawable.img_scold_mascot_1796654808640)
        val avatarSize = 148
        val avatarLeft = cardRect.left + 44f
        val avatarTop = cardRect.top + 44f
        if (mascotRaw != null) {
            val scaled = Bitmap.createScaledBitmap(mascotRaw, avatarSize, avatarSize, true)
            val avatarRect = RectF(avatarLeft, avatarTop, avatarLeft + avatarSize, avatarTop + avatarSize)
            canvas.drawRoundRect(avatarRect, 24f, 24f, panelPaint)
            canvas.save()
            val clipPath = android.graphics.Path().apply {
                addRoundRect(avatarRect, 24f, 24f, android.graphics.Path.Direction.CW)
            }
            canvas.clipPath(clipPath)
            canvas.drawBitmap(scaled, avatarLeft, avatarTop, null)
            canvas.restore()
            canvas.drawRoundRect(avatarRect, 24f, 24f, borderPaint)
        }

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(tinos, Typeface.BOLD)
            textSize = 58f
            color = inkColor
        }
        canvas.drawText("SCOLD MASTER AI", avatarLeft + avatarSize + 28f, avatarTop + 66f, titlePaint)

        // Mode stamp pill
        val badgeTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(carlito, Typeface.BOLD)
            textSize = 32f
            color = inkColor
        }
        val badgeText = mode.badgeLabel
        val badgeTextWidth = badgeTextPaint.measureText(badgeText)
        val badgeRect = RectF(
            avatarLeft + avatarSize + 28f,
            avatarTop + 88f,
            avatarLeft + avatarSize + 28f + badgeTextWidth + 44f,
            avatarTop + 144f
        )
        val badgeFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = style.badgeBgColorInt }
        canvas.drawRoundRect(badgeRect, 14f, 14f, badgeFill)
        canvas.drawRoundRect(badgeRect, 14f, 14f, Paint(borderPaint).apply { strokeWidth = 6f })
        canvas.drawText(badgeText, badgeRect.left + 22f, badgeRect.top + 38f, badgeTextPaint)

        // 5. User prompt speech box
        val promptTop = avatarTop + avatarSize + 36f
        val promptBox = RectF(cardRect.left + 44f, promptTop, cardRect.right - 44f, promptTop + 190f)
        val promptFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FFF2A5") }
        canvas.drawRoundRect(promptBox, 24f, 24f, promptFill)
        canvas.drawRoundRect(promptBox, 24f, 24f, Paint(borderPaint).apply { strokeWidth = 7f })

        val smallHeaderPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(carlito, Typeface.BOLD)
            textSize = 26f
            color = mutedInkColor
        }
        canvas.drawText("HUMAN ASKED:", promptBox.left + 28f, promptBox.top + 42f, smallHeaderPaint)

        val promptBodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(carlito, Typeface.BOLD)
            textSize = 36f
            color = inkColor
        }
        val clippedPrompt = if (userPrompt.length > 110) userPrompt.take(107) + "..." else userPrompt
        val promptLayout = StaticLayout.Builder
            .obtain(clippedPrompt, 0, clippedPrompt.length, promptBodyPaint, (promptBox.width() - 56f).toInt())
            .setMaxLines(3)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .build()
        canvas.save()
        canvas.translate(promptBox.left + 28f, promptBox.top + 56f)
        promptLayout.draw(canvas)
        canvas.restore()

        // 6. Main AI Roast panel
        val roastTop = promptBox.bottom + 32f
        val footerTop = cardRect.bottom - 110f
        val roastBox = RectF(cardRect.left + 44f, roastTop, cardRect.right - 44f, footerTop - 24f)
        val whiteFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        canvas.drawRoundRect(roastBox, 28f, 28f, whiteFill)
        canvas.drawRoundRect(roastBox, 28f, 28f, Paint(borderPaint).apply { strokeWidth = 8f })

        val roastTagPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(tinos, Typeface.BOLD)
            textSize = 36f
            color = leafAccentText
        }
        canvas.drawText("SCOLD MASTER SAYS:", roastBox.left + 32f, roastBox.top + 54f, roastTagPaint)

        val roastBodyText = roastText.trim().let {
            if (it.length > 520) it.take(517) + "..." else it
        }
        val roastBodySize = when {
            roastBodyText.length > 360 -> 32f
            roastBodyText.length > 220 -> 36f
            else -> 40f
        }
        val roastBodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = carlito
            textSize = roastBodySize
            color = inkColor
        }
        val maxTextHeight = (roastBox.height() - 108f).toInt().coerceAtLeast(100)
        val roastLayout = StaticLayout.Builder
            .obtain(roastBodyText, 0, roastBodyText.length, roastBodyPaint, (roastBox.width() - 64f).toInt())
            .setLineSpacing(6f, 1f)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .build()
        canvas.save()
        canvas.translate(roastBox.left + 32f, roastBox.top + 78f)
        canvas.clipRect(0, 0, (roastBox.width() - 64f).toInt(), maxTextHeight)
        roastLayout.draw(canvas)
        canvas.restore()

        // 7. Footer Tagline
        val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(tinos, Typeface.BOLD)
            textSize = 38f
            color = inkColor
        }
        val tagline = "ASK ANYTHING. GET ROASTED FIRST!"
        val tagWidth = footerPaint.measureText(tagline)
        canvas.drawText(
            tagline,
            cardRect.centerX() - tagWidth / 2f,
            cardRect.bottom - 42f,
            footerPaint
        )

        return bitmap
    }

    fun shareCardImage(
        context: Context,
        userPrompt: String,
        roastText: String,
        mode: ComedyMode,
        style: RoastCardStyle
    ) {
        val bitmap = renderCardBitmap(context, userPrompt, roastText, mode, style)
        val cacheFolder = File(context.cacheDir, "roast_cards").apply { mkdirs() }
        val file = File(cacheFolder, "scold_roast_${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(
                Intent.EXTRA_TEXT,
                "\"$userPrompt\"\n\nSCOLD MASTER AI (${mode.displayName}):\n$roastText"
            )
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Share Roast Card"))
    }

    fun sharePlainText(context: Context, userPrompt: String, roastText: String) {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(
                Intent.EXTRA_TEXT,
                "Me: $userPrompt\n\nSCOLD MASTER AI:\n$roastText\n\n— ASK ANYTHING. GET ROASTED FIRST!"
            )
        }
        context.startActivity(Intent.createChooser(shareIntent, "Share Roast Quote"))
    }
}
