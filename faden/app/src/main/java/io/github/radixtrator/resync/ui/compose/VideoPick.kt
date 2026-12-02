package io.github.radixtrator.resync.ui.compose

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import io.github.radixtrator.resync.data.VideoLimits
import io.github.radixtrator.resync.data.VideoUpload
import io.github.radixtrator.resync.data.formatDuration
import io.github.radixtrator.resync.i18n.t
import io.github.radixtrator.resync.ui.common.Symbols
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody
import okio.BufferedSink
import okio.source
import java.io.ByteArrayOutputStream

/** A picked video as the composer shows and checks it: its length, size, type and a frame for the poster. */
class PickedVideo(val durationMs: Long?, val bytes: Long?, val mime: String, val frame: Bitmap?) {
    /** Why it can't be posted, or null. */
    val problem: String? get() = if (frame == null && durationMs == null) t("Couldn't read that video") else VideoLimits.problem(durationMs, bytes)
}

/** Reads [uri]'s length, size and a frame a second in (or halfway through a shorter clip). */
suspend fun probeVideo(context: Context, uri: Uri): PickedVideo = withContext(Dispatchers.IO) {
    val resolver = context.contentResolver
    val mime = resolver.getType(uri)?.takeIf { it.startsWith("video/") } ?: "video/mp4"
    val bytes = runCatching {
        resolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { c ->
            if (c.moveToFirst() && !c.isNull(0)) c.getLong(0) else null
        }
    }.getOrNull()
    val retriever = MediaMetadataRetriever()
    try {
        retriever.setDataSource(context, uri)
        val duration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()
        val at = minOf(1_000L, (duration ?: 0L) / 2) * 1000
        val frame = retriever.getFrameAtTime(at, MediaMetadataRetriever.OPTION_CLOSEST_SYNC) ?: retriever.frameAtTime
        PickedVideo(duration, bytes, mime, frame)
    } catch (e: RuntimeException) {
        PickedVideo(null, bytes, mime, null)
    } finally {
        runCatching { retriever.release() }
    }
}

/** [frame] as a JPEG no wider or taller than 1280 px, for the post's poster image. */
fun posterJpeg(frame: Bitmap): ByteArray {
    val scale = minOf(1f, 1280f / maxOf(frame.width, frame.height))
    val sized = if (scale < 1f) Bitmap.createScaledBitmap(frame, (frame.width * scale).toInt(), (frame.height * scale).toInt(), true) else frame
    return ByteArrayOutputStream().use { out ->
        sized.compress(Bitmap.CompressFormat.JPEG, 85, out)
        out.toByteArray()
    }
}

/** [uri] as an upload that streams the file rather than holding it in memory; [bytes] lets it report progress. */
fun videoUpload(context: Context, uri: Uri, mime: String, bytes: Long?): VideoUpload {
    val resolver = context.contentResolver
    val ext = mime.substringAfter('/').substringBefore(';').let { if (it == "quicktime") "mov" else it }
    val body = object : RequestBody() {
        override fun contentType() = mime.toMediaType()
        override fun contentLength() = bytes ?: -1L
        override fun writeTo(sink: BufferedSink) {
            val input = resolver.openInputStream(uri) ?: throw java.io.IOException(t("Couldn't read that video"))
            input.source().use { sink.writeAll(it) }
        }
    }
    return VideoUpload("video.$ext", mime, body)
}

/** The picked video's frame with its length over it and a remove button, or a button to choose one. */
@Composable
fun VideoPick(video: PickedVideo?, picked: Boolean, onChoose: () -> Unit, onRemove: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (picked) {
            Box(Modifier.size(200.dp).clip(MaterialTheme.shapes.medium).background(Color.Black)) {
                video?.frame?.let {
                    Image(it.asImageBitmap(), contentDescription = t("Video"), contentScale = ContentScale.Crop, modifier = Modifier.size(200.dp))
                }
                Icon(Symbols.PlayArrowFilled, null, tint = Color.White, modifier = Modifier.align(Alignment.Center).size(48.dp))
                video?.durationMs?.let {
                    Text(
                        formatDuration(it),
                        color = Color.White,
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(8.dp)
                            .background(Color.Black.copy(alpha = 0.6f), MaterialTheme.shapes.small)
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
                FilledTonalIconButton(onClick = onRemove, modifier = Modifier.align(Alignment.TopEnd).padding(4.dp).size(32.dp)) {
                    Icon(Symbols.Close, t("Remove video"), modifier = Modifier.size(18.dp))
                }
            }
            video?.problem?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
        }
        TextButton(onClick = onChoose) { Text(if (picked) t("Choose another video") else t("Choose a video")) }
        Text(t("Up to 15 minutes and 1 GB"), style = MaterialTheme.typography.bodySmall)
    }
}
