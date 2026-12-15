import type { MediaKind, MediaRecord, VideoCategory } from '../shared/library';
import type {
  CatalogAssignment,
  CatalogVideo,
  LyricLanguage,
  Lyrics,
  Playlist,
} from '../shared/collection';
import { parseLyrics } from '../shared/collection.js';

export interface KeyValueBackend {
  getItem(key: string): string | null;
  setItem(key: string, value: string): void;
  removeItem(key: string): void;
}

export interface MobilePersistedState {
  version: number;
  media: MediaRecord[];
  playlists: Playlist[];
  likedTracks: MediaRecord[];
  lyrics: Record<string, Lyrics>;
  covers: Record<string, string>;
  catalogAssignments: CatalogAssignment[];
  catalogVideos: CatalogVideo[];
  videoLinks: Record<string, string[]>;
  homeGallery: unknown;
  firstGuideDone: boolean;
}

const STORAGE_KEY = 'yorushika.mobile.state.v1';

function defaultState(): MobilePersistedState {
  return {
    version: 1,
    media: [],
    playlists: [],
    likedTracks: [],
    lyrics: {},
    covers: {},
    catalogAssignments: [],
    catalogVideos: [],
    videoLinks: {},
    homeGallery: { hidden: [], custom: [] },
    firstGuideDone: false,
  };
}

function emptyLyrics(): Lyrics {
  return { offset: 0, offsetSet: false, tracks: { original: [], translation: [], romaji: [] } };
}

function makeId(): string {
  if (typeof globalThis.crypto?.randomUUID === 'function') {
    return globalThis.crypto.randomUUID();
  }
  return `m-${Date.now().toString(36)}-${Math.random().toString(36).slice(2, 10)}`;
}

export class MemoryKeyValueBackend implements KeyValueBackend {
  private map = new Map<string, string>();
  getItem(key: string): string | null {
    return this.map.get(key) ?? null;
  }
  setItem(key: string, value: string): void {
    this.map.set(key, value);
  }
  removeItem(key: string): void {
    this.map.delete(key);
  }
}

export class MobileStateStore {
  private state: MobilePersistedState;

  constructor(private backend: KeyValueBackend = new MemoryKeyValueBackend()) {
    this.state = this.load();
  }

  private load(): MobilePersistedState {
    try {
      const raw = this.backend.getItem(STORAGE_KEY);
      if (!raw) return defaultState();
      const parsed = JSON.parse(raw) as Partial<MobilePersistedState>;
      return { ...defaultState(), ...parsed };
    } catch {
      return defaultState();
    }
  }

  private save(): void {
    this.backend.setItem(STORAGE_KEY, JSON.stringify(this.state));
  }

  listMedia(): MediaRecord[] {
    return this.state.media.map(item => ({ ...item }));
  }

  addMedia(entries: Array<{ name: string; kind: MediaKind; url: string; sourcePath?: string }>): {
    items: MediaRecord[];
    importedIds: string[];
  } {
    const importedIds: string[] = [];
    for (const entry of entries) {
      const id = makeId();
      this.state.media.push({
        id,
        name: entry.name.trim() || '未命名曲目',
        kind: entry.kind,
        url: entry.url,
        missing: false,
        ...(entry.sourcePath ? { sourcePath: entry.sourcePath } : {}),
      });
      importedIds.push(id);
    }
    this.save();
    return { items: this.listMedia(), importedIds };
  }

  renameMedia(id: string, name: string): MediaRecord[] {
    const target = this.state.media.find(item => item.id === id);
    if (target && name.trim()) {
      target.name = name.trim().slice(0, 200);
      this.save();
    }
    return this.listMedia();
  }

  removeMedia(id: string): MediaRecord[] {
    this.state.media = this.state.media.filter(item => item.id !== id);
    for (const playlist of this.state.playlists) {
      playlist.mediaIds = playlist.mediaIds.filter(itemId => itemId !== id);
      playlist.addedMediaIds = playlist.addedMediaIds.filter(itemId => itemId !== id);
    }
    delete this.state.videoLinks[id];
    for (const [audioId, videoIds] of Object.entries(this.state.videoLinks)) {
      this.state.videoLinks[audioId] = videoIds.filter(vid => vid !== id);
    }
    this.state.catalogAssignments = this.state.catalogAssignments.filter(row => row.mediaId !== id);
    this.state.catalogVideos = this.state.catalogVideos.filter(row => row.videoId !== id);
    this.save();
    return this.listMedia();
  }

