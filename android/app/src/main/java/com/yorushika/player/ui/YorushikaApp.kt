package com.yorushika.player.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.yorushika.player.core.AppTab
import com.yorushika.player.core.SecondaryDestination
import com.yorushika.player.playback.PlayerController
import com.yorushika.player.ui.components.MiniPlayerBar
import com.yorushika.player.ui.screens.BookmarksScreen
import com.yorushika.player.ui.screens.CatalogScreen
import com.yorushika.player.ui.screens.GalleryScreen
import com.yorushika.player.ui.screens.HomeScreen
import com.yorushika.player.ui.screens.LibraryScreen
import com.yorushika.player.ui.screens.NowPlayingScreen
import com.yorushika.player.ui.screens.PlaylistsScreen
import com.yorushika.player.ui.screens.SettingsScreen
import com.yorushika.player.ui.screens.StoryScreen
import com.yorushika.player.ui.theme.YorushikaTheme

@Composable
fun YorushikaApp(
    controller: PlayerController,
    onRequestImportAudio: () -> Unit,
    onRequestImportLyrics: () -> Unit,
    onRequestImportGalleryImage: () -> Unit = {},
    onExportLyricCard: (List<String>) -> Unit = {},
) {
    val state by controller.state.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.statusMessage) {
        val message = state.statusMessage ?: return@LaunchedEffect
        snackbarHostState.currentSnackbarData?.dismiss()
        snackbarHostState.showSnackbar(message)
        controller.clearStatusMessage()
    }

    YorushikaTheme(preset = state.themePreset) {
        if (state.nowPlayingOpen) {
            NowPlayingScreen(
                state = state,
                onCollapse = { controller.openNowPlaying(false) },
                onTogglePlayPause = controller::togglePlayPause,
                onSkipPrevious = controller::skipPrevious,
                onSkipNext = controller::skipNext,
                onSeek = controller::seekTo,
                onCycleMode = controller::cyclePlaybackMode,
                onToggleLike = controller::toggleLike,
                onImportLyrics = onRequestImportLyrics,
                onAdjustLyricsOffset = controller::adjustLyricsOffset,
                onBookmarkActiveLine = controller::addLyricBookmark,
                onSearchOnlineLyrics = controller::searchOnlineLyricsForCurrent,
                onApplyOnlineLyric = controller::applyOnlineLyricCandidate,
                onExportLyricCard = onExportLyricCard,
            )
            return@YorushikaTheme
        }

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                Column {
                    MiniPlayerBar(
                        state = state,
                        onOpenNowPlaying = { controller.openNowPlaying(true) },
                        onTogglePlayPause = controller::togglePlayPause,
                        onSkipNext = controller::skipNext,
                    )
                    NavigationBar {
                        AppTab.entries.forEach { tab ->
                            val icon = when (tab) {
                                AppTab.HOME -> Icons.Rounded.Home
                                AppTab.LIBRARY -> Icons.Rounded.LibraryMusic
                                AppTab.CATALOG -> Icons.Rounded.Album
                                AppTab.PLAYLISTS -> Icons.AutoMirrored.Rounded.QueueMusic
                                AppTab.SETTINGS -> Icons.Rounded.Settings
                            }
                            NavigationBarItem(
                                selected = state.activeTab == tab,
                                onClick = { controller.selectTab(tab) },
                                icon = { Icon(icon, contentDescription = tab.label) },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("nav_${tab.name.lowercase()}"),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                when (state.secondaryDestination) {
                    SecondaryDestination.STORY -> StoryScreen(
                        state = state,
                        onBack = { controller.openSecondary(null) },
                        onToggleSkipLock = controller::toggleSkipStoryLock,
                        onOpenRelease = { releaseId ->
                            controller.openSecondary(null)
                            controller.selectTab(AppTab.CATALOG)
                            controller.selectRelease(releaseId)
                        },
                    )
                    SecondaryDestination.GALLERY -> GalleryScreen(
                        state = state,
                        onBack = { controller.openSecondary(null) },
                        onImportImage = onRequestImportGalleryImage,
                        onToggleFavorite = controller::toggleGalleryFavorite,
                        onOpenRelease = { releaseId ->
                            controller.openSecondary(null)
                            controller.selectTab(AppTab.CATALOG)
                            controller.selectRelease(releaseId)
                        },
                    )
                    SecondaryDestination.BOOKMARKS -> BookmarksScreen(
                        state = state,
                        onBack = { controller.openSecondary(null) },
                        onPlayBookmark = controller::playFromBookmark,
                        onDeleteBookmark = controller::deleteBookmark,
                    )
                    null -> when (state.activeTab) {
                        AppTab.HOME -> HomeScreen(
                            state = state,
                            onImportAudio = onRequestImportAudio,
                            onOpenCatalogRelease = { release ->
                                controller.selectTab(AppTab.CATALOG)
                                controller.selectRelease(release.id)
                            },
                            onPlayTrack = { controller.playTrack(it) },
                            onOpenFavorites = {
                                controller.selectTab(AppTab.LIBRARY)
                                if (!state.libraryFavoritesOnly) controller.toggleLibraryFavoritesOnly()
                            },
                            onOpenSecondary = controller::openSecondary,
                            onPlayBookmark = controller::playFromBookmark,
                        )
                        AppTab.LIBRARY -> LibraryScreen(
                            state = state,
                            onQueryChange = controller::updateLibraryQuery,
                            onToggleFavoritesOnly = controller::toggleLibraryFavoritesOnly,
                            onImportAudio = onRequestImportAudio,
                            onPlayTrack = { controller.playTrack(it) },
                            onToggleLike = controller::toggleLike,
                            onDeleteTrack = controller::deleteTrack,
                            onAddTrackToPlaylist = controller::addTrackToPlaylist,
                        )
                        AppTab.CATALOG -> CatalogScreen(
                            state = state,
                            onSelectCategory = controller::selectCatalogCategory,
                            onSelectRelease = controller::selectRelease,
                            onPlayTrack = { controller.playTrack(it) },
                        )
                        AppTab.PLAYLISTS -> PlaylistsScreen(
                            state = state,
                            onSelectPlaylist = controller::selectPlaylist,
                            onCreatePlaylist = controller::createPlaylist,
                            onDeletePlaylist = controller::deletePlaylist,
                            onPlayTrack = { trackId, queue -> controller.playTrack(trackId, queue) },
                            onToggleLike = controller::toggleLike,
                            onAddTrackToPlaylist = controller::addTrackToPlaylist,
                            onRemoveFromPlaylist = controller::removeTrackFromPlaylist,
                        )
                        AppTab.SETTINGS -> SettingsScreen(
                            state = state,
                            onBack = { controller.selectTab(AppTab.HOME) },
                            onToggleRememberProgress = controller::toggleRememberProgress,
                            onCycleSleepTimer = controller::cycleSleepTimer,
                            onCyclePlaybackMode = controller::cyclePlaybackMode,
                            onCyclePortraitDefaultPage = controller::cyclePortraitDefaultPage,
                            onCycleLyricFontScale = controller::cycleLyricFontScale,
                            onRefreshMetadata = controller::refreshLocalMetadata,
                            onSelectTheme = controller::setThemePreset,
                        )
                    }
                }
            }
        }
    }
}
