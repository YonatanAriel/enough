package enough.core.web

/** Decides under which name time on a website is kept. */
object SiteRecord {

    /**
     * Private pages, and all pages when the owner doesn't want sites recorded, are kept only under a site the owner
     * named in a rule. Without that, a daily limit would never run out there.
     */
    fun nameFor(host: String, isPrivate: Boolean, ruleSites: Set<String>): String? =
        if (isPrivate) ruleSites.filter(host::belongsTo).maxByOrNull(String::length) else host
}
