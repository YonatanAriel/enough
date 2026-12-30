package enough.app.ui.contract

/** Makes sure that the owner is holding the phone, before something that somebody else could misuse. */
fun interface OwnerCheck {
    /**
     * Shows [title] and asks for the phone's own lock, then calls [onYes]. A phone without a lock has nothing to ask
     * for. After a no, nothing is called.
     */
    fun ask(title: String, onYes: () -> Unit)
}
