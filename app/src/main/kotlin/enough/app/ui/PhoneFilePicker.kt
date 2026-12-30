package enough.app.ui

import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts.CreateDocument
import androidx.activity.result.contract.ActivityResultContracts.OpenDocument
import enough.app.ui.contract.FilePicker

/** Asks the phone's own file picker, so the app needs no right to read files. Create it in `onCreate`. */
class PhoneFilePicker(activity: ComponentActivity) : FilePicker {
    private var onNew: (String) -> Unit = {}
    private var onExisting: (String) -> Unit = {}

    private val create = activity.registerForActivityResult(CreateDocument(JSON)) { file ->
        file?.let { onNew(it.toString()) }
    }
    private val open = activity.registerForActivityResult(OpenDocument()) { file ->
        file?.let { onExisting(it.toString()) }
    }

    override fun pickNew(name: String, onPicked: (target: String) -> Unit) {
        onNew = onPicked
        create.launch(name)
    }

    override fun pickExisting(onPicked: (source: String) -> Unit) {
        onExisting = onPicked
        open.launch(arrayOf(JSON, "application/octet-stream", "text/plain"))
    }

    private companion object {
        const val JSON = "application/json"
    }
}
