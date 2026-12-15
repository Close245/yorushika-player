package com.yorushika.player

import android.app.Activity
import android.content.ComponentName
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.result.ActivityResult
import androidx.core.content.ContextCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.getcapacitor.JSArray
import com.getcapacitor.JSObject
import com.getcapacitor.Plugin
import com.getcapacitor.PluginCall
import com.getcapacitor.PluginMethod
import com.getcapacitor.annotation.ActivityCallback
import com.getcapacitor.annotation.CapacitorPlugin
import com.google.common.util.concurrent.ListenableFuture

/**
 * Capacitor native bridge plugin for Yorushika Player Phase 1:
 * - SAF document picker with persistable read URI permissions
 * - AndroidX Media3 background playback controller
 * - System status bar tint synchronization
 */
@CapacitorPlugin(name = "YorushikaAudio")
class YorushikaAudioPlugin : Plugin() {
    private var controllerFuture: ListenableFuture<MediaController>? = null

    private fun ensureController(onReady: (MediaController) -> Unit, onError: (Throwable) -> Unit) {
        val existing = controllerFuture
        if (existing != null && existing.isDone) {
            try {
                onReady(existing.get())
                return
            } catch (_: Throwable) {
                controllerFuture = null
            }
        }
        val token = SessionToken(context, ComponentName(context, YorushikaPlaybackService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        controllerFuture = future
        future.addListener({
            try {
                onReady(future.get())
            } catch (error: Throwable) {
                onError(error)
            }
        }, ContextCompat.getMainExecutor(context))
    }

    @PluginMethod
    fun pickMedia(call: PluginCall) {
        val kind = call.getString("kind", "audio")
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = if (kind == "mv") "video/*" else "audio/*"
            putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
        }
        startActivityForResult(call, intent, "handlePickMediaResult")
    }

    @ActivityCallback
    private fun handlePickMediaResult(call: PluginCall, result: ActivityResult) {
        val files = JSArray()
        if (result.resultCode == Activity.RESULT_OK) {
            val data = result.data
            val uris = mutableListOf<Uri>()
            val clip = data?.clipData
            if (clip != null) {
                for (i in 0 until clip.itemCount) {
                    clip.getItemAt(i).uri?.let { uris.add(it) }
                }
            } else {
                data?.data?.let { uris.add(it) }
            }
            for (uri in uris) {
                try {
                    context.contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION,
                    )
                } catch (_: SecurityException) {
                    // Some providers do not support persistable permissions; still return readable URI.
                }
                val item = JSObject()
                item.put("uri", uri.toString())
                item.put("name", resolveDisplayName(uri))
                item.put("path", uri.toString())
                files.put(item)
            }
        }
        val response = JSObject()
        response.put("files", files)
        call.resolve(response)
    }

    private fun resolveDisplayName(uri: Uri): String {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (index >= 0) {
                    val name = cursor.getString(index)
                    if (!name.isNullOrBlank()) return name
                }
            }
        }
        return uri.lastPathSegment ?: "track"
    }

    @PluginMethod
    fun loadAndPlay(call: PluginCall) {
        val uri = call.getString("uri")
        if (uri.isNullOrBlank()) {
            call.reject("Missing media URI")
            return
        }
        val title = call.getString("title", "Yorushika")
        val artist = call.getString("artist", "")
        ensureController(
            onReady = { controller ->
                val item = MediaItem.Builder()
                    .setUri(uri)
                    .setMediaMetadata(
                        MediaMetadata.Builder()
                            .setTitle(title)
                            .setArtist(artist)
                            .build(),
                    )
                    .build()
                controller.setMediaItem(item)
                controller.prepare()
                controller.play()
                call.resolve()
            },
            onError = { error -> call.reject(error.message ?: "Failed to connect playback service") },
        )
    }

    @PluginMethod
    fun setPlaying(call: PluginCall) {
        val playing = call.getBoolean("playing", true) ?: true
        ensureController(
            onReady = { controller ->
                if (playing) controller.play() else controller.pause()
                call.resolve()
            },
            onError = { error -> call.reject(error.message ?: "Playback control failed") },
        )
    }

    @PluginMethod
    fun seekTo(call: PluginCall) {
        val positionMs = call.getDouble("positionMs", 0.0)?.toLong() ?: 0L
        ensureController(
            onReady = { controller ->
                controller.seekTo(positionMs.coerceAtLeast(0L))
                call.resolve()
            },
            onError = { error -> call.reject(error.message ?: "Seek failed") },
        )
    }

    @PluginMethod
    fun setStatusBarColor(call: PluginCall) {
        val bg = call.getString("background") ?: run {
            call.resolve()
            return
        }
        activity?.runOnUiThread {
            try {
                val color = Color.parseColor(bg)
                activity.window.statusBarColor = color
                val luminance = (0.299 * Color.red(color) + 0.587 * Color.green(color) + 0.114 * Color.blue(color)) / 255.0
                WindowInsetsControllerCompat(activity.window, activity.window.decorView)
                    .isAppearanceLightStatusBars = luminance > 0.5
            } catch (_: IllegalArgumentException) {
                // Ignore invalid color strings.
            }
            call.resolve()
        } ?: call.resolve()
    }

    override fun handleOnDestroy() {
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
        super.handleOnDestroy()
    }
}
