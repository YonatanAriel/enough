package enough.core.web

/** True for the site itself and its subdomains: `m.example.com` belongs to `example.com`. */
fun String.belongsTo(site: String): Boolean =
    length == site.length && this == site || length > site.length && endsWith(site) && this[length - site.length - 1] == '.'
