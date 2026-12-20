package app.hearth.home

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import app.hearth.home.ui.AppRoot

class MainActivity : ComponentActivity() {
    private val vm: AppViewModel by viewModels()
    private var folderCb: ((String) -> Unit)? = null
    private var imageCb: ((Uri) -> Unit)? = null

    private val folderLauncher = registerForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) Scanner.treeUriToPath(uri)?.let { folderCb?.invoke(it) }
        folderCb = null
    }
    private val imageLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) imageCb?.invoke(uri)
        imageCb = null
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).let {
            it.hide(WindowInsetsCompat.Type.systemBars())
            it.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
        vm.pickFolder = { cb -> folderCb = cb; folderLauncher.launch(null) }
        vm.pickImage = { cb -> imageCb = cb; imageLauncher.launch("image/*") }
        watchControllers()
        setContent { AppRoot(vm) }
    }

    /** Controller awareness: a gamepad device is connected, now or later. Built-in buttons of a handheld count too. */
    private fun hasGamepad(): Boolean = android.view.InputDevice.getDeviceIds().any { id ->
        val d = android.view.InputDevice.getDevice(id)
        d != null && !d.isVirtual && (d.sources and android.view.InputDevice.SOURCE_GAMEPAD) == android.view.InputDevice.SOURCE_GAMEPAD
    }

    private fun watchControllers() {
        vm.controller = hasGamepad()
        val im = getSystemService(android.content.Context.INPUT_SERVICE) as android.hardware.input.InputManager
        im.registerInputDeviceListener(object : android.hardware.input.InputManager.InputDeviceListener {
            override fun onInputDeviceAdded(deviceId: Int) { vm.controller = hasGamepad() || vm.controller }
            override fun onInputDeviceChanged(deviceId: Int) { vm.controller = hasGamepad() || vm.controller }
            override fun onInputDeviceRemoved(deviceId: Int) { vm.controller = hasGamepad() }
        }, null)
    }

    override fun onResume() {
        super.onResume()
        vm.refreshApps()
        vm.resumeScan()
        vm.syncShared()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        // Pressing Home while Hearth is the home app brings the player back to the platform list.
        if (intent.hasCategory(Intent.CATEGORY_HOME)) vm.goHome()
    }

    private val handler = android.os.Handler(android.os.Looper.getMainLooper())
    private var aDown = false
    private var aLong = false
    private val longRun = Runnable {
        val action = LongPress.current
        if (aDown && action != null) {
            aLong = true
            window.decorView.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS)
            action()
        }
    }

    private fun synthetic(e: KeyEvent, code: Int) = KeyEvent(
        e.downTime, e.eventTime, e.action, code, e.repeatCount, e.metaState, e.deviceId, e.scanCode, e.flags, e.source,
    )

    override fun dispatchKeyEvent(e: KeyEvent): Boolean {
        if (!vm.controller && (e.source and android.view.InputDevice.SOURCE_GAMEPAD) == android.view.InputDevice.SOURCE_GAMEPAD) vm.controller = true
        // any button skips the setup splash; the release of that button is swallowed too, so B cannot also go back
        if (vm.setupSplash || System.currentTimeMillis() - vm.splashEndedAt < 500) {
            if (e.action == KeyEvent.ACTION_DOWN && e.repeatCount == 0) vm.endSetupSplash()
            return true
        }
        // while the "press the confirm button" dialog is open, the next A or B press decides the layout
        val dlg = vm.dialog
        if (dlg is Dlg.Info && dlg.title == AppViewModel.LEARN_CONFIRM_TITLE) {
            if (e.keyCode == KeyEvent.KEYCODE_BUTTON_A || e.keyCode == KeyEvent.KEYCODE_BUTTON_B) {
                if (e.action == KeyEvent.ACTION_DOWN && e.repeatCount == 0) vm.learnConfirm(e.keyCode)
                return true
            }
            return super.dispatchKeyEvent(e)
        }
        val nintendo = vm.data.value.settings.nintendoLayout
        val confirmKey = if (nintendo) KeyEvent.KEYCODE_BUTTON_B else KeyEvent.KEYCODE_BUTTON_A
        val backKey = if (nintendo) KeyEvent.KEYCODE_BUTTON_A else KeyEvent.KEYCODE_BUTTON_B
        val xKey = if (nintendo) KeyEvent.KEYCODE_BUTTON_Y else KeyEvent.KEYCODE_BUTTON_X
        val yKey = if (nintendo) KeyEvent.KEYCODE_BUTTON_X else KeyEvent.KEYCODE_BUTTON_Y
        val code = e.keyCode
        val down = e.action == KeyEvent.ACTION_DOWN
        val pad: Pad? = when (code) {
            xKey -> Pad.X
            yKey -> Pad.Y
            KeyEvent.KEYCODE_BUTTON_L1 -> Pad.L1
            KeyEvent.KEYCODE_BUTTON_R1 -> Pad.R1
            KeyEvent.KEYCODE_BUTTON_START -> Pad.START
            KeyEvent.KEYCODE_BUTTON_SELECT -> Pad.SELECT
            else -> null
        }
        if (pad != null) {
            // Select opens and closes the Quick Access Menu (when it is on). The search screen keeps Select for clearing the text.
            if (pad == Pad.SELECT && BuildConfig.QAM && vm.data.value.settings.qam && vm.current !is Screen.Search && (vm.dialog == null || vm.qam)) {
                if (down && e.repeatCount == 0 && vm.dialog == null) vm.toggleQam()
                return true
            }
            if (down && e.repeatCount == 0) InputBus.events.tryEmit(pad)
            return true
        }
        if (code == confirmKey) {
            // A held for half a second acts as a long press (the game menu and so on); a short press is a normal click
            if (e.action == KeyEvent.ACTION_DOWN) {
                if (e.repeatCount == 0) {
                    aLong = false
                    aDown = true
                    handler.removeCallbacks(longRun)
                    handler.postDelayed(longRun, 500)
                }
                return true
            }
            handler.removeCallbacks(longRun)
            val wasDown = aDown
            aDown = false
            if (aLong) { aLong = false; return true }
            if (wasDown) {
                super.dispatchKeyEvent(synthetic(KeyEvent(e.downTime, e.downTime, KeyEvent.ACTION_DOWN, code, 0), KeyEvent.KEYCODE_DPAD_CENTER))
                return super.dispatchKeyEvent(synthetic(e, KeyEvent.KEYCODE_DPAD_CENTER))
            }
            return true
        }
        if (code == backKey) {
            if (e.action == KeyEvent.ACTION_UP) vm.back()
            return true
        }
        return super.dispatchKeyEvent(e)
    }
}
