package io.github.radixtrator.resync.data

import kotlinx.coroutines.withContext
import okhttp3.Cache
import okhttp3.HttpUrl
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Response
import java.io.File
import kotlin.coroutines.AbstractCoroutineContextElement
import kotlin.coroutines.CoroutineContext

/**
 * Reddit API responses kept on disk so feeds and threads already opened still load offline.
 *
 * Each account (and browsing logged out) gets its own OkHttp [Cache] folder under the app's cache dir, so one
 * account's feeds are never answered from another's. Reddit marks its responses uncacheable; [storeInterceptor]
 * rewrites that for reads worth keeping, with max-age=0 so that online every request still goes to Reddit, and
 * RedditClient only reads the copy back (FORCE_CACHE) when the network fails.
 */
class OfflineCache(private val root: File) {
    private val clients = HashMap<String, Pair<Cache, OkHttpClient>>()

    /** The API client for [account] (null: logged out), built from [base] with that account's cache. */
    @Synchronized
    fun client(base: OkHttpClient, account: String?): OkHttpClient = clients.getOrPut(folder(account)) {
        val cache = Cache(File(root, folder(account)), MAX_BYTES_PER_ACCOUNT)
        cache to base.newBuilder().cache(cache).addNetworkInterceptor(storeInterceptor).build()
    }.second

    /** Bytes on disk across every account. */
    fun size(): Long = root.walkTopDown().filter { it.isFile }.sumOf { it.length() }

    /** Settings › Data options › Clear offline cache, and forgetting every account: drops every saved response. */
    @Synchronized
    fun clear() {
        clients.values.forEach { (cache, _) -> runCatching { cache.evictAll() } }
        root.listFiles()?.forEach { dir -> if (folderInUse(dir.name).not()) dir.deleteRecursively() }
    }

    /** Logging out of [account] deletes what was saved for it. */
    @Synchronized
    fun forget(account: String) {
        val key = folder(account)
        clients.remove(key)?.first?.let { runCatching { it.delete() } }
        File(root, key).deleteRecursively()
    }

    private fun folderInUse(name: String) = name in clients

    companion object {
        private const val MAX_BYTES_PER_ACCOUNT = 30L * 1024 * 1024

        private fun folder(account: String?) = account?.let { "u_" + it.lowercase() } ?: "logged_out"

        /**
         * Whether a GET to [url] may be kept and served offline. The inbox, modmail and /api/v1/me (unread counts)
         * are never kept: a saved copy of those would be wrong rather than merely old.
         */
        fun cacheable(url: HttpUrl): Boolean {
            val path = url.encodedPath
            return NEVER_CACHED.none { path.startsWith(it) }
        }

        private val NEVER_CACHED = listOf("/message/", "/api/mod/conversations", "/api/v1/me", "/api/v1/access_token")

        /** Network interceptor: lets OkHttp store successful reads of [cacheable] URLs, and nothing else. */
        val storeInterceptor = Interceptor { chain ->
            val request = chain.request()
            val response = chain.proceed(request)
            when {
                request.method != "GET" -> response
                !cacheable(request.url) -> response.newBuilder().header("Cache-Control", "no-store").build()
                !response.isSuccessful -> response
                else -> response.newBuilder()
                    .removeHeader("Pragma")
                    .removeHeader("Expires")
                    // Accounts are kept apart by folder; a Vary on the (hourly) bearer token would miss every time.
                    .removeHeader("Vary")
                    .header("Cache-Control", "private, max-age=0")
                    .build()
            }
        }
    }
}

/**
 * Set in a coroutine's context by [trackingStale]; RedditClient flags it when it answers a GET from the
 * offline cache.
 */
class StaleMarker : AbstractCoroutineContextElement(Key) {
    @Volatile var stale = false

    companion object Key : CoroutineContext.Key<StaleMarker>
}

/** Runs [block], returning its result and whether any Reddit read in it came from the offline cache. */
suspend fun <T> trackingStale(block: suspend () -> T): Pair<T, Boolean> {
    val marker = StaleMarker()
    val result = withContext(marker) { block() }
    return result to marker.stale
}
