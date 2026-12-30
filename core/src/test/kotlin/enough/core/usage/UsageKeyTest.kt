package enough.core.usage

import enough.core.INSTAGRAM
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UsageKeyTest {
    @Test
    fun `names this app stores are valid`() {
        val stored = listOf(
            "app:$INSTAGRAM", "app:android", "site:news.example", "site:m.news.example", "site:192.168.1.1",
            "site:xn--4dbrk0ce.example", "section:YOUTUBE_SHORTS",
        )
        stored.forEach { assertTrue(it, UsageKey.isValid(it)) }
    }

    @Test
    fun `anything else isn't`() {
        val refused = listOf(
            "", "app:", "app:a b", "app:" + "a".repeat(256), "site:News.example", "site:a.example/b", "site:example",
            "site:" + "a.".repeat(130) + "example", "section:", "section:SOMETHING", "constructor:x", INSTAGRAM,
        )
        refused.forEach { assertFalse(it, UsageKey.isValid(it)) }
    }
}
