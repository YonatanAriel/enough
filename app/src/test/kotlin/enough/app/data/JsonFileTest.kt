package enough.app.data

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class JsonFileTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val path by lazy { File(folder.root, "value.json") }
    private val file by lazy { JsonFile(path, encode = { it.toString() }, decode = String::toIntOrNull) }

    @Test
    fun `reads what was written`() {
        assertNull(file.read())
        assertTrue(file.write(1))
        assertTrue(file.write(2))
        assertEquals(2, file.read())
    }

    @Test
    fun `a damaged file falls back to the last good one, which isn't replaced by the damage`() {
        file.write(1)
        file.write(2)
        path.writeText("%%%")
        assertEquals(1, file.read())
        file.write(3)
        path.writeText("")
        assertEquals(1, file.read())
    }

    @Test
    fun `a write that fails leaves the old value`() {
        file.write(1)
        File(folder.root, "value.json.new").mkdir()
        assertFalse(file.write(2))
        assertEquals(1, file.read())
    }

    @Test
    fun `nothing is left after deleting`() {
        file.write(1)
        file.write(2)
        file.delete()
        assertNull(file.read())
        assertEquals(0, folder.root.listFiles()?.size)
    }
}
