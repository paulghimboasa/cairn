package app.hearth.home

import android.net.Uri
import android.provider.DocumentsContract
import java.io.File
import java.security.MessageDigest

object Scanner {
    private val skipDirs = setOf("media", "images", "downloaded_media", "covers", "screenshots", "manuals", "videos", "saves", "states", "system", "bios")

    fun gameId(path: String): String =
        MessageDigest.getInstance("SHA-1").digest(path.toByteArray()).joinToString("") { "%02x".format(it) }.take(16)

    /** "Sonic the Hedgehog 2 (USA, Europe) [!]" becomes "Sonic the Hedgehog 2". */
    fun clean(name: String): String =
        name.replace(Regex("\\s*[\\(\\[][^\\)\\]]*[\\)\\]]"), "").replace('_', ' ').trim().ifBlank { name }

    fun scan(sys: SystemCfg, cleanNames: Boolean): List<GameEntry> {
        val root = File(sys.folder)
        if (sys.folder.isBlank() || !root.isDirectory) return emptyList()
        if (sys.catalogId == "pc" || sys.id == "pc") return GameNativeExport.scan(root)
        // a saved system keeps its own copy of the list, so formats added later are merged in from the catalog
        val exts = (sys.extensions + (Catalog.system(sys.catalogId)?.exts ?: emptyList())).map { it.lowercase().trimStart('.') }.toSet()
        val files = root.walkTopDown()
            .maxDepth(4)
            .onEnter { it == root || (!it.name.startsWith(".") && it.name.lowercase() !in skipDirs) }
            .filter { it.isFile && !it.name.startsWith(".") && it.extension.lowercase() in exts }
            .toList()

        val exclude = HashSet<String>()
        val discCount = HashMap<String, Int>()
        for (m3u in files.filter { it.extension.equals("m3u", true) }) {
            val discs = runCatching { m3u.readLines() }.getOrDefault(emptyList())
                .map { it.trim() }.filter { it.isNotEmpty() && !it.startsWith("#") }
            discCount[m3u.path] = discs.size.coerceAtLeast(1)
            if (sys.multiDisc) discs.forEach { exclude.add(File(m3u.parentFile, it).path) } else exclude.add(m3u.path)
        }
        val cueStems = files.filter { it.extension.equals("cue", true) }.map { it.parent.orEmpty() + "/" + it.nameWithoutExtension }.toSet()
        for (f in files) {
            val ext = f.extension.lowercase()
            if ((ext == "bin" || ext == "img") && (f.parent.orEmpty() + "/" + f.nameWithoutExtension) in cueStems) exclude.add(f.path)
        }

        return files.filter { it.path !in exclude }.map {
            val stem = it.nameWithoutExtension
            GameEntry(
                id = gameId(it.path), systemId = sys.id,
                title = if (cleanNames) clean(stem) else stem,
                path = it.path, discs = discCount[it.path] ?: 1,
            )
        }.sortedBy { it.title.lowercase() }
    }

    /** A plain-text account of what the scan sees, for when games do not show up. */
    fun report(sys: SystemCfg): String {
        val root = File(sys.folder)
        val def = Catalog.system(sys.catalogId)
        val exts = (sys.extensions + (def?.exts ?: emptyList())).map { it.lowercase().trimStart('.') }.toSet()
        val sb = StringBuilder()
        sb.append("Folder: ").append(sys.folder.ifBlank { "not set" }).append('\n')
        if (sys.folder.isBlank() || !root.exists()) return sb.append("The folder does not exist from Hearth's point of view. Check that Hearth has access to all files and choose the folder again.").toString()
        if (!root.isDirectory) return sb.append("That path is not a folder.").toString()
        val top = root.listFiles()
        sb.append("Readable: ").append(if (top != null) "yes, " + top.size + " items at the top level" else "no (Hearth is not allowed to list it)").append('\n')
        sb.append("Looking for: ").append(exts.sorted().joinToString(", ")).append('\n')
        var dirs = 0; var skipped = 0; var files = 0; var matched = 0
        val seen = HashMap<String, Int>()
        val samples = ArrayList<String>()
        root.walkTopDown().maxDepth(4)
            .onEnter {
                if (it == root) true
                else if (it.name.startsWith(".") || it.name.lowercase() in skipDirs) { skipped++; false }
                else { dirs++; true }
            }
            .forEach {
                if (it.isFile) {
                    files++
                    val e = it.extension.lowercase()
                    seen[e] = (seen[e] ?: 0) + 1
                    if (e in exts) { matched++; if (samples.size < 3) samples.add(it.relativeTo(root).path) }
                }
            }
        sb.append("Subfolders scanned: ").append(dirs).append(", skipped: ").append(skipped).append('\n')
        sb.append("Files seen: ").append(files).append(", matching: ").append(matched).append('\n')
        if (seen.isNotEmpty()) sb.append("File types seen: ").append(seen.entries.sortedByDescending { it.value }.take(8).joinToString(", ") { (if (it.key.isEmpty()) "(none)" else it.key) + " x" + it.value }).append('\n')
        if (samples.isNotEmpty()) sb.append("For example: ").append(samples.joinToString("; ")).append('\n')
        return sb.toString().trim()
    }

    /** Turns a folder chosen in the system picker into a real path. Works for internal storage and SD cards. */
    fun treeUriToPath(uri: Uri): String? {
        val id = runCatching { DocumentsContract.getTreeDocumentId(uri) }.getOrNull() ?: return null
        val vol = id.substringBefore(':')
        val rel = id.substringAfter(':', "")
        val base = if (vol == "primary") "/storage/emulated/0" else "/storage/$vol"
        return if (rel.isEmpty()) base else "$base/$rel"
    }

    /** Looks for a system's folder under the ROM root. */
    fun findFolder(root: String, def: SystemDef): String? {
        val r = File(root)
        if (root.isBlank() || !r.isDirectory) return null
        val kids = r.listFiles { f -> f.isDirectory }.orEmpty()
        for (name in def.folders) kids.firstOrNull { it.name.equals(name, true) }?.let { return it.path }
        return null
    }
}
