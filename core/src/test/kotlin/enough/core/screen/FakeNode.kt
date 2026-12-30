package enough.core.screen

val PHONE = Box(0, 0, 1000, 2000)

/** A made-up screen element. Children know their parent, as on a real screen. */
class FakeNode(
    override val id: String? = null,
    override val className: String? = null,
    override val text: String? = null,
    override val description: String? = null,
    override val box: Box = PHONE,
    override val isVisible: Boolean = true,
    override val isFocused: Boolean = false,
    override val isScrollable: Boolean = false,
    override val isLongClickable: Boolean = false,
    override val isShowingHint: Boolean = false,
    private val inside: List<FakeNode> = emptyList(),
) : ScreenNode {
    override var parent: FakeNode? = null
    var childrenRead = 0
        private set

    init {
        inside.forEach { it.parent = this }
    }

    override val children: Sequence<ScreenNode> get() = inside.asSequence().onEach { childrenRead++ }

    override fun withId(id: String): List<ScreenNode> =
        (if (this.id == id) listOf(this) else emptyList()) + inside.flatMap { it.withId(id) }
}

fun screen(vararg nodes: FakeNode) = FakeNode(inside = nodes.toList())
