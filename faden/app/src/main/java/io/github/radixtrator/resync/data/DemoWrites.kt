package io.github.radixtrator.resync.data

import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

/** Fake responses for write endpoints in demo mode, shaped like Reddit's, so the UI flows run end to end. */
internal object DemoWrites {
    private var counter = 0

    fun respond(path: String, form: Map<String, String>): JsonElement = when (path) {
        "/api/comment", "/api/editusertext" -> comment(form["thing_id"].orEmpty(), form["text"].orEmpty(), isEdit = path.endsWith("editusertext"))
        "/api/submit", "/api/submit_gallery_post.json" -> buildJsonObject {
            putJsonObject("json") {
                putJsonArray("errors") {}
                putJsonObject("data") {
                    put("id", "dm0007")
                    put("name", "t3_dm0007")
                }
            }
        }
        in MOD_PATHS -> ok()
        else -> if (path.matches(Regex("/r/[^/]+/api/friend"))) ok() else JsonObject(emptyMap())
    }

    /** Moderator actions: Reddit answers these with an empty error list, and the app shows the change itself. */
    private val MOD_PATHS = setOf(
        "/api/approve", "/api/remove", "/api/lock", "/api/unlock", "/api/marknsfw", "/api/unmarknsfw",
        "/api/spoiler", "/api/unspoiler", "/api/ignore_reports", "/api/unignore_reports",
        "/api/set_subreddit_sticky", "/api/distinguish",
    )

    private fun ok(): JsonElement = buildJsonObject { putJsonObject("json") { putJsonArray("errors") {} } }

    /**
     * A pretend media upload: nothing leaves the phone, the progress ticks along so the composer shows it, and the
     * URL is a placeholder the demo submit never fetches.
     */
    suspend fun upload(filename: String, onProgress: (Float) -> Unit): UploadedMedia {
        for (step in 1..10) {
            kotlinx.coroutines.delay(120)
            onProgress(step / 10f)
        }
        val id = "demo-asset-${++counter}"
        return UploadedMedia("https://reddit-uploaded-media.s3-accelerate.amazonaws.com/$id/$filename", id)
    }

    private fun comment(thingId: String, text: String, isEdit: Boolean): JsonElement {
        val id = if (isEdit) thingId.removePrefix("t1_") else "demo${++counter}"
        return buildJsonObject {
            putJsonObject("json") {
                putJsonArray("errors") {}
                putJsonObject("data") {
                    put("things", buildJsonArray {
                        add(buildJsonObject {
                            put("kind", "t1")
                            putJsonObject("data") {
                                put("id", id)
                                put("name", "t1_$id")
                                put("parent_id", if (isEdit) "" else thingId)
                                put("author", "demo_user")
                                put("body", text)
                                put("body_html", "<div class=\"md\">${toHtml(text)}</div>")
                                put("score", 1)
                                put("likes", true)
                                put("created_utc", System.currentTimeMillis() / 1000)
                                put("edited", isEdit)
                            }
                        })
                    })
                }
            }
        }
    }

    private fun toHtml(markdown: String) = markdown.split(Regex("\n{2,}")).joinToString("") { para ->
        "<p>" + para.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\n", "<br>") + "</p>"
    }
}
