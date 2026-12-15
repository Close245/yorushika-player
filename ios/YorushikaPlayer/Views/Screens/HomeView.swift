import SwiftUI
import YorushikaCore

struct HomeView: View {
    @Environment(\.yorushikaPalette) private var palette
    @Environment(\.horizontalSizeClass) private var sizeClass
    let store: YorushikaAppStore
    let onImportAudio: () -> Void
    let onOpenRelease: (YorushikaRelease) -> Void

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 20) {
                HStack(spacing: 12) {
                    Image("ic_elma")
                        .resizable()
                        .scaledToFill()
                        .frame(width: 42, height: 42)
                        .clipShape(Circle())
                    VStack(alignment: .leading, spacing: 2) {
                        Text("Yorushika")
                            .font(.system(.title2, design: .serif).weight(.semibold))
                            .foregroundStyle(palette.text)
                        Text("为喜欢的声音留一个位置")
                            .font(.caption)
                            .foregroundStyle(palette.muted)
                    }
                    Spacer()
                }

                VStack(alignment: .leading, spacing: 10) {
                    Text("让故事，在旋律里继续")
                        .font(.system(.title, design: .serif).weight(.medium))
                        .foregroundStyle(palette.text)
                    Text("本地音乐优先，支持后台锁屏播放、LRC 同步歌词与夜鹿作品目录归类。")
                        .font(.subheadline)
                        .foregroundStyle(palette.muted)

                    HStack(spacing: 10) {
                        Button(action: onImportAudio) {
                            Label("导入本地音乐", systemImage: "plus")
                                .font(.subheadline.weight(.medium))
                                .padding(.horizontal, 16)
                                .padding(.vertical, 10)
                                .background(palette.primary)
                                .foregroundStyle(palette.onPrimary)
                                .clipShape(Capsule())
                        }
                        .buttonStyle(.plain)

                        Button {
                            store.activeTab = .library
                            store.libraryFavoritesOnly = true
                        } label: {
                            Label("我喜欢 (\(store.likedTracks.count))", systemImage: "heart.fill")
                                .font(.subheadline.weight(.medium))
                                .padding(.horizontal, 14)
                                .padding(.vertical, 10)
                                .foregroundStyle(palette.primary)
                                .overlay(Capsule().stroke(palette.outline, lineWidth: 1))
                        }
                        .buttonStyle(.plain)
                    }
                    .padding(.top, 4)
                }
                .padding(20)
                .frame(maxWidth: .infinity, alignment: .leading)
                .background(palette.surface)
                .clipShape(RoundedRectangle(cornerRadius: 20, style: .continuous))

                HStack(spacing: 10) {
                    StatCard(title: "本地曲目", value: "\(store.tracks.count)")
                    StatCard(title: "个人歌单", value: "\(store.playlists.count)")
                    StatCard(title: "收录专辑", value: "\(CatalogData.releases.count)")
                }

                VStack(alignment: .leading, spacing: 12) {
                    Text("夜鹿作品选集")
                        .font(.system(.headline, design: .serif))
                        .foregroundStyle(palette.text)

                    if sizeClass == .regular {
                        LazyVGrid(columns: [GridItem(.adaptive(minimum: 160), spacing: 14)], spacing: 14) {
                            ForEach(CatalogData.releases) { release in
                                ReleaseCard(release: release, onTap: { onOpenRelease(release) })
                            }
                        }
                    } else {
                        ScrollView(.horizontal, showsIndicators: false) {
                            HStack(spacing: 12) {
                                ForEach(CatalogData.releases) { release in
                                    ReleaseCard(release: release, onTap: { onOpenRelease(release) })
                                        .frame(width: 148)
                                }
                            }
                        }
                    }
                }

                VStack(alignment: .leading, spacing: 10) {
                    Text(store.tracks.isEmpty ? "开始你的本地收藏" : "最近添加")
                        .font(.system(.headline, design: .serif))
                        .foregroundStyle(palette.text)

                    if store.tracks.isEmpty {
                        Text("尚未导入本地歌曲，点击上方「导入本地音乐」选择 FLAC / MP3 / M4A / WAV 文件。")
                            .font(.subheadline)
                            .foregroundStyle(palette.muted)
                            .padding(18)
                            .frame(maxWidth: .infinity, alignment: .leading)
                            .background(palette.surface)
                            .clipShape(RoundedRectangle(cornerRadius: 16, style: .continuous))
                    } else {
                        ForEach(Array(store.tracks.suffix(5).reversed())) { track in
                            Button {
                                store.playTrack(track.id)
                            } label: {
                                HStack {
                                    VStack(alignment: .leading, spacing: 2) {
                                        Text(track.title)
                                            .font(.subheadline.weight(.medium))
                                            .foregroundStyle(palette.text)
                                            .lineLimit(1)
                                        Text(track.artist)
                                            .font(.caption)
                                            .foregroundStyle(palette.muted)
                                    }
                                    Spacer()
                                    Image(systemName: "play.fill")
                                        .foregroundStyle(palette.primary)
                                }
                                .padding(.horizontal, 14)
                                .padding(.vertical, 12)
                                .background(palette.surface)
                                .clipShape(RoundedRectangle(cornerRadius: 14, style: .continuous))
                            }
                            .buttonStyle(.plain)
                        }
                    }
                }
            }
            .padding(18)
        }
        .background(palette.background.ignoresSafeArea())
    }
}

private struct StatCard: View {
    @Environment(\.yorushikaPalette) private var palette
    let title: String
    let value: String

    var body: some View {
        VStack(alignment: .leading, spacing: 4) {
            Text(value)
                .font(.system(.title2, design: .serif).weight(.semibold))
                .foregroundStyle(palette.primary)
            Text(title)
                .font(.caption)
                .foregroundStyle(palette.muted)
        }
        .padding(12)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(palette.surface)
        .clipShape(RoundedRectangle(cornerRadius: 14, style: .continuous))
    }
}

private struct ReleaseCard: View {
    @Environment(\.yorushikaPalette) private var palette
    let release: YorushikaRelease
    let onTap: () -> Void

    var body: some View {
        Button(action: onTap) {
            VStack(alignment: .leading, spacing: 8) {
                SquareCoverImage(assetName: release.coverAssetName, size: 128)
                Text(release.title)
                    .font(.subheadline.weight(.medium))
                    .foregroundStyle(palette.text)
                    .lineLimit(1)
                Text("\(release.year) · \(release.tracks.count) 曲")
                    .font(.caption)
                    .foregroundStyle(palette.muted)
            }
            .padding(10)
            .background(palette.surface)
            .clipShape(RoundedRectangle(cornerRadius: 14, style: .continuous))
        }
        .buttonStyle(.plain)
    }
}
