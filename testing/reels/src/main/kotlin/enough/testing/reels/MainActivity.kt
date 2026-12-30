package enough.testing.reels

import android.app.Activity
import android.os.Bundle
import android.view.View

/** Stands in for the Home feed: a row of stories and a tab bar, but no viewer. */
class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val stories = label(R.id.reels_tray_container, "Stories")
        setContentView(column(stories, filling(label(View.NO_ID, "Feed")), label(R.id.tab_bar, "Tabs")))
    }
}
