import XCTest
@testable import YorushikaCore

final class YorushikaCoreTests: XCTestCase {
    func testLyricsParserHandlesTimestampsOffsetAndEnhancedLrc() {
        let raw = """
        [offset:500]
        [00:01.00][00:10.00]花に亡霊
        [00:04.50]<00:04.50>夏を<00:05.20>待つ
        """
        let lines = LyricsParser.parse(raw)
        XCTAssertEqual(lines.count, 3)
        XCTAssertEqual(lines[0].timeSeconds ?? -1, 1.5, accuracy: 0.01)
        XCTAssertEqual(lines[0].text, "花に亡霊")
        XCTAssertEqual(lines[1].timeSeconds ?? -1, 5.0, accuracy: 0.01)
        XCTAssertEqual(lines[1].text, "夏を待つ")
        XCTAssertEqual(lines[2].timeSeconds ?? -1, 10.5, accuracy: 0.01)

        XCTAssertEqual(LyricsParser.activeLineIndex(in: lines, positionSeconds: 2.0), 0)
        XCTAssertEqual(LyricsParser.activeLineIndex(in: lines, positionSeconds: 6.0), 1)
        XCTAssertEqual(LyricsParser.activeLineIndex(in: lines, positionSeconds: 11.0), 2)
        XCTAssertEqual(LyricsParser.formatTimestamp(185), "3:05")
    }

    func testCatalogMatchesOfficialYorushikaReleases() {
        XCTAssertEqual(CatalogData.matchReleaseId(for: "ヨルシカ - 春泥棒"), "creation")
        XCTAssertEqual(CatalogData.matchReleaseId(for: "花に亡霊"), "plagiarism")
        XCTAssertEqual(CatalogData.matchReleaseId(for: "ノーチラス"), "elma")
        XCTAssertEqual(CatalogData.matchReleaseId(for: "451"), "magic-lantern")
        XCTAssertNil(CatalogData.matchReleaseId(for: "Unknown Track"))
    }

    func testPersistedAppStateRoundTripCodable() throws {
        let state = PersistedAppState(
            tracks: [MediaTrack(id: "t1", title: "春泥棒", filePath: "file:///music/1.flac", liked: true, releaseId: "creation")],
            playlists: [Playlist(id: "p1", name: "雨天散步", description: "通勤", trackIds: ["t1"])],
            themePreset: .rainCappuccino,
            playbackMode: .repeatOne,
            rememberProgress: true,
            portraitDefaultPage: .lyrics,
            lyricFontScale: .large,
            lastTrackId: "t1",
            lastPositionSeconds: 42.5
        )
        let data = try JSONEncoder().encode(state)
        let decoded = try JSONDecoder().decode(PersistedAppState.self, from: data)
        XCTAssertEqual(decoded, state)
    }
}
