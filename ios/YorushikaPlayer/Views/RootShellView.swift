import SwiftUI
import UniformTypeIdentifiers
import YorushikaCore

struct RootShellView: View {
    @Environment(\.horizontalSizeClass) private var sizeClass
    @Bindable var store: YorushikaAppStore
    @State private var selectedRelease: YorushikaRelease?
    @State private var importingAudio = false
    @State private var importingLyrics = false

    private var palette: YorushikaPalette {
        .forPreset(store.themePreset)
    }

    var body: some View {
        Group {
            if sizeClass == .regular {
                // iPadOS 原生侧边栏分栏壳层
                NavigationSplitView {
                    List(AppTab.allCases, selection: Binding(
                        get: { store.activeTab },
                        set: { if let tab = $0 { store.activeTab = tab } }
                    )) { tab in
                        Label(tab.label, systemImage: tab.systemImage)
                            .tag(tab)
                    }
                    .navigationTitle("Yorushika")
                } detail: {
                    VStack(spacing: 0) {
                        activePageView
                            .frame(maxWidth: .infinity, maxHeight: .infinity)
                        MiniPlayerBar(store: store)
                    }
                    .background(palette.background.ignoresSafeArea())
                }
            } else {
                // iOS 竖屏底部 5 Tab + 悬浮迷你播放条
                VStack(spacing: 0) {
                    activePageView
                        .frame(maxWidth: .infinity, maxHeight: .infinity)
                    MiniPlayerBar(store: store)
                    HStack {
                        ForEach(AppTab.allCases) { tab in
                            let selected = store.activeTab == tab
                            Button {
                                store.activeTab = tab
                            } label: {
                                VStack(spacing: 4) {
                                    Image(systemName: tab.systemImage)
                                        .font(.system(size: 18))
                                    Text(tab.label)
                                        .font(.caption2)
                                }
                                .foregroundStyle(selected ? palette.primary : palette.muted)
                                .frame(maxWidth: .infinity)
                                .padding(.vertical, 8)
                            }
                            .buttonStyle(.plain)
                        }
                    }
                    .padding(.horizontal, 6)
                    .background(palette.surface.opacity(0.95))
                }
                .background(palette.background.ignoresSafeArea())
            }
        }
        .environment(\.yorushikaPalette, palette)
        .preferredColorScheme(palette.colorScheme)
        .fullScreenCover(isPresented: $store.nowPlayingPresented) {
            NowPlayingView(store: store, onImportLyrics: { importingLyrics = true })
                .environment(\.yorushikaPalette, palette)
                .preferredColorScheme(palette.colorScheme)
        }
        .fileImporter(
            isPresented: $importingAudio,
            allowedContentTypes: [.audio],
            allowsMultipleSelection: true
        ) { result in
            if case .success(let urls) = result {
                store.importAudioURLs(urls)
            }
        }
        .fileImporter(
            isPresented: $importingLyrics,
            allowedContentTypes: [.plainText, .data],
            allowsMultipleSelection: false
        ) { result in
            if case .success(let urls) = result, let first = urls.first {
                store.importLyricsURL(first)
            }
        }
    }

    @ViewBuilder
    private var activePageView: some View {
        switch store.activeTab {
        case .home:
            HomeView(
                store: store,
                onImportAudio: { importingAudio = true },
                onOpenRelease: { release in
                    selectedRelease = release
                    store.activeTab = .catalog
                }
            )
        case .library:
            LibraryView(store: store, onImportAudio: { importingAudio = true })
        case .catalog:
            CatalogView(store: store, selectedRelease: $selectedRelease)
        case .playlists:
            PlaylistsView(store: store)
        case .settings:
            SettingsView(store: store)
        }
    }
}
