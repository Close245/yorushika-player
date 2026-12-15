const fs = require('node:fs');
const path = require('node:path');
const { spawnSync } = require('node:child_process');

const root = path.resolve(__dirname, '..');

function resolveTypeScript() {
  let modules = path.join(root, 'node_modules');
  if (!fs.existsSync(path.join(modules, 'typescript'))) {
    const local = JSON.parse(fs.readFileSync(path.join(root, '.local-electron.json'), 'utf8'));
    modules = path.resolve(path.dirname(local.electronBinary), '../..');
  }
  return { ts: require(path.join(modules, 'typescript')), modules };
}

function rewriteMobileIndexHtml(sourceHtml) {
  let html = sourceHtml;
  html = html.replace(
    'content="width=device-width,initial-scale=1"',
    'content="width=device-width,initial-scale=1,viewport-fit=cover"',
  );
  html = html.replace(
    "media-src 'self' blob: local-media:;",
    "media-src 'self' blob: data: content: capacitor: https://localhost http://localhost local-media:;",
  );
  if (!html.includes('href="mobile.css"')) {
    html = html.replace('</head>', '<link rel="stylesheet" href="mobile.css"></head>');
  }
  html = html.replace(
    '<script type="module" src="../../dist/browser/desktop/app.js"></script>',
    '<script type="module" src="mobile/android-bridge.js"></script><script type="module" src="browser/desktop/app.js"></script>',
  );
  return html;
}

function buildMobile() {
  const desktopBuild = spawnSync(process.execPath, [path.join(__dirname, 'build.cjs')], { stdio: 'inherit' });
  if (desktopBuild.status !== 0) process.exit(desktopBuild.status || 1);

  const { ts, modules } = resolveTypeScript();
  const outRoot = path.join(root, 'dist', 'mobile');
  fs.rmSync(outRoot, { recursive: true, force: true });
  fs.mkdirSync(outRoot, { recursive: true });

  const mobileEntries = ['storage.ts', 'android-bridge.ts'].map(name => path.join(root, 'src', 'mobile', name));
  const options = {
    target: ts.ScriptTarget.ES2022,
    module: ts.ModuleKind.ES2022,
    moduleResolution: ts.ModuleResolutionKind.Node10,
    ignoreDeprecations: '6.0',
    strict: true,
    noEmitOnError: true,
    skipLibCheck: true,
    rootDir: path.join(root, 'src'),
    outDir: outRoot,
    typeRoots: [path.join(modules, '@types')],
    types: ['node'],
  };
  const program = ts.createProgram(mobileEntries, options);
  const result = program.emit();
  const diagnostics = ts.getPreEmitDiagnostics(program).concat(result.diagnostics);
  if (diagnostics.length) {
    console.error(ts.formatDiagnosticsWithColorAndContext(diagnostics, {
      getCanonicalFileName: f => f,
      getCurrentDirectory: () => root,
      getNewLine: () => '\n',
    }));
    process.exitCode = 1;
    return null;
  }

  // Copy compiled desktop browser modules & static desktop assets into self-contained webDir.
  fs.cpSync(path.join(root, 'dist', 'browser'), path.join(outRoot, 'browser'), { recursive: true });
  fs.cpSync(path.join(root, 'src', 'desktop'), outRoot, {
    recursive: true,
    filter: source => {
      if (source === path.join(root, 'src', 'desktop', 'assets', 'tram-prototype')) return false;
      if (source.endsWith('.ts')) return false;
      return true;
    },
  });

  const indexPath = path.join(outRoot, 'index.html');
  const sourceHtml = fs.readFileSync(path.join(root, 'src', 'desktop', 'index.html'), 'utf8');
  fs.writeFileSync(indexPath, rewriteMobileIndexHtml(sourceHtml), 'utf8');
  fs.writeFileSync(path.join(outRoot, 'package.json'), '{"type":"module"}', 'utf8');

  console.log(`移动端 Web 产物构建完成：${outRoot}`);
  return outRoot;
}

if (require.main === module) {
  buildMobile();
}

module.exports = { buildMobile, rewriteMobileIndexHtml };
