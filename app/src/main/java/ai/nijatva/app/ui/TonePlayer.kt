package ai.nijatva.app.ui

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Handler
import android.os.Looper

/**
 * Plays the short "demo phrase" of a music block by synthesising a tone sequence
 * on the device; the browser prototype used the Web Audio API.  Nothing is
 * downloaded.  Swap this for a real audio player when a music model is wired in.
 */
object TonePlayer {

    private const val SAMPLE_RATE = 22050
    private const val NOTE_COUNT = 8
    private const val NOTE_SECONDS = 0.4f
    private const val AMPLITUDE = 0.7

    private var track: AudioTrack? = null
    private val handler = Handler(Looper.getMainLooper())

    /** True while a phrase is playing. */
    var playing: Boolean = false
        private set

    fun play(seed: Int): Boolean {
        stop()
        return try {
            val samples = synthesize(seed)
            if (samples.isEmpty()) return false

            val audio = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build(),
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build(),
                )
                .setBufferSizeInBytes(samples.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            audio.write(samples, 0, samples.size)
            audio.play()
            track = audio
            playing = true
            scheduleRelease(audio, samples.size)
            true
        } catch (e: Exception) {
            track = null
            playing = false
            false
        }
    }

    fun stop() {
        val audio = track ?: return
        playing = false
        try { audio.stop() } catch (e: Exception) { /* not playing */ }
        try { audio.release() } catch (e: Exception) { /* released */ }
        if (track === audio) track = null
    }

    private fun scheduleRelease(audio: AudioTrack, sampleCount: Int) {
        val durationMs = sampleCount * 1000L / SAMPLE_RATE + 300L
        handler.postDelayed({
            if (track === audio) {
                playing = false
                try { audio.stop() } catch (e: Exception) { /* finished */ }
                try { audio.release() } catch (e: Exception) { /* released */ }
                track = null
            }
        }, durationMs)
    }

    private fun synthesize(seed: Int): ShortArray {
        val scale = intArrayOf(0, 2, 4, 7, 9, 12)
        val samplesPerNote = (SAMPLE_RATE * NOTE_SECONDS).toInt()
        val samples = ShortArray(samplesPerNote * NOTE_COUNT)
        for (n in 0 until NOTE_COUNT) {
            val semitone = scale[Math.floorMod(seed ushr (n % 12), scale.size)]
            val frequency = 220.0 * Math.pow(2.0, semitone / 12.0)
            val start = n * samplesPerNote
            for (i in 0 until samplesPerNote) {
                val t = i.toDouble() / SAMPLE_RATE
                val envelope = envelope(i, samplesPerNote)
                val value = Math.sin(2.0 * Math.PI * frequency * t) * envelope * AMPLITUDE
                samples[start + i] = (value * Short.MAX_VALUE).toInt().toShort()
            }
        }
        return samples
    }

    private fun envelope(i: Int, length: Int): Double {
        val attack = length / 10
        val release = length / 3
        return when {
            i < attack -> i.toDouble() / attack
            i >= length - release -> (length - i).toDouble() / release
            else -> 1.0
        }
    }
}
