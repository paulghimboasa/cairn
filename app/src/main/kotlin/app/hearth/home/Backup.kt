package app.hearth.home

import android.os.Environment
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Backups are plain JSON files in Documents/Hearth. API keys are only included when the player allows it. */
object Backup {
    fun dir(): File = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS), "Hearth")

    fun write(store: Store, includeKeys: Boolean): File {
        val d = dir()
        d.mkdirs()
        val stamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())
        val f = File(d, "hearth-backup-$stamp.json")
        f.writeText(store.exportJson(includeKeys))
        // keep the newest ten
        list().drop(10).forEach { it.delete() }
        return f
    }

    fun list(): List<File> =
        dir().listFiles { f -> f.isFile && f.name.startsWith("hearth-backup-") && f.extension == "json" }
            .orEmpty().sortedByDescending { it.name }

    /** Restores everything except API keys, which stay as they are on this device unless the backup has them. */
    fun restore(store: Store, file: File) {
        val incoming = store.parse(file.readText())
        val cur = store.state.value.settings
        val s = incoming.settings
        val merged = s.copy(
            steamGridKey = s.steamGridKey.ifBlank { cur.steamGridKey },
            gamesDbKey = s.gamesDbKey.ifBlank { cur.gamesDbKey },
            igdbId = s.igdbId.ifBlank { cur.igdbId },
            igdbSecret = s.igdbSecret.ifBlank { cur.igdbSecret },
            ssUser = s.ssUser.ifBlank { cur.ssUser },
            ssPass = s.ssPass.ifBlank { cur.ssPass },
            ssDevId = s.ssDevId.ifBlank { cur.ssDevId },
            ssDevPass = s.ssDevPass.ifBlank { cur.ssDevPass },
        )
        store.replace(incoming.copy(settings = merged))
    }

    fun maybeWeekly(store: Store) {
        val s = store.state.value.settings
        if (!s.weeklyBackup || !s.firstRunDone) return
        val week = 7L * 24 * 3600 * 1000
        if (System.currentTimeMillis() - s.lastBackup < week) return
        runCatching {
            write(store, s.backupKeys)
            store.update { it.copy(settings = it.settings.copy(lastBackup = System.currentTimeMillis())) }
        }
    }
}
