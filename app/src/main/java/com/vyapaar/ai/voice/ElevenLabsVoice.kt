package com.vyapaar.ai.voice

import android.annotation.SuppressLint
import android.content.Context
import android.media.*
import android.util.Base64
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import okhttp3.*
import java.util.concurrent.TimeUnit

/**
 * Minimal client for the ElevenLabs Conversational AI WebSocket (Boss Agent voice).
 * Mic: PCM16 16 kHz mono -> {"user_audio_chunk": b64}. Playback: agent PCM via AudioTrack.
 * No API key in the app: the backend hands out the public (or signed) ws_url.
 */
class ElevenLabsVoice(private val context: Context) {
    enum class Status { IDLE, CONNECTING, LISTENING, SPEAKING, ERROR }
    data class Line(val fromUser: Boolean, val text: String)

    private val _status = MutableStateFlow(Status.IDLE); val status: StateFlow<Status> = _status
    private val _lines = MutableStateFlow<List<Line>>(emptyList()); val lines: StateFlow<List<Line>> = _lines
    private val _error = MutableStateFlow<String?>(null); val error: StateFlow<String?> = _error

    private val client = OkHttpClient.Builder().pingInterval(20, TimeUnit.SECONDS).readTimeout(0, TimeUnit.MILLISECONDS).build()
    private var ws: WebSocket? = null
    private var scope: CoroutineScope? = null
    private var record: AudioRecord? = null
    private var track: AudioTrack? = null
    private var outRate = 16000
    private val playQueue = Channel<ByteArray>(Channel.UNLIMITED)
    @Volatile private var lastAudioAt = 0L
    @Volatile var muted = false

    fun start(wsUrl: String, contextText: String?) {
        if (ws != null) return
        _error.value = null; _status.value = Status.CONNECTING
        val sc = CoroutineScope(SupervisorJob() + Dispatchers.IO); scope = sc
        ws = client.newWebSocket(Request.Builder().url(wsUrl).build(), object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                webSocket.send("""{"type":"conversation_initiation_client_data"}""")
                if (!contextText.isNullOrBlank()) {
                    val o = JsonObject(); o.addProperty("type", "contextual_update"); o.addProperty("text", contextText)
                    webSocket.send(o.toString())
                }
            }
            override fun onMessage(webSocket: WebSocket, text: String) = handle(webSocket, text)
            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                _error.value = "Voice connection failed: ${t.message ?: response?.message ?: "unknown"}"; _status.value = Status.ERROR; cleanup()
            }
            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) { if (_status.value != Status.ERROR) _status.value = Status.IDLE; cleanup() }
        })
    }

    private fun handle(w: WebSocket, text: String) {
        val o = runCatching { JsonParser.parseString(text).asJsonObject }.getOrNull() ?: return
        when (o.get("type")?.asString) {
            "conversation_initiation_metadata" -> {
                val fmt = o.getAsJsonObject("conversation_initiation_metadata_event")?.get("agent_output_audio_format")?.asString ?: "pcm_16000"
                outRate = fmt.substringAfter("pcm_", "16000").toIntOrNull() ?: 16000
                startAudio()
            }
            "audio" -> {
                val b64 = o.getAsJsonObject("audio_event")?.get("audio_base_64")?.asString ?: return
                lastAudioAt = System.currentTimeMillis(); _status.value = Status.SPEAKING
                playQueue.trySend(Base64.decode(b64, Base64.DEFAULT))
            }
            "agent_response" -> o.getAsJsonObject("agent_response_event")?.get("agent_response")?.asString?.let { add(Line(false, it)) }
            "user_transcript" -> o.getAsJsonObject("user_transcription_event")?.get("user_transcript")?.asString?.takeIf { it.isNotBlank() }?.let { add(Line(true, it)) }
            "interruption" -> { while (playQueue.tryReceive().isSuccess) {}; track?.pause(); track?.flush(); track?.play() }
            "ping" -> {
                val id = o.getAsJsonObject("ping_event")?.get("event_id")?.asInt ?: return
                w.send("""{"type":"pong","event_id":$id}""")
            }
        }
    }

    private fun add(l: Line) { _lines.value = _lines.value + l }

    @SuppressLint("MissingPermission")
    private fun startAudio() {
        val sc = scope ?: return
        val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        am.mode = AudioManager.MODE_IN_COMMUNICATION
        am.isSpeakerphoneOn = true
        val outMin = AudioTrack.getMinBufferSize(outRate, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT)
        track = AudioTrack.Builder()
            .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
            .setAudioFormat(AudioFormat.Builder().setSampleRate(outRate).setEncoding(AudioFormat.ENCODING_PCM_16BIT).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
            .setBufferSizeInBytes(outMin * 4).setTransferMode(AudioTrack.MODE_STREAM).build().also { it.play() }
        sc.launch { for (chunk in playQueue) track?.write(chunk, 0, chunk.size) }
        sc.launch { while (isActive) { delay(400); if (_status.value == Status.SPEAKING && System.currentTimeMillis() - lastAudioAt > 900) _status.value = Status.LISTENING } }

        val inMin = AudioRecord.getMinBufferSize(16000, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
        val rec = AudioRecord(MediaRecorder.AudioSource.VOICE_COMMUNICATION, 16000, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, maxOf(inMin, 6400))
        if (rec.state != AudioRecord.STATE_INITIALIZED) { _error.value = "Microphone unavailable"; _status.value = Status.ERROR; return }
        runCatching { if (android.media.audiofx.AcousticEchoCanceler.isAvailable()) android.media.audiofx.AcousticEchoCanceler.create(rec.audioSessionId)?.enabled = true }
        record = rec; rec.startRecording(); _status.value = Status.LISTENING
        sc.launch {
            val buf = ByteArray(3200) // 100 ms
            while (isActive) {
                val n = rec.read(buf, 0, buf.size)
                if (n > 0) {
                    val data = if (muted) ByteArray(n) else buf.copyOf(n)
                    ws?.send("""{"user_audio_chunk":"${Base64.encodeToString(data, Base64.NO_WRAP)}"}""")
                }
            }
        }
    }

    fun sendText(text: String) {
        val o = JsonObject(); o.addProperty("type", "user_message"); o.addProperty("text", text)
        if (ws?.send(o.toString()) == true) add(Line(true, text))
    }

    fun stop() { ws?.close(1000, "bye"); _status.value = Status.IDLE; cleanup() }

    private fun cleanup() {
        ws = null
        runCatching { record?.stop() }; runCatching { record?.release() }; record = null
        runCatching { track?.stop() }; runCatching { track?.release() }; track = null
        while (playQueue.tryReceive().isSuccess) {}
        scope?.cancel(); scope = null
        runCatching { (context.getSystemService(Context.AUDIO_SERVICE) as AudioManager).mode = AudioManager.MODE_NORMAL }
    }
}
