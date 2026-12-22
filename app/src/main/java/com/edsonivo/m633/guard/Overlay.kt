package com.edsonivo.m633.guard

import android.content.Intent
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.os.Build
import android.provider.Settings
import android.view.KeyEvent
import android.view.View
import android.view.WindowInsetsController
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.edsonivo.m633.MainActivity
import com.edsonivo.m633.app
import com.edsonivo.m633.core.DayStatus
import com.edsonivo.m633.core.ThemeMode
import com.edsonivo.m633.system.Apps
import com.edsonivo.m633.ui.GateFlow
import com.edsonivo.m633.ui.GateActions
import com.edsonivo.m633.ui.theme.M633Theme

/** A pergunta do dia, numa janela por cima do app que a pessoa abriu. */
class Overlay(private val service: GuardService) {
    private val wm = service.getSystemService(WindowManager::class.java)
    private var root: View? = null
    var gatedPackage: String? = null
        private set

    val showing: Boolean get() = root != null

    fun remember(pkg: String) {
        gatedPackage = pkg
    }

    fun show() {
        if (root != null || !Settings.canDrawOverlays(service)) return
        val compose = ComposeView(service).apply {
            setContent {
                val state by service.app.store.state.collectAsState()
                M633Theme(state.theme) {
                    Surface(
                        Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.background,
                        contentColor = MaterialTheme.colorScheme.onBackground,
                    ) {
                        Box(Modifier.fillMaxSize().safeDrawingPadding()) {
                            GateFlow(actions = actions, inApp = false)
                        }
                    }
                }
            }
        }
        val frame = object : FrameLayout(service) {
            override fun dispatchKeyEvent(event: KeyEvent): Boolean {
                if (event.keyCode == KeyEvent.KEYCODE_BACK) return true
                return super.dispatchKeyEvent(event)
            }
        }
        frame.setViewTreeLifecycleOwner(service)
        frame.setViewTreeSavedStateRegistryOwner(service)
        frame.addView(compose)
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
            PixelFormat.OPAQUE,
        ).apply {
            softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                fitInsetsTypes = 0
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            }
        }
        runCatching {
            wm.addView(frame, params)
            root = frame
            applyBarIcons(frame)
        }
    }

    fun hide() {
        root?.let { runCatching { wm.removeViewImmediate(it) } }
        root = null
        gatedPackage = null
    }

    private fun applyBarIcons(frame: View) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return
        val dark = when (service.app.store.state.value.theme) {
            ThemeMode.DARK -> true
            ThemeMode.LIGHT -> false
            ThemeMode.SYSTEM ->
                (service.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        }
        frame.post {
            val controller = frame.windowInsetsController ?: return@post
            val appearance = if (dark) 0 else {
                WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS or WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS
            }
            controller.setSystemBarsAppearance(
                appearance,
                WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS or WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS,
            )
        }
    }

    private val actions = object : GateActions(service) {
        override fun openBible(): Boolean {
            val pkg = store.state.value.biblePackage ?: return false
            if (!Apps.isInstalled(service, pkg)) return false
            hide()
            return com.edsonivo.m633.system.Quiet.openBible(service, pkg)
        }

        override fun chooseOtherBible() {
            hide()
            service.startActivity(
                Intent(service, MainActivity::class.java)
                    .putExtra(MainActivity.EXTRA_PICK_BIBLE, true)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            )
        }

        override fun close() {
            val pkg = gatedPackage
            val reopen = pkg != null && store.status() != DayStatus.OPEN
            hide()
            if (reopen) Apps.open(service, pkg)
            GuardService.wake()
        }
    }
}
