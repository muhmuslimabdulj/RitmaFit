/**
 * Membangun satu file HTML mandiri (`dist/ritmafit-standalone.html`) yang berisi seluruh CSS,
 * data 20 gerakan, mesin algoritma lokal, SVG animasi, dan UI RitmaFit tanpa import eksternal.
 * Cocok dibuka langsung via file:// maupun disematkan sebagai preview offline.
 */
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..');
const webDir = path.join(root, 'web');
const distDir = path.join(root, 'dist');

const MODULE_ORDER = [
  'src/core/units.js',
  'src/core/metEngine.js',
  'src/core/weightTrend.js',
  'src/core/tdeeAdaptive.js',
  'src/core/acwr.js',
  'src/core/muscleLoad.js',
  'src/core/gpxParser.js',
  'src/core/promptSnapshot.js',
  'src/core/storage.js',
  'src/data/exercises.js',
  'src/data/demoData.js',
  'src/audio/cueAudio.js',
  'src/ui/exerciseSvgs.js',
  'src/ui/bodyMap.js',
  'src/ui/charts.js',
  'src/app.js',
];

function stripImportsAndExports(code) {
  let out = code
    // Remove multiline and single-line import statements
    .replace(/^\s*import\s+[\s\S]*?\s+from\s+['"][^'"]+['"];\s*$/gm, '')
    .replace(/^\s*import\s+['"][^'"]+['"];\s*$/gm, '')
    // Convert `export const/let/var/function/async function` to plain declaration
    .replace(/^\s*export\s+(async\s+)?(function|const|let|var|class)\s+/gm, '$1$2 ');
  return out;
}

const css = fs.readFileSync(path.join(webDir, 'styles', 'main.css'), 'utf8');
const iconSvg = fs.readFileSync(path.join(webDir, 'assets', 'icon.svg'), 'utf8');
const iconDataUri = `data:image/svg+xml;base64,${Buffer.from(iconSvg).toString('base64')}`;

// Gabungkan modul dalam urutan dependensi di dalam satu IIFE (tanpa polusi global)
const jsParts = MODULE_ORDER.map((rel) => {
  const raw = fs.readFileSync(path.join(webDir, rel), 'utf8');
  return `// === ${rel} ===\n${stripImportsAndExports(raw)}`;
});

// Matikan registrasi SW otomatis di mode single-file / file:// agar tak muncul console warning
const combinedJs = `(function() {\n'use strict';\n${jsParts.join('\n\n')}\n})();`;

const html = `<!DOCTYPE html>
<html lang="id" data-theme="dark">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0, viewport-fit=cover">
  <meta name="theme-color" content="#0B0C10">
  <meta name="apple-mobile-web-app-capable" content="yes">
  <meta name="apple-mobile-web-app-status-bar-style" content="black-translucent">
  <meta name="description" content="RitmaFit — Aplikasi kebugaran offline-first, multi-user lokal, tanpa API key dan tanpa login.">
  <title>RitmaFit — Kebugaran Lokal &amp; Offline-First</title>
  <link rel="icon" type="image/svg+xml" href="${iconDataUri}">
  <style>
${css}
  </style>
</head>
<body>
  <div id="app" class="app-shell">
    <main id="main-content" aria-live="polite">
      <div class="empty-state" style="padding-top: 80px;">
        <h4>Memuat RitmaFit…</h4>
        <p>Menyiapkan penyimpanan lokal offline.</p>
      </div>
    </main>
  </div>
  <input type="file" id="hidden-file-input" class="hidden" aria-hidden="true">
  <script>
${combinedJs.replace(/navigator\.serviceWorker\.register\([^\)]+\)/g, 'Promise.resolve()')}
  </script>
</body>
</html>`;

fs.mkdirSync(distDir, { recursive: true });
const outPath = path.join(distDir, 'ritmafit-standalone.html');
fs.writeFileSync(outPath, html, 'utf8');
console.log(`Built standalone bundle: ${outPath} (${Math.round(html.length / 1024)} KB)`);
