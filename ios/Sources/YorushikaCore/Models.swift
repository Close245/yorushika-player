import Foundation

public enum PlaybackMode: String, CaseIterable, Codable, Sendable {
    case sequential
    case repeatAll
    case repeatOne
    case shuffle

    public var label: String {
        switch self {
        case .sequential: return "顺序播放"
        case .repeatAll: return "列表循环"
        case .repeatOne: return "单曲循环"
        case .shuffle: return "随机播放"
        }
    }

    public var systemImage: String {
        switch self {
        case .sequential: return "arrow.right"
        case .repeatAll: return "repeat"
        case .repeatOne: return "repeat.1"
        case .shuffle: return "shuffle"
        }
    }

    public func next() -> PlaybackMode {
        let all = Self.allCases
        let idx = all.firstIndex(of: self) ?? 0
        return all[(idx + 1) % all.count]
    }
}

public enum ThemePreset: String, CaseIterable, Codable, Identifiable, Sendable {
    case rainCappuccino
    case paperLight
    case moonlightDark
    case sakuraSpring

    public var id: String { rawValue }

    public var label: String {
        switch self {
        case .rainCappuccino: return "Rain with Cappuccino"
        case .paperLight: return "稿纸晨雾"
        case .moonlightDark: return "月光海"
        case .sakuraSpring: return "春日樱色"
        }
    }

    public var subtitle: String {
        switch self {
        case .rainCappuccino: return "浅色 · 奶咖雨雾"
        case .paperLight: return "浅色 · 温暖信纸"
        case .moonlightDark: return "深色 · 静谧夜色"
        case .sakuraSpring: return "浅色 · 柔粉花瓣"
        }
    }
}

public enum PortraitDefaultPage: String, CaseIterable, Codable, Sendable {
    case auto = "自动"
    case cover = "封面"
    case lyrics = "歌词"

    public func next() -> PortraitDefaultPage {
        let all = Self.allCases
        let idx = all.firstIndex(of: self) ?? 0
        return all[(idx + 1) % all.count]
    }
}

public enum LyricFontScale: String, CaseIterable, Codable, Sendable {
    case compact = "紧凑"
    case standard = "标准"
    case large = "较大"

    public func next() -> LyricFontScale {
        let all = Self.allCases
        let idx = all.firstIndex(of: self) ?? 0
        return all[(idx + 1) % all.count]
    }
}

public enum AppTab: String, CaseIterable, Identifiable, Hashable, Sendable {
    case home
    case library
    case catalog
    case playlists
    case settings

    public var id: String { rawValue }

    public var label: String {
        switch self {
        case .home: return "首页"
        case .library: return "曲库"
        case .catalog: return "作品"
        case .playlists: return "歌单"
        case .settings: return "设置"
        }
    }

    public var systemImage: String {
        switch self {
        case .home: return "house"
        case .library: return "music.note.list"
        case .catalog: return "opticaldisc"
        case .playlists: return "text.badge.plus"
        case .settings: return "gearshape"
        }
    }
}

public struct MediaTrack: Identifiable, Codable, Equatable, Sendable {
    public let id: String
    public var title: String
    public var artist: String
    public var album: String
    public var filePath: String
    public var bookmarkData: Data?
    public var durationSeconds: Double
    public var liked: Bool
    public var releaseId: String?
    public var addedAt: Date

    public init(
        id: String = UUID().uuidString,
        title: String,
        artist: String = "ヨルシカ",
        album: String = "",
        filePath: String,
        bookmarkData: Data? = nil,
        durationSeconds: Double = 240,
        liked: Bool = false,
        releaseId: String? = nil,
        addedAt: Date = Date()
    ) {
        self.id = id
        self.title = title
        self.artist = artist
        self.album = album
        self.filePath = filePath
        self.bookmarkData = bookmarkData
        self.durationSeconds = durationSeconds
        self.liked = liked
        self.releaseId = releaseId
        self.addedAt = addedAt
    }
}

public struct Playlist: Identifiable, Codable, Equatable, Sendable {
    public let id: String
    public var name: String
    public var description: String
    public var trackIds: [String]
    public var createdAt: Date

    public init(
        id: String = UUID().uuidString,
        name: String,
        description: String = "",
        trackIds: [String] = [],
        createdAt: Date = Date()
    ) {
        self.id = id
        self.name = name
        self.description = description
        self.trackIds = trackIds
        self.createdAt = createdAt
    }
}

public struct LyricLine: Identifiable, Codable, Equatable, Sendable {
    public let id: String
    public let timeSeconds: Double?
    public let text: String

    public init(id: String = UUID().uuidString, timeSeconds: Double?, text: String) {
        self.id = id
        self.timeSeconds = timeSeconds
        self.text = text
    }
}

public struct LyricsData: Codable, Equatable, Sendable {
    public let trackId: String
    public var offsetSeconds: Double
    public var rawLrc: String
    public var lines: [LyricLine]

    public init(trackId: String, offsetSeconds: Double = 0, rawLrc: String = "", lines: [LyricLine] = []) {
        self.trackId = trackId
        self.offsetSeconds = offsetSeconds
        self.rawLrc = rawLrc
        self.lines = lines
    }
}

public struct YorushikaRelease: Identifiable, Hashable, Sendable {
    public let id: String
    public let title: String
    public let romaji: String
    public let year: String
    public let kind: String
    public let description: String
    public let coverAssetName: String
    public let tracks: [String]

    public init(
        id: String,
        title: String,
        romaji: String,
        year: String,
        kind: String,
        description: String,
        coverAssetName: String,
        tracks: [String]
    ) {
        self.id = id
        self.title = title
        self.romaji = romaji
        self.year = year
        self.kind = kind
        self.description = description
        self.coverAssetName = coverAssetName
        self.tracks = tracks
    }
}

public struct PersistedAppState: Codable, Equatable, Sendable {
    public var tracks: [MediaTrack]
    public var playlists: [Playlist]
    public var lyricsByTrackId: [String: LyricsData]
    public var themePreset: ThemePreset
    public var playbackMode: PlaybackMode
    public var rememberProgress: Bool
    public var portraitDefaultPage: PortraitDefaultPage
    public var lyricFontScale: LyricFontScale
    public var lastTrackId: String?
    public var lastPositionSeconds: Double

    public init(
        tracks: [MediaTrack] = [],
        playlists: [Playlist] = [],
        lyricsByTrackId: [String: LyricsData] = [:],
        themePreset: ThemePreset = .rainCappuccino,
        playbackMode: PlaybackMode = .repeatAll,
        rememberProgress: Bool = true,
        portraitDefaultPage: PortraitDefaultPage = .auto,
        lyricFontScale: LyricFontScale = .standard,
        lastTrackId: String? = nil,
        lastPositionSeconds: Double = 0
    ) {
        self.tracks = tracks
        self.playlists = playlists
        self.lyricsByTrackId = lyricsByTrackId
        self.themePreset = themePreset
        self.playbackMode = playbackMode
        self.rememberProgress = rememberProgress
        self.portraitDefaultPage = portraitDefaultPage
        self.lyricFontScale = lyricFontScale
        self.lastTrackId = lastTrackId
        self.lastPositionSeconds = lastPositionSeconds
    }
}
