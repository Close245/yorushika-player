import SwiftUI
import YorushikaCore

struct CatalogView: View {
    @Environment(\.yorushikaPalette) private var palette
    @Environment(\.horizontalSizeClass) private var sizeClass
    let store: YorushikaAppStore
    @Binding var selectedRelease: YorushikaRelease?

    var body: some View {
        if let release = selectedRelease {
            ReleaseDetailView(release: release, store: store) {
                selectedRelease = nil
            }
        } else {
            ScrollView {
                VStack(alignment: .leading, spacing: 14) {
                    Text("夜鹿作品目录")
                        .font(.system(.title, design: .serif).weight(.medium))
                        .foregroundStyle(palette.text)
                    Text("按发行作品翻阅曲目，已导入的本地同名歌曲会自动关联。")
                        .font(.subheadline)
                        .foregroundStyle(palette.muted)

                    let columns = sizeClass == .regular
                        ? [GridItem(.flexible(), spacing: 14), GridItem(.flexible(), spacing: 14)]
                        : [GridItem(.flexible())]

                    LazyVGrid(columns: columns, spacing: 12) {
                        ForEach(CatalogData.releases) { release in
                            let matchedCount = store.tracks.filter { $0.releaseId == release.id }.count
                            Button {
                                selectedRelease = release
                            } label: {
                                HStack(spacing: 14) {
                                    SquareCoverImage(assetName: release.coverAssetName, size: 76)
                                    VStack(alignment: .leading, spacing: 4) {
                                        Text(release.title)
                                            .font(.system(.headline, design: .serif))
                                            .foregroundStyle(palette.text)
                                            .lineLimit(1)
                                        Text("\(release.year) · \(release.kind) · \(release.tracks.count) 曲")
                                            .font(.caption)
                                            .foregroundStyle(palette.primary)
                                        Text(matchedCount > 0 ? "本机已匹配 \(matchedCount) 首" : release.description)
                                            .font(.caption)
                                            .foregroundStyle(palette.muted)
                                            .lineLimit(2)
                                    }
                                    Spacer(minLength: 0)
                                }
                                .padding(12)
                                .background(palette.surface)
                                .clipShape(RoundedRectangle(cornerRadius: 16, style: .continuous))
                            }
                            .buttonStyle(.plain)
                        }
                    }
                }
                .padding(18)
            }
            .background(palette.background.ignoresSafeArea())
        }
    }
}

/// 作品详情页：直角正方形实体唱片封面 + 无气泡框扁平曲目表（极细分割线）
struct ReleaseDetailView: View {
    @Environment(\.yorushikaPalette) private var palette
    let release: YorushikaRelease
    let store: YorushikaAppStore
    let onBack: () -> Void

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 16) {
                HStack(spacing: 10) {
                    Button(action: onBack) {
                        Image(systemName: "arrow.left")
                            .font(.title3)
                            .foregroundStyle(palette.text)
                    }
                    .buttonStyle(.plain)
                    Text("作品详情")
                        .font(.system(.headline, design: .serif))
                        .foregroundStyle(palette.text)
                    Spacer()
                }

                HStack(alignment: .top, spacing: 16) {
                    SquareCoverImage(assetName: release.coverAssetName, size: 116)
                    VStack(alignment: .leading, spacing: 6) {
                        Text(release.title)
                            .font(.system(.title2, design: .serif).weight(.semibold))
                            .foregroundStyle(palette.text)
                        Text("\(release.year) · \(release.kind)")
                            .font(.caption.weight(.medium))
                            .foregroundStyle(palette.primary)
                        Text(release.description)
                            .font(.subheadline)
                            .foregroundStyle(palette.muted)
                    }
                    Spacer(minLength: 0)
                }

                LazyVStack(spacing: 0) {
                    ForEach(Array(release.tracks.enumerated()), id: \.offset) { index, title in
                        let matched = store.tracks.first { $0.title.lowercased().contains(title.lowercased()) }
                        VStack(spacing: 0) {
                            HStack(spacing: 12) {
                                Text(String(format: "%02d", index + 1))
                                    .font(.caption.monospacedDigit())
                                    .foregroundStyle(palette.muted)
                                    .frame(width: 26, alignment: .leading)
                                VStack(alignment: .leading, spacing: 3) {
                                    Text(title)
                                        .font(.subheadline)
                                        .foregroundStyle(palette.text)
                                    Text(matched != nil ? "本机已匹配 · 点击播放" : "未在本地曲库中找到")
                                        .font(.caption)
                                        .foregroundStyle(matched != nil ? palette.primary : palette.muted)
                                }
                                Spacer()
                                if matched != nil {
                                    Image(systemName: "play.fill")
                                        .foregroundStyle(palette.primary)
                                }
                            }
                            .padding(.vertical, 13)
                            .contentShape(Rectangle())
                            .onTapGesture {
                                if let matched {
                                    store.playTrack(matched.id)
                                }
                            }

                            Divider().overlay(palette.outline.opacity(0.6))
                        }
                    }
                }
            }
            .padding(18)
        }
        .background(palette.background.ignoresSafeArea())
    }
}
