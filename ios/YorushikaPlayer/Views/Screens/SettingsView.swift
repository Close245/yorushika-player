import SwiftUI
import YorushikaCore

/// Rain with Cappuccino 分组卡片设置页
struct SettingsView: View {
    @Environment(\.yorushikaPalette) private var palette
    @Bindable var store: YorushikaAppStore
    @State private var themeExpanded = false

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 18) {
                HStack(spacing: 12) {
                    Button {
                        store.activeTab = .home
                    } label: {
                        Image(systemName: "arrow.left")
                            .font(.title3)
                            .foregroundStyle(palette.text)
                    }
                    .buttonStyle(.plain)
                    Text("设置")
                        .font(.system(.title2, design: .serif).weight(.medium))
                        .foregroundStyle(palette.text)
                    Spacer()
                }
                .padding(.vertical, 4)

                SettingsGroup(title: "播放") {
                    HStack(spacing: 12) {
                        VStack(alignment: .leading, spacing: 4) {
                            Text("记住播放进度")
                                .font(.system(.headline, design: .serif).weight(.medium))
                                .foregroundStyle(palette.text)
                            Text("下次打开时从原位置待播，不会自动播放。")
                                .font(.subheadline)
                                .foregroundStyle(palette.muted)
                        }
                        Spacer()
                        Toggle("", isOn: Binding(
                            get: { store.rememberProgress },
                            set: { store.setRememberProgress($0) }
                        ))
                        .labelsHidden()
                        .tint(palette.primary)
                    }
                    .padding(.horizontal, 18)
                    .padding(.vertical, 14)

                    SettingsDivider()

                    SettingsNavRow(
                        title: "睡眠定时",
                        subtitle: store.sleepTimerMinutes == 0 ? "未开启" : "\(store.sleepTimerMinutes) 分钟后停止",
                        action: { store.cycleSleepTimer() }
                    )

                    SettingsDivider()

                    SettingsNavRow(
                        title: "默认播放模式",
                        subtitle: store.playbackMode.label,
                        action: { store.cyclePlaybackMode() }
                    )
                }

                SettingsGroup(title: "歌词与显示") {
                    SettingsNavRow(
                        title: "竖屏默认页",
                        subtitle: store.portraitDefaultPage.rawValue,
                        action: { store.cyclePortraitDefaultPage() }
                    )
                    SettingsDivider()
                    SettingsNavRow(
                        title: "普通歌词字号",
                        subtitle: store.lyricFontScale.rawValue,
                        action: { store.cycleLyricFontScale() }
                    )
                }

                SettingsGroup(title: "本地曲库") {
                    SettingsNavRow(
                        title: "刷新 FLAC 标签与封面",
                        subtitle: "只读已导入副本，不修改音频或歌单。",
                        action: { store.refreshLocalMetadata() }
                    )
                }

                SettingsGroup(title: "外观") {
                    SettingsNavRow(
                        title: "主题",
                        subtitle: store.themePreset.label,
                        action: { themeExpanded.toggle() }
                    )
                    if themeExpanded {
                        ForEach(ThemePreset.allCases) { preset in
                            SettingsDivider()
                            let selected = store.themePreset == preset
                            Button {
                                store.setThemePreset(preset)
                                themeExpanded = false
                            } label: {
                                HStack {
                                    VStack(alignment: .leading, spacing: 2) {
                                        Text(preset.label)
                                            .font(.system(.subheadline, design: .serif))
                                            .foregroundStyle(selected ? palette.primary : palette.text)
                                        Text(preset.subtitle)
                                            .font(.caption)
                                            .foregroundStyle(palette.muted)
                                    }
                                    Spacer()
                                    if selected {
                                        Image(systemName: "checkmark")
                                            .foregroundStyle(palette.primary)
                                    }
                                }
                                .padding(.horizontal, 22)
                                .padding(.vertical, 13)
                            }
                            .buttonStyle(.plain)
                        }
                    }
                }
            }
            .padding(16)
        }
        .background(palette.background.ignoresSafeArea())
    }
}

private struct SettingsGroup<Content: View>: View {
    @Environment(\.yorushikaPalette) private var palette
    let title: String
    @ViewBuilder let content: Content

    var body: some View {
        VStack(alignment: .leading, spacing: 8) {
            Text(title)
                .font(.system(.subheadline, design: .serif))
                .foregroundStyle(palette.muted)
                .padding(.leading, 6)

            VStack(spacing: 0) {
                content
            }
            .background(palette.surface)
            .clipShape(RoundedRectangle(cornerRadius: 18, style: .continuous))
        }
    }
}

private struct SettingsDivider: View {
    @Environment(\.yorushikaPalette) private var palette
    var body: some View {
        Divider()
            .overlay(palette.outline.opacity(0.7))
            .padding(.horizontal, 18)
    }
}

private struct SettingsNavRow: View {
    @Environment(\.yorushikaPalette) private var palette
    let title: String
    let subtitle: String
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            HStack {
                VStack(alignment: .leading, spacing: 4) {
                    Text(title)
                        .font(.system(.headline, design: .serif).weight(.medium))
                        .foregroundStyle(palette.text)
                    Text(subtitle)
                        .font(.subheadline)
                        .foregroundStyle(palette.muted)
                }
                Spacer()
                Image(systemName: "chevron.right")
                    .font(.footnote.weight(.semibold))
                    .foregroundStyle(palette.muted)
            }
            .padding(.horizontal, 18)
            .padding(.vertical, 15)
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
    }
}
