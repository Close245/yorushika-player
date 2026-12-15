# Android Phase 1 原型说明

本目录与 `src/mobile/`、`android/` 对应 Issue #16 中的 **Phase 0 + Phase 1（Android 本地优先）** 技术原型，复用现有 `src/desktop/` 与 `src/shared/` 渲染与业务逻辑，对现有 Windows / Linux 桌面版零侵入。

## 架构概览

1. **宿主桥接层（`src/mobile/storage.ts`、`src/mobile/android-bridge.ts`）**
   - 在非 Electron 环境下为 `window.*` 注入与 `src/main/preload.ts` 一致的接口契约（`library`、`collection`、`appearance` 等）。
   - 本地曲库、歌单、收藏、歌词、封面与目录归属由 `MobileStateStore` 持久化；导入文件优先调用 Capacitor 原生 `YorushikaAudio.pickMedia`（SAF `ACTION_OPEN_DOCUMENT` 持久授权），在普通移动浏览器预览时自动回退至 `<input type="file">`。
   - Phase 1 聚焦本地音频播放；在线三平台账号、一起听与 FFmpeg 字幕渲染等 Phase 2 能力以明确提示安全降级。
2. **移动端响应式适配（`src/desktop/mobile.css`）**
   - 仅在 `html[data-platform="android"]` / `body.is-mobile` 及窄屏（`<= 820px`）生效，提供安全区边距、底部导航栏、触控尺寸与单列播放页布局。
3. **Web 产物构建（`npm run build:mobile`）**
   - 运行 `scripts/build-mobile.cjs` 将编译后的 `dist/browser/`、`src/desktop/` 静态资源、`mobile.css` 与 `android-bridge.js` 装配至自包含目录 `dist/mobile/`（作为 Capacitor `webDir`）。
4. **Android 原生骨架（`android/` + `capacitor.config.json`）**
   - `YorushikaPlaybackService.kt`：基于 AndroidX Media3（`ExoPlayer` + `MediaSessionService`）的前台后台播放服务，支持息屏播放、通知栏控制与耳机拔出自动暂停。
   - `YorushikaAudioPlugin.kt`：Capacitor 原生插件骨架，桥接 SAF 音频选择（持久 URI 权限）与 Media3 播放控制。

## 本地构建与预览

```bash
# 1. 构建移动端自包含 Web 产物（dist/mobile/）
npm run build:mobile

# 2. 在桌面或手机浏览器中本地预览 Web 原型（需静态 HTTP 服务器）
npx --yes serve dist/mobile
```

## Android APK 构建准备（需本机安装 JDK 17+ 与 Android SDK）

为避免给桌面端开发增加移动端依赖体积，Capacitor 运行时依赖暂未写入根 `package.json`。在已安装 Android Studio / Android SDK 的机器上构建 APK 时：

```bash
npm install --no-save @capacitor/core @capacitor/cli @capacitor/android
npm run build:mobile
npx cap sync android
cd android && ./gradlew assembleDebug
```

> 当前状态：已完成 `npm run build:mobile` 与桥接层单元测试验证；`android/` 原生工程骨架尚未在配备 Android SDK 的环境中执行 Gradle 真机编译验证。
