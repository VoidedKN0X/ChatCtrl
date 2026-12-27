package com.vknxworks.chatctrl.matrix

import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import com.vknxworks.chatctrl.Strings
import com.vknxworks.chatctrl.R

/** Plain client-server API calls for the few endpoints the SDK doesn't wrap (devices, room state for sticker packs). */
object MatrixHttp {
    /** Largest response read into memory; these endpoints return small JSON documents. */
    private const val MAX_BODY = 4 * 1024 * 1024

    /** Reads at most [limit] bytes as UTF-8, so a hostile or broken server can't exhaust memory. */
    fun readCapped(input: java.io.InputStream, limit: Int = MAX_BODY): String {
        val out = java.io.ByteArrayOutputStream()
        val buf = ByteArray(8192)
        while (true) {
            val n = input.read(buf)
            if (n < 0) break
            if (out.size() + n > limit) error(Strings.str(R.string.the_server_s_response_was_too_large))
            out.write(buf, 0, n)
        }
        return out.toString("UTF-8")
    }

    /** Something answered [code], but not with what the server would say: nothing, or a page. */
    class NoAnswer(val code: Int) : java.io.IOException(Strings.str(R.string.http, code))

    /** A success that isn't JSON is no answer from the server: a proxy's sign-in page, say. It never counts as an empty one. */
    fun answer(code: Int, text: String, needsBody: Boolean = false): JSONObject {
        if (needsBody && code in 200..299 && text.isBlank()) throw NoAnswer(code)
        return runCatching { JSONObject(text.ifBlank { "{}" }) }.getOrElse {
            if (code in 200..299) throw NoAnswer(code)
            JSONObject()
        }
    }

    fun enc(s: String): String = URLEncoder.encode(s, "UTF-8").replace("+", "%20")

    /**
     * Sends an authenticated JSON request. Throws on errors unless [returnErrors] is set, in which case
     * the status code and error body come back for the caller to handle (e.g. 401 auth challenges).
     * [needsBody]: a success without anything in it is no answer either, for what is changed and written back.
     * [once]: the phone's own HTTP code never sends [body] a second time either, as it does when a connection breaks.
     */
    suspend fun request(
        session: MatrixSession,
        method: String,
        path: String,
        body: JSONObject? = null,
        returnErrors: Boolean = false,
        once: Boolean = false,
        needsBody: Boolean = false,
    ): Pair<Int, JSONObject> = withContext(Dispatchers.IO) {
        val conn = (URL(session.homeserver.trimEnd('/') + path).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            // Never follow a redirect with the access token attached: it could hand the token to another host.
            instanceFollowRedirects = false
            useCaches = false
            connectTimeout = 15_000
            readTimeout = 20_000
            setRequestProperty("Authorization", "Bearer ${session.client.session().accessToken}")
            setRequestProperty("Accept", "application/json")
            if (body != null) {
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
            }
        }
        try {
            body?.toString()?.toByteArray()?.let { b ->
                if (once) conn.setFixedLengthStreamingMode(b.size)
                conn.outputStream.use { it.write(b) }
            }
            // What was sent once can't be sent again with other credentials: Android reports a 401 like this.
            val code = try { conn.responseCode } catch (e: java.net.HttpRetryException) { e.responseCode() }
            val text = (if (code in 200..299) conn.inputStream else conn.errorStream)?.use { readCapped(it) }.orEmpty()
            val json = answer(code, text, needsBody)
            if (code !in 200..299 && !returnErrors) error(json.optString("error").ifBlank { Strings.str(R.string.http, code) })
            code to json
        } finally {
            conn.disconnect()
        }
    }
}
