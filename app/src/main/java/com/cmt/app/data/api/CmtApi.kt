package com.cmt.app.data.api

import com.cmt.app.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

/** Result of a conditional GET. */
sealed interface Fetch<out T> {
    data class Fresh<T>(val body: T, val etag: String?) : Fetch<T>
    data object NotModified : Fetch<Nothing>
}

class ApiException(val code: Int, message: String) : IOException(message)

/**
 * Talks to the Race Series Manager REST API of the site.
 * One stable User-Agent for every request, as the OSM tile policy asks of apps.
 */
class CmtApi(
    private val siteUrl: String = BuildConfig.SITE_URL,
    val client: OkHttpClient = defaultClient(),
) {
    /** GET /wp-json/rsm/v1/app/events, sending the ETag of the copy we already have. */
    suspend fun events(lang: String, etag: String?): Fetch<String> = withContext(Dispatchers.IO) {
        val url = "$siteUrl/wp-json/rsm/v1/app/events?when=all&lang=$lang"
        val req = Request.Builder().url(url).header("Cache-Control", "no-cache").apply {
            if (!etag.isNullOrBlank()) header("If-None-Match", etag)
        }.build()
        client.newCall(req).execute().use { res ->
            when {
                res.code == 304 -> Fetch.NotModified
                res.isSuccessful -> Fetch.Fresh(res.body!!.string(), res.header("ETag"))
                else -> throw ApiException(res.code, "HTTP ${res.code} for $url")
            }
        }
    }

    /**
     * GET /wp-json/rsm/v1/app/config: the SOS switches, fresh from the site.
     * The time in the address keeps any page cache on the way from answering
     * with an old copy. Null when the plugin is older than 1.35 (404).
     */
    suspend fun config(): String? = withContext(Dispatchers.IO) {
        val url = "$siteUrl/wp-json/rsm/v1/app/config?t=${System.currentTimeMillis()}"
        val req = Request.Builder().url(url).header("Cache-Control", "no-cache").build()
        client.newCall(req).execute().use { res ->
            when {
                res.code == 404 -> null
                res.isSuccessful -> res.body!!.string()
                else -> throw ApiException(res.code, "HTTP ${res.code} for $url")
            }
        }
    }

    /**
     * Downloads [url] to [dest] through a temporary file, so a broken download
     * never replaces a good copy. Checks [sha256] when given.
     */
    suspend fun download(
        url: String,
        dest: File,
        sha256: String? = null,
        onProgress: (Float) -> Unit = {},
    ) = withContext(Dispatchers.IO) {
        dest.parentFile?.mkdirs()
        val tmp = File(dest.parentFile, dest.name + ".part")
        val req = Request.Builder().url(url).build()
        try {
            client.newCall(req).execute().use { res ->
                if (!res.isSuccessful) throw ApiException(res.code, "HTTP ${res.code} for $url")
                val body = res.body!!
                val total = body.contentLength()
                val digest = MessageDigest.getInstance("SHA-256")
                var read = 0L
                body.byteStream().use { input ->
                    tmp.outputStream().use { out ->
                        val buf = ByteArray(64 * 1024)
                        while (true) {
                            val n = input.read(buf)
                            if (n < 0) break
                            out.write(buf, 0, n)
                            digest.update(buf, 0, n)
                            read += n
                            if (total > 0) onProgress(read.toFloat() / total)
                        }
                    }
                }
                if (read == 0L) throw IOException("Empty download: $url")
                if (!sha256.isNullOrBlank()) {
                    val got = digest.digest().joinToString("") { "%02x".format(it) }
                    if (!got.equals(sha256, ignoreCase = true)) throw IOException("Checksum mismatch for $url")
                }
            }
            if (dest.exists()) dest.delete()
            if (!tmp.renameTo(dest)) throw IOException("Could not save ${dest.name}")
        } finally {
            if (tmp.exists()) tmp.delete()
        }
    }

    companion object {
        val USER_AGENT = "CMT-Android/${BuildConfig.VERSION_NAME} (+https://corfumountaintrail.com)"

        fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                chain.proceed(chain.request().newBuilder().header("User-Agent", USER_AGENT).build())
            }
            .build()
    }
}
