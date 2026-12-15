import Foundation
import Observation
import YorushikaCore

@MainActor
@Observable
public final class YorushikaAppStore {
    public var activeTab: AppTab = .home
    public var tracks: [MediaTrack] = []
    public var playlists: [Playlist] = []
    public var lyricsByTrackId: [String: LyricsData] = [:]

    public var currentTrackId: String?
    public var queueIds: [String] = []
    public var isPlaying: Bool = false
    public var positionSeconds: Double = 0
    public var durationSeconds: Double = 0

    public var playbackMode: PlaybackMode = .repeatAll
    public var themePreset: ThemePreset = .rainCappuccino
    public var rememberProgress: Bool = true
    public var sleepTimerMinutes: Int = 0
    public var portraitDefaultPage: PortraitDefaultPage = .auto
    public var lyricFontScale: LyricFontScale = .standard

    public var nowPlayingPresented: Bool = false
    public var libraryQuery: String = ""
    public var libraryFavoritesOnly: Bool = false
    public var statusMessage: String?

    private let engine: AudioPlaybackEngine
    private let stateFileURL: URL
    private var sleepTimerTask: Task<Void, Never>?

    public init(engine: AudioPlaybackEngine = AudioPlaybackEngine(), stateFileURL: URL? = nil) {
        self.engine = engine
        if let stateFileURL {
            self.stateFileURL = stateFileURL
        } else {
            let support = FileManager.default.urls(for: .applicationSupportDirectory, in: .userDomainMask).first
                ?? FileManager.default.temporaryDirectory
            let folder = support.appendingPathComponent("YorushikaPlayer", isDirectory: true)
            try? FileManager.default.createDirectory(at: folder, withIntermediateDirectories: true)
            self.stateFileURL = folder.appendingPathComponent("state.json")
        }
        loadPersistedState()
        bindEngineCallbacks()
    }

    public var currentTrack: MediaTrack? {
        guard let currentTrackId else { return nil }
        return tracks.first { $0.id == currentTrackId }
    }

    public var currentLyrics: LyricsData? {
        guard let currentTrackId else { return nil }
        return lyricsByTrackId[currentTrackId]
    }

    public var likedTracks: [MediaTrack] {
        tracks.filter(\.liked)
    }

    public var filteredTracks: [MediaTrack] {
        let q = libraryQuery.trimmingCharacters(in: .whitespacesAndNewlines).lowercased()
        return tracks.filter { track in
            (!libraryFavoritesOnly || track.liked) &&
            (q.isEmpty ||
                track.title.lowercased().contains(q) ||
                track.artist.lowercased().contains(q) ||
                track.album.lowercased().contains(q))
        }
    }

    private func bindEngineCallbacks() {
        engine.onProgress = { [weak self] pos, dur, playing in
            guard let self else { return }
            self.positionSeconds = pos
            if dur > 0 { self.durationSeconds = dur }
            self.isPlaying = playing
        }
        engine.onTrackEnded = { [weak self] in
            self?.skipNext()
        }
        engine.onRemotePlayPause = { [weak self] in
            self?.togglePlayPause()
        }
        engine.onRemoteNext = { [weak self] in
            self?.skipNext()
        }
        engine.onRemotePrevious = { [weak self] in
            self?.skipPrevious()
        }
        engine.onRemoteSeek = { [weak self] target in
            self?.seek(to: target)
        }
    }

    private func loadPersistedState() {
        guard let data = try? Data(contentsOf: stateFileURL),
              let saved = try? JSONDecoder().decode(PersistedAppState.self, from: data) else {
            return
        }
        tracks = saved.tracks
        playlists = saved.playlists
        lyricsByTrackId = saved.lyricsByTrackId
        themePreset = saved.themePreset
        playbackMode = saved.playbackMode
        rememberProgress = saved.rememberProgress
        portraitDefaultPage = saved.portraitDefaultPage
        lyricFontScale = saved.lyricFontScale

        if saved.rememberProgress,
           let lastId = saved.lastTrackId,
           let restored = tracks.first(where: { $0.id == lastId }) {
            currentTrackId = restored.id
            queueIds = tracks.map(\.id)
            positionSeconds = saved.lastPositionSeconds
            durationSeconds = restored.durationSeconds
            isPlaying = false
            engine.load(track: restored, startAt: saved.lastPositionSeconds, autoPlay: false)
        }
    }

