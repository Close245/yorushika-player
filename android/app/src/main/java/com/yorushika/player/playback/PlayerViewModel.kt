package com.yorushika.player.playback

import com.yorushika.player.core.AppTab
import com.yorushika.player.core.CatalogData
import com.yorushika.player.core.LyricsData
import com.yorushika.player.core.LyricsParser
import com.yorushika.player.core.MediaTrack
import com.yorushika.player.core.PlaybackMode
import com.yorushika.player.core.PlayerUiState
import com.yorushika.player.core.Playlist
import com.yorushika.player.core.ThemePreset
import com.yorushika.player.data.PlayerRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.UUID

interface PlaybackEngine {
    fun loadAndPlay(track: MediaTrack)
    fun setPlaying(playing: Boolean)
    fun seekTo(positionMs: Long)
}

object NoOpPlaybackEngine : PlaybackEngine {
    override fun loadAndPlay(track: MediaTrack) = Unit
    override fun setPlaying(playing: Boolean) = Unit
    override fun seekTo(positionMs: Long) = Unit
}

class PlayerController(
    private val repository: PlayerRepository,
    private val engine: PlaybackEngine = NoOpPlaybackEngine,
) {
    private val _state = MutableStateFlow(buildInitialState())
    val state: StateFlow<PlayerUiState> = _state.asStateFlow()

    private fun buildInitialState(): PlayerUiState {
        val tracks = repository.loadTracks()
        val rememberProgress = repository.loadRememberProgress()
        val (savedTrackId, savedPos) = if (rememberProgress) repository.loadLastPlayback() else (null to 0L)
        val restoredTrack = savedTrackId?.let { id -> tracks.firstOrNull { it.id == id } }
        return PlayerUiState(
            tracks = tracks,
            playlists = repository.loadPlaylists(),
            currentTrackId = restoredTrack?.id,
            queueIds = if (restoredTrack != null) tracks.map { it.id } else emptyList(),
            isPlaying = false,
            positionMs = if (restoredTrack != null) savedPos else 0L,
            durationMs = restoredTrack?.durationMs?.takeIf { it > 0L } ?: 0L,
            currentLyrics = restoredTrack?.let { repository.loadLyrics(it.id) },
            themePreset = repository.loadThemePreset(),
            playbackMode = repository.loadPlaybackMode(),
            rememberProgress = rememberProgress,
            portraitDefaultPage = repository.loadPortraitDefaultPage(),
            lyricFontScale = repository.loadLyricFontScale(),
        )
    }

    fun selectTab(tab: AppTab) {
        _state.update {
            it.copy(
                activeTab = tab,
                selectedReleaseId = if (tab != AppTab.CATALOG) null else it.selectedReleaseId,
                selectedPlaylistId = if (tab != AppTab.PLAYLISTS) null else it.selectedPlaylistId,
            )
        }
    }

    fun openNowPlaying(open: Boolean) {
        _state.update { it.copy(nowPlayingOpen = open) }
    }

    fun selectRelease(releaseId: String?) {
        _state.update { it.copy(selectedReleaseId = releaseId) }
    }

    fun selectPlaylist(playlistId: String?) {
        _state.update { it.copy(selectedPlaylistId = playlistId) }
    }

    fun updateLibraryQuery(query: String) {
        _state.update { it.copy(libraryQuery = query) }
    }

    fun toggleLibraryFavoritesOnly() {
        _state.update { it.copy(libraryFavoritesOnly = !it.libraryFavoritesOnly) }
    }

    fun clearStatusMessage() {
        _state.update { it.copy(statusMessage = null) }
    }

    fun importTracks(entries: List<Pair<String, String>>) {
        if (entries.isEmpty()) return
        for ((rawName, uri) in entries) {
            val cleanTitle = rawName.substringBeforeLast('.').trim().ifEmpty { "未命名曲目" }
            val track = MediaTrack(
                id = UUID.randomUUID().toString(),
                title = cleanTitle,
                artist = "ヨルシカ",
                uri = uri,
                durationMs = 240_000L,
                releaseId = CatalogData.matchReleaseId(cleanTitle),
            )
            repository.upsertTrack(track)
        }
        val refreshed = repository.loadTracks()
        _state.update {
            it.copy(
                tracks = refreshed,
                statusMessage = "已导入 ${entries.size} 首本地音频",
            )
        }
    }

    fun deleteTrack(trackId: String) {
        repository.deleteTrack(trackId)
        val refreshedTracks = repository.loadTracks()
        val refreshedPlaylists = repository.loadPlaylists()
        _state.update { current ->
            val removedActive = current.currentTrackId == trackId
            current.copy(
                tracks = refreshedTracks,
                playlists = refreshedPlaylists,
                queueIds = current.queueIds.filterNot { it == trackId },
                currentTrackId = if (removedActive) null else current.currentTrackId,
                isPlaying = if (removedActive) false else current.isPlaying,
                currentLyrics = if (removedActive) null else current.currentLyrics,
                statusMessage = "已从曲库移除",
            )
        }
    }

    fun toggleLike(trackId: String) {
        val target = _state.value.tracks.firstOrNull { it.id == trackId } ?: return
        val updated = target.copy(liked = !target.liked)
        repository.upsertTrack(updated)
        _state.update { it.copy(tracks = repository.loadTracks()) }
    }

    fun playTrack(trackId: String, queue: List<String>? = null) {
        val track = _state.value.tracks.firstOrNull { it.id == trackId } ?: return
        val nextQueue = queue ?: _state.value.tracks.map { it.id }
        val lyrics = repository.loadLyrics(track.id)
        engine.loadAndPlay(track)
        if (_state.value.rememberProgress) {
            repository.saveLastPlayback(track.id, 0L)
        }
        _state.update {
            it.copy(
                currentTrackId = track.id,
                queueIds = nextQueue,
                isPlaying = true,
                positionMs = 0L,
                durationMs = if (track.durationMs > 0L) track.durationMs else 240_000L,
                currentLyrics = lyrics,
            )
        }
    }

    fun togglePlayPause() {
        val current = _state.value
        if (current.currentTrackId == null) {
            val first = current.tracks.firstOrNull() ?: return
            playTrack(first.id)
            return
        }
        val nextPlaying = !current.isPlaying
        engine.setPlaying(nextPlaying)
        _state.update { it.copy(isPlaying = nextPlaying) }
    }

    fun skipNext() {
        val current = _state.value
        val queue = current.queueIds.ifEmpty { current.tracks.map { it.id } }
        if (queue.isEmpty()) return
        val currentIndex = queue.indexOf(current.currentTrackId)
        val nextId = when (current.playbackMode) {
            PlaybackMode.REPEAT_ONE -> current.currentTrackId ?: queue.first()
            PlaybackMode.SHUFFLE -> queue.filterNot { it == current.currentTrackId }.randomOrNull() ?: queue.first()
            PlaybackMode.REPEAT_ALL -> queue[(currentIndex + 1).mod(queue.size)]
            PlaybackMode.SEQUENTIAL -> {
                if (currentIndex + 1 < queue.size) queue[currentIndex + 1] else {
                    engine.setPlaying(false)
                    _state.update { it.copy(isPlaying = false) }
                    return
                }
            }
        }
        playTrack(nextId, queue)
    }

    fun skipPrevious() {
        val current = _state.value
        val queue = current.queueIds.ifEmpty { current.tracks.map { it.id } }
        if (queue.isEmpty()) return
        val currentIndex = queue.indexOf(current.currentTrackId).coerceAtLeast(0)
        val prevId = queue[(currentIndex - 1 + queue.size) % queue.size]
        playTrack(prevId, queue)
    }

    fun seekTo(positionMs: Long) {
        val clamped = positionMs.coerceIn(0L, _state.value.durationMs.coerceAtLeast(1L))
        engine.seekTo(clamped)
        if (_state.value.rememberProgress) {
            repository.saveLastPlayback(_state.value.currentTrackId, clamped)
        }
        _state.update { it.copy(positionMs = clamped) }
    }

    fun onSleepTimerExpired() {
        engine.setPlaying(false)
        _state.update {
            it.copy(
                isPlaying = false,
                sleepTimerMinutes = 0,
                statusMessage = "睡眠定时已到达，已自动暂停播放",
            )
        }
    }

    fun syncPlaybackProgress(positionMs: Long, durationMs: Long, isPlaying: Boolean) {
        _state.update {
            it.copy(
                positionMs = positionMs.coerceAtLeast(0L),
                durationMs = if (durationMs > 0L) durationMs else it.durationMs,
                isPlaying = isPlaying,
            )
        }
    }

    fun cyclePlaybackMode() {
        val next = _state.value.playbackMode.next()
        repository.savePlaybackMode(next)
        _state.update { it.copy(playbackMode = next, statusMessage = "播放模式：${next.label}") }
    }

    fun setThemePreset(preset: ThemePreset) {
        repository.saveThemePreset(preset)
        _state.update { it.copy(themePreset = preset) }
    }

    fun toggleRememberProgress(enabled: Boolean) {
        repository.saveRememberProgress(enabled)
        _state.update { it.copy(rememberProgress = enabled) }
    }

    fun cycleSleepTimer() {
        val options = listOf(0, 15, 30, 45, 60)
        val current = _state.value.sleepTimerMinutes
        val next = options[(options.indexOf(current).coerceAtLeast(0) + 1) % options.size]
        _state.update {
            it.copy(
                sleepTimerMinutes = next,
                statusMessage = if (next == 0) "睡眠定时已关闭" else "睡眠定时：$next 分钟后停止",
            )
        }
    }

    fun cyclePortraitDefaultPage() {
        val options = listOf("自动", "封面", "歌词")
        val next = options[(options.indexOf(_state.value.portraitDefaultPage).coerceAtLeast(0) + 1) % options.size]
        repository.savePortraitDefaultPage(next)
        _state.update { it.copy(portraitDefaultPage = next) }
    }

    fun cycleLyricFontScale() {
        val options = listOf("紧凑", "标准", "较大")
        val next = options[(options.indexOf(_state.value.lyricFontScale).coerceAtLeast(0) + 1) % options.size]
        repository.saveLyricFontScale(next)
        _state.update { it.copy(lyricFontScale = next) }
    }

    fun refreshLocalMetadata() {
        val refreshed = _state.value.tracks.map { track ->
            val matched = track.releaseId ?: CatalogData.matchReleaseId(track.title)
            if (matched != track.releaseId) {
                val updated = track.copy(releaseId = matched)
                repository.upsertTrack(updated)
                updated
            } else {
                track
            }
        }
        _state.update {
            it.copy(
                tracks = refreshed,
                statusMessage = "已刷新 ${refreshed.size} 首本地曲目标签与封面关联",
            )
        }
    }

    fun createPlaylist(name: String, description: String = "") {
        val clean = name.trim()
        if (clean.isEmpty()) return
        val playlist = Playlist(
            id = UUID.randomUUID().toString(),
            name = clean,
            description = description.trim(),
        )
        repository.upsertPlaylist(playlist)
        _state.update {
            it.copy(
                playlists = repository.loadPlaylists(),
                statusMessage = "已创建歌单「$clean」",
            )
        }
    }

    fun deletePlaylist(playlistId: String) {
        repository.deletePlaylist(playlistId)
        _state.update {
            it.copy(
                playlists = repository.loadPlaylists(),
                selectedPlaylistId = if (it.selectedPlaylistId == playlistId) null else it.selectedPlaylistId,
                statusMessage = "已删除歌单",
            )
        }
    }

    fun addTrackToPlaylist(playlistId: String, trackId: String) {
        val target = _state.value.playlists.firstOrNull { it.id == playlistId } ?: return
        if (trackId in target.trackIds) return
        repository.upsertPlaylist(target.copy(trackIds = target.trackIds + trackId))
        _state.update {
            it.copy(
                playlists = repository.loadPlaylists(),
                statusMessage = "已加入歌单「${target.name}」",
            )
        }
    }

    fun removeTrackFromPlaylist(playlistId: String, trackId: String) {
        val target = _state.value.playlists.firstOrNull { it.id == playlistId } ?: return
        repository.upsertPlaylist(target.copy(trackIds = target.trackIds.filterNot { it == trackId }))
        _state.update { it.copy(playlists = repository.loadPlaylists()) }
    }

    fun importLyricsForCurrent(rawLrc: String) {
        val trackId = _state.value.currentTrackId ?: return
        val data = LyricsData(
            trackId = trackId,
            offsetMs = 0L,
            rawLrc = rawLrc,
            lines = LyricsParser.parse(rawLrc),
        )
        repository.saveLyrics(data)
        _state.update { it.copy(currentLyrics = data, statusMessage = "已导入歌词（${data.lines.size} 行）") }
    }

    fun adjustLyricsOffset(deltaMs: Long) {
        val current = _state.value.currentLyrics ?: return
        val updated = current.copy(offsetMs = current.offsetMs + deltaMs)
        repository.saveLyrics(updated)
        _state.update { it.copy(currentLyrics = updated) }
    }
}
