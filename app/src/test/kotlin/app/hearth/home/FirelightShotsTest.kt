package app.hearth.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.hearth.home.ui.FireWarmth
import app.hearth.home.ui.FocusBox
import app.hearth.home.ui.HButton
import app.hearth.home.ui.HintBar
import app.hearth.home.ui.Icons
import app.hearth.home.ui.Label
import app.hearth.home.ui.LocalPal
import app.hearth.home.ui.Mark
import app.hearth.home.ui.SettingRow
import app.hearth.home.ui.SubLabel
import app.hearth.home.ui.ToggleRow
import app.hearth.home.ui.palette
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Draws Hearth's building blocks in the Firelight alpha's look at a handheld's size and saves each as a picture in
 * build/screens: tiles, buttons, rows, hints and a dialog, each with one item focused, in Dark, Light and AMOLED.
 * Run with -Pfirelight=true; the workflow does that on the firelight-kit branch and puts the pictures on the run's page.
 */
@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w960dp-h540dp-land-mdpi", application = android.app.Application::class)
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

    private fun shot(name: String, mode: ThemeMode, focus: String, content: @Composable () -> Unit) {
        Sounds.enabled = false
        rule.setContent {
            // controller use: Android leaves touch mode, so items can take focus as on a handheld
            val input = androidx.compose.ui.platform.LocalInputModeManager.current
            LaunchedEffect(Unit) { input.requestInputMode(androidx.compose.ui.input.InputMode.Keyboard) }
            CompositionLocalProvider(LocalPal provides palette(mode, 0, true)) {
                Box(Modifier.fillMaxSize().background(LocalPal.current.bg)) {
                    FireWarmth()
                    content()
                }
            }
        }
        rule.waitForIdle()
        rule.onNodeWithText(focus).performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.RequestFocus)
        rule.waitForIdle()
        rule.onRoot().captureRoboImage("build/screens/$name.png")
    }

    @Composable
    private fun Home() {
        val p = LocalPal.current
        val first = remember { FocusRequester() }
        LaunchedEffect(Unit) { runCatching { first.requestFocus() } }
        Column(Modifier.fillMaxSize()) {
            Row(Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 28.dp), verticalAlignment = Alignment.CenterVertically) {
                Mark(34.dp)
                Spacer(Modifier.width(10.dp))
                Label("Hearth", Modifier.weight(1f), 26, weight = FontWeight.SemiBold)
                HButton({}, icon = Icons.search)
                Spacer(Modifier.width(12.dp))
                Label("16:48", size = 15, weight = FontWeight.SemiBold)
            }
            Column(Modifier.weight(1f).padding(horizontal = 28.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(24.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                    listOf("Super Metroid" to "Continue · SNES", "Recent" to "12 games", "Favorites" to "7 games", "Game Boy Advance" to "48 games").forEachIndexed { i, (t, s) ->
                        FocusBox({}, (if (i == 0) Modifier.focusRequester(first) else Modifier).width(if (i == 0) 300.dp else 180.dp).height(118.dp), RoundedCornerShape(16.dp), background = p.surface) {
                            Column(Modifier.padding(16.dp).fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                                Label(t, size = 22, weight = FontWeight.SemiBold)
                                SubLabel(s)
                            }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                    listOf("SNES" to "112 games", "PlayStation" to "36 games", "Nintendo 64" to "22 games", "PSP" to "No emulator yet").forEach { (t, s) ->
                        FocusBox({}, Modifier.width(180.dp).height(118.dp), RoundedCornerShape(16.dp), background = p.surface) {
                            Column(Modifier.padding(16.dp).fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                                Label(t, size = 20, weight = FontWeight.Medium)
                                SubLabel(s)
                            }
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth().padding(start = 28.dp), verticalAlignment = Alignment.CenterVertically) {
                HButton({}, icon = Icons.appsStack, label = "Apps")
                Box(Modifier.weight(1f)) { HintBar(listOf("A" to "Open", "Y" to "Search", "B" to "Library", "Start" to "Menu")) }
            }
        }
    }

    @Composable
    private fun Rows() {
        val p = LocalPal.current
        val first = remember { FocusRequester() }
        LaunchedEffect(Unit) { runCatching { first.requestFocus() } }
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(Modifier.width(560.dp).clip(RoundedCornerShape(20.dp)).background(p.solid).padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Label("Look and sound", size = 26, weight = FontWeight.SemiBold)
                SettingRow("Theme", "Dark, Light, AMOLED or the system's", "Dark", Modifier.focusRequester(first)) {}
                SettingRow("Accent colour", null, "Amber") {}
                ToggleRow("Animations", "Focus, page changes and the splash", true) {}
                ToggleRow("Sounds", null, false) {}
                Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End)) {
                    HButton({}, label = "Cancel")
                    HButton({}, label = "Save", kind = app.hearth.home.ui.BtnKind.Primary)
                }
            }
        }
    }

    @Test fun homeDark() = shot("home_dark", ThemeMode.DARK, "Super Metroid") { Home() }
    @Test fun homeLight() = shot("home_light", ThemeMode.LIGHT, "Super Metroid") { Home() }
    @Test fun homeAmoled() = shot("home_amoled", ThemeMode.AMOLED, "Super Metroid") { Home() }
    @Test fun rowsDark() = shot("rows_dark", ThemeMode.DARK, "Theme") { Rows() }
    @Test fun buttonDark() = shot("button_dark", ThemeMode.DARK, "Cancel") { Rows() }
    @Test fun tileDarkSecond() = shot("tile_dark_psp", ThemeMode.DARK, "PSP") { Home() }
    @Test fun rowsLight() = shot("rows_light", ThemeMode.LIGHT, "Theme") { Rows() }
}
