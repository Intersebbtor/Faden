package io.github.radixtrator.resync.data

import io.github.radixtrator.resync.i18n.t

/**
 * A moderator action on a post or comment: what to ask Reddit ([run]), how the item looks once Reddit has accepted it
 * ([apply]) and what to tell the moderator ([done]).
 */
sealed interface ModAction {
    suspend fun run(api: RedditApi, fullname: String)
    fun apply(post: Post): Post = post
    fun apply(comment: Comment): Comment = comment
    val done: String

    data object Approve : ModAction {
        override suspend fun run(api: RedditApi, fullname: String) = api.approve(fullname)
        override val done get() = t("Approved")
    }

    data class Remove(val spam: Boolean) : ModAction {
        override suspend fun run(api: RedditApi, fullname: String) = api.remove(fullname, spam)
        override val done get() = if (spam) t("Removed as spam") else t("Removed")
    }

    data class Lock(val on: Boolean) : ModAction {
        override suspend fun run(api: RedditApi, fullname: String) = api.setLocked(fullname, on)
        override fun apply(post: Post) = post.copy(locked = on)
        override fun apply(comment: Comment) = comment.copy(locked = on)
        override val done get() = if (on) t("Locked") else t("Unlocked")
    }

    data class Nsfw(val on: Boolean) : ModAction {
        override suspend fun run(api: RedditApi, fullname: String) = api.setNsfw(fullname, on)
        override fun apply(post: Post) = post.copy(over18 = on)
        override val done get() = if (on) t("Marked NSFW") else t("Unmarked NSFW")
    }

    data class Spoiler(val on: Boolean) : ModAction {
        override suspend fun run(api: RedditApi, fullname: String) = api.setSpoiler(fullname, on)
        override fun apply(post: Post) = post.copy(spoiler = on)
        override val done get() = if (on) t("Marked as spoiler") else t("Unmarked spoiler")
    }

    data class IgnoreReports(val on: Boolean) : ModAction {
        override suspend fun run(api: RedditApi, fullname: String) = api.setIgnoreReports(fullname, on)
        override fun apply(post: Post) = post.copy(ignoreReports = on)
        override fun apply(comment: Comment) = comment.copy(ignoreReports = on)
        override val done get() = if (on) t("Ignoring reports") else t("Reports back on")
    }

    /** [slot] 1 or 2 pins the post there; null unpins it. */
    data class StickyPost(val slot: Int?) : ModAction {
        override suspend fun run(api: RedditApi, fullname: String) = api.setPostSticky(fullname, slot)
        override fun apply(post: Post) = post.copy(stickied = slot != null)
        override val done get() = if (slot != null) t("Stickied") else t("Unstickied")
    }

    /** [sticky] also pins a top-level comment; taking the mark off unpins it too, as on Reddit. */
    data class Distinguish(val on: Boolean, val sticky: Boolean = false) : ModAction {
        override suspend fun run(api: RedditApi, fullname: String) = api.distinguish(fullname, on, sticky)
        override fun apply(post: Post) = post.copy(distinguished = if (on) "moderator" else null)
        override fun apply(comment: Comment) = comment.copy(distinguished = if (on) "moderator" else null, stickied = on && sticky)
        override val done get() = when {
            on && sticky -> t("Stickied")
            on -> t("Distinguished")
            else -> t("Undistinguished")
        }
    }
}

/** Ban lengths offered when banning; null = permanent. */
val BAN_DAYS: List<Int?> = listOf(1, 3, 7, 30, null)

/** Whether [moderated] (from [io.github.radixtrator.resync.AppContainer.moderated]) includes [subreddit]. */
fun moderates(moderated: List<String>, subreddit: String): Boolean = moderated.any { it.equals(subreddit, ignoreCase = true) }
