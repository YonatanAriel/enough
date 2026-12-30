@file:Suppress("DEPRECATION")

package enough.app.guard

import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import android.content.res.Resources
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
import enough.app.R

/** Stands in for the packaged texts and layouts, so that the guard's logic can be tested without building an APK. */
private class FakeResources(real: Resources) : Resources(real.assets, real.displayMetrics, real.configuration) {
    override fun getText(id: Int): CharSequence = "text $id"
    override fun getQuantityText(id: Int, quantity: Int): CharSequence = "text $id"
}

private class FakeInflater(context: Context) : LayoutInflater(context) {
    override fun cloneInContext(newContext: Context) = FakeInflater(newContext)

    override fun inflate(resource: Int, root: ViewGroup?): View {
        if (resource != R.layout.cover) return TextView(context)
        val page = root ?: FrameLayout(context)
        val ids = listOf(R.id.cover_title, R.id.cover_reopens, R.id.cover_rule, R.id.cover_leave, R.id.cover_change)
        return page.apply { ids.forEach { addView(TextView(context).apply { id = it }) } }
    }
}

internal class FakeResourcesContext(base: Context) : ContextWrapper(base) {
    private val fakes = FakeResources(base.resources)

    override fun getResources(): Resources = fakes

    override fun getSystemService(name: String): Any? =
        if (name == Context.LAYOUT_INFLATER_SERVICE) FakeInflater(this) else super.getSystemService(name)

    override fun createConfigurationContext(configuration: Configuration): Context =
        FakeResourcesContext(super.createConfigurationContext(configuration))
}
