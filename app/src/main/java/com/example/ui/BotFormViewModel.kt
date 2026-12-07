package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.AmbientMusicPlayer
import com.example.data.LanguagePreferences
import com.example.gl.ParticleGenerators
import com.example.gl.ParticleSceneRenderer
import com.example.model.AppLanguage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class BotFormViewModel(application: Application) : AndroidViewModel(application) {
    private val prefs = LanguagePreferences(application)
    private val musicPlayer = AmbientMusicPlayer()

    val renderer = ParticleSceneRenderer()

    val language: StateFlow<AppLanguage> = prefs.languageFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = AppLanguage.EN
    )

    private val _isPortfolioOpen = MutableStateFlow(false)
    val isPortfolioOpen: StateFlow<Boolean> = _isPortfolioOpen.asStateFlow()

    val isMusicPlaying: StateFlow<Boolean> = musicPlayer.isPlaying

    init {
        viewModelScope.launch(Dispatchers.Default) {
            val face = ParticleGenerators.generateFace()
            renderer.setFaceData(face)

            val dust = ParticleGenerators.generateDust()
            renderer.setDustData(dust)

            val brain = ParticleGenerators.generateBrain()
            renderer.setBrainData(brain)

            val bone = ParticleGenerators.generateBone()
            renderer.setBoneData(bone)

            val skull = ParticleGenerators.generateSkull()
            renderer.setSkullData(skull)
        }

        // Matches the HTML's 800ms delayed audio start after scene setup
        viewModelScope.launch {
            delay(800)
            musicPlayer.startOnLaunch()
        }
    }

    fun setLanguage(lang: AppLanguage) {
        viewModelScope.launch {
            prefs.setLanguage(lang)
        }
    }

    fun openPortfolio() {
        _isPortfolioOpen.value = true
    }

    fun closePortfolio() {
        _isPortfolioOpen.value = false
    }

    fun toggleMusic() {
        musicPlayer.toggle()
    }

    fun onAppPaused() {
        musicPlayer.onAppBackgrounded()
    }

    fun onAppResumed() {
        musicPlayer.onAppForegrounded()
    }

    override fun onCleared() {
        super.onCleared()
        musicPlayer.release()
    }
}
