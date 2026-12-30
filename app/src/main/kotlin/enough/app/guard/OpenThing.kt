package enough.app.guard

import enough.core.rules.Visit

/** Something on the screen now. Time on [isPrivate] pages is kept only where a rule needs it. */
data class OpenThing(val visit: Visit, val isPrivate: Boolean = false)
