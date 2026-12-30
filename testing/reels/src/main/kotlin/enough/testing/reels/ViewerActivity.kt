package enough.testing.reels

import android.app.Activity
import android.os.Bundle
import android.view.View
import android.view.ViewGroup.LayoutParams
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT

/** Shows one of the full-screen viewers. Start it with `--es viewer reels`, `chat` or `story`. */
class ViewerActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        when (intent.getStringExtra("viewer")) {
            "reels" -> setContentView(column(filling(pager()), label(R.id.tab_bar, "Tabs")))
            "chat" -> showSentReel()
            "story" -> setContentView(column(filling(label(R.id.reel_viewer_root, "Story"))))
            else -> finish()
        }
    }

    /** The signs of the chat belong to the first Reel only. */
    private fun showSentReel() {
        val signs = listOf(R.id.sender_username_or_fullname, R.id.sender_timestamp, R.id.reply_bar_edittext)
            .map { label(it, "Sent in a chat") }
        val pager = pager { page -> signs.forEach { it.visibility = if (page == 0) View.VISIBLE else View.GONE } }
        setContentView(pager, LayoutParams(MATCH_PARENT, MATCH_PARENT))
        addContentView(column(*signs.toTypedArray()), LayoutParams(MATCH_PARENT, WRAP_CONTENT))
    }

    private fun pager(onPage: (Int) -> Unit = {}) = PagerView(this, onPage).apply { id = R.id.clips_viewer_view_pager }
}
