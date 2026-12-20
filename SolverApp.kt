package com.solverai.app

import android.app.Application
import com.solverai.app.data.local.SettingsDataStore
import com.solverai.app.data.local.SolverDatabase
import com.solverai.app.data.remote.NetworkModule
import com.solverai.app.data.repository.SolverRepository

class SolverApp : Application() {
    val database by lazy { SolverDatabase.getInstance(this) }
    val settings by lazy { SettingsDataStore(this) }
    val repository by lazy {
        SolverRepository(
            context = this,
            dao = database.solutionDao(),
            settings = settings,
            apiFactory = NetworkModule::createApi
        )
    }
}
