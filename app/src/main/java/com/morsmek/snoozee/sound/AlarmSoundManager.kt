package com.morsmek.snoozee.sound

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Handler
import android.os.Looper
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

/**
 * Generates 20 distinct, genuinely horrible alarm sounds programmatically using AudioTrack.
 * No audio files needed — pure PCM synthesis at max volume on STREAM_ALARM.
 */
class AlarmSoundManager(private val context: Context) {

    companion object {
        private const val SAMPLE_RATE = 44100
        const val TOTAL_PROFILES = 20

        // For testing: 3 active profiles. Set to TOTAL_PROFILES for release.
        const val ACTIVE_PROFILES = 3
    }

    private var audioTrack: AudioTrack? = null
    private var playThread: Thread? = null
    @Volatile private var isPlaying = false

    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val handler = Handler(Looper.getMainLooper())

    // Each profile is (patternFn, description)
    data class SoundProfile(
        val name: String,
        val generate: (sampleIndex: Long) -> Float
    )

    private val profiles: List<SoundProfile> = listOf(
        // 0: Rapid high-pitched beep (classic annoying alarm)
        SoundProfile("Rapid Scream") { i ->
            val beepHz = 1800.0
            val beepSamples = SAMPLE_RATE / 4  // 250ms on
            val pauseSamples = SAMPLE_RATE / 8 // 125ms off
            val cycle = beepSamples + pauseSamples
            val phase = (i % cycle).toInt()
            if (phase < beepSamples) sin(2.0 * PI * beepHz * i / SAMPLE_RATE).toFloat() else 0f
        },
        // 1: Alternating discordant tones (tritone — most dissonant interval)
        SoundProfile("Tritone Horror") { i ->
            val switchSamples = SAMPLE_RATE / 5
            val freq = if ((i / switchSamples) % 2 == 0L) 440.0 else 622.25 // A4 & Eb5 (tritone)
            sin(2.0 * PI * freq * i / SAMPLE_RATE).toFloat()
        },
        // 2: Rising siren (escalating dread)
        SoundProfile("Rising Siren") { i ->
            val period = (SAMPLE_RATE * 2).toLong()
            val t = (i % period).toDouble() / period
            val freq = 400.0 + t * 1600.0
            sin(2.0 * PI * freq * i / SAMPLE_RATE).toFloat()
        },
        // 3: Warbling klaxon
        SoundProfile("Warbling Klaxon") { i ->
            val modFreq = 8.0
            val carrierBase = 1200.0
            val modDepth = 400.0
            val carrier = carrierBase + modDepth * sin(2.0 * PI * modFreq * i / SAMPLE_RATE)
            sin(2.0 * PI * carrier * i / SAMPLE_RATE).toFloat()
        },
        // 4: Staccato burst — machine gun beeps
        SoundProfile("Machine Gun") { i ->
            val freq = 2000.0
            val burstLen = SAMPLE_RATE / 20 // 50ms
            val gapLen = SAMPLE_RATE / 40   // 25ms
            val cycle = burstLen + gapLen
            if (i % cycle < burstLen) sin(2.0 * PI * freq * i / SAMPLE_RATE).toFloat() else 0f
        },
        // 5: Low rumble + high shriek alternating
        SoundProfile("Demon Horn") { i ->
            val period = (SAMPLE_RATE * 0.6).toLong()
            val lowFreq = 80.0
            val highFreq = 3500.0
            val t = (i % period).toDouble() / period
            val freq = if (t < 0.5) lowFreq else highFreq
            sin(2.0 * PI * freq * i / SAMPLE_RATE).toFloat() * 0.9f
        },
        // 6: Square wave buzzer (harsh, no soft sine)
        SoundProfile("Buzzer") { i ->
            val freq = 1000.0
            val phase = (i * freq / SAMPLE_RATE) % 1.0
            if (phase < 0.5) 0.8f else -0.8f
        },
        // 7: Rapid frequency sweep up/down
        SoundProfile("Frantic Sweep") { i ->
            val period = (SAMPLE_RATE * 0.4).toLong()
            val half = period / 2
            val t = i % period
            val freq = if (t < half)
                500.0 + 2000.0 * (t.toDouble() / half)
            else
                2500.0 - 2000.0 * ((t - half).toDouble() / half)
            sin(2.0 * PI * freq * i / SAMPLE_RATE).toFloat()
        },
        // 8: Three-tone emergency signal (like EBS)
        SoundProfile("Emergency Alert") { i ->
            val toneLen = (SAMPLE_RATE * 0.3).toLong()
            val freqs = listOf(853.0, 960.0, 853.0)
            val segment = (i / toneLen % freqs.size).toInt()
            sin(2.0 * PI * freqs[segment] * i / SAMPLE_RATE).toFloat()
        },
        // 9: Choppy noise burst (abrasive)
        SoundProfile("Chopper") { i ->
            val chopRate = 30  // chops per second
            val chopLen = SAMPLE_RATE / chopRate
            val duty = chopLen * 0.4
            val freq = 1500.0
            if (i % chopLen < duty) sin(2.0 * PI * freq * i / SAMPLE_RATE).toFloat() else 0f
        },
        // 10: Descending doom (siren going down)
        SoundProfile("Descending Doom") { i ->
            val period = (SAMPLE_RATE * 2.5).toLong()
            val t = (i % period).toDouble() / period
            val freq = 2000.0 - t * 1500.0
            sin(2.0 * PI * freq * i / SAMPLE_RATE).toFloat()
        },
        // 11: Double-beep pattern
        SoundProfile("Double Beep") { i ->
            val freq = 1600.0
            val b = SAMPLE_RATE / 10  // 100ms beep
            val g = SAMPLE_RATE / 20  // 50ms gap
            val cycle = b + g + b + (SAMPLE_RATE / 3) // two beeps then long pause
            val phase = (i % cycle).toInt()
            val on = phase < b || (phase > b + g && phase < 2 * b + g)
            if (on) sin(2.0 * PI * freq * i / SAMPLE_RATE).toFloat() else 0f
        },
        // 12: Dissonant chord (multiple frequencies at once)
        SoundProfile("Dissonant Chord") { i ->
            val freqs = listOf(523.25, 554.37, 659.26) // C, C#, E (jarring cluster)
            freqs.sumOf { f -> sin(2.0 * PI * f * i / SAMPLE_RATE) }.toFloat() / freqs.size * 1.5f
        },
        // 13: Nuclear alarm style
        SoundProfile("Nuclear") { i ->
            val freq = 1000.0
            val am = 0.5 + 0.5 * sin(2.0 * PI * 4.0 * i / SAMPLE_RATE) // 4Hz amplitude mod
            (sin(2.0 * PI * freq * i / SAMPLE_RATE) * am).toFloat()
        },
        // 14: Insect buzz (very high frequency sawtooth)
        SoundProfile("Insect Swarm") { i ->
            val freq = 4000.0
            val phase = (i * freq / SAMPLE_RATE) % 1.0
            (2.0 * phase - 1.0).toFloat() * 0.6f // sawtooth wave
        },
        // 15: Pulse train (like a defibrillator)
        SoundProfile("Pulse Train") { i ->
            val pulseDur = SAMPLE_RATE / 50  // 20ms pulse
            val periodLen = SAMPLE_RATE / 3  // 333ms period
            val freq = 2500.0
            if (i % periodLen < pulseDur) sin(2.0 * PI * freq * i / SAMPLE_RATE).toFloat() else 0f
        },
        // 16: Chaotic chirp (pseudo-random frequency jumps)
        SoundProfile("Chaos Chirp") { i ->
            val chunkSize = SAMPLE_RATE / 15
            val chunkIdx = (i / chunkSize).toInt()
            val freq = 300.0 + (((chunkIdx * 1103515245 + 12345) ushr 1 and 0x7fff) % 2800).toDouble()
            sin(2.0 * PI * freq * i / SAMPLE_RATE).toFloat()
        },
        // 17: Whooping cough pattern
        SoundProfile("Whoop Whoop") { i ->
            val period = (SAMPLE_RATE * 0.8).toLong()
            val t = (i % period).toDouble() / period
            val freq = if (t < 0.5)
                800.0 + t * 2 * 600.0
            else
                1400.0 - (t - 0.5) * 2 * 600.0
            val on = t > 0.05 && t < 0.75
            if (on) sin(2.0 * PI * freq * i / SAMPLE_RATE).toFloat() else 0f
        },
        // 18: European ambulance two-tone
        SoundProfile("Euro Siren") { i ->
            val period = (SAMPLE_RATE * 0.5).toLong()
            val freq = if (i % period < period / 2) 770.0 else 660.0
            sin(2.0 * PI * freq * i / SAMPLE_RATE).toFloat()
        },
        // 19: Screaming infant simulation (FM synthesis)
        SoundProfile("Infant Scream") { i ->
            val modFreq = 200.0
            val carrier = 800.0
            val modIndex = 5.0
            val mod = modIndex * sin(2.0 * PI * modFreq * i / SAMPLE_RATE)
            sin(2.0 * PI * carrier * i / SAMPLE_RATE + mod).toFloat() * 0.7f
        }
    )