  setVideoCategory(id: string, category: VideoCategory): MediaRecord[] {
    const target = this.state.media.find(item => item.id === id);
    if (target) {
      target.videoCategory = category;
      this.save();
    }
    return this.listMedia();
  }

  setVideoSelfMade(id: string, selfMade: boolean): MediaRecord[] {
    const target = this.state.media.find(item => item.id === id);
    if (target) {
      target.selfMade = selfMade;
      this.save();
    }
    return this.listMedia();
  }

  relinkMedia(id: string, url: string, sourcePath?: string): MediaRecord[] {
    const target = this.state.media.find(item => item.id === id);
    if (target) {
      target.url = url;
      target.missing = false;
      if (sourcePath) target.sourcePath = sourcePath;
      this.save();
    }
    return this.listMedia();
  }

  listPlaylists(): Playlist[] {
    return this.state.playlists.map(p => ({
      ...p,
      mediaIds: [...p.mediaIds],
      addedMediaIds: [...p.addedMediaIds],
      ...(p.onlineTracks ? { onlineTracks: [...p.onlineTracks] } : {}),
    }));
  }

  createPlaylist(name: string, description = ''): Playlist[] {
    const clean = name.trim().slice(0, 120);
    if (!clean) throw new Error('歌单名称不能为空');
    this.state.playlists.push({
      id: makeId(),
      name: clean,
      mediaIds: [],
      addedMediaIds: [],
      createdAt: new Date().toISOString(),
      cover: '',
      description: description.trim(),
      onlineTracks: [],
    });
    this.save();
    return this.listPlaylists();
  }

  renamePlaylist(id: string, name: string): Playlist[] {
    const target = this.state.playlists.find(p => p.id === id);
    if (target && name.trim()) {
      target.name = name.trim().slice(0, 120);
      this.save();
    }
    return this.listPlaylists();
  }

  setPlaylistDescription(id: string, description: string): Playlist[] {
    const target = this.state.playlists.find(p => p.id === id);
    if (target) {
      target.description = description.trim();
      this.save();
    }
    return this.listPlaylists();
  }

  setPlaylistCover(id: string, cover: string): Playlist[] {
    const target = this.state.playlists.find(p => p.id === id);
    if (target) {
      target.cover = cover;
      this.save();
    }
    return this.listPlaylists();
  }

  deletePlaylist(id: string): Playlist[] {
    this.state.playlists = this.state.playlists.filter(p => p.id !== id);
    this.save();
    return this.listPlaylists();
  }

  addToPlaylist(id: string, mediaIds: string[]): Playlist[] {
    const target = this.state.playlists.find(p => p.id === id);
    if (target) {
      for (const mediaId of mediaIds) {
        if (!target.mediaIds.includes(mediaId)) target.mediaIds.push(mediaId);
        if (!target.addedMediaIds.includes(mediaId)) target.addedMediaIds.push(mediaId);
      }
      this.save();
    }
    return this.listPlaylists();
  }

  removeFromPlaylist(id: string, mediaIds: string[]): Playlist[] {
    const removeSet = new Set(mediaIds);
    const target = this.state.playlists.find(p => p.id === id);
    if (target) {
      target.mediaIds = target.mediaIds.filter(item => !removeSet.has(item));
      target.addedMediaIds = target.addedMediaIds.filter(item => !removeSet.has(item));
      if (target.onlineTracks) {
        target.onlineTracks = target.onlineTracks.filter(track => !removeSet.has(track.id));
      }
      this.save();
    }
    return this.listPlaylists();
  }

  reorderPlaylist(id: string, mediaIds: string[]): Playlist[] {
    const target = this.state.playlists.find(p => p.id === id);
    if (target) {
      target.mediaIds = [...mediaIds];
      this.save();
    }
    return this.listPlaylists();
  }

  listLikedTracks(): MediaRecord[] {
    return this.state.likedTracks.map(item => ({ ...item }));
  }

  setLikedTrack(track: MediaRecord, liked: boolean): MediaRecord[] {
    this.state.likedTracks = this.state.likedTracks.filter(item => item.id !== track.id);
    if (liked) this.state.likedTracks.unshift({ ...track });
    this.save();
    return this.listLikedTracks();
  }

