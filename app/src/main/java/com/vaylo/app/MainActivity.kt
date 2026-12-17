package com.vaylo.app

import android.app.Application
import android.content.pm.ActivityInfo
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import com.vaylo.app.communication.NearbyState
import com.vaylo.app.communication.WifiDirectSession
import com.vaylo.app.communication.voice.VoiceGroup
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.vaylo.app.ui.VayloApp
import com.vaylo.app.ui.Navigator
import com.vaylo.app.ui.theme.VayloTheme
import com.vaylo.app.updates.UpdateController
import com.vaylo.app.updates.UpdatePrompt

class MainActivity : ComponentActivity() {
    private val navigator by lazy { (application as VayloApplication).navigator }
    private val connections by viewModels<Connections>()
    private val profilePhoto by viewModels<ProfilePhoto>()
    private val updates by viewModels<UpdateController>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            LaunchedEffect(navigator.driving) {
                if (!isInMultiWindowMode) {
                    requestedOrientation = if (navigator.driving) ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                        else ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                }
                updateDrivingWindow()
            }
            VayloTheme(appearance = navigator.settings.appearance) {
                VayloApp(connections, profilePhoto, navigator)
                UpdatePrompt(updates, navigator.driving || navigator.carNavigationActive)
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus && navigator.driving) updateDrivingWindow()
    }

    private fun updateDrivingWindow() {
        val bars = WindowInsetsCompat.Type.systemBars()
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        if (navigator.driving) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(bars)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_DEFAULT
            controller.show(bars)
        }
    }
}

// Keep both transports alive across tab changes and activity recreation.
internal class Connections(app: Application) : AndroidViewModel(app) {
    val group = VoiceGroup.get(app)
    var nearby by mutableStateOf(NearbyState())
        private set
    val direct = WifiDirectSession(app) { nearby = it }

    override fun onCleared() {
        direct.close()
        group.leavePanel()
    }
}
