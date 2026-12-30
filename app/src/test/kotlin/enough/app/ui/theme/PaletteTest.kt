package enough.app.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertTrue
import org.junit.Test

class PaletteTest {
    private val palettes = listOf(LightPalette, DarkPalette)

    private fun contrast(a: Color, b: Color): Float {
        val (dark, light) = listOf(a.luminance(), b.luminance()).sorted()
        return (light + 0.05f) / (dark + 0.05f)
    }

    private fun assertContrast(least: Float, vararg pairs: Pair<Color, Color>) = pairs.forEachIndexed { index, (a, b) ->
        assertTrue("pair $index: ${contrast(a, b)}", contrast(a, b) >= least)
    }

    @Test
    fun `text can be read everywhere it stands`() = palettes.forEach {
        assertContrast(
            4.5f,
            it.ink to it.ground,
            it.ink to it.sheet,
            it.quietInk to it.ground,
            it.quietInk to it.sheet,
            it.onDeep to it.deep,
            it.onDeepQuiet to it.deep,
            it.onLeft to it.left,
            it.onBlocked to it.blocked,
            it.blockedText to it.ground,
        )
    }

    @Test
    fun `marks and edges stand out from what is behind them`() = palettes.forEach {
        assertContrast(
            3f,
            it.used to it.band,
            it.blockedEdge to it.band,
            it.blockedEdge to it.bandAhead,
            it.left to it.deep,
            it.blocked to it.ground,
            it.outline to it.ground,
            it.outline to it.sheet,
        )
    }
}
