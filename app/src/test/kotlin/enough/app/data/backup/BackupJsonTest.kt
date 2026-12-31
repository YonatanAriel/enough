package enough.app.data.backup

import enough.app.data.AppSettings
import enough.core.rules.RuleSet
import enough.core.rules.Section
import enough.core.usage.BlockEntry
import enough.core.usage.UsageEntry
import enough.core.usage.UsageRecord
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupJsonTest {
    private val history = UsageRecord(
        usage = listOf(UsageEntry(10, "app:a", 5), UsageEntry(11, "app:a", 6), UsageEntry(10, "site:b.example", 7)),
        unlocks = mapOf(10L to 2),
        blocks = listOf(BlockEntry(9_000_000, "app:a", "DAILY_LIMIT")),
    )
    private val now = ZonedDateTime.parse("2026-12-30T10:00:00Z")
    private val backup = Backup.of(
        "2026-12-30T10:00:00Z",
        RuleSet(sections = setOf(Section.YOUTUBE_SHORTS)),
        AppSettings(challengeLength = 100),
        history,
    )

    private fun written(backup: Backup = this.backup) =
        ByteArrayOutputStream().also { BackupJson().write(backup, it) }.toByteArray()

    private fun read(bytes: ByteArray, json: BackupJson = BackupJson()) = json.read { bytes.inputStream() }

    @Test
    fun `what is written can be read`() {
        val read = read(written()) as ReadBackup.Read
        assertEquals(backup, read.backup)
        assertEquals(history, read.backup.history(now))
    }

    @Test
    fun `a year of history is a small file`() {
        val usage = (0L until 365 * 96).flatMap { bucket -> (1..5).map { UsageEntry(bucket, "app:$it", 900_000) } }
        val bytes = written(Backup.of("", RuleSet(), AppSettings(), UsageRecord(usage)))
        assertTrue("${bytes.size} bytes", bytes.size < 4_000_000)
        assertEquals(usage.size, (read(bytes) as ReadBackup.Read).backup.history(now).usage.size)
    }

    @Test
    fun `damaged, newer and oversize files are told apart`() {
        assertEquals(ReadBackup.Damaged, read(written().copyOf(200)))
        assertEquals(ReadBackup.Damaged, read("".encodeToByteArray()))
        assertEquals(ReadBackup.Damaged, read("[1,2]".encodeToByteArray()))
        assertEquals(ReadBackup.Damaged, read("""{"version":0}""".encodeToByteArray()))
        assertEquals(ReadBackup.Damaged, read("""{"version":1,"rules":{"dayStartMinute":9999}}""".encodeToByteArray()))
        assertEquals(ReadBackup.Newer, read("""{"version":2,"other":{}}""".encodeToByteArray()))
        assertEquals(ReadBackup.TooLarge, read(written(), BackupJson(mostBytes = 100)))
    }

    @Test
    fun `rules of another version are refused, whatever the file around them says`() {
        val rules = backup.rules
        assertEquals(ReadBackup.Newer, read(written(backup.copy(rules = rules.copy(version = 2)))))
        assertEquals(ReadBackup.Damaged, read(written(backup.copy(rules = rules.copy(version = 0)))))
    }

    @Test
    fun `a file with millions of tiny entries is refused while it is read`() {
        val entries = (1L..500_001L).associateWith { 1L }
        val bytes = written(backup.copy(usage = mapOf("app:a" to entries)))
        assertTrue("${bytes.size} bytes", bytes.size < 10 * 1024 * 1024)
        assertEquals(ReadBackup.TooLarge, read(bytes))
    }

    @Test
    fun `a file that stops answering isn't called damaged`() {
        val broken = object : InputStream() {
            override fun read(): Int = throw IOException("gone")
        }
        assertEquals(ReadBackup.Unreachable, BackupJson().read { broken })
    }

    @Test
    fun `impossible rows are left out`() {
        val odd = backup.copy(
            usage = mapOf(
                "app:a" to mapOf(10L to 99_999_999L, -1L to 5L, Long.MAX_VALUE to 5L),
                "other" to mapOf(10L to 5L),
            ),
            unlocks = mapOf(10L to -3),
            blocks = listOf(Backup.Block(Long.MIN_VALUE, "app:a", ""), Backup.Block(5, "x".repeat(400), "")),
        )
        assertEquals(UsageRecord(listOf(UsageEntry(10, "app:a", 900_000))), odd.history(now))
    }
}
