import test from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import path from 'node:path';
import { createRequire } from 'node:module';

const require = createRequire(import.meta.url);
const { buildMobile, rewriteMobileIndexHtml } = require('../scripts/build-mobile.cjs');

test('rewriteMobileIndexHtml 注入 viewport-fit、移动端样式与 android-bridge 且保留主入口', () => {
  const source = fs.readFileSync('src/desktop/index.html', 'utf8');
  const rewritten = rewriteMobileIndexHtml(source);
  assert.match(rewritten, /viewport-fit=cover/);
  assert.match(rewritten, /href="mobile\.css"/);
  assert.match(rewritten, /src="mobile\/android-bridge\.js"/);
  assert.match(rewritten, /src="browser\/desktop\/app\.js"/);
  assert.ok(
    rewritten.indexOf('mobile/android-bridge.js') < rewritten.indexOf('browser/desktop/app.js'),
    'android-bridge.js 必须在 app.js 之前加载',
  );
});

test('buildMobile 生成自包含 dist/mobile 产物，且 android-bridge 满足桌面端 preload 契约', async () => {
  const outRoot = buildMobile();
  assert.ok(outRoot && fs.existsSync(path.join(outRoot, 'index.html')));
  assert.ok(fs.existsSync(path.join(outRoot, 'mobile.css')));
  assert.ok(fs.existsSync(path.join(outRoot, 'mobile/android-bridge.js')));
  assert.ok(fs.existsSync(path.join(outRoot, 'browser/desktop/app.js')));

  const { installAndroidBridge } = await import('../dist/mobile/mobile/android-bridge.js');
  const { MemoryKeyValueBackend } = await import('../dist/mobile/mobile/storage.js');

  // 1. 不覆盖已有桌面 Electron preload 桥接
  const desktopWindow = { library: { existing: true }, collection: { existing: true } };
  const skipped = installAndroidBridge(desktopWindow);
  assert.equal(skipped.installed, false);
  assert.equal(desktopWindow.library.existing, true);

  // 2. 在 Android 宿主环境中注入完整桥接并支持本地导入/歌单/歌词持久化
  const backend = new MemoryKeyValueBackend();
  const statusBarCalls = [];
  const fakeWindow = {};
  const { installed } = installAndroidBridge(fakeWindow, {
    backend,
    nativeAudio: {
      async pickMedia({ kind }) {
        return {
          files: [
            { name: kind === 'audio' ? 'ヨルシカ - 春泥棒.flac' : '春泥棒.mp4', uri: 'content://media/1' },
          ],
        };
      },
      async setStatusBarColor(colors) {
        statusBarCalls.push(colors);
      },
    },
    async pickBrowserFiles() {
      return [{ name: 'test.lrc', url: 'blob:test', text: async () => '[00:01.50]花に亡霊\n[00:05.00]夏を待つ' }];
    },
  });
  assert.equal(installed, true);

  for (const key of [
    'library',
    'collection',
    'appearance',
    'interfacePreferences',
    'windowSettings',
    'closeDialog',
    'auxWindows',
    'netease',
    'platformAccounts',
    'listenTogether',
    'updates',
    'sources',
  ]) {
    assert.ok(fakeWindow[key], `缺少宿主桥接对象 window.${key}`);
  }

  const imported = await fakeWindow.library.importFiles('audio');
  assert.equal(imported.items.length, 1);
  assert.equal(imported.items[0].name, 'ヨルシカ - 春泥棒');
  assert.equal(imported.items[0].url, 'content://media/1');

  const trackId = imported.items[0].id;
  const playlists = await fakeWindow.collection.createPlaylist('雨天');
  assert.equal(playlists.length, 1);
  const updatedPlaylists = await fakeWindow.collection.addToPlaylist(playlists[0].id, [trackId]);
  assert.deepEqual(updatedPlaylists[0].mediaIds, [trackId]);

  const lyrics = await fakeWindow.collection.importLyrics(trackId, 'original');
  assert.equal(lyrics.tracks.original.length, 2);
  assert.equal(lyrics.tracks.original[0].text, '花に亡霊');

  await fakeWindow.appearance.setColors('#17242c', '#eef1ef');
  assert.deepEqual(statusBarCalls, [{ background: '#17242c', foreground: '#eef1ef' }]);

  const updateState = await fakeWindow.updates.state();
  assert.equal(updateState.supported, false);

  // 3. 重新初始化时可从持久化存储恢复本地曲库与歌单
  const restartedWindow = {};
  installAndroidBridge(restartedWindow, { backend });
  const restoredMedia = await restartedWindow.library.list();
  assert.equal(restoredMedia.length, 1);
  assert.equal(restoredMedia[0].name, 'ヨルシカ - 春泥棒');
  const restoredPlaylists = await restartedWindow.collection.playlists();
  assert.equal(restoredPlaylists.length, 1);
  assert.equal(restoredPlaylists[0].name, '雨天');
});
