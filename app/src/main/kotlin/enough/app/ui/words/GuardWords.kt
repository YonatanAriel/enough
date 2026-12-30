package enough.app.ui.words

import enough.app.R
import enough.app.health.GuardHealth

val GuardHealth.title: Int
    get() = when (this) {
        GuardHealth.RUNNING -> R.string.guard_running
        GuardHealth.PAUSED -> R.string.guard_paused
        GuardHealth.OFF_BY_OWNER -> R.string.guard_off
        GuardHealth.NOT_SET_UP -> R.string.guard_not_set_up
        GuardHealth.STOPPED -> R.string.guard_stopped
    }

val GuardHealth.detail: Int
    get() = when (this) {
        GuardHealth.RUNNING -> R.string.guard_running_detail
        GuardHealth.PAUSED -> R.string.guard_paused_detail
        GuardHealth.OFF_BY_OWNER -> R.string.guard_off_detail
        GuardHealth.NOT_SET_UP -> R.string.guard_not_set_up_detail
        GuardHealth.STOPPED -> R.string.guard_stopped_detail
    }
