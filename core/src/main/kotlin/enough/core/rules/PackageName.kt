package enough.core.rules

private val PACKAGE_NAME = Regex("[A-Za-z0-9_.]{1,255}")

/** True for a name Android could give to an app. */
internal fun String.isPackageName(): Boolean = PACKAGE_NAME.matches(this)
