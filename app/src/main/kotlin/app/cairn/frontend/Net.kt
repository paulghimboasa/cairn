package app.cairn.frontend

import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

object Net {
    private fun open(url: String, headers: Map<String, String>): HttpURLConnection {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 15000
        c.readTimeout = 20000
        c.setRequestProperty("User-Agent", "Cairn/" + BuildConfig.VERSION_NAME)
        headers.forEach { (k, v) -> c.setRequestProperty(k, v) }
        return c
    }

    fun get(url: String, headers: Map<String, String> = emptyMap()): String {
        val c = open(url, headers)
        try {
            if (c.responseCode !in 200..299) throw IOException("HTTP " + c.responseCode)
            return c.inputStream.bufferedReader().use { it.readText() }
        } finally {
            c.disconnect()
        }
    }

    /** Sends [body] with POST and returns the answer text. */
    fun post(url: String, body: String, headers: Map<String, String> = emptyMap()): String {
        val c = open(url, headers)
        try {
            c.requestMethod = "POST"
            c.doOutput = true
            c.outputStream.use { it.write(body.toByteArray()) }
            if (c.responseCode !in 200..299) throw IOException("HTTP " + c.responseCode)
            return c.inputStream.bufferedReader().use { it.readText() }
        } finally {
            c.disconnect()
        }
    }

    /** True when the address answers a HEAD request with success. */
    fun exists(url: String): Boolean {
        val c = open(url, emptyMap())
        return try {
            c.requestMethod = "HEAD"
            c.responseCode in 200..299
        } catch (e: IOException) {
            false
        } finally {
            c.disconnect()
        }
    }

    /** Downloads to [dest] and returns the SHA-256 of what was written. */
    fun download(url: String, dest: File, headers: Map<String, String> = emptyMap()): String {
        val c = open(url, headers)
        try {
            if (c.responseCode !in 200..299) throw IOException("HTTP " + c.responseCode)
            val md = MessageDigest.getInstance("SHA-256")
            dest.parentFile?.mkdirs()
            c.inputStream.use { input ->
                dest.outputStream().use { out ->
                    val buf = ByteArray(64 * 1024)
                    while (true) {
                        val n = input.read(buf)
                        if (n < 0) break
                        md.update(buf, 0, n)
                        out.write(buf, 0, n)
                    }
                }
            }
            return md.digest().joinToString("") { "%02x".format(it) }
        } finally {
            c.disconnect()
        }
    }
}
