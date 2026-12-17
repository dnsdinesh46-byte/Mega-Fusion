package com.example.game.manager

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.example.game.model.GameSettings
import com.example.game.model.PowerUpType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.io.File
import java.util.concurrent.ConcurrentHashMap

/**
 * AudioManager: Low-latency SoundPool SFX + seamless MediaPlayer looping background music,
 * backed by procedurally synthesized WAV files from [SyntheticAudioBank].
 * Supports independent music & SFX volumes, stage/combo pitch modulation, clean lifecycle pause/resume,
 * and tactile haptics.
 */
class AudioManager(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val bgmLock = Any()

    @Volatile
    private var settings = GameSettings()

    @Volatile
    private var isAppForeground = true

    @Volatile
    private var isReleased = false

    private var soundPool: SoundPool? = null
    private val soundIds = ConcurrentHashMap<SoundEffect, Int>()
    private val loadedSoundIds = ConcurrentHashMap.newKeySet<Int>()

    private var mediaPlayer: MediaPlayer? = null
    private var isBgmPrepared = false
    private var bgmFileRef: File? = null

    private var lastBounceTimeMs = 0L

    // Musical pentatonic pitch ratios for SoundPool playback rate on merge chimes
    private val mergePitchRatios = floatArrayOf(
        1.0000f, // Root (C5)
        1.1225f, // Major 2nd (D5)
        1.2599f, // Major 3rd (E5)
        1.4983f, // Perfect 5th (G5)
        1.6818f, // Major 6th (A5)
        1.8877f, // Major 7th (B5)
        2.0000f  // Octave (C6)
    )

    init {
        initializeAudioEngineAsync()
    }

    private fun initializeAudioEngineAsync() {
        scope.launch {
            try {
                val files = SyntheticAudioBank.ensureAudioFiles(context.cacheDir)
                if (isReleased) return@launch

                initSoundPool(files.sfxFiles)
                initMediaPlayer(files.bgmFile)
            } catch (_: Throwable) {
                // Safe no-op in headless/JVM test environments
            }
        }
    }

    private fun initSoundPool(sfxFiles: Map<SoundEffect, File>) {
        try {
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()

            val pool = SoundPool.Builder()
                .setMaxStreams(12)
                .setAudioAttributes(attrs)
                .build()

            pool.setOnLoadCompleteListener { _, sampleId, status ->
                if (status == 0) {
                    loadedSoundIds.add(sampleId)
                }
            }

            for ((effect, file) in sfxFiles) {
                val id = pool.load(file.absolutePath, 1)
                if (id > 0) {
                    soundIds[effect] = id
                }
            }

            if (isReleased) {
                pool.release()
            } else {
                soundPool = pool
            }
        } catch (_: Throwable) {
        }
    }

    private fun initMediaPlayer(bgmFile: File) {
        synchronized(bgmLock) {
            if (isReleased) return
            bgmFileRef = bgmFile
            createAndPrepareMediaPlayerLocked(bgmFile)
        }
    }

    private fun createAndPrepareMediaPlayerLocked(bgmFile: File) {
        try {
            isBgmPrepared = false
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                isLooping = true
                setDataSource(bgmFile.absolutePath)
                setOnPreparedListener { preparedPlayer ->
                    synchronized(bgmLock) {
                        if (isReleased || mediaPlayer !== preparedPlayer) return@synchronized
                        isBgmPrepared = true
                        syncBgmPlaybackStateLocked()
                    }
                }
                setOnErrorListener { _, _, _ ->
                    synchronized(bgmLock) {
                        isBgmPrepared = false
                    }
                    true
                }
                prepareAsync()
            }
            mediaPlayer = mp
        } catch (_: Throwable) {
            isBgmPrepared = false
            mediaPlayer = null
        }
    }

    fun applySettings(newSettings: GameSettings) {
        settings = newSettings
        synchronized(bgmLock) {
            syncBgmPlaybackStateLocked()
        }
    }

    fun onResume() {
        isAppForeground = true
        try {
            soundPool?.autoResume()
        } catch (_: Throwable) {
        }
        synchronized(bgmLock) {
            syncBgmPlaybackStateLocked()
        }
    }

    fun onPause() {
        isAppForeground = false
        try {
            soundPool?.autoPause()
        } catch (_: Throwable) {
        }
        synchronized(bgmLock) {
            syncBgmPlaybackStateLocked()
        }
    }

    fun release() {
        isReleased = true
        scope.cancel()
        synchronized(bgmLock) {
            try {
                isBgmPrepared = false
                mediaPlayer?.let { mp ->
                    if (mp.isPlaying) {
                        mp.stop()
                    }
                    mp.release()
                }
            } catch (_: Throwable) {
            }
            mediaPlayer = null
        }
        try {
            soundPool?.release()
        } catch (_: Throwable) {
        }
        soundPool = null
        soundIds.clear()
        loadedSoundIds.clear()
    }

    fun playButtonClick() {
        playSfx(SoundEffect.UI_CLICK, volumeScale = 0.50f, rate = 1.0f)
    }

    fun playDrop(stage: Int = 0) {
        val pitchRate = (1.16f - stage * 0.055f).coerceIn(0.75f, 1.25f)
        playSfx(SoundEffect.DROP, volumeScale = 0.65f, rate = pitchRate)
    }

    fun playBounce(intensity: Float, stage: Int) {
        if (!canPlaySfx()) return
        val now = System.currentTimeMillis()
        if (now - lastBounceTimeMs < 75L) return
        lastBounceTimeMs = now

        val vol = (intensity * 0.45f).coerceIn(0.10f, 0.45f)
        val pitchRate = (1.22f - stage * 0.06f).coerceIn(0.65f, 1.30f)
        playSfx(SoundEffect.BOUNCE, volumeScale = vol, rate = pitchRate)
    }

    fun playMerge(stage: Int, comboCount: Int, isSupernova: Boolean) {
        if (settings.hapticsEnabled) {
            vibrate(if (isSupernova || stage >= 7) 45L else if (stage >= 4) 24L else 12L)
        }
        when {
            isSupernova -> playSfx(SoundEffect.SUPERNOVA, volumeScale = 0.92f, rate = 1.0f)
            stage >= 7 -> {
                val rate = (1.0f + (comboCount - 1).coerceAtLeast(0) * 0.05f).coerceIn(0.95f, 1.35f)
                playSfx(SoundEffect.MERGE_BIG, volumeScale = 0.82f, rate = rate)
            }
            else -> {
                val idx = (stage + (comboCount - 1).coerceAtLeast(0)).coerceIn(0, mergePitchRatios.lastIndex)
                val rate = mergePitchRatios[idx]
                playSfx(SoundEffect.MERGE_SMALL, volumeScale = 0.74f, rate = rate)
            }
        }
    }

    fun playNewEvolution() {
        playSfx(SoundEffect.NEW_EVOLUTION, volumeScale = 0.78f, rate = 1.0f)
    }

    fun playPowerUp(type: PowerUpType? = null) {
        if (settings.hapticsEnabled) vibrate(20L)
        val effect = when (type) {
            PowerUpType.HAMMER -> SoundEffect.POWERUP_HAMMER_ARM
            PowerUpType.SWAP -> SoundEffect.POWERUP_SWAP
            PowerUpType.SHUFFLE -> SoundEffect.POWERUP_SHUFFLE
            PowerUpType.SLOW_MO -> SoundEffect.POWERUP_SLOW_MO
            PowerUpType.MEGA_MERGE -> SoundEffect.POWERUP_MEGA_MERGE
            null -> SoundEffect.POWERUP_GENERIC
        }
        playSfx(effect, volumeScale = 0.80f, rate = 1.0f)
    }

    fun playHammerSmash() {
        if (settings.hapticsEnabled) vibrate(38L)
        playSfx(SoundEffect.HAMMER_SMASH, volumeScale = 0.88f, rate = 1.0f)
    }

    fun playGameOver(isVictory: Boolean) {
        if (settings.hapticsEnabled) vibrate(55L)
        val effect = if (isVictory) SoundEffect.VICTORY else SoundEffect.GAME_OVER
        playSfx(effect, volumeScale = 0.82f, rate = 1.0f)
    }

    private fun canPlaySfx(): Boolean =
        !isReleased && isAppForeground && settings.sfxEnabled && settings.sfxVolume > 0.01f

    private fun playSfx(effect: SoundEffect, volumeScale: Float, rate: Float) {
        if (!canPlaySfx()) return
        try {
            val pool = soundPool ?: return
            val soundId = soundIds[effect] ?: return
            if (!loadedSoundIds.contains(soundId)) return
            val vol = (settings.sfxVolume * volumeScale).coerceIn(0f, 1f)
            pool.play(soundId, vol, vol, 1, 0, rate.coerceIn(0.5f, 2.0f))
        } catch (_: Throwable) {
        }
    }

    private fun syncBgmPlaybackStateLocked() {
        if (isReleased) return
        val shouldPlay = isAppForeground && settings.musicEnabled && settings.musicVolume > 0.01f
        val mp = mediaPlayer
        if (mp == null) {
            val file = bgmFileRef
            if (shouldPlay && file != null && file.exists()) {
                createAndPrepareMediaPlayerLocked(file)
            }
            return
        }
        if (!isBgmPrepared) return

        try {
            val bgmVol = (settings.musicVolume * 0.65f).coerceIn(0f, 1f)
            mp.setVolume(bgmVol, bgmVol)
            if (shouldPlay && !mp.isPlaying) {
                mp.start()
            } else if (!shouldPlay && mp.isPlaying) {
                mp.pause()
            }
        } catch (_: Throwable) {
        }
    }

    @Suppress("DEPRECATION")
    private fun vibrate(durationMs: Long) {
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator
            } else {
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (vibrator?.hasVibrator() == true) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(
                        VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE)
                    )
                } else {
                    vibrator.vibrate(durationMs)
                }
            }
        } catch (_: Throwable) {
        }
    }
}
