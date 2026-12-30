package mk.ukim.finki.blizu.feature.voiceassistant

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** 16 kHz, mono, signed PCM WAV; maximum 30 seconds. */
internal class WavRecorder {
    private var recorder: AudioRecord? = null
    private var thread: Thread? = null
    private var pcm = ByteArrayOutputStream()
    @Volatile private var recording = false

    @SuppressLint("MissingPermission")
    fun start() {
        abort()
        val min = AudioRecord.getMinBufferSize(16000, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
        require(min > 0) { "Unsupported microphone" }
        val r = AudioRecord(MediaRecorder.AudioSource.MIC, 16000, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, maxOf(min, 4096))
        if (r.state != AudioRecord.STATE_INITIALIZED) { r.release(); error("AudioRecord unavailable") }
        pcm = ByteArrayOutputStream()
        recorder = r
        recording = true
        r.startRecording()
        thread = Thread {
            val buffer = ByteArray(4096)
            while (recording && pcm.size() < 16000 * 2 * 30) {
                val n = r.read(buffer, 0, minOf(buffer.size, 16000 * 2 * 30 - pcm.size()))
                if (n > 0) pcm.write(buffer, 0, n)
                else if (n < 0) break
            }
            recording = false
        }.also { it.start() }
    }
    fun stop(): ByteArray {
        recording = false
        recorder?.stop()
        thread?.join(1500)
        recorder?.release()
        recorder = null; thread = null
        val raw = pcm.toByteArray()
        require(raw.isNotEmpty()) { "No audio recorded" }
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
        header.put("RIFF".toByteArray()); header.putInt(raw.size + 36)
        header.put("WAVEfmt ".toByteArray()); header.putInt(16); header.putShort(1.toShort()); header.putShort(1.toShort())
        header.putInt(16000); header.putInt(32000); header.putShort(2.toShort()); header.putShort(16.toShort())
        header.put("data".toByteArray()); header.putInt(raw.size)
        return header.array() + raw
    }
    fun abort() {
        recording = false
        try { recorder?.stop() } catch (_: Exception) {}
        try { thread?.join(1000) } catch (_: InterruptedException) {}
        recorder?.release(); recorder = null; thread = null
    }
}
