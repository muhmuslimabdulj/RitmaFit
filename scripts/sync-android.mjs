/**
 * Menyalin seluruh aset PWA dari `web/` ke `android/app/src/main/assets/www/`
 * serta menyalin ikon peluncur Android `ic_launcher.png`.
 */
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..');
const srcWeb = path.join(root, 'web');
const dstWww = path.join(root, 'android', 'app', 'src', 'main', 'assets', 'www');
const dstIcon = path.join(root, 'android', 'app', 'src', 'main', 'res', 'drawable', 'ic_launcher.png');

fs.rmSync(dstWww, { recursive: true, force: true });
fs.mkdirSync(dstWww, { recursive: true });
fs.cpSync(srcWeb, dstWww, { recursive: true });

const iconSrc = path.join(srcWeb, 'assets', 'icon-512.png');
if (fs.existsSync(iconSrc)) {
  fs.mkdirSync(path.dirname(dstIcon), { recursive: true });
  fs.copyFileSync(iconSrc, dstIcon);
}

console.log(`Synced ${srcWeb} -> ${dstWww}`);
