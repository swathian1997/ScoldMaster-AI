package com.example

import androidx.compose.ui.graphics.Color
import com.example.data.ai.ScoldAiService
import com.example.model.ComedyMode
import com.example.model.SlashCommand
import com.example.ui.theme.PaletteButter
import com.example.ui.theme.PaletteCoral
import com.example.ui.theme.PaletteCream
import com.example.ui.theme.PaletteTeal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ComedyModeAndThemeTest {

    @Test
    fun `all comedy modes have valid non-blank metadata`() {
        assertEquals(8, ComedyMode.entries.size)
        ComedyMode.entries.forEach { mode ->
            assertTrue("${mode.name} displayName blank", mode.displayName.isNotBlank())
            assertTrue("${mode.name} badgeLabel blank", mode.badgeLabel.isNotBlank())
            assertTrue("${mode.name} shortCode blank", mode.shortCode.isNotBlank())
            assertTrue("${mode.name} promptDirective blank", mode.promptDirective.isNotBlank())
        }
    }

    @Test
    fun `ComedyMode fromName resolves all valid entries and safely defaults`() {
        ComedyMode.entries.forEach { mode ->
            assertEquals(mode, ComedyMode.fromName(mode.name))
        }
        assertEquals(ComedyMode.AUTO, ComedyMode.fromName(null))
        assertEquals(ComedyMode.AUTO, ComedyMode.fromName(""))
        assertEquals(ComedyMode.AUTO, ComedyMode.fromName("UNKNOWN_MODE"))
        assertEquals(ComedyMode.AUTO, ComedyMode.fromName("savage"))
    }

    @Test
    fun `all required slash commands exist and are unique`() {
        val required = setOf(
            "/roastme",
            "/motivate",
            "/joke",
            "/savage",
            "/kannada",
            "/parentmode",
            "/normal",
            "/help"
        )
        val actual = SlashCommand.entries.map { it.command }
        assertEquals(actual.size, actual.toSet().size)
        assertEquals(required, actual.toSet())
        SlashCommand.entries.forEach { cmd ->
            assertTrue("${cmd.name} must start with /", cmd.command.startsWith("/"))
            assertTrue("${cmd.name} title blank", cmd.title.isNotBlank())
            assertTrue("${cmd.name} description blank", cmd.description.isNotBlank())
        }
    }

    @Test
    fun `theme palette matches requested Color Hunt hex values`() {
        assertEquals(Color(0xFFFFEFD2), PaletteCream)
        assertEquals(Color(0xFF6AB0AF), PaletteTeal)
        assertEquals(Color(0xFFF5A89A), PaletteCoral)
        assertEquals(Color(0xFFFFF2A5), PaletteButter)
    }

    @Test
    fun `isTransientAiFailure returns false for generic non-AI exceptions`() {
        val service = ScoldAiService()
        assertFalse(service.isTransientAiFailure(IllegalArgumentException("bad request")))
        assertFalse(service.isTransientAiFailure(IllegalStateException("403 forbidden")))
        assertFalse(service.isTransientAiFailure(RuntimeException("network crash")))
    }
}
