package enough.core.web

/** True for the site itself and its subdomains: `m.example.com` belongs to `example.com`. */
fun String.belongsTo(site: String): Boolean =
    this == site || endsWith(site) && getOrNull(length - site.length - 1) == '.'
