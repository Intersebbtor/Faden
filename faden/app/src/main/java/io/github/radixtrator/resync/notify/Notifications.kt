package io.github.radixtrator.resync.notify

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Base64
import androidx.core.content.edit
import java.security.MessageDigest
import java.security.SecureRandom
import androidx.core.content.ContextCompat
import androidx.navigation3.runtime.NavKey
import io.github.radixtrator.resync.MainActivity
import io.github.radixtrator.resync.ui.navigation.InboxRoute
import io.github.radixtrator.resync.ui.navigation.PostRoute

/** What the background checks (watched communities, the inbox) share: permission, channels, and tap targets. */
object Notifications {
    private const val EXTRA_POST = "io.github.radixtrator.resync.POST"
    private const val EXTRA_COMMENT = "io.github.radixtrator.resync.COMMENT"
    private const val EXTRA_INBOX = "io.github.radixtrator.resync.INBOX"
    private const val EXTRA_ACCOUNT = "io.github.radixtrator.resync.TAP_ACCOUNT"
    private const val EXTRA_KEY = "io.github.radixtrator.resync.TAP_KEY"
    private const val PREF_KEY = "notify.tap_key"

    fun canNotify(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    fun channel(context: Context, id: String, name: String, description: String) {
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(id, name, NotificationManager.IMPORTANCE_DEFAULT).apply { this.description = description },
        )
    }

    /** Opens a post, or with [commentId] that comment in its thread; with [account], as that account (see [accountFrom]). */
    fun openPost(context: Context, requestCode: Int, postId: String, commentId: String? = null, account: String? = null): PendingIntent =
        open(context, requestCode, account) { putExtra(EXTRA_POST, postId).putExtra(EXTRA_COMMENT, commentId) }

    fun openInbox(context: Context, requestCode: Int, account: String? = null): PendingIntent =
        open(context, requestCode, account) { putExtra(EXTRA_INBOX, true) }

    /**
     * The account a tapped notification belongs to, which MainActivity switches to before opening it. Only honored with
     * this install's private key, since MainActivity is exported and another app could otherwise switch your account.
     */
    fun accountFrom(context: Context, intent: Intent): String? {
        val account = intent.getStringExtra(EXTRA_ACCOUNT) ?: return null
        val key = intent.getStringExtra(EXTRA_KEY) ?: return null
        return account.takeIf { MessageDigest.isEqual(key.toByteArray(), tapKey(context).toByteArray()) }
    }

    /** A random secret kept in the app's private prefs, made on first use. */
    private fun tapKey(context: Context): String {
        val prefs = context.getSharedPreferences("resync", Context.MODE_PRIVATE)
        prefs.getString(PREF_KEY, null)?.let { return it }
        val bytes = ByteArray(24).also { SecureRandom().nextBytes(it) }
        val key = Base64.encodeToString(bytes, Base64.NO_WRAP or Base64.URL_SAFE)
        prefs.edit { putString(PREF_KEY, key) }
        return key
    }

    /** The page a tapped notification asks MainActivity for, if any. */
    fun routeFrom(intent: Intent): NavKey? {
        intent.getStringExtra(EXTRA_POST)?.let { post ->
            val comment = intent.getStringExtra(EXTRA_COMMENT)
            return PostRoute(post, comment, context = if (comment != null) 3 else 0)
        }
        return if (intent.getBooleanExtra(EXTRA_INBOX, false)) InboxRoute(home = true) else null
    }

    private fun open(context: Context, requestCode: Int, account: String?, extras: Intent.() -> Intent): PendingIntent = PendingIntent.getActivity(
        context,
        requestCode,
        Intent(context, MainActivity::class.java).extras()
            .apply { if (account != null) putExtra(EXTRA_ACCOUNT, account).putExtra(EXTRA_KEY, tapKey(context)) }
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )
}
