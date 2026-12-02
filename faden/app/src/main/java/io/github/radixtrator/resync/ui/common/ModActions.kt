@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package io.github.radixtrator.resync.ui.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.radixtrator.resync.data.BAN_DAYS
import io.github.radixtrator.resync.data.Comment
import io.github.radixtrator.resync.data.ModAction
import io.github.radixtrator.resync.data.Post
import io.github.radixtrator.resync.data.moderates
import io.github.radixtrator.resync.i18n.t
import io.github.radixtrator.resync.ui.navigation.LocalAccount
import io.github.radixtrator.resync.ui.navigation.LocalContainer

/**
 * Whether the signed-in account moderates [subreddit]. Reads the per-account list Explore's Moderated section shows,
 * loading it once if nothing has yet (opening a post from a notification, say); no request per screen after that.
 */
@Composable
fun rememberModerates(subreddit: String): Boolean {
    val container = LocalContainer.current
    val account = LocalAccount.current ?: return false
    val moderated by container.moderated.collectAsStateWithLifecycle()
    LaunchedEffect(account) { container.refreshSubscriptions() }
    return remember(moderated, subreddit) { moderates(moderated, subreddit) }
}

/** Post options › Moderate: a moderator's actions on [post], each run in the background once picked. */
@Composable
fun PostModSheet(post: Post, onDismiss: () -> Unit) {
    val container = LocalContainer.current
    val isOwn = LocalAccount.current?.equals(post.author, ignoreCase = true) == true
    fun act(action: ModAction) {
        onDismiss()
        container.moderate(post.fullname, action)
    }
    ModSheet(post.subreddit, post.author, onDismiss) {
        OptionRow(t("Approve"), Symbols.Check, onClick = { act(ModAction.Approve) })
        OptionRow(t("Remove"), AppIcons.RemoveCircle, onClick = { act(ModAction.Remove(spam = false)) })
        OptionRow(t("Remove as spam"), AppIcons.Report, onClick = { act(ModAction.Remove(spam = true)) })
        HorizontalDivider()
        OptionRow(if (post.locked) t("Unlock") else t("Lock"), Symbols.LockFilled, onClick = { act(ModAction.Lock(!post.locked)) })
        if (post.stickied) {
            OptionRow(t("Unsticky"), AppIcons.Pin, onClick = { act(ModAction.StickyPost(null)) })
        } else {
            OptionRow(t("Sticky (slot 1)"), AppIcons.Pin, onClick = { act(ModAction.StickyPost(1)) })
            OptionRow(t("Sticky (slot 2)"), AppIcons.Pin, onClick = { act(ModAction.StickyPost(2)) })
        }
        // Reddit only lets you distinguish what you wrote yourself.
        if (isOwn) {
            val on = post.distinguished == "moderator"
            OptionRow(if (on) t("Undistinguish") else t("Distinguish as mod"), AppIcons.Shield, onClick = { act(ModAction.Distinguish(!on)) })
        }
        OptionRow(if (post.over18) t("Unmark NSFW") else t("Mark NSFW"), AppIcons.Flame, onClick = { act(ModAction.Nsfw(!post.over18)) })
        OptionRow(if (post.spoiler) t("Unmark spoiler") else t("Mark as spoiler"), Symbols.Info, onClick = { act(ModAction.Spoiler(!post.spoiler)) })
        OptionRow(
            if (post.ignoreReports) t("Unignore reports") else t("Ignore reports"),
            Symbols.DoNotDisturbOn,
            onClick = { act(ModAction.IgnoreReports(!post.ignoreReports)) },
        )
    }
}

