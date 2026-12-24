package com.example

import android.content.Context
import android.graphics.Color
import androidx.test.core.app.ApplicationProvider
import com.example.model.ComedyMode
import com.example.util.RoastCardRenderer
import com.example.util.RoastCardStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RoastCardRendererRobolectricTest {

    @Test
    fun `card styles use exact Color Hunt palette accents`() {
        assertEquals(Color.parseColor("#6AB0AF"), RoastCardStyle.ROAST_RED.accentColorInt)
        assertEquals(Color.parseColor("#F5A89A"), RoastCardStyle.COMIC_GOLD.accentColorInt)
        assertEquals(Color.parseColor("#FFF2A5"), RoastCardStyle.COBALT_POP.accentColorInt)
    }

    @Test
    fun `renderCardBitmap succeeds for all styles and comedy modes`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        RoastCardStyle.entries.forEach { style ->
            val bitmap = RoastCardRenderer.renderCardBitmap(
                context = context,
                userPrompt = "What is AI?",
                roastText = "AYYOO! Asking an AI what AI is? Here is the answer: Artificial Intelligence!",
                mode = ComedyMode.KANNADA,
                style = style
            )
            assertNotNull(bitmap)
            assertEquals(1080, bitmap.width)
            assertEquals(1350, bitmap.height)
            bitmap.recycle()
        }
    }

    @Test
    fun `renderCardBitmap handles long prompt long roast and emojis cleanly`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val longPrompt = "A".repeat(250) + " 😂🔥"
        val longRoast = "B".repeat(900) + " Macha sakath question guru! 🤣"
        val bitmap = RoastCardRenderer.renderCardBitmap(
            context = context,
            userPrompt = longPrompt,
            roastText = longRoast,
            mode = ComedyMode.SAVAGE,
            style = RoastCardStyle.COMIC_GOLD
        )
        assertNotNull(bitmap)
        assertEquals(1080, bitmap.width)
        assertEquals(1350, bitmap.height)
        bitmap.recycle()
    }
}
