import type { ImportResult, LibraryApi, MediaKind } from '../shared/library';
import type { CollectionApi, LyricLanguage } from '../shared/collection';
import { MemoryKeyValueBackend, MobileStateStore, type KeyValueBackend } from './storage.js';

export interface NativeAudioPlugin {
  pickMedia?(options: { kind: MediaKind }): Promise<{
    files: Array<{ name: string; uri: string; path?: string }>;
  }>;
  setStatusBarColor?(options: { background: string; foreground: string }): Promise<void>;
}

export interface AndroidBridgeOptions {
  backend?: KeyValueBackend;
  nativeAudio?: NativeAudioPlugin;
  pickBrowserFiles?: (accept: string, multiple: boolean) => Promise<Array<{ name: string; url: string; text?: () => Promise<string> }>>;
}

function stripExtension(filename: string): string {
  return filename.replace(/\.[^.]+$/, '');
}

function defaultBrowserFilePicker(
  accept: string,
  multiple: boolean,
): Promise<Array<{ name: string; url: string; text: () => Promise<string> }>> {
  return new Promise(resolve => {
    if (typeof document === 'undefined') {
      resolve([]);
      return;
    }
    const input = document.createElement('input');
    input.type = 'file';
    input.accept = accept;
    input.multiple = multiple;
    input.style.display = 'none';
    const cleanup = () => input.remove();
    input.onchange = () => {
      const files = [...(input.files ?? [])].map(file => ({
        name: file.name,
        url: URL.createObjectURL(file),
        text: () => file.text(),
      }));
      cleanup();
      resolve(files);
    };
    input.oncancel = () => {
      cleanup();
      resolve([]);
    };
    document.body.append(input);
    input.click();
  });
}

function getCapacitorNativeAudio(target: Record<string, unknown>): NativeAudioPlugin | undefined {
  const cap = target.Capacitor as { Plugins?: { YorushikaAudio?: NativeAudioPlugin } } | undefined;
  return cap?.Plugins?.YorushikaAudio;
}

/**
 * Installs the Android / mobile WebView host bridge onto `target` (`window`),
 * implementing the preload IPC contracts expected by `src/desktop/app.ts`
 * without requiring Electron or Node.js.
 */
