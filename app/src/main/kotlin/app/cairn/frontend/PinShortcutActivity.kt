package app.cairn.frontend

import android.app.Activity
import android.content.pm.LauncherApps
import android.os.Bundle
import android.widget.Toast

/**
 * Emulators can "pin a shortcut" for a game. When Cairn is the home app it receives that request here.
 * The shortcut is remembered for the game the player is teaching, so it can be started later.
 */
class PinShortcutActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try {
            val la = getSystemService(LauncherApps::class.java)
            val req = la.getPinItemRequest(intent)
            val info = req?.shortcutInfo
            val gameId = LearnState.pendingGameId
            if (req != null && info != null && gameId != null && req.accept()) {
                LearnState.learned.tryEmit(gameId to (info.`package` + "|" + info.id))
                Toast.makeText(this, "Learned: " + (info.shortLabel ?: ""), Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "No game is waiting for a shortcut.", Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            Toast.makeText(this, "Could not read the shortcut: " + (e.message ?: ""), Toast.LENGTH_LONG).show()
        }
        finish()
    }
}

object LearnState {
    @Volatile var pendingGameId: String? = null
    val learned = kotlinx.coroutines.flow.MutableSharedFlow<Pair<String, String>>(extraBufferCapacity = 4)
}