    public func persist() {
        let snapshot = PersistedAppState(
            tracks: tracks,
            playlists: playlists,
            lyricsByTrackId: lyricsByTrackId,
            themePreset: themePreset,
            playbackMode: playbackMode,
            rememberProgress: rememberProgress,
            portraitDefaultPage: portraitDefaultPage,
            lyricFontScale: lyricFontScale,
            lastTrackId: rememberProgress ? currentTrackId : nil,
            lastPositionSeconds: rememberProgress ? positionSeconds : 0
        )
        if let encoded = try? JSONEncoder().encode(snapshot) {
            try? encoded.write(to: stateFileURL, options: [.atomic])
        }
    }

    public func importAudioURLs(_ urls: [URL]) {
        guard !urls.isEmpty else { return }
        var addedCount = 0
        for url in urls {
            let scoped = url.startAccessingSecurityScopedResource()
            defer { if scoped { url.stopAccessingSecurityScopedResource() } }

            let bookmark = try? url.bookmarkData(options: [], includingResourceValuesForKeys: nil, relativeTo: nil)
            let baseName = url.deletingPathExtension().lastPathComponent.trimmingCharacters(in: .whitespacesAndNewlines)
            let title = baseName.isEmpty ? "未命名曲目" : baseName
            let track = MediaTrack(
                title: title,
                artist: "ヨルシカ",
                filePath: url.absoluteString,
                bookmarkData: bookmark,
                durationSeconds: 240,
                releaseId: CatalogData.matchReleaseId(for: title)
            )
            tracks.append(track)
            addedCount += 1
        }
        statusMessage = "已导入 \(addedCount) 首本地音频"
        persist()
    }

    public func deleteTrack(_ trackId: String) {
        tracks.removeAll { $0.id == trackId }
        for index in playlists.indices {
            playlists[index].trackIds.removeAll { $0 == trackId }
        }
        queueIds.removeAll { $0 == trackId }
        if currentTrackId == trackId {
            currentTrackId = nil
            isPlaying = false
            engine.setPlaying(false)
        }
        statusMessage = "已从曲库移除"
        persist()
    }

    public func toggleLike(_ trackId: String) {
        guard let idx = tracks.firstIndex(where: { $0.id == trackId }) else { return }
        tracks[idx].liked.toggle()
        persist()
    }

    public func playTrack(_ trackId: String, queue: [String]? = nil) {
        guard let track = tracks.first(where: { $0.id == trackId }) else { return }
        currentTrackId = track.id
        queueIds = queue ?? tracks.map(\.id)
        positionSeconds = 0
        durationSeconds = track.durationSeconds > 0 ? track.durationSeconds : 240
        isPlaying = true
        engine.load(track: track, startAt: 0, autoPlay: true)
        persist()
    }

    public func togglePlayPause() {
        if currentTrackId == nil {
            if let first = tracks.first {
                playTrack(first.id)
            }
            return
        }
        isPlaying.toggle()
        engine.setPlaying(isPlaying)
        persist()
    }

    public func skipNext() {
        let queue = queueIds.isEmpty ? tracks.map(\.id) : queueIds
        guard !queue.isEmpty else { return }
        let idx = currentTrackId.flatMap { queue.firstIndex(of: $0) } ?? -1
        let nextId: String
        switch playbackMode {
        case .repeatOne:
            nextId = currentTrackId ?? queue[0]
        case .shuffle:
            nextId = queue.filter { $0 != currentTrackId }.randomElement() ?? queue[0]
        case .repeatAll:
            nextId = queue[(idx + 1) % queue.count]
        case .sequential:
            if idx + 1 < queue.count {
                nextId = queue[idx + 1]
            } else {
                isPlaying = false
                engine.setPlaying(false)
                return
            }
        }
        playTrack(nextId, queue: queue)
    }

    public func skipPrevious() {
        let queue = queueIds.isEmpty ? tracks.map(\.id) : queueIds
        guard !queue.isEmpty else { return }
        let idx = currentTrackId.flatMap { queue.firstIndex(of: $0) } ?? 0
        let prevId = queue[(idx - 1 + queue.count) % queue.count]
        playTrack(prevId, queue: queue)
    }