export function installAndroidBridge(
  target: Record<string, unknown>,
  options: AndroidBridgeOptions = {},
): { store: MobileStateStore; installed: boolean } {
  // Never overwrite Electron's preload bridge on desktop.
  if (target.library && target.collection) {
    return { store: new MobileStateStore(new MemoryKeyValueBackend()), installed: false };
  }

  const backend = options.backend ?? (typeof localStorage !== 'undefined' ? localStorage : new MemoryKeyValueBackend());
  const store = new MobileStateStore(backend);
  const nativeAudio = options.nativeAudio ?? getCapacitorNativeAudio(target);
  const pickFiles = options.pickBrowserFiles ?? defaultBrowserFilePicker;

  if (typeof document !== 'undefined') {
    document.documentElement.dataset.platform = 'android';
    const markBody = () => document.body?.classList.add('is-mobile');
    if (document.body) markBody();
    else document.addEventListener('DOMContentLoaded', markBody, { once: true });
  }

  const library: LibraryApi = {
    async audioInfo(id) {
      const item = store.listMedia().find(row => row.id === id);
      const ext = item?.sourcePath?.split('.').pop()?.toUpperCase() ?? null;
      return {
        path: item?.sourcePath ?? item?.url ?? '',
        format: ext,
        codec: null,
        sampleRate: null,
        bitDepth: null,
        channels: null,
        bitrate: null,
      };
    },
    async list() {
      return store.listMedia();
    },
    async rename(id, name) {
      return store.renameMedia(id, name);
    },
    async removeVideo(id) {
      return store.removeMedia(id);
    },
    async removeMedia(id) {
      return store.removeMedia(id);
    },
    async subtitleTracks() {
      return [];
    },
    async subtitleText() {
      throw new Error('Android 第一阶段暂不支持内嵌字幕提取');
    },
    async subtitleOverlay() {
      throw new Error('Android 第一阶段暂不支持图片/样式字幕渲染');
    },
    async cancelSubtitleOverlay() {},
    onSubtitleProgress() {
      return () => {};
    },
    async setVideoCategory(id, category) {
      return store.setVideoCategory(id, category);
    },
    async setVideoSelfMade(id, selfMade) {
      return store.setVideoSelfMade(id, selfMade);
    },
    async importFiles(kind: MediaKind, prefix = ''): Promise<ImportResult> {
      const cleanPrefix = prefix.trim();
      const applyPrefix = (rawName: string) => {
        const base = stripExtension(rawName);
        return cleanPrefix ? `${cleanPrefix}${base}` : base;
      };
      if (nativeAudio?.pickMedia) {
        const picked = await nativeAudio.pickMedia({ kind });
        const added = store.addMedia(
          picked.files.map(file => ({
            name: applyPrefix(file.name),
            kind,
            url: file.uri,
            sourcePath: file.path ?? file.uri,
          })),
        );
        return { items: added.items, importedIds: added.importedIds, failures: [] };
      }
      const accept = kind === 'audio' ? 'audio/*,.flac,.mp3,.m4a,.wav,.ogg,.opus,.aac' : 'video/*,.mp4,.mkv,.webm,.mov';
      const picked = await pickFiles(accept, true);
      if (!picked.length) return { items: store.listMedia(), importedIds: [], failures: [] };
      const added = store.addMedia(
        picked.map(file => ({
          name: applyPrefix(file.name),
          kind,
          url: file.url,
          sourcePath: file.name,
        })),
      );
      return { items: added.items, importedIds: added.importedIds, failures: [] };
    },
    async importAudioFolder(prefix) {
      return library.importFiles('audio', prefix);
    },
    async relink(id) {
      const targetItem = store.listMedia().find(row => row.id === id);
      const kind: MediaKind = targetItem?.kind ?? 'audio';
      if (nativeAudio?.pickMedia) {
        const picked = await nativeAudio.pickMedia({ kind });
        const first = picked.files[0];
        return first ? store.relinkMedia(id, first.uri, first.path ?? first.uri) : store.listMedia();
      }
      const picked = await pickFiles(kind === 'audio' ? 'audio/*' : 'video/*', false);
      const first = picked[0];
      return first ? store.relinkMedia(id, first.url, first.name) : store.listMedia();
    },
  };

  const collection: CollectionApi = {
    async likedTracks() {
      return store.listLikedTracks();
    },
    async setLikedTrack(track, liked) {
      return store.setLikedTrack(track, liked);
    },
    async chorus() {
      return [];
    },
    async autoMetadata() {
      return { matched: false, lyrics: false, cover: false };
    },
    async catalogVideos() {
      return store.listCatalogVideos();
    },
    async addCatalogVideo(release, track, video) {
      return store.addCatalogVideo(release, track, video);
    },
    async removeCatalogVideo(release, track, video) {
      return store.removeCatalogVideo(release, track, video);
    },
    async catalogAssignments() {
      return store.listCatalogAssignments();
    },
    async assignCatalog(mediaId, releaseId, track) {
      return store.assignCatalog(mediaId, releaseId, track);
    },
    async unassignCatalog(mediaId) {
      return store.unassignCatalog(mediaId);
    },
    async audioForVideo(videoId) {
      return store.getAudioForVideo(videoId);
    },
    async videos(audioId) {
      return store.getVideosForAudio(audioId);
    },
    async linkVideo(audioId, videoId) {
      store.linkVideo(audioId, videoId);
    },
    async replaceVideoLink(audioId, oldVideoId, newVideoId) {
      return store.replaceVideoLink(audioId, oldVideoId, newVideoId);
    },
    async unlinkVideo(audioId, videoId) {
      store.unlinkVideo(audioId, videoId);
    },
    async cover(mediaId) {
      return store.getCover(mediaId);
    },
    async setCover(mediaId, url) {
      store.setCover(mediaId, url);
    },
    async searchPlatformLyrics() {
      return [];
    },
    async applyPlatformLyrics() {
      throw new Error('Android 第一阶段暂未接入在线平台歌词');
    },
    async searchLyrics() {
      return [];
    },
    async applyOnlineLyrics() {
      throw new Error('Android 第一阶段暂未接入在线歌词');
    },
    async renamePlaylist(id, name) {
      return store.renamePlaylist(id, name);
    },
    async setPlaylistDescription(id, description) {
      return store.setPlaylistDescription(id, description);
    },
    async setPlaylistCover(id, cover) {
      return store.setPlaylistCover(id, cover);
    },
    async playlists() {
      return store.listPlaylists();
    },
    async createPlaylist(name) {
      return store.createPlaylist(name);
    },
    async importPlaylist(name, description, entries) {
      const playlists = store.createPlaylist(name, description);
      const created = playlists[playlists.length - 1];
      const localIds = entries
        .filter((entry): entry is { localId: string } => 'localId' in entry)
        .map(entry => entry.localId);
      return localIds.length && created ? store.addToPlaylist(created.id, localIds) : playlists;
    },
    async deletePlaylist(id) {
      return store.deletePlaylist(id);
    },
    async addToPlaylist(id, mediaIds) {
      return store.addToPlaylist(id, mediaIds);
    },
    async addOnlineToPlaylist() {
      return store.listPlaylists();
    },
    async addOnlineBatchToPlaylist() {
      return store.listPlaylists();
    },
    async removeFromPlaylist(id, mediaIds) {
      return store.removeFromPlaylist(id, mediaIds);
    },
    async reorderPlaylist(id, mediaIds) {
      return store.reorderPlaylist(id, mediaIds);
    },
    async lyrics(id) {
      return store.getLyrics(id);
    },
    async importLyrics(id: string, language: LyricLanguage) {
      const picked = await pickFiles('.lrc,.txt,text/plain', false);
      const first = picked[0];
      if (!first || !first.text) return store.getLyrics(id);
      const text = await first.text();
      return store.setLyricsText(id, language, text);
    },
    async exportLyrics(content: string, suggestedName: string) {
      if (typeof document === 'undefined' || typeof Blob === 'undefined') return false;
      const blob = new Blob([content], { type: 'text/plain;charset=utf-8' });
      const url = URL.createObjectURL(blob);
      const a = document.createElement('a');
      a.href = url;
      a.download = suggestedName.endsWith('.lrc') ? suggestedName : `${suggestedName}.lrc`;
      a.click();
      setTimeout(() => URL.revokeObjectURL(url), 1000);
      return true;
    },
    async setOffset(id, offset) {
      store.setLyricsOffset(id, offset);
    },
  };

  const openExternal = (url: string) => {
    if (typeof window !== 'undefined' && /^https?:\/\//i.test(url)) {
      window.open(url, '_blank', 'noopener,noreferrer');
    }
  };

  const unavailableOnline = async () => {
    throw new Error('Android 第一阶段仅支持本地播放，在线平台账号将在第二阶段接入');
  };

  target.library = library;
  target.collection = collection;
  target.interfacePreferences = {
    defaultLanguage: 'zh-CN',
    setLanguage() {},
  };
  target.appearance = {
    recordingDemo: false,
    firstGuide: async () => store.isFirstGuidePending(),
    completeFirstGuide: async () => store.completeFirstGuide(),
    setDialogBackdrops: async () => {},
    setIntro: async () => {},
    whenVisible: async () => {},
    setColors: async (background: string, foreground: string) => {
      if (typeof document !== 'undefined') {
        let meta = document.querySelector('meta[name="theme-color"]');
        if (!meta) {
          meta = document.createElement('meta');
          meta.setAttribute('name', 'theme-color');
          document.head.append(meta);
        }
        meta.setAttribute('content', background);
      }
      await nativeAudio?.setStatusBarColor?.({ background, foreground });
    },
  };
  target.windowSettings = {
    getCloseBehavior: async () => 'quit',
    setCloseBehavior: async () => {},
  };
  target.closeDialog = {
    onRequest: () => {},
    respond: async () => {},
  };
  target.catalogSearch = {
    official: async () => openExternal('https://yorushika.com/news/9/'),
    open: async (title: string, artist: string) =>
      openExternal(`https://music.163.com/#/search/m/?s=${encodeURIComponent([title, artist].filter(Boolean).join(' '))}&type=1`),
  };
  target.auxWindows = {
    unlockLyrics: async () => {},
    open: async () => {},
    close: async () => {},
    publish: () => {},
    onAction: () => {},
    onRequest: () => {},
    onClosed: () => {},
  };
  target.catalogCoverCache = {
    get: async (id: string) => store.getCover(`catalog:${id}`),
    save: async (id: string, url: string) => store.setCover(`catalog:${id}`, url),
  };
  target.homeGallery = {
    get: async () => store.getHomeGallery(),
    set: async (state: unknown) => store.setHomeGallery(state),
  };
  target.storySources = {
    open: async (url: string) => openExternal(url),
    details: async () => ({}),
  };
  target.sources = {
    bilibiliVideoOpen: unavailableOnline,
    bilibiliVideoBounds: async () => {},
    bilibiliVideoControl: async () => false,
    bilibiliVideoStop: async () => {},
    onBilibiliVideoState: () => () => {},
    bilibiliStatus: async () => ({ loggedIn: false }),
    bilibiliLogin: unavailableOnline,
    bilibiliLogout: async () => ({ loggedIn: false }),
    list: async () => [],
    add: unavailableOnline,
    remove: async () => [],
    open: async () => {},
    lyrics: unavailableOnline,
  };
  target.netease = {
    hasSession: async () => false,
    songMv: async () => null,
    lyrics: async () => null,
    status: async () => ({ loggedIn: false, nickname: '', member: 'unknown' }),
    loginWeb: unavailableOnline,
    sendCaptcha: unavailableOnline,
    loginCaptcha: unavailableOnline,
    playbackError: async () => {},
    logout: async () => ({ loggedIn: false }),
    playlists: async () => [],
    tracks: async () => [],
  };
  target.platformAccounts = {
    songMv: async () => null,
    mvError: async () => {},
    hasSession: async () => false,
    search: async () => [],
    lyrics: async () => null,
    playbackError: async () => {},
    qr: unavailableOnline,
    cancelQr: async () => {},
    poll: async () => ({ status: 'expired' }),
    status: async () => ({ loggedIn: false, nickname: '', member: 'unknown' }),
    playlists: async () => [],
    tracks: async () => [],
    logout: async () => ({ loggedIn: false }),
  };
  target.listenTogether = {
    createRoom: unavailableOnline,
    checkStatus: async () => ({ available: false }),
    attachCurrentRoom: async () => null,
    reportCommand: async () => {},
    syncPlaylist: async () => {},
    joinRoom: unavailableOnline,
    leaveRoom: async () => {},
    getState: async () => ({
      provider: 'netease',
      status: 'idle',
      role: null,
      canControl: false,
      members: [],
      songIds: [],
      rttMs: 0,
      clockOffsetMs: 0,
    }),
    samplePlayback: async () => {},
    syncPlayback: async () => {},
    setReady: async () => {},
    sendReaction: async () => {},
    getSyncAdvice: async () => ({ action: 'none' }),
    onRoomEvent: () => () => {},
  };
  target.updates = {
    state: async () => ({ supported: false, status: 'unsupported', currentVersion: '0.1.7' }),
    check: async () => ({ supported: false, status: 'unsupported', currentVersion: '0.1.7' }),
    download: async () => {},
    cancel: async () => {},
    install: async () => {},
    onState: () => () => {},
  };
  target.youtubeMusic = {
    info: async () => ({ linked: false, available: false }),
    validate: async () => ({ valid: false }),
    preview: unavailableOnline,
    openPlaylist: async () => {},
    openSong: async () => {},
    link: unavailableOnline,
    unlink: async () => ({ linked: false }),
    playlists: async () => [],
    tracks: async () => [],
  };
  target.playlistImport = {
    supportedPlatforms: async () => [],
    parse: unavailableOnline,
    openExternal: async (url: string) => openExternal(url),
  };
  target.catalogUpdates = {
    sync: async () => ({ updated: false }),
  };
  target.communityFanart = {
    list: async () => [],
    openSubmit: async () => {},
    openSource: async (url: string) => openExternal(url),
  };
  target.sceneRecorder = {
    windowSourceId: async () => null,
    getSaveDir: async () => '',
    chooseSaveDir: async () => '',
    openSaveDir: async () => {},
    saveVideo: async () => false,
  };
  target.projectLinks = {
    list: async () => [],
    open: async () => {},
    openDiagnosticIssue: async () => openExternal('https://github.com/Asuka-deer715/yorushika-player/issues'),
  };
  target.lyricCardAssets = {
    readCover: async () => '',
    savePng: async () => false,
  };

  return { store, installed: true };
}

if (typeof window !== 'undefined') {
  installAndroidBridge(window as unknown as Record<string, unknown>);
}
