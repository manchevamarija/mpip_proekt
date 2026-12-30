package mk.ukim.finki.blizu.feature.voiceassistant

import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.tasks.await
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/** Emulator: 10.0.2.2. Real phone: use a reachable HTTPS URL. */
internal class BlizuApi {
    private val base = "http://10.0.2.2:8000"
    private suspend fun token(): String = FirebaseAuth.getInstance().currentUser
        ?.getIdToken(false)?.await()?.token ?: error("Not authenticated")

    suspend fun command(text: String): Pair<String, String> {
        val payload = JSONObject().put("text", text).toString().toByteArray(Charsets.UTF_8)
        val response = request("/v1/commands", "application/json", payload)
        val json = JSONObject(response)
        return json.getString("command") to json.getString("reply")
    }
    suspend fun transcribe(wav: ByteArray): String {
        val boundary = "blizu-boundary"
        val head = ("--$boundary\r\nContent-Disposition: form-data; name=\"file\"; filename=\"speech.wav\"\r\nContent-Type: audio/wav\r\n\r\n").toByteArray()
        val tail = "\r\n--$boundary--\r\n".toByteArray()
        val body = head + wav + tail
        return JSONObject(request("/v1/asr", "multipart/form-data; boundary=$boundary", body)).getString("text")
    }
    private suspend fun request(path: String, contentType: String, bytes: ByteArray): String {
        val idToken = token()
        val connection = (URL(base + path).openConnection() as HttpURLConnection)
        try {
            connection.requestMethod = "POST"
            connection.connectTimeout = 15000
            connection.readTimeout = 90000
            connection.doOutput = true
            connection.setRequestProperty("Authorization", "Bearer $idToken")
            connection.setRequestProperty("Content-Type", contentType)
            connection.outputStream.use { it.write(bytes) }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val response = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code !in 200..299) error("API HTTP $code")
            return response
        } finally { connection.disconnect() }
    }
}