  getLyrics(id: string): Lyrics {
    const saved = this.state.lyrics[id];
    if (!saved) return emptyLyrics();
    return {
      offset: saved.offset,
      offsetSet: saved.offsetSet,
      tracks: {
        original: [...saved.tracks.original],
        translation: [...saved.tracks.translation],
        romaji: [...saved.tracks.romaji],
      },
    };
  }

  setLyricsText(id: string, language: LyricLanguage, text: string): Lyrics {
    const current = this.state.lyrics[id] ?? emptyLyrics();
    current.tracks[language] = parseLyrics(text);
    this.state.lyrics[id] = current;
    this.save();
    return this.getLyrics(id);
  }

  setLyricsOffset(id: string, offset: number): void {
    const current = this.state.lyrics[id] ?? emptyLyrics();
    current.offset = offset;
    current.offsetSet = true;
    this.state.lyrics[id] = current;
    this.save();
  }

  getCover(id: string): string {
    return this.state.covers[id] ?? '';
  }

  setCover(id: string, url: string): void {
    this.state.covers[id] = url;
    this.save();
  }

  listCatalogAssignments(): CatalogAssignment[] {
    return this.state.catalogAssignments.map(row => ({ ...row }));
  }

  assignCatalog(mediaId: string, releaseId: string, track: string): CatalogAssignment[] {
    this.state.catalogAssignments = this.state.catalogAssignments.filter(row => row.mediaId !== mediaId);
    this.state.catalogAssignments.push({ mediaId, releaseId, track });
    this.save();
    return this.listCatalogAssignments();
  }

  unassignCatalog(mediaId: string): CatalogAssignment[] {
    this.state.catalogAssignments = this.state.catalogAssignments.filter(row => row.mediaId !== mediaId);
    this.save();
    return this.listCatalogAssignments();
  }

  listCatalogVideos(): CatalogVideo[] {
    return this.state.catalogVideos.map(row => ({ ...row }));
  }

  addCatalogVideo(releaseId: string, track: string, videoId: string): CatalogVideo[] {
    if (!this.state.catalogVideos.some(row => row.releaseId === releaseId && row.track === track && row.videoId === videoId)) {
      this.state.catalogVideos.push({ releaseId, track, videoId });
      this.save();
    }
    return this.listCatalogVideos();
  }

  removeCatalogVideo(releaseId: string, track: string, videoId: string): CatalogVideo[] {
    this.state.catalogVideos = this.state.catalogVideos.filter(
      row => !(row.releaseId === releaseId && row.track === track && row.videoId === videoId),
    );
    this.save();
    return this.listCatalogVideos();
  }

  getVideosForAudio(audioId: string): string[] {
    return [...(this.state.videoLinks[audioId] ?? [])];
  }

  getAudioForVideo(videoId: string): string | null {
    for (const [audioId, videos] of Object.entries(this.state.videoLinks)) {
      if (videos.includes(videoId)) return audioId;
    }
    return null;
  }

  linkVideo(audioId: string, videoId: string): void {
    const list = this.state.videoLinks[audioId] ?? [];
    if (!list.includes(videoId)) list.push(videoId);
    this.state.videoLinks[audioId] = list;
    this.save();
  }

  replaceVideoLink(audioId: string, oldVideoId: string, newVideoId: string): string[] {
    const list = (this.state.videoLinks[audioId] ?? []).filter(id => id !== oldVideoId);
    if (!list.includes(newVideoId)) list.push(newVideoId);
    this.state.videoLinks[audioId] = list;
    this.save();
    return [...list];
  }

  unlinkVideo(audioId: string, videoId: string): void {
    this.state.videoLinks[audioId] = (this.state.videoLinks[audioId] ?? []).filter(id => id !== videoId);
    this.save();
  }

  getHomeGallery(): unknown {
    if (this.state.homeGallery && typeof this.state.homeGallery === 'object') {
      const data = this.state.homeGallery as { hidden?: unknown; custom?: unknown };
      return {
        hidden: Array.isArray(data.hidden) ? data.hidden : [],
        custom: Array.isArray(data.custom) ? data.custom : [],
      };
    }
    return { hidden: [], custom: [] };
  }

  setHomeGallery(value: unknown): void {
    this.state.homeGallery = value;
    this.save();
  }

  isFirstGuidePending(): boolean {
    return !this.state.firstGuideDone;
  }

  completeFirstGuide(): void {
    this.state.firstGuideDone = true;
    this.save();
  }
}
