package app.hearth.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import app.hearth.home.ui.firelight.*
import app.hearth.home.ui.firelight.hearth.*
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Draws Hearth's Firelight screens and the shared parts with the canvas's sample data, at the canvas's size (1280 by 720),
 * and saves each in build/screens, so they can be laid beside the boards of "Firelight — all four apps" and compared.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w1280dp-h720dp-land-mdpi", application = android.app.Application::class)
class FirelightShotsTest {
    @get:Rule(order = 0)
    val register =
        object : org.junit.rules.TestWatcher() {
            override fun starting(description: org.junit.runner.Description) {
                val app = org.robolectric.RuntimeEnvironment.getApplication()
                org.robolectric.Shadows.shadowOf(app.packageManager).addActivityIfNotPresent(
                    android.content.ComponentName(app, androidx.activity.ComponentActivity::class.java),
                )
            }
        }

    @get:Rule(order = 1)
    val rule = createComposeRule()

    private fun board(name: String, mode: FireMode = FireMode.Dark, art: Boolean = false, content: @Composable (FirePal) -> Unit) {
        val pal = firePal(mode)
        rule.setContent {
            HearthFireType {
                FireBackdrop(pal, art = if (art && mode != FireMode.Amoled) ({ Scenery(mode) }) else null) { content(pal) }
            }
        }
        rule.waitForIdle()
        rule.onRoot().captureRoboImage("build/screens/$name.png")
    }

    /** The canvas's stand-in artwork: a big moon and two rows of hills. */
    @Composable
    private fun Scenery(mode: FireMode) {
        val light = mode == FireMode.Light
        Canvas(Modifier.fillMaxSize()) {
            val sx = size.width / 1280f
            val sy = size.height / 720f
            drawRect(if (light) Color(0xFFF1E4D6) else Color(0xFF24122A))
            drawCircle(if (light) Color(0xFFEDD3BF) else Color(0xFF4A2448), 210f * sx, Offset(1010f * sx, 190f * sy))
            drawCircle(if (light) Color(0xFFE6BFA3) else Color(0xFF7A3550), 150f * sx, Offset(1010f * sx, 190f * sy))
            fun hills(pts: List<Pair<Float, Float>>, c: Color) {
                val p = Path()
                p.moveTo(0f, pts[0].second * sy)
                pts.forEach { (x, y) -> p.lineTo(x * sx, y * sy) }
                p.lineTo(size.width, size.height); p.lineTo(0f, size.height); p.close()
                drawPath(p, c)
            }
            hills(listOf(0f to 470f, 140f to 380f, 240f to 440f, 380f to 330f, 520f to 450f, 640f to 360f, 800f to 470f, 940f to 390f, 1100f to 480f, 1280f to 400f), if (light) Color(0xFFE8D6C6) else Color(0xFF33162A))
            hills(listOf(0f to 560f, 180f to 480f, 330f to 540f, 470f to 470f, 650f to 560f, 820f to 500f, 990f to 570f, 1150f to 510f, 1280f to 550f), if (light) Color(0xFFDFC8B4) else Color(0xFF200D18))
        }
    }

    private val tiles = listOf(
        HearthTile("Recent", "12 games"), HearthTile("Favorites", "7 games"), HearthTile("Game Boy Advance", "48 games", true),
        HearthTile("SNES", "112 games", true), HearthTile("PlayStation", "36 games", true), HearthTile("Nintendo 64", "22 games", true),
        HearthTile("PSP", "No emulator yet", false), HearthTile("Switch", "9 games", true),
    )
    private val cont = HearthContinue("Continue · SNES", "Super Metroid", "Played 2 h ago · 14 h")

    @Composable
    private fun Home(pal: FirePal, focused: Int = 0) = FireHearthHome(pal, cont, tiles, focused, "16:48", 82)

    @Test fun hearthHome() = board("hearth_home", art = true) { Home(it) }
    @Test fun hearthHomeLight() = board("hearth_home_light", FireMode.Light, art = true) { Home(it) }
    @Test fun hearthHomeAmoled() = board("hearth_home_amoled", FireMode.Amoled) { Home(it) }

    @Test fun hearthGames() = board("hearth_games") { pal ->
        val tabs = listOf("Recent", "Favorites", "|", "GBA", "SNES", "PS1", "N64", "PSP", "Switch").map { if (it == "|") FireTab("", true) else FireTab(it) }
        val games = listOf("Chrono Trigger", "Donkey Kong Country 2", "EarthBound", "F-Zero", "Final Fantasy VI", "Kirby Super Star", "Mega Man X", "Secret of Mana")
            .mapIndexed { i, t -> HearthGameRow(t, i == 0 || i == 6, if (i == 2) listOf("1995", "RPG", "Ape · HAL", "Nintendo") else emptyList()) }
        FireHearthGames(pal, tabs, 4, games, 2, "Played 3 times", "Last: 2 weeks ago", "16:48", 82, cover = { Box(Modifier.fillMaxSize().background(Color(0xFF6A3A26))) })
    }

