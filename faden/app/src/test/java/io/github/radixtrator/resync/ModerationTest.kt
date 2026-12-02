package io.github.radixtrator.resync

import io.github.radixtrator.resync.data.Comment
import io.github.radixtrator.resync.data.ModAction
import io.github.radixtrator.resync.data.moderates
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ModerationTest {
    private val comment = Comment(
        id = "c1", depth = 0, parentId = "t3_p", fullname = "t1_c1", author = "me", body = "hi", bodyHtml = "",
        score = 1, scoreHidden = false, createdUtc = 0, edited = false, isSubmitter = false, distinguished = null,
        stickied = false, likes = null, flair = null,
    )

    @Test
    fun moderatedListIgnoresCase() {
        assertTrue(moderates(listOf("AskReddit", "faden"), "askreddit"))
        assertFalse(moderates(listOf("faden"), "pics"))
    }

    @Test
    fun distinguishAndStickyShowOnTheComment() {
        val stuck = ModAction.Distinguish(on = true, sticky = true).apply(comment)
        assertEquals("moderator", stuck.distinguished)
        assertTrue(stuck.stickied)
        // Taking the mark off unpins it too, as Reddit does.
        val plain = ModAction.Distinguish(on = false).apply(stuck)
        assertEquals(null, plain.distinguished)
        assertFalse(plain.stickied)
    }

    @Test
    fun lockAndIgnoreReportsToggle() {
        assertTrue(ModAction.Lock(true).apply(comment).locked)
        assertTrue(ModAction.IgnoreReports(true).apply(comment).ignoreReports)
        // Approve changes nothing shown.
        assertEquals(comment, ModAction.Approve.apply(comment))
    }
}
