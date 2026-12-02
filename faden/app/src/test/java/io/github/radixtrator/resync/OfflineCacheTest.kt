package io.github.radixtrator.resync

import com.sun.net.httpserver.HttpServer
import io.github.radixtrator.resync.data.OfflineCache
import okhttp3.CacheControl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.net.InetSocketAddress
import java.nio.file.Files
import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

class OfflineCacheTest {
    private lateinit var server: HttpServer
    private lateinit var root: File
    private val base = OkHttpClient()
    private val hits = AtomicInteger()

    @BeforeTest
    fun start() {
        root = Files.createTempDirectory("offline-cache").toFile()
        server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/") { exchange ->
            hits.incrementAndGet()
            val body = "{\"path\":\"${exchange.requestURI.path}\"}".toByteArray()
            // What Reddit sends: nothing may be kept.
            exchange.responseHeaders.add("Cache-Control", "private, s-maxage=0, max-age=0, must-revalidate, no-store")
            exchange.responseHeaders.add("Pragma", "no-cache")
            exchange.responseHeaders.add("Vary", "Authorization")
            exchange.sendResponseHeaders(200, body.size.toLong())
            exchange.responseBody.use { it.write(body) }
        }
        server.start()
    }

    @AfterTest
    fun stop() {
        server.stop(0)
        root.deleteRecursively()
    }

    private fun url(path: String) = "http://127.0.0.1:${server.address.port}$path"

    private fun get(client: OkHttpClient, path: String, cacheOnly: Boolean = false, token: String = "a") =
        Request.Builder().url(url(path)).header("Authorization", "bearer $token")
            .apply { if (cacheOnly) cacheControl(CacheControl.FORCE_CACHE) }
            .build()
            .let { client.newCall(it).execute().use { r -> r.code to r.body.string() } }

    @Test
    fun `feeds are kept per account and the inbox never is`() {
        val cache = OfflineCache(root)
        val alice = cache.client(base, "Alice")
        assertEquals(200, get(alice, "/r/kotlin/hot").first)
        assertEquals(200, get(alice, "/message/inbox").first)

        // Read back with no network, under a different (refreshed) token.
        assertEquals(200 to "{\"path\":\"/r/kotlin/hot\"}", get(alice, "/r/kotlin/hot", cacheOnly = true, token = "b"))
        assertEquals(504, get(alice, "/message/inbox", cacheOnly = true).first)
        // Another account, or logged out, never sees Alice's copy.
        assertEquals(504, get(cache.client(base, "Bob"), "/r/kotlin/hot", cacheOnly = true).first)
        assertEquals(504, get(cache.client(base, null), "/r/kotlin/hot", cacheOnly = true).first)
    }

    @Test
    fun `online requests still go to the network`() {
        val cache = OfflineCache(root)
        val client = cache.client(base, null)
        get(client, "/r/all/hot")
        get(client, "/r/all/hot")
        // The saved copy is only for when the network fails: both reads reached the server.
        assertEquals(2, hits.get())
    }

    @Test
    fun `clearing and logging out delete the saved copies`() {
        val cache = OfflineCache(root)
        get(cache.client(base, "Alice"), "/r/a/hot")
        get(cache.client(base, "Bob"), "/r/b/hot")
        cache.forget("Alice")
        assertEquals(504, get(cache.client(base, "Alice"), "/r/a/hot", cacheOnly = true).first)
        assertEquals(200, get(cache.client(base, "Bob"), "/r/b/hot", cacheOnly = true).first)
        cache.clear()
        assertEquals(504, get(cache.client(base, "Bob"), "/r/b/hot", cacheOnly = true).first)
    }
}