    @Test fun hearthQuick() = board("hearth_qam", art = true) { pal ->
        Home(pal, -1)
        FireHearthQuick(pal, 0, "16:48 · 82%") {
            FireSliderCard(FireIcons.sun, "Brightness", 68, pal, true)
            FireSliderCard(FireIcons.volume, "Volume", 45, pal, false)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FireToggleTile(FireIcons.wifi, "Wi-Fi", "Home", true, pal, false, Modifier.weight(1f))
                    FireToggleTile(FireIcons.bluetooth, "Bluetooth", "Controller", true, pal, false, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FireToggleTile(FireIcons.moon, "Do not disturb", "Off", false, pal, false, Modifier.weight(1f))
                    FireToggleTile(FireIcons.lock, "Rotation lock", "On", true, pal, false, Modifier.weight(1f))
                }
            }
            FireQuickRow("Hearth settings", pal, false)
        }
    }

    @Test fun settingsHearth() = board("settings_hearth") { pal ->
        FireSettingsHome(FireApp.Hearth, "Hearth", HearthSettingsCards, pal, 0, headerRight = { FireIconButton(FireIcons.search, "Search", pal, false); FireStatus("16:48", 82, pal) }, barLeft = { FireButton("Search settings", pal, false, height = 42.dp) })
    }

    @Test fun setup() = board("setup") { pal ->
        FireSetupFrame(
            FireApp.Hearth, pal, HearthSetupSteps, 2, "Where are your games?",
            text = "Pick the folder that holds one folder per platform, for example Roms/snes. Hearth adds a platform when its folder holds games. You can change everything later.",
            content = {
                Column(verticalArrangement = Arrangement.spacedBy(FireSpec.GAP)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(FireSpec.GAP)) {
                        FireOptionCard("Use …/Roms", "Found 9 platform folders, 412 games", pal, true, Modifier.weight(1f))
                        FireOptionCard("Create a Hearth folder", "Makes Hearth/Roms with every platform and bios", pal, false, Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(FireSpec.GAP)) {
                        FireOptionCard("Choose another folder", "Open the folder picker", pal, false, Modifier.weight(1f))
                        FireOptionCard("Skip for now", "Add platforms later in Settings", pal, false, Modifier.weight(1f))
                    }
                }
            },
            buttons = { FireButton("Back", pal, false, height = 48.dp); FireButton("Next", pal, false, style = FireButtonStyle.Primary, height = 48.dp) },
        )
    }

    @Test fun splash() = board("splash_end") { pal -> FireSplashFrame("Hearth", pal, 75f) { HearthSplashLogo(pal, 75f) } }

    @Test fun tour() = board("tour", art = true) { pal ->
        Home(pal)
        FireTourVeil(pal, Rect(Offset(28f, 68f), androidx.compose.ui.geometry.Size(476f, 150f)), FireSpec.TILE_RADIUS)
        FireTourCard("Pick up where you left off", "Your last game always waits here. Press A to jump straight back in.", 1, 6, pal, Modifier.offset(540.dp, 84.dp)) {
            FireButton("Skip tour", pal, false, style = FireButtonStyle.Quiet, height = 42.dp)
            FireButton("Next", pal, true, height = 42.dp)
        }
    }

    @Test fun handover() = board("handover_hearth") { pal -> FireStarting(FireApp.Hearth, "Super Metroid", pal) }

    @Test fun partDialog() = board("part_dialog", art = true) { pal ->
        Home(pal, -1)
        FireScrim(pal) {
            FireDialogCard("Remove “SNES” from Hearth?", pal, text = "The 112 games stay in their folder. Hearth only forgets this platform; you can add it again later.") {
                FireButton("Cancel", pal, true, style = FireButtonStyle.Quiet)
                FireButton("Remove", pal, false, style = FireButtonStyle.Accent)
            }
        }
    }

    @Test fun partPicker() = board("part_picker") { pal ->
        FireScrim(pal) {
            FireDialogCard("Sort games by", pal, text = "The lit ember is the current choice.", content = {
                FireRow("Name", pal, false, ember = true)
                FireRow("Last played", pal, true)
                FireRow("Most played", pal, false)
                FireRow("Release year", pal, false)
            }) { FireButton("Cancel", pal, false, style = FireButtonStyle.Quiet) }
        }
    }

    @Test fun partSearch() = board("part_search") { pal ->
        FireSearchScreen(FireApp.Hearth, "chro", "Type a title", "3 games", pal, headerRight = { FireStatus("16:48", 82, pal) }, keyGrid = {
            FireKeyGrid(FireKeys.PLAIN.take(4), pal, 1 to 8)
        }) {
            listOf("Chrono Trigger" to "SNES", "Chrono Cross" to "PlayStation", "Chrono Trigger DS" to "Nintendo DS").forEachIndexed { i, (t, p) ->
                FireRow(t, pal, false, Modifier.height(64.dp), sub = p, leading = { Box(Modifier.size(40.dp, 52.dp).background(listOf(Color(0xFF4B2A5A), Color(0xFF2E4A3A), Color(0xFF6A3A26))[i], androidx.compose.foundation.shape.RoundedCornerShape(10.dp))) })
            }
        }
    }

    @Test fun partStart() = board("part_start", art = true) { pal ->
        Home(pal, -1)
        Box(Modifier.fillMaxSize().background(pal.scrim.copy(alpha = 0.35f))) {
            FireMenuPanel("Menu", pal, Modifier.align(Alignment.CenterEnd).padding(vertical = 56.dp)) {
                FireRow("Theme and look", pal, true, icon = FireIcons.theme)
                FireRow("Settings", pal, false, icon = FireIcons.settings)
                FireRow("Switch to Cauldron", pal, false, icon = FireIcons.home)
                FireRow("Tour again", pal, false, icon = FireIcons.cursor)
                FireRow("Controllers", pal, false, icon = FireIcons.pad)
                FireRow("Sleep", pal, false, icon = FireIcons.moon)
            }
        }
    }

    @Test fun partLoading() = board("part_loading", art = true) { pal ->
        Home(pal)
        FireLoadingLine(pal, Modifier.offset(y = 56.dp), progress = 0.46f)
        Box(Modifier.fillMaxSize().padding(bottom = 68.dp), contentAlignment = Alignment.BottomCenter) { FireMessage("Found 12 new games", pal) }
    }

    @Test fun partEmpty() = board("part_empty") { pal ->
        FireStateScreen("No PSP games yet", "Hearth looks in the folder you chose for PSP. Pick another folder or add games to this one.", pal, mark = { FireDimMark(FireApp.Hearth, pal) }) {
            FireButton("Choose a folder", pal, true, height = 48.dp)
            FireButton("Settings", pal, false, height = 48.dp)
        }
    }

    @Test fun partError() = board("part_error") { pal ->
        FireStateScreen("This page didn’t load", "Wildfire couldn’t reach example.org. Check the Wi-Fi, then try again.", pal, mark = { FireCoal(pal) }) {
            FireButton("Try again", pal, true, height = 48.dp)
            FireButton("Back", pal, false, height = 48.dp)
            FireButton("Details", pal, false, height = 48.dp)
        }
    }

    @Test fun partLongPress() = board("part_longpress") { pal ->
        Box(Modifier.fillMaxSize()) {
            FirePopupMenu(pal, Modifier.offset(420.dp, 236.dp)) {
                FireRow("Favorite", pal, true)
                FireRow("Hide this game", pal, false)
                FireRow("Edit name and art", pal, false)
                FireRow("Choose the emulator", pal, false)
            }
        }
    }

    @Test fun partPermission() = board("part_permission", art = true) { pal ->
        Home(pal, -1)
        FireScrim(pal) {
            FireDialogCard("Let Hearth see notifications?", pal, text = "Hearth shows what’s playing and your downloads in the quick menu. Nothing leaves your device. Android asks next.") {
                FireButton("Not now", pal, false, style = FireButtonStyle.Quiet)
                FireButton("Continue", pal, true, style = FireButtonStyle.Accent)
            }
        }
    }

    @Test fun partUpdate() = board("part_update", art = true) { pal ->
        Home(pal, -1)
        FireScrim(pal) {
            FireDialogCard("Hearth 0.3.0 is ready", pal, text = "You have 0.2.1. The update downloads from GitHub.", content = {
                listOf("Firelight look in every screen", "Search with Hearth’s own keys", "Runs on Android 12 and newer").forEach {
                    Row(Modifier.padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                        FireEmberDot(true, pal, size = 6.dp)
                        androidx.compose.foundation.text.BasicText(it, Modifier.padding(start = 10.dp), style = fireText(FireType.BODY, pal.text))
                    }
                }
            }) {
                FireButton("Later", pal, false, style = FireButtonStyle.Quiet)
                FireButton("Update", pal, true, style = FireButtonStyle.Accent)
            }
        }
    }
}
