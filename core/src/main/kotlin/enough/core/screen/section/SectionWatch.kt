package enough.core.screen.section

import enough.core.rules.Section

/** Finds the detector for an app. */
class SectionWatch {
    private val detectors: Map<String, SectionDetector> = mapOf(
        Section.INSTAGRAM_REELS.app to InstagramSections(),
        Section.FACEBOOK_REELS.app to FacebookSections(),
        Section.YOUTUBE_SHORTS.app to YouTubeSections(),
    )

    fun look(app: String, screen: SectionScreen, nowMillis: Long): SectionSight =
        detectors[app]?.look(screen, nowMillis) ?: SectionSight.NOTHING
}
