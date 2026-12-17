package com.vaylo.app

import android.app.Application
import com.vaylo.app.updates.scheduleUpdates
import com.vaylo.app.ui.Navigator

class VayloApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        scheduleUpdates(this)
    }

    internal val navigator by lazy { Navigator(this) }
}
