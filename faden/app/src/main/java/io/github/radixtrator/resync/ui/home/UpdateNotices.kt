package io.github.radixtrator.resync.ui.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import io.github.radixtrator.resync.AppContainer
import io.github.radixtrator.resync.BuildConfig
import io.github.radixtrator.resync.data.DONATE_URL
import io.github.radixtrator.resync.data.LatestRelease
import io.github.radixtrator.resync.data.VersionNotes
import io.github.radixtrator.resync.data.WhatsNew
import io.github.radixtrator.resync.ui.navigation.LocalNavigator
import io.github.radixtrator.resync.i18n.t

/**
 * The notices at launch. After an update, "Faden was updated" lists what changed since the version you
 * had (from whats-new.md). Otherwise, now and then, GitHub is asked whether a newer release is out; if so its
 * list (the same bullets, copied into the release by the release workflow) is shown with a link to the release.
 * When [donationDue] (every tenth launch, see DonationPrompt), "Support Faden" asks once those checks are done, and
 * only if neither of them is showing; otherwise it waits for a later launch.
 */
@Composable
fun UpdateNotices(container: AppContainer, donationDue: Boolean = false) {
    val settings by container.settings.settings.collectAsStateWithLifecycle()
    val current = BuildConfig.VERSION_NAME
    var updated by remember { mutableStateOf<List<VersionNotes>>(emptyList()) }
    var newer by remember { mutableStateOf<LatestRelease?>(null) }
    var checked by remember { mutableStateOf(false) }
    // Saveable, so turning the phone with the ask up keeps it up rather than dropping it uncounted.
    var askDonation by rememberSaveable { mutableStateOf(donationDue) }

    LaunchedEffect(Unit) {
        val updates = container.appUpdates
        val lastSeen = updates.lastSeenVersion
        // Before setup there's no app to be updated yet: just note the version, so the next update knows it.
        if (!container.isConfigured) {
            updates.lastSeenVersion = current
            checked = true
            return@LaunchedEffect
        }
        if (lastSeen == null || WhatsNew.compare(lastSeen, current) != 0) {
            // With no record, an app that's been updated in place came from a version older than these notes
            // (it gets this version's); one installed fresh has nothing new to tell.
            val fresh = lastSeen == null && !container.hadEarlierVersion
            updated = if (fresh) emptyList() else WhatsNew.since(container.whatsNew, lastSeen, current)
            if (updated.isEmpty()) updates.lastSeenVersion = current
        }
        if (updated.isEmpty() && settings.checkForUpdates) newer = updates.newerRelease(current)
        checked = true
    }

    if (updated.isNotEmpty()) {
        WhatsNewDialog(t("Faden was updated"), updated, onDismiss = {
            container.appUpdates.lastSeenVersion = current
            updated = emptyList()
        })
    }
    newer?.let { release ->
        val nav = LocalNavigator.current
        UpdateDialog(
            release = release,
            onView = {
                nav.openExternal(release.url)
                newer = null
            },
            onLater = {
                container.appUpdates.dismissedVersion = release.version
                newer = null
            },
        )
    }
    if (askDonation && checked && updated.isEmpty() && newer == null) {
        val nav = LocalNavigator.current
        DonationDialog(
            onDonate = {
                // Someone who just chipped in isn't asked again.
                container.donation.shown(never = true)
                askDonation = false
                nav.openExternal(DONATE_URL)
            },
            onClose = { never ->
                container.donation.shown(never)
                askDonation = false
            },
        )
    }
}

/** The every-tenth-launch ask, with "Don't show this again" to stop it for good. */
@Composable
private fun DonationDialog(onDonate: () -> Unit, onClose: (never: Boolean) -> Unit) {
    var never by rememberSaveable { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = { onClose(never) },
        title = { Text(t("Enjoying Faden?")) },
        text = {
            Column {
                Text(t("Faden is free, with no ads or tracking, and it stays that way. If it's useful to you, a tip on Ko-fi helps keep it going."))
                Row(
                    Modifier.padding(top = 12.dp).clickable { never = !never },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(checked = never, onCheckedChange = { never = it })
                    Text(t("Don't show this again"))
                }
            }
        },
        confirmButton = { TextButton(onClick = onDonate) { Text(t("Donate")) } },
        dismissButton = { TextButton(onClick = { onClose(never) }) { Text(t("Not now")) } },
    )
}

/** [notes]' versions, newest first, each with its bullets; "View release" opens the newest one's GitHub release. */
@Composable
fun WhatsNewDialog(title: String, notes: List<VersionNotes>, onDismiss: () -> Unit) {
    val nav = LocalNavigator.current
    val newest = notes.firstOrNull()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                if (notes.isEmpty()) Text(t("Nothing listed for this version."))
                notes.forEachIndexed { i, version ->
                    // One version needs no heading; several get one each.
                    if (notes.size > 1) {
                        Text(
                            t("Version {0}", version.version),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = if (i == 0) 0.dp else 12.dp, bottom = 4.dp),
                        )
                    }
                    Bullets(version.items)
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(t("OK")) } },
        dismissButton = newest?.let {
            {
                TextButton(onClick = {
                    nav.openExternal(WhatsNew.releaseUrl(it.version))
                    onDismiss()
                }) { Text(t("View release")) }
            }
        },
    )
}

@Composable
private fun UpdateDialog(release: LatestRelease, onView: () -> Unit, onLater: () -> Unit) {
    AlertDialog(
        onDismissRequest = onLater,
        title = { Text(t("Faden {0} is out", release.version)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                if (release.items.isEmpty()) {
                    Text(t("A new version is available on GitHub."))
                } else {
                    Text(t("What's new:"), Modifier.padding(bottom = 4.dp))
                    Bullets(release.items)
                }
            }
        },
        confirmButton = { TextButton(onClick = onView) { Text(t("View release")) } },
        dismissButton = { TextButton(onClick = onLater) { Text(t("Later")) } },
    )
}

@Composable
private fun Bullets(items: List<String>) {
    items.forEach { item ->
        Row(Modifier.padding(vertical = 2.dp)) {
            Text("•", Modifier.padding(end = 8.dp))
            Text(item)
        }
    }
}
