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
import app.hearth.home.ui.AppRoot
import app.hearth.home.ui.firelight.*
import app.hearth.home.ui.firelight.hearth.*
import com.github.takahirom.roborazzi.captureRoboImage
import androidx.compose.ui.unit.sp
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

    private val swatchColors = listOf(0xFFFFB454, 0xFFFF8A3D, 0xFFF06A5A, 0xFFE05B8C, 0xFF9B7BEA, 0xFF5FA8E8, 0xFF4CC2A0, 0xFFA8C060).map { Color(it) }

    @Composable
    private fun Settings(pal: FirePal, page: Int, title: String, text: String, extra: (@Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit)? = null, rows: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
        val names = listOf("Library", "Artwork", "Emulators", "Look and sound", "Controls", "System")
        FireSettingsPage(
            FireApp.Hearth, "Hearth", names[page], fireSettingsTabs(HearthSettingsCards), fireSettingsTabIndex(page), pal,
            headerRight = { FireIconButton(FireIcons.search, "Search", pal, false); FireStatus("16:48", 82, pal) },
            barLeft = { FireButton("Search settings", pal, false, height = 42.dp) },
            about = { FireAboutPanel(title, text, pal, extra = extra) }, rows = rows,
        )
    }

    @Test fun setLook() = board("set_look") { pal ->
        Settings(pal, 3, "Accent colour", "Tints the glow of focus, the embers and the main buttons. The warm room stays the same in every colour.") {
            FireSettingGroup("Look", pal)
            FireSettingRow("Theme", pal, false, sub = "Dark, Light, AMOLED or the phone’s") { FireSettingValue("Dark", pal, false) }
            FireSettingRow("Accent colour", pal, true) { FireSwatches(swatchColors, 0, pal) }
            FireSettingRow("Background blur", pal, false, sub = "How soft the artwork behind the screens is") { FireSettingBar(0.5f, "15", pal, false) }
            FireSettingRow("Match Hearth", pal, false, sub = "Cauldron, Ember and Wildfire take Hearth’s theme") { FireSwitch(true, pal) }
            FireSettingGroup("Sound and feel", pal)
            FireSettingRow("Sounds", pal, false, sub = "Moving, selecting, going back") { FireSwitch(true, pal) }
            FireSettingRow("Vibration", pal, false) { FireSwitch(false, pal) }
            FireSettingRow("Animations", pal, false, sub = "Focus, page changes, the splash; off follows Android’s Remove animations") { FireSwitch(true, pal) }
        }
    }

    @Test fun setControls() = board("set_controls") { pal ->
        Settings(pal, 4, "Button layout", "Nintendo controllers have A on the right, Xbox controllers at the bottom. The hints at the bottom of every screen follow what you pick here.") {
            FireSettingGroup("Buttons", pal)
            FireSettingRow("Button layout", pal, true, sub = "Which face button is which") { FireSettingValue("Xbox (A at the bottom)", pal, true) }
            FireSettingRow("Confirm button", pal, false, sub = "A or B to select") { FireSettingValue("A", pal, false) }
            FireSettingRow("Hints show", pal, false, sub = "The letters printed on your controller") { FireSettingValue("Match the layout", pal, false) }
            FireSettingGroup("Controllers", pal)
            FireSettingRow("Retroid Pocket built-in", pal, false, sub = "Connected", ember = true) { FireSettingValue("Player 1", pal, false) }
            FireSettingRow("8BitDo Ultimate", pal, false, sub = "Not connected", ember = false) { FireSettingValue("Player 2", pal, false) }
            FireSettingRow("Vibration strength", pal, false) { FireSettingBar(0.6f, "60%", pal, false) }
        }
    }

    @Test fun setSystem() = board("set_system") { pal ->
        Settings(pal, 5, "Update", "The new version downloads from GitHub and installs over this one. Your games and settings stay.", extra = {
            FireButton("Update now", pal, false, style = FireButtonStyle.Accent)
        }) {
            FireSettingGroup("Updates", pal)
            FireSettingRow("Hearth 0.3.0 is ready", pal, true, sub = "You have 0.2.1", ember = true) { FireSettingValue("Update", pal, true) }
            FireSettingRow("Pre-releases", pal, false, sub = "Try new versions before everyone else") { FireSwitch(false, pal) }
            FireSettingGroup("Data", pal)
            FireSettingRow("Back up settings", pal, false, sub = "To Hearth/Backup on your storage") { FireSettingValue("Last: yesterday", pal, false) }
            FireSettingRow("Import", pal, false, sub = "From a backup file") { FireSettingValue("", pal, false) }
            FireSettingGroup("Android", pal)
            FireSettingRow("Notifications", pal, false, sub = "Not allowed: what’s playing and downloads stay hidden", ember = false) { FireSettingValue("Allow in Android settings", pal, false) }
            FireSettingRow("Licences", pal, false, sub = "Fraunces, Inter, Coil, Lemuroid and more") { FireSettingValue("", pal, false) }
        }
    }

    @Test fun setLibrary() = board("set_library") { pal ->
        Settings(pal, 0, "SNES", "Shown on the home screen with 112 games. Cauldron plays them. Hide it here to keep the games but take the tile away.") {
            FireSettingGroup("Where your games are", pal)
            FireSettingRow("Games folder", pal, false, sub = "…/Roms: one folder per platform") { FireSettingValue("Change", pal, false) }
            FireSettingGroup("Platforms", pal)
            FireSettingRow("SNES", pal, true, sub = "112 games · Cauldron", ember = true) { FireSettingValue("Show", pal, true) }
            FireSettingRow("Game Boy Advance", pal, false, sub = "48 games · Cauldron", ember = true) { FireSettingValue("Show", pal, false) }
            FireSettingRow("PSP", pal, false, sub = "14 games · no emulator yet", ember = false) { FireSettingValue("Choose one", pal, false) }
            FireSettingRow("Hidden games", pal, false, sub = "3 hidden") { FireSettingValue("", pal, false) }
        }
    }

    @Test fun licences() = board("licences") { pal ->
        val ofl = "This Font Software is licensed under the SIL Open Font License, Version 1.1. Permission is hereby granted, free of charge, to any person obtaining a copy of the Font Software, to use, study, copy, merge, embed, modify, redistribute, and sell modified and unmodified copies of the Font Software…"
        FireLicences(
            FireApp.Hearth,
            listOf(FireLicence("Fraunces", "SIL Open Font License 1.1", "Copyright 2020 The Fraunces Project Authors", ofl), FireLicence("Inter", "SIL Open Font License 1.1", "", ofl), FireLicence("Coil", "Apache License 2.0", "", ""), FireLicence("Jetpack Compose", "Apache License 2.0", "", ""), FireLicence("Lemuroid", "GPL 3.0", "", ""), FireLicence("Kotlin", "Apache License 2.0", "", "")),
            0, pal, headerRight = { FireIconButton(FireIcons.search, "Search", pal, false); FireStatus("16:48", 82, pal) },
        )
    }

    @Test fun crash() = board("crash") { pal ->
        Column(Modifier.fillMaxSize()) {
            FireStateScreen("Hearth stopped", "Something went wrong. Restart to carry on: your games and settings are safe. Nothing was sent anywhere.", pal, Modifier.weight(1f), mark = { FireCoal(pal) }) {
                FireButton("Restart", pal, true, height = 48.dp)
                FireButton("Copy details", pal, false, height = 48.dp)
            }
            FireBottomBar(pal, listOf(FireHint("A", "Select"), FireHint("B", "Close")))
        }
    }

    @Test fun showcase() = board("showcase", art = true) { pal ->
        val tabs = listOf("Recent", "Favorites", "|", "GBA", "SNES", "PS1", "N64", "PSP", "Switch").map { if (it == "|") FireTab("", true) else FireTab(it) }
        val cov = listOf(0xFF4B2A5A, 0xFF2E4A3A, 0xFF6A3A26, 0xFF2C3E5E, 0xFF5E2A3C, 0xFF4A4A26, 0xFF2A5056, 0xFF5A3A6A).map { Color(it) }
        FireHearthShowcase(
            pal, tabs, 4, List(8) { "Game $it" }, 2, listOf(FireFact("Released", "1995"), FireFact("Genre", "RPG"), FireFact("Played", "6 h")), "16:48", 82,
            logoBox = { FireLogoBox("EarthBound", pal, 640.dp, 70.dp, logoAspect = 8f, logo = { androidx.compose.foundation.text.BasicText("EARTHBOUND", softWrap = false, maxLines = 1, style = androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = 60.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold, fontStyle = androidx.compose.ui.text.font.FontStyle.Italic)) }) },
            coverArt = { i -> Box(Modifier.fillMaxSize().background(cov[i])) },
        )
    }

    @Test @Config(qualifiers = "w960dp-h720dp-land-mdpi") fun home43() = board("home_43", art = true) { pal ->
        FireHearthHome(pal, cont, tiles.take(7), 0, "16:48", 82, columns = 4, side = 16.dp, tileHeight = 130.dp)
    }

    @Test @Config(qualifiers = "w720dp-h1280dp-port-mdpi") fun homeUpright() = board("home_upright", art = true) { pal ->
        FireHearthHome(pal, cont, tiles.take(6), 0, "16:48", 82, columns = 2, side = 16.dp, tileHeight = 120.dp, hints = listOf(FireHint("A", "Open"), FireHint("Y", "Search"), FireHint("Start", "Menu")))
    }


    private val appColors = listOf(0xFF6A3A26, 0xFF2F5A3E, 0xFF6A3048, 0xFF2E4670, 0xFF8A2E2E, 0xFF2E6A40, 0xFF2E4A7A, 0xFF3A3A6A, 0xFF5A5A2E, 0xFF3A3A3A, 0xFF5A3A7A, 0xFF2E5A5A, 0xFF4A2E6A, 0xFF6A5A2E).map { Color(it) }

    @Test fun hearthApps() = board("hearth_apps", art = true) { pal ->
        val names = listOf("Cauldron", "Wildfire", "Ember", "Discord", "YouTube", "Spotify", "Steam Link", "Moonlight", "Files", "Settings", "Camera", "Chrome", "Play Store", "Clock")
        FireHearthApps(pal, names, 0, "16:48", 82, icon = { i -> Box(Modifier.fillMaxSize().background(appColors[i])) })
    }

    private val running = listOf(HearthRunning("Cauldron", "212 MB · 2 min ago"), HearthRunning("Wildfire", "340 MB · 1 h ago"), HearthRunning("Discord", "180 MB · 3 h ago"), HearthRunning("Spotify", "120 MB · 5 h ago"))

    @Test fun hearthSwitcher() = board("hearth_switcher", art = true) { pal ->
        val pics = listOf(Color(0xFF1A1636), Color(0xFFF4EEE6), Color(0xFF36393F), Color(0xFF141414))
        FireHearthSwitcher(pal, running, 0, "4 open", picture = { i -> Box(Modifier.fillMaxSize().background(pics[i])) }, icon = { i -> Box(Modifier.fillMaxSize().background(appColors[listOf(0, 1, 3, 5)[i]])) })
    }

    private fun qam(name: String, tab: Int, content: @Composable androidx.compose.foundation.layout.ColumnScope.(FirePal) -> Unit) = board(name, art = true) { pal ->
        Home(pal, -1)
        FireHearthQuick(pal, tab, "16:48 · 82%") { content(pal) }
    }

    @Test fun qamGame() = qam("hearth_qam_game", 1) { pal ->
        HearthQamGame(pal, "Super Metroid", "SNES · played 2 h ago · 14 h", true, "Cauldron", "Standard", "SNES", 0) { Box(Modifier.fillMaxSize().background(Color(0xFF2E4670))) }
    }

    @Test fun qamApps() = qam("hearth_qam_apps", 2) { pal ->
        HearthQamApps(pal, "Root · 3 apps open", running.take(3), 0, icon = { i -> Box(Modifier.fillMaxSize().background(appColors[listOf(0, 1, 3)[i]])) })
    }

    @Test fun qamActivity() = qam("hearth_qam_activity", 3) { pal ->
        HearthQamActivity(pal, "Finding artwork", "SNES · SteamGridDB", "48 / 112", 48f / 112f,
            listOf(HearthLaunch("Super Metroid", "Cauldron · Standard", "OK"), HearthLaunch("Spyro 2", "Cauldron · Standard", "OK"), HearthLaunch("Zelda: BotW", "Yuzu · not installed", "Failed")), 0)
    }

    @Test fun qamNotifications() = qam("hearth_qam_notifications", 4) { pal ->
        HearthQamNotifications(pal, "Lo-fi beats to rest to" to "Spotify · Chill Hop", true,
            listOf(HearthNotice("Max", "Max · Discord", "Up for co-op tonight?", "5 min"), HearthNotice("Wildfire", "Wildfire", "Cauldron-0.4.0.apk downloaded", "12 min")), 1,
            mediaArt = { Box(Modifier.fillMaxSize().background(Color(0xFF6A3048))) })
    }

    @Test fun qamShortcuts() = qam("hearth_qam_shortcuts", 5) { pal -> HearthQamShortcuts(pal, 0) }

    /**
     * The real app: Hearth's own AppRoot with its own view model, on [data] as if it had been saved on the device. It opens
     * [open] (the start screen when null) and is drawn as it is, in controller mode, so the focused item shows. The 1280 by 720 picture is
     * about 837 by 471 of Hearth's own units, close to a Retroid Pocket, so everything is larger than on the boards.
     */
    @OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
    private fun real(name: String, data: AppData?, open: ((AppViewModel) -> Unit)? = null) {
        val context = org.robolectric.RuntimeEnvironment.getApplication()
        java.io.File(context.filesDir, "appdata.json").let { f ->
            if (data == null) f.delete() else f.writeText(kotlinx.serialization.json.Json { encodeDefaults = true }.encodeToString(AppData.serializer(), data))
        }
        // the simulated device: storage without access for Hearth (so it never scans), a 24-hour clock, 82 % battery
        org.robolectric.shadows.ShadowEnvironment.addExternalDir("storage")
        org.robolectric.Shadows.shadowOf(context.getSystemService(android.app.AppOpsManager::class.java))
            .setMode("android:manage_external_storage", android.os.Process.myUid(), context.packageName, android.app.AppOpsManager.MODE_IGNORED)
        android.provider.Settings.System.putString(context.contentResolver, android.provider.Settings.System.TIME_12_24, "24")
        @Suppress("DEPRECATION")
        context.sendStickyBroadcast(android.content.Intent(android.content.Intent.ACTION_BATTERY_CHANGED).putExtra("level", 82).putExtra("scale", 100))
        val clock = java.util.Calendar.getInstance().apply { set(2026, 0, 15, 16, 48, 0) }.timeInMillis
        val vm = AppViewModel(context)
        vm.controller = true
        rule.setContent {
            val input = androidx.compose.ui.platform.LocalInputModeManager.current
            androidx.compose.runtime.LaunchedEffect(Unit) { input.requestInputMode(androidx.compose.ui.input.InputMode.Keyboard) }
            androidx.compose.runtime.CompositionLocalProvider(app.hearth.home.ui.LocalClock provides { clock }) { AppRoot(vm) }
        }
        // the app's own short waits (the splash, the first focus) run on the main looper and on the test's clock
        fun settle(ms: Long) {
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(ms))
            rule.mainClock.advanceTimeBy(ms)
            rule.waitForIdle()
        }
        // which emulators are installed is read on another thread: wait for it
        for (i in 1..100) { if (data == null || vm.isInstalled(sampleEmulator())) break; org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle(); Thread.sleep(50) }
        settle(1500)
        if (open != null) { rule.runOnUiThread { open(vm) }; settle(1000) }
        settle(500)
        rule.onRoot().captureRoboImage("build/screens/$name.png")
    }

    /** A library like the canvas's: eight entries, one platform without an emulator, a game played two hours ago. */
    private fun library(settings: (Settings) -> Settings = { it }): AppData {
        val counts = listOf(
            Triple("gba", "Game Boy Advance", 48), Triple("snes", "SNES", 112), Triple("psx", "PlayStation", 36),
            Triple("n64", "Nintendo 64", 22), Triple("psp", "PSP", 14), Triple("switch", "Switch", 9),
        )
        val titles = listOf("Chrono Trigger", "Donkey Kong Country 2", "EarthBound", "F-Zero", "Final Fantasy VI", "Kirby Super Star", "Mega Man X", "Secret of Mana", "Super Metroid")
        val games = counts.associate { (id, _, n) ->
            id to List(n) { i -> GameEntry("$id-$i", id, if (id == "snes" && i < titles.size) titles[i] else "Game " + (i + 1).toString().padStart(3, '0'), "/roms/$id/$i.zip") }
        }
        val now = System.currentTimeMillis()
        val hour = 3_600_000L
        return AppData(
            settings = settings(
                Settings(
                    accent = 6, platformGrid = true, animations = false, uiSounds = false, autoCover = false, autoDetails = false, autoUpdate = false, weeklyBackup = false,
                    ratioMigrated = true, firstRunDone = true, tourDone = true, qamTourDone = true, tipArtDone = true, tipEmuDone = true,
                    controllerMode = 1, romRoot = "/roms", lastGameId = "snes-8", lastSystemId = "snes",
                ),
            ),
            systems = counts.map { (id, name, _) -> SystemCfg(id, name, "/roms/$id", listOf("zip"), if (id == "psp") "" else "sample") },
            games = games,
            meta = buildMap {
                put("snes-8", GameMeta(lastPlayed = now - 2 * hour - 60_000, plays = 14, released = "1994", genre = "Action"))
                put("snes-2", GameMeta(lastPlayed = now - 14 * 24 * hour, plays = 3, released = "1995", genre = "RPG", developer = "Ape · HAL", publisher = "Nintendo"))
                put("snes-0", GameMeta(favorite = true)); put("snes-6", GameMeta(favorite = true))
            },
            // an emulator that is always there: this app itself
            customEmulators = listOf(sampleEmulator()),
        )
    }

    private fun sampleEmulator() = EmulatorDef(id = "sample", name = "Cauldron", packages = listOf(org.robolectric.RuntimeEnvironment.getApplication().packageName))

    @Test fun realStart() = real("real_start", null)

    private val snes: (AppViewModel) -> Unit = { vm -> vm.focusMemory["snes"] = "snes-2"; vm.open(Screen.Games("snes")) }
    @Test fun realGames() = real("real_games", library(), snes)
    @Test fun realGamesLight() = real("real_games_light", library { it.copy(theme = ThemeMode.LIGHT) }, snes)
    @Test fun realGamesGrid() = real("real_games_grid", library { it.copy(gameGrid = true) }, snes)
    @Test fun realGamesCards() = real("real_games_cards", library { it.copy(gameCards = true) }, snes)
    @Test @Config(qualifiers = "w960dp-h720dp-land-mdpi") fun realGames43() = real("real_games_43", library(), snes)
    @Test @Config(qualifiers = "w720dp-h1280dp-port-mdpi") fun realGamesUpright() = real("real_games_upright", library { it.copy(controllerMode = 2) }, snes)

    @Test fun realHome() = real("real_home", library())
    @Test fun realHomeLight() = real("real_home_light", library { it.copy(theme = ThemeMode.LIGHT) })
    @Test fun realHomeAmoled() = real("real_home_amoled", library { it.copy(theme = ThemeMode.AMOLED) })
    @Test fun realHomeList() = real("real_home_list", library { it.copy(platformGrid = false) })
    @Test @Config(qualifiers = "w960dp-h720dp-land-mdpi") fun realHome43() = real("real_home_43", library())
    @Test @Config(qualifiers = "w720dp-h1280dp-port-mdpi") fun realHomeUpright() = real("real_home_upright", library { it.copy(controllerMode = 2) })
}