    fun playRandomAlarm() {
        val profileIndex = Random.nextInt(ACTIVE_PROFILES)
        playProfile(profileIndex)
    }

    fun playProfile(index: Int) {
        stop()
        setMaxVolume()

        isPlaying = true
        val profile = profiles[index.coerceIn(0, profiles.size - 1)]

        val bufferSize = AudioTrack.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(SAMPLE_RATE / 5 * 2)

        val attributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val format = AudioFormat.Builder()
            .setSampleRate(SAMPLE_RATE)
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
            .build()

        audioTrack = AudioTrack.Builder()
            .setAudioAttributes(attributes)
            .setAudioFormat(format)
            .setBufferSizeInBytes(bufferSize)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()

        audioTrack?.play()

        playThread = Thread {
            var sampleIndex = 0L
            val buffer = ShortArray(bufferSize / 2)
            try {
                while (isPlaying && !Thread.currentThread().isInterrupted) {
                    for (j in buffer.indices) {
                        val sample = profile.generate(sampleIndex).coerceIn(-1f, 1f)
                        buffer[j] = (sample * Short.MAX_VALUE).toInt().toShort()
                        sampleIndex++
                    }
                    audioTrack?.write(buffer, 0, buffer.size)
                }
            } catch (_: InterruptedException) {
            } finally {
                audioTrack?.stop()
                audioTrack?.release()
                audioTrack = null
            }
        }.also { it.start() }
    }

    fun stop() {
        isPlaying = false
        playThread?.interrupt()
        playThread = null
    }

    fun isPlaying() = isPlaying

    private fun setMaxVolume() {
        val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_ALARM)
        audioManager.setStreamVolume(AudioManager.STREAM_ALARM, maxVol, 0)
    }

    fun getProfileName(index: Int): String =
        profiles.getOrNull(index)?.name ?: "Unknown"
}
