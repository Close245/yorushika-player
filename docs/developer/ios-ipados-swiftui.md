# Yorushika Player · iOS / iPadOS 原生版（Swift + SwiftUI）

本目录 `ios/` 为纯原生 **Swift 5.9 + SwiftUI（iOS 17+ / iPadOS 17+）** 通用客户端，零 WebView、零第三方依赖，仅使用苹果官方框架（`SwiftUI`、`AVFoundation`、`MediaPlayer`、`UniformTypeIdentifiers`）。

## 设备自适应设计

- **iPhone（Compact）**：底部 5 Tab（首页 / 曲库 / 作品 / 歌单 / 设置）+ 悬浮迷你播放条 + 播放页（支持点击歌词卡展开全屏沉浸歌词栏）。
- **iPad（Regular）**：原生 `NavigationSplitView` 左侧边栏 + 双列作品网格 + 宽屏左右分栏播放页（左侧直角正方形封面与播放控制，右侧全高同步歌词）。

## 视觉与核心能力

- **4 套夜鹿主题**：默认 `Rain with Cappuccino`（暖米白底 `#F4EFE6` + 雾青卡片 `#E3ECEB` + 咖啡棕 `#7B4B2A`），支持切换 `稿纸晨雾`、`月光海`、`春日樱色`。
- **后台与锁屏播放**：`AVAudioSession(.playback)` + `AVPlayer` + `MPNowPlayingInfoCenter` / `MPRemoteCommandCenter`（支持息屏播放、锁屏封面进度、AirPods / 蓝牙切歌）。
- **本地文件与持久化**：通过 `.fileImporter` + Security-Scoped Bookmarks 持久授权访问本地 FLAC / MP3 / M4A / WAV 与 `.lrc` 歌词，状态原子保存于 `Application Support/YorushikaPlayer/state.json`。
- **统一体验**：全应用直角正方形专辑封面、无气泡框唱片内页风作品详情、Spotify 风格四宫格拼图歌单详情页、点击歌词行跳转进度、睡眠定时与记住播放进度。

## 在 macOS + Xcode 上构建与测试

```bash
# 1. 运行纯 Swift 核心单元测试（可在 macOS 终端直接跑）
cd ios
swift test

# 2. 使用 XcodeGen 生成 Xcode 工程并在 iPhone / iPad 模拟器运行
brew install xcodegen
xcodegen generate
open YorushikaPlayer.xcodeproj
```

> 说明：由于 iOS / iPadOS 编译与真机签名强依赖 macOS + Xcode，当前在 Linux 开发机上已完成完整代码编写与结构核查，尚未在 macOS Xcode 环境中执行真机/模拟器编译验证。
