package com.oneironaut.spatial.platform

import android.app.Application
import com.oneironaut.spatial.mainApp
import com.oneironaut.spatial.session.CinemaSession
import com.pico.spatial.ui.foundation.dsl.launch

class SpatialApplication : Application() {
    lateinit var session: CinemaSession
        private set

    override fun onCreate() {
        super.onCreate()
        session = CinemaSession.create(this)
        session.start()
        launch(::mainApp)
    }
}
