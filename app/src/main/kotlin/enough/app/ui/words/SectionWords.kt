package enough.app.ui.words

import enough.app.R
import enough.core.rules.Section

val Section.title: Int
    get() = when (this) {
        Section.INSTAGRAM_REELS -> R.string.section_instagram_reels
        Section.INSTAGRAM_STORIES -> R.string.section_instagram_stories
        Section.FACEBOOK_REELS -> R.string.section_facebook_reels
        Section.FACEBOOK_STORIES -> R.string.section_facebook_stories
        Section.YOUTUBE_SHORTS -> R.string.section_youtube_shorts
    }

/** What stays open, so that nobody is surprised. */
val Section.detail: Int
    get() = when (this) {
        Section.INSTAGRAM_REELS -> R.string.section_instagram_reels_detail
        Section.INSTAGRAM_STORIES -> R.string.section_instagram_stories_detail
        Section.FACEBOOK_REELS -> R.string.section_facebook_reels_detail
        Section.FACEBOOK_STORIES -> R.string.section_facebook_stories_detail
        Section.YOUTUBE_SHORTS -> R.string.section_youtube_shorts_detail
    }