/** Comment options › Moderate: a moderator's actions on [comment] in [post]'s community. */
@Composable
fun CommentModSheet(comment: Comment, post: Post, onDismiss: () -> Unit) {
    val container = LocalContainer.current
    val isOwn = LocalAccount.current?.equals(comment.author, ignoreCase = true) == true
    fun act(action: ModAction) {
        onDismiss()
        container.moderate(comment.fullname, action)
    }
    ModSheet(post.subreddit, comment.author, onDismiss) {
        OptionRow(t("Approve"), Symbols.Check, onClick = { act(ModAction.Approve) })
        OptionRow(t("Remove"), AppIcons.RemoveCircle, onClick = { act(ModAction.Remove(spam = false)) })
        OptionRow(t("Remove as spam"), AppIcons.Report, onClick = { act(ModAction.Remove(spam = true)) })
        HorizontalDivider()
        OptionRow(if (comment.locked) t("Unlock") else t("Lock"), Symbols.LockFilled, onClick = { act(ModAction.Lock(!comment.locked)) })
        if (isOwn) {
            val on = comment.distinguished == "moderator"
            OptionRow(if (on) t("Undistinguish") else t("Distinguish as mod"), AppIcons.Shield, onClick = { act(ModAction.Distinguish(!on)) })
            // Only top-level comments can be stickied, and stickying distinguishes them too.
            if (comment.depth == 0) {
                if (comment.stickied) {
                    OptionRow(t("Unsticky"), AppIcons.Pin, onClick = { act(ModAction.Distinguish(on = true, sticky = false)) })
                } else {
                    OptionRow(t("Sticky"), AppIcons.Pin, onClick = { act(ModAction.Distinguish(on = true, sticky = true)) })
                }
            }
        }
        OptionRow(
            if (comment.ignoreReports) t("Unignore reports") else t("Ignore reports"),
            Symbols.DoNotDisturbOn,
            onClick = { act(ModAction.IgnoreReports(!comment.ignoreReports)) },
        )
    }
}

/** The frame both Moderate sheets share: [items], then Ban and Mute for [author] unless it's gone or yourself. */
@Composable
private fun ModSheet(subreddit: String, author: String, onDismiss: () -> Unit, items: @Composable () -> Unit) {
    val container = LocalContainer.current
    val isOwn = LocalAccount.current?.equals(author, ignoreCase = true) == true
    val canAct = !isOwn && author != "[deleted]"
    var banning by remember { mutableStateOf(false) }
    var confirmMute by remember { mutableStateOf(false) }
    if (banning) {
        BanSheet(subreddit, author, onDismiss)
        return
    }
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surfaceContainerLow, dragHandle = { SheetHandle() }) {
        Column(Modifier.navigationBarsPadding().padding(bottom = 8.dp).verticalScroll(rememberScrollState())) {
            SheetTitle(t("Moderate r/{0}", subreddit), topPadding = 0.dp)
            items()
            if (canAct) {
                HorizontalDivider()
                OptionRow(t("Ban u/{0}...", author), AppIcons.Block, onClick = { banning = true })
                OptionRow(t("Mute u/{0}", author), AppIcons.VolumeOff, onClick = { confirmMute = true })
            }
        }
    }
    if (confirmMute) {
        AlertDialog(
            onDismissRequest = { confirmMute = false },
            title = { Text(t("Mute u/{0}?", author)) },
            text = { Text(t("They won't be able to message r/{0}'s moderators for a while.", subreddit)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmMute = false
                    onDismiss()
                    container.mute(subreddit, author)
                }) { Text(t("Mute")) }
            },
            dismissButton = { TextButton(onClick = { confirmMute = false }) { Text(t("Cancel")) } },
        )
    }
}

private fun banLength(days: Int?): String = when (days) {
    null -> t("Permanent")
    1 -> t("1 day")
    else -> t("{0} days", days)
}

/** Ban [user] from [subreddit]: how long, the reason (for the mods' list) and an optional message to them. */
@Composable
fun BanSheet(subreddit: String, user: String, onDismiss: () -> Unit) {
    val container = LocalContainer.current
    var days by rememberSaveable { mutableStateOf<Int?>(7) }
    var reason by rememberSaveable { mutableStateOf("") }
    var message by rememberSaveable { mutableStateOf("") }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        dragHandle = { SheetHandle() },
    ) {
        Column(Modifier.navigationBarsPadding().imePadding().verticalScroll(rememberScrollState())) {
          SheetTitle(t("Ban u/{0} from r/{1}", user, subreddit), topPadding = 0.dp)
          Column(Modifier.padding(horizontal = 16.dp).padding(top = 8.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(t("Length"), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BAN_DAYS.forEach { choice ->
                    FilterChip(selected = days == choice, onClick = { days = choice }, label = { Text(banLength(choice)) })
                }
            }
            OutlinedTextField(
                reason,
                { reason = it.take(100) },
                label = { Text(t("Reason (seen by mods)")) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                message,
                { message = it.take(1000) },
                label = { Text(t("Message to u/{0} (optional)", user)) },
                minLines = 3,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onDismiss) { Text(t("Cancel")) }
                Button(onClick = {
                    onDismiss()
                    container.ban(subreddit, user, days, reason.trim(), message.trim(), note = reason.trim())
                }) { Text(t("Ban")) }
            }
          }
        }
    }
}