    public func seek(to seconds: Double) {
        let clamped = min(max(0, seconds), max(1, durationSeconds))
        positionSeconds = clamped
        engine.seek(to: clamped)
        persist()
    }

    public func createPlaylist(name: String, description: String = "") {
        let clean = name.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !clean.isEmpty else { return }
        playlists.append(Playlist(name: clean, description: description.trimmingCharacters(in: .whitespacesAndNewlines)))
        statusMessage = "已创建歌单「\(clean)」"
        persist()
    }

    public func deletePlaylist(_ playlistId: String) {
        playlists.removeAll { $0.id == playlistId }
        statusMessage = "已删除歌单"
        persist()
    }

    public func addTrack(_ trackId: String, to playlistId: String) {
        guard let idx = playlists.firstIndex(where: { $0.id == playlistId }) else { return }
        if !playlists[idx].trackIds.contains(trackId) {
            playlists[idx].trackIds.append(trackId)
            statusMessage = "已加入歌单「\(playlists[idx].name)」"
            persist()
        }
    }

    public func removeTrack(_ trackId: String, from playlistId: String) {
        guard let idx = playlists.firstIndex(where: { $0.id == playlistId }) else { return }
        playlists[idx].trackIds.removeAll { $0 == trackId }
        persist()
    }

    public func importLyricsURL(_ url: URL) {
        guard let currentTrackId else { return }
        let scoped = url.startAccessingSecurityScopedResource()
        defer { if scoped { url.stopAccessingSecurityScopedResource() } }
        guard let raw = try? String(contentsOf: url, encoding: .utf8) else { return }
        let lines = LyricsParser.parse(raw)
        lyricsByTrackId[currentTrackId] = LyricsData(trackId: currentTrackId, offsetSeconds: 0, rawLrc: raw, lines: lines)
        statusMessage = "已导入歌词（\(lines.count) 行）"
        persist()
    }

    public func adjustLyricsOffset(by deltaSeconds: Double) {
        guard let currentTrackId, var existing = lyricsByTrackId[currentTrackId] else { return }
        existing.offsetSeconds += deltaSeconds
        lyricsByTrackId[currentTrackId] = existing
        persist()
    }

    public func cyclePlaybackMode() {
        playbackMode = playbackMode.next()
        statusMessage = "播放模式：\(playbackMode.label)"
        persist()
    }

    public func cycleSleepTimer() {
        let steps = [0, 15, 30, 45, 60]
        let next = steps[((steps.firstIndex(of: sleepTimerMinutes) ?? 0) + 1) % steps.count]
        sleepTimerMinutes = next
        sleepTimerTask?.cancel()
        if next > 0 {
            statusMessage = "睡眠定时：\(next) 分钟后停止"
            sleepTimerTask = Task { [weak self] in
                try? await Task.sleep(for: .seconds(next * 60))
                guard !Task.isCancelled else { return }
                await MainActor.run {
                    self?.isPlaying = false
                    self?.engine.setPlaying(false)
                    self?.sleepTimerMinutes = 0
                    self?.statusMessage = "睡眠定时已到达，已自动暂停播放"
                }
            }
        } else {
            statusMessage = "睡眠定时已关闭"
        }
    }

    public func cyclePortraitDefaultPage() {
        portraitDefaultPage = portraitDefaultPage.next()
        persist()
    }

    public func cycleLyricFontScale() {
        lyricFontScale = lyricFontScale.next()
        persist()
    }

    public func setThemePreset(_ preset: ThemePreset) {
        themePreset = preset
        persist()
    }

    public func setRememberProgress(_ enabled: Bool) {
        rememberProgress = enabled
        persist()
    }

    public func refreshLocalMetadata() {
        for idx in tracks.indices {
            if tracks[idx].releaseId == nil {
                tracks[idx].releaseId = CatalogData.matchReleaseId(for: tracks[idx].title)
            }
        }
        statusMessage = "已刷新 \(tracks.count) 首本地曲目标签与封面关联"
        persist()
    }
}
