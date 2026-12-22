package id.ritmafit.app.audio

import android.media.AudioManager
import android.media.ToneGenerator

/**
 * Audio cue offline ringan memakai ToneGenerator bawaan Android (tanpa file mp3/audio eksternal).
 */
class ToneCuePlayer {
    private var toneGenerator: ToneGenerator? = null

    private fun ensureGenerator(): ToneGenerator? {
        if (toneGenerator == null) {
            toneGenerator = runCatching {
                ToneGenerator(AudioManager.STREAM_MUSIC, 65)
            }.getOrNull()
        }
        return toneGenerator
    }

    fun play(kind: CueKind, enabled: Boolean) {
        if (!enabled) return
        val tg = ensureGenerator() ?: return
        runCatching {
            when (kind) {
                CueKind.TICK -> tg.startTone(ToneGenerator.TONE_PROP_BEEP, 70)
                CueKind.START_WORK -> tg.startTone(ToneGenerator.TONE_PROP_ACK, 180)
                CueKind.REST -> tg.startTone(ToneGenerator.TONE_PROP_BEEP2, 180)
                CueKind.SWITCH_SIDE -> tg.startTone(ToneGenerator.TONE_CDMA_PIP, 240)
                CueKind.COMPLETE -> tg.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 380)
            }
        }
    }

    fun release() {
        runCatching { toneGenerator?.release() }
        toneGenerator = null
    }

    enum class CueKind { TICK, START_WORK, REST, SWITCH_SIDE, COMPLETE }
}
