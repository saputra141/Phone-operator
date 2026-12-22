package com.example

import android.app.Application
import com.example.ai.GeminiAgentEngine
import com.example.core.AndroidActionExecutor
import com.example.data.OperatorRepository
import com.example.data.SettingsDataStore
import com.example.data.db.OperatorDatabase
import com.example.vision.OcrAnalyzer

class AppContainer(application: Application) {
    val database: OperatorDatabase = OperatorDatabase.getInstance(application)
    val repository: OperatorRepository = OperatorRepository(database)
    val settingsStore: SettingsDataStore = SettingsDataStore(application)
    val actionExecutor: AndroidActionExecutor = AndroidActionExecutor(application)
    val ocrAnalyzer: OcrAnalyzer = OcrAnalyzer()
    val geminiEngine: GeminiAgentEngine = GeminiAgentEngine()
}

class NovaOperatorApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        // Note: Firebase App Check is intentionally initialized in MainActivity.onCreate(intent),
        // never in Application.onCreate(), so launch intent debug tokens are preserved.
        container = AppContainer(this)
    }
}
