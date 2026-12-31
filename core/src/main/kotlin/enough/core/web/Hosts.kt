package enough.core.web

/** True for the site itself and its subdomains: `m.example.com` belongs to `example.com`. */
fun String.belongsTo(site: String): Boolean =
    this == site || endsWith(site) && getOrNull(length - site.length - 1) == '.'

/** The site itself, then every site that it belongs to: `m.example.com`, `example.com`, `com`. */
fun String.withParents(): Sequence<String> =
    generateSequence(this) { site -> site.indexOf('.').takeIf { it >= 0 }?.let { site.substring(it + 1) } }
