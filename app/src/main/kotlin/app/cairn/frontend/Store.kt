package app.cairn.frontend

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

/** Everything the app remembers lives in one JSON file in the app's private storage. */
class Store(context: Context) {
    val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val file = File(context.filesDir, "appdata.json")
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var saveJob: Job? = null

    val state = MutableStateFlow(load())

    private fun load(): AppData =
        runCatching { json.decodeFromString<AppData>(file.readText()) }.getOrElse { AppData() }

    fun update(f: (AppData) -> AppData) {
        state.update(f)
        scheduleSave()
    }

    fun replace(data: AppData) {
        state.value = data
        scheduleSave()
    }

    private fun scheduleSave() {
        saveJob?.cancel()
        saveJob = scope.launch {
            delay(400)
            val tmp = File(file.path + ".tmp")
            tmp.writeText(json.encodeToString(state.value))
            tmp.renameTo(file)
        }
    }

    /** JSON for backups. API keys are left out unless asked for. */
    fun exportJson(includeKeys: Boolean): String {
        var d = state.value
        if (!includeKeys) d = d.copy(settings = d.settings.copy(steamGridKey = "", gamesDbKey = "", igdbId = "", igdbSecret = "", ssUser = "", ssPass = "", ssDevId = "", ssDevPass = ""))
        return json.encodeToString(d)
    }

    fun parse(text: String): AppData = json.decodeFromString<AppData>(text)
}
