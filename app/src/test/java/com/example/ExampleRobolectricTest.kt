package com.example

import android.content.Context
import android.graphics.BitmapFactory
import androidx.core.content.res.ResourcesCompat
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `app metadata strings match Scold Master AI`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("Scold Master AI", context.getString(R.string.app_name))
        assertEquals("ASK ANYTHING. GET ROASTED FIRST!", context.getString(R.string.tagline))
        assertEquals("Roast Chat", context.getString(R.string.tab_roast_chat))
        assertEquals("Archives", context.getString(R.string.tab_archives))
        assertEquals("Hall of Burns", context.getString(R.string.tab_hall_of_burns))
    }

    @Test
    fun `bundled fonts carlito and tinos load cleanly`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val carlito = ResourcesCompat.getFont(context, R.font.carlito)
        val tinos = ResourcesCompat.getFont(context, R.font.tinos)
        assertNotNull("Carlito (Calibri-compatible) font should load", carlito)
        assertNotNull("Tinos (Times New Roman-compatible) font should load", tinos)
    }

    @Test
    fun `mascot drawable decodes successfully`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val mascot = BitmapFactory.decodeResource(
            context.resources,
            R.drawable.img_scold_mascot_1796654808640
        )
        assertNotNull("Mascot image should decode", mascot)
        assertTrue(mascot.width > 0 && mascot.height > 0)
    }
}
