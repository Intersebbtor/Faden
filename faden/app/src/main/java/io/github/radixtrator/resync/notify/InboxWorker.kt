package io.github.radixtrator.resync.notify

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.RemoteInput
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import io.github.radixtrator.resync.R
import io.github.radixtrator.resync.FadenApp
import io.github.radixtrator.resync.data.AsAccount
import io.github.radixtrator.resync.data.InboxBox
import io.github.radixtrator.resync.data.InboxItem
import io.github.radixtrator.resync.data.MessageCheck
import io.github.radixtrator.resync.data.plainText
import io.github.radixtrator.resync.i18n.t
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.coroutines.cancellation.CancellationException

/**
 * Sync's "Periodically check for new messages": fetches every saved account's unread inbox (each with its own token,
 * see [AsAccount], so the active session is left alone) and notifies about each item not announced before, with Sync's
 * Mark read and Reply actions. Each notification carries its account: its buttons act as that account, and tapping it
 * switches the app to that account. Removing an account clears its notifications ([clearAccounts]).
 */
class InboxWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val container = (applicationContext as FadenApp).container
        val accounts = container.accounts.value
        if (accounts.isEmpty() || !Notifications.canNotify(applicationContext)) return Result.success()
        val named = accounts.size > 1
        for (account in accounts) {
            // One account failing (a revoked login, say) doesn't stop the others' checks.
            val unread = try {
                withContext(AsAccount(account)) { container.api.inbox(InboxBox.UNREAD, after = null).items }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Couldn't check u/$account's inbox", e)
                continue
            }
            // Removed while its check ran.
            if (account !in container.accounts.value) continue
            val fresh = container.notifiedMessages.unseen(unread)
            if (fresh.isEmpty()) continue
            fresh.sortedBy { it.createdUtc }.takeLast(MAX_PER_CHECK).forEach { notify(applicationContext, it, account, named) }
            container.notifiedMessages.remember(fresh.map { it.fullname })
            if (account == container.username.value) container.refreshInboxCount(force = true)
        }
        return Result.success()
    }

    companion object {
        private const val TAG = "FadenInbox"
        private const val WORK = "inbox-check"
        private const val CHANNEL = "messages"
        private const val MAX_PER_CHECK = 5
        private const val ACTION_MARK_READ = "io.github.radixtrator.resync.MARK_READ"
        private const val ACTION_REPLY = "io.github.radixtrator.resync.REPLY"
        private const val EXTRA_FULLNAME = "io.github.radixtrator.resync.FULLNAME"
        private const val EXTRA_NOTIFICATION = "io.github.radixtrator.resync.NOTIFICATION"
        private const val EXTRA_ACCOUNT = "io.github.radixtrator.resync.ACCOUNT"
        private const val KEY_REPLY = "reply"

        /** Follows the setting: a repeating check, one check now ("On launch"), or none. */
        fun schedule(context: Context, check: MessageCheck) {
            val work = WorkManager.getInstance(context)
            val minutes = check.minutes
            if (minutes == null) {
                work.cancelUniqueWork(WORK)
                if (check == MessageCheck.ON_LAUNCH) checkNow(context)
                return
            }
            val request = PeriodicWorkRequestBuilder<InboxWorker>(minutes, TimeUnit.MINUTES).setConstraints(online()).build()
            work.enqueueUniquePeriodicWork(WORK, ExistingPeriodicWorkPolicy.UPDATE, request)
        }

        fun checkNow(context: Context) {
            WorkManager.getInstance(context).enqueue(OneTimeWorkRequestBuilder<InboxWorker>().setConstraints(online()).build())
        }

        private fun online() = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()

        /**
         * Removes posted message notifications of accounts no longer in [saved] (all of them when none are), after a log
         * out or removal. Notifications from before accounts were recorded count as removed ones.
         */
        fun clearAccounts(context: Context, saved: List<String>) {
            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            runCatching { manager.activeNotifications }.getOrNull().orEmpty()
                .filter { it.notification.channelId == CHANNEL && it.notification.extras.getString(EXTRA_ACCOUNT) !in saved }
                .forEach { manager.cancel(it.tag, it.id) }
        }

        /**
         * "u/author" over the message; tapping opens the reply in its thread, or the inbox for a message. With several
         * accounts saved, [named] adds which one it was sent to.
         */
        private fun notify(context: Context, item: InboxItem, account: String, named: Boolean) {
            Notifications.channel(context, CHANNEL, t("Messages"), t("New messages and replies in your inbox"))
            val id = item.fullname.hashCode()
            val body = plainText(item.bodyHtml, item.body).trim()
            val open = if (item.isComment && item.postId != null) {
                Notifications.openPost(context, id, item.postId, item.commentId, account)
            } else {
                Notifications.openInbox(context, id, account)
            }
            val reply = NotificationCompat.Action.Builder(0, t("Reply"), action(context, ACTION_REPLY, item, id, account, mutable = true))
                .addRemoteInput(RemoteInput.Builder(KEY_REPLY).setLabel(t("Reply to u/{0}", item.author)).build())
                .build()
            val notification = NotificationCompat.Builder(context, CHANNEL)
                .setSmallIcon(R.drawable.ic_notification_message)
                .setContentTitle("u/${item.author}")
                .setContentText(body)
                .setSubText((if (item.isComment) item.postTitle ?: item.subject else item.subject).let { if (named) "u/$account · $it" else it })
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setWhen(item.createdUtc * 1000)
                .setShowWhen(true)
                .setContentIntent(open)
                .setAutoCancel(true)
                .setGroup("$CHANNEL:$account")
                .addExtras(Bundle().apply { putString(EXTRA_ACCOUNT, account) })
                .addAction(0, t("Mark read"), action(context, ACTION_MARK_READ, item, id, account, mutable = false))
                .addAction(reply)
                .build()
            try {
                NotificationManagerCompat.from(context).notify(id, notification)
            } catch (e: SecurityException) {
                Log.w(TAG, "Notification permission was revoked", e)
            }
        }

        /** Reply needs a mutable intent so the system can add the typed text. */
        private fun action(context: Context, action: String, item: InboxItem, id: Int, account: String, mutable: Boolean): PendingIntent =
            PendingIntent.getBroadcast(
                context,
                id + action.hashCode(),
                Intent(context, InboxActionReceiver::class.java)
                    .setAction(action)
                    .putExtra(EXTRA_FULLNAME, item.fullname)
                    .putExtra(EXTRA_NOTIFICATION, id)
                    .putExtra(EXTRA_ACCOUNT, account),
                (if (mutable) PendingIntent.FLAG_MUTABLE else PendingIntent.FLAG_IMMUTABLE) or PendingIntent.FLAG_UPDATE_CURRENT,
            )
    }

    /** The notification's Mark read and Reply buttons (Sync's MessageReplyReceiver and friends). */
    class InboxActionReceiver : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val fullname = intent.getStringExtra(EXTRA_FULLNAME) ?: return
            val notificationId = intent.getIntExtra(EXTRA_NOTIFICATION, 0)
            val text = RemoteInput.getResultsFromIntent(intent)?.getCharSequence(KEY_REPLY)?.toString()?.trim()
            val container = (context.applicationContext as FadenApp).container
            // Acts as the account the message was sent to, whichever one the app is on (older notifications: the active one).
            val account = intent.getStringExtra(EXTRA_ACCOUNT) ?: container.username.value
            val pending = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                val result = runCatching {
                    withContext(if (account != null) AsAccount(account) else EmptyCoroutineContext) {
                        when (intent.action) {
                            ACTION_MARK_READ -> container.api.markRead(listOf(fullname))
                            ACTION_REPLY -> if (!text.isNullOrEmpty()) {
                                container.api.reply(fullname, text)
                                container.api.markRead(listOf(fullname))
                            }
                        }
                    }
                    container.refreshInboxCount(force = true)
                }
                withContext(Dispatchers.Main) {
                    // Dismissing also ends the reply field's spinner.
                    NotificationManagerCompat.from(context).cancel(notificationId)
                    val done = if (intent.action == ACTION_REPLY) t("Reply sent") else t("Marked read")
                    Toast.makeText(context, result.fold({ done }, { t("Couldn't reach Reddit: {0}", it.message) }), Toast.LENGTH_SHORT).show()
                }
                pending.finish()
            }
        }
    }
}
