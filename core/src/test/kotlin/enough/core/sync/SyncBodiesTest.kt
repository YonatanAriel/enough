package enough.core.sync

import enough.core.INSTAGRAM
import enough.core.limitRule
import enough.core.rules.RuleSet
import enough.core.usage.BlockEntry
import enough.core.usage.UsageEntry
import enough.core.usage.UsageRecord
import java.time.ZoneId
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SyncBodiesTest {
    private val health = SyncHealth("RUNNING", 1_798_600_000_000)
    private val record = UsageRecord(
        usage = listOf(
            UsageEntry(1983456, "app:$INSTAGRAM", 412_900),
            UsageEntry(1983456, "site:news.example", 2_000_000),
        ),
        unlocks = mapOf(1983456L to 3),
        blocks = listOf(BlockEntry(1_785_110_400_000, "site:news.example", "DAILY_LIMIT")),
    )

    private fun body(rules: RuleSet? = null, zone: String = "Asia/Jerusalem", name: String = "Instagram") =
        SyncBodies.of(record, rules, health, ZoneId.of(zone)) { name }

    @Test
    fun `the body has the agreed shape`() {
        val expected = """
            {"version":1,"timeZone":"Asia/Jerusalem","health":{"state":"RUNNING","lastSeen":1798600000000},
             "usage":[{"bucket":1983456,"target":"app:$INSTAGRAM","seconds":412},
                      {"bucket":1983456,"target":"site:news.example","seconds":900}],
             "unlocks":[{"bucket":1983456,"count":3}],
             "blocks":[{"at":1785110400000,"target":"site:news.example","reason":"DAILY_LIMIT"}],
             "appNames":{"$INSTAGRAM":"Instagram"}}
        """
        assertEquals(Json.parseToJsonElement(expected), Json.parseToJsonElement(SyncJson.encode(body())))
    }

    @Test
    fun `rules are sent whole, and left out when they didn't change`() {
        val sent = Json.parseToJsonElement(SyncJson.encode(body(RuleSet(rules = listOf(limitRule(30, INSTAGRAM))))))
        assertNotNull(sent.jsonObject["rules"]?.jsonObject?.get("dayStartMinute"))
        assertFalse(JsonNull in sent.jsonObject.values)
        assertFalse("rules" in Json.parseToJsonElement(SyncJson.encode(body())).jsonObject)
    }

    @Test
    fun `names and time zones the server would refuse are cleaned`() {
        assertEquals("evil", body(name = "ev\u202Eil").appNames[INSTAGRAM])
        assertEquals("UTC", body(zone = "GMT+03:00").timeZone)
    }

    @Test
    fun `only a clear yes counts as an answer`() {
        assertTrue(SyncJson.isAccepted("""{"ok":true,"more":1}"""))
        listOf("", "{}", """{"ok":false}""", "<html>", "null").forEach { assertFalse(SyncJson.isAccepted(it)) }
    }
}
