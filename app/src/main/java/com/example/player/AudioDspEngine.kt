package com.example.player

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.media.audiofx.Virtualizer
import com.example.data.model.AudioDspSettings
import kotlin.math.abs
import kotlin.math.roundToInt

class AudioDspEngine {
    private var attachedSessionId: Int = 0
    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null

    private val bandCentersHz = listOf(31, 62, 125, 250, 500, 1000, 2000, 4000, 8000, 16000)

    fun attachToAudioSession(audioSessionId: Int, settings: AudioDspSettings) {
        if (audioSessionId <= 0) return
        if (attachedSessionId == audioSessionId && equalizer != null) {
            applySettings(settings)
            return
        }
        release()
        attachedSessionId = audioSessionId

        runCatching {
            equalizer = Equalizer(0, audioSessionId)
        }
        runCatching {
            bassBoost = BassBoost(0, audioSessionId)
        }
        runCatching {
            virtualizer = Virtualizer(0, audioSessionId)
        }
        runCatching {
            loudnessEnhancer = LoudnessEnhancer(audioSessionId)
        }
        applySettings(settings)
    }

    fun applySettings(settings: AudioDspSettings) {
        // 1. Hardware Equalizer (maps 10 virtual graphic bands to hardware bands by center frequency)
        runCatching {
            val eq = equalizer ?: return@runCatching
            eq.enabled = settings.eqEnabled
            if (settings.eqEnabled) {
                val hwBands = eq.numberOfBands.toInt()
                val minLevel = eq.bandLevelRange[0].toInt()
                val maxLevel = eq.bandLevelRange[1].toInt()
                for (bandIdx in 0 until hwBands) {
                    val centerHz = eq.getCenterFreq(bandIdx.toShort()) / 1000
                    val mappedDb = interpolateBandDb(centerHz, settings.bandsDb)
                    val targetMillibels = (mappedDb * 100f).roundToInt().coerceIn(minLevel, maxLevel)
                    eq.setBandLevel(bandIdx.toShort(), targetMillibels.toShort())
                }
            }
        }

        // 2. Bass Boost
        runCatching {
            val bb = bassBoost ?: return@runCatching
            val enabled = settings.eqEnabled && settings.bassBoostStrength > 0
            bb.enabled = enabled
            if (enabled) {
                bb.setStrength(settings.bassBoostStrength.coerceIn(0, 1000).toShort())
            }
        }

        // 3. 3D Virtualizer / Soundstage
        runCatching {
            val virt = virtualizer ?: return@runCatching
            val enabled = settings.eqEnabled && settings.virtualizerStrength > 0
            virt.enabled = enabled
            if (enabled) {
                virt.setStrength(settings.virtualizerStrength.coerceIn(0, 1000).toShort())
            }
        }

        // 4. Preamp + Loudness Normalization via LoudnessEnhancer
        runCatching {
            val le = loudnessEnhancer ?: return@runCatching
            val normBoostDb = if (settings.loudnessNormalization) 2.5f else 0f
            val preampContribution = if (settings.eqEnabled) settings.preampDb else 0f
            val totalGainMb = ((normBoostDb + preampContribution) * 100f).roundToInt().coerceIn(0, 1000)
            le.enabled = totalGainMb > 0
            if (totalGainMb > 0) {
                le.setTargetGain(totalGainMb)
            }
        }
    }

    private fun interpolateBandDb(targetHz: Int, tenBands: List<Float>): Float {
        if (tenBands.size < 10) return 0f
        var closestIndex = 0
        var bestDist = Int.MAX_VALUE
        for (i in bandCentersHz.indices) {
            val dist = abs(bandCentersHz[i] - targetHz)
            if (dist < bestDist) {
                bestDist = dist
                closestIndex = i
            }
        }
        return tenBands[closestIndex]
    }

    fun release() {
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        runCatching { virtualizer?.release() }
        runCatching { loudnessEnhancer?.release() }
        equalizer = null
        bassBoost = null
        virtualizer = null
        loudnessEnhancer = null
        attachedSessionId = 0
    }
}
