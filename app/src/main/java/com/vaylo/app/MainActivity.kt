package com.vaylo.app

import android.app.Application
import android.os.Bundle
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import com.vaylo.app.communication.NearbyState
import com.vaylo.app.communication.WifiDirectSession
import com.vaylo.app.communication.voice.VoiceGroup
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.vaylo.app.ui.VayloApp
import com.vaylo.app.ui.Navigator
import com.vaylo.app.ui.theme.VayloTheme

class MainActivity : ComponentActivity() {
    private val navigator by lazy { (application as VayloApplication).navigator }
    private val connections by viewModels<Connections>()
    private val profilePhoto by viewModels<ProfilePhoto>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            VayloTheme(appearance = navigator.settings.appearance) {
                VayloApp(connections, profilePhoto, navigator)
            }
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
