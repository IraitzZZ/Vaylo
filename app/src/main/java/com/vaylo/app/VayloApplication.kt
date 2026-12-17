package com.vaylo.app

import android.app.Application
import com.vaylo.app.ui.Navigator

class VayloApplication : Application() {
    internal val navigator by lazy { Navigator(this) }
}
