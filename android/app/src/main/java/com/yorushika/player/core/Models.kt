package com.yorushika.player.core

enum class PlaybackMode(val label: String) {
    SEQUENTIAL("顺序播放"),
    REPEAT_ALL("列表循环"),
    REPEAT_ONE("单曲循环"),
    SHUFFLE("随机播放"),
    ;

    fun next(): PlaybackMode = entries[(ordinal + 1) % entries.size]
}

enum class ThemePreset(val label: String, val subtitle: String) {
    RAIN_CAPPUCCINO("Rain with Cappuccino", "浅色 · 奶咖雨雾"),
    PAPER_LIGHT("稿纸晨雾", "浅色 · 温暖信纸"),
    MOONLIGHT_DARK("月光海", "深色 · 静谧夜色"),
    SAKURA_SPRING("春日樱色", "浅色 · 柔粉花瓣"),
}

enum class AppTab(val label: String) {
    HOME("首页"),
    LIBRARY("曲库"),
    CATALOG("作品"),
    PLAYLISTS("歌单"),
    SETTINGS("设置"),
}

data class MediaTrack(
    val id: String,
    val title: String,
    val artist: String = "ヨルシカ",
    val album: String = "",
    val uri: String,
    val durationMs: Long = 0L,
    val liked: Boolean = false,
    val releaseId: String? = null,
    val addedAtMs: Long = System.currentTimeMillis(),
)

data class Playlist(
    val id: String,
    val name: String,
    val description: String = "",
    val trackIds: List<String> = emptyList(),
    val createdAtMs: Long = System.currentTimeMillis(),
)

data class LyricLine(
    val timeMs: Long?,
    val text: String,
)

data class LyricsData(
    val trackId: String,
    val offsetMs: Long = 0L,
    val rawLrc: String = "",
    val lines: List<LyricLine> = emptyList(),
)

data class YorushikaRelease(
    val id: String,
    val title: String,
    val romaji: String,
    val year: String,
    val kind: String,
    val description: String,
    val coverKey: String,
    val tracks: List<String>,
)

data class PlayerUiState(
    val activeTab: AppTab = AppTab.HOME,
    val tracks: List<MediaTrack> = emptyList(),
    val playlists: List<Playlist> = emptyList(),
    val currentTrackId: String? = null,
    val queueIds: List<String> = emptyList(),
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val playbackMode: PlaybackMode = PlaybackMode.REPEAT_ALL,
    val themePreset: ThemePreset = ThemePreset.RAIN_CAPPUCCINO,
    val rememberProgress: Boolean = true,
    val sleepTimerMinutes: Int = 0,
    val portraitDefaultPage: String = "自动",
    val lyricFontScale: String = "标准",
    val nowPlayingOpen: Boolean = false,
    val selectedReleaseId: String? = null,
    val selectedPlaylistId: String? = null,
    val libraryQuery: String = "",
    val libraryFavoritesOnly: Boolean = false,
    val currentLyrics: LyricsData? = null,
    val statusMessage: String? = null,
) {
    val currentTrack: MediaTrack?
        get() = currentTrackId?.let { id -> tracks.firstOrNull { it.id == id } }

    val likedTracks: List<MediaTrack>
        get() = tracks.filter { it.liked }

    val filteredTracks: List<MediaTrack>
        get() {
            val q = libraryQuery.trim().lowercase()
            return tracks.filter { track ->
                (!libraryFavoritesOnly || track.liked) &&
                    (q.isEmpty() ||
                        track.title.lowercase().contains(q) ||
                        track.artist.lowercase().contains(q) ||
                        track.album.lowercase().contains(q))
            }
        }
}
