/**
 * RitmaFit — Service Worker Cache-First untuk penggunaan 100% offline.
 */
const CACHE_NAME = 'ritmafit-cache-v3';

const APP_ASSETS = [
  './',
  './index.html',
  './manifest.webmanifest',
  './styles/main.css',
  './assets/icon.svg',
  './assets/icon-192.png',
  './assets/icon-512.png',
  './src/app.js',
  './src/core/units.js',
  './src/core/metEngine.js',
  './src/core/weightTrend.js',
  './src/core/tdeeAdaptive.js',
  './src/core/acwr.js',
  './src/core/muscleLoad.js',
  './src/core/gpxParser.js',
  './src/core/promptSnapshot.js',
  './src/core/storage.js',
  './src/data/exercises.js',
  './src/data/demoData.js',
  './src/audio/cueAudio.js',
  './src/ui/exerciseSvgs.js',
  './src/ui/bodyMap.js',
  './src/ui/charts.js',
];

self.addEventListener('install', (event) => {
  event.waitUntil(
    caches.open(CACHE_NAME).then((cache) => cache.addAll(APP_ASSETS)).then(() => self.skipWaiting())
  );
});

self.addEventListener('activate', (event) => {
  event.waitUntil(
    caches.keys().then((keys) =>
      Promise.all(keys.filter((k) => k !== CACHE_NAME).map((k) => caches.delete(k)))
    ).then(() => self.clients.claim())
  );
});

self.addEventListener('fetch', (event) => {
  const req = event.request;
  if (req.method !== 'GET') return;
  const url = new URL(req.url);
  // Hanya cache origin aplikasi sendiri (tidak pernah memanggil API eksternal)
  if (url.origin !== self.location.origin) return;

  event.respondWith(
    caches.match(req).then((cached) => {
      if (cached) return cached;
      return fetch(req)
        .then((res) => {
          if (res && res.status === 200) {
            const copy = res.clone();
            caches.open(CACHE_NAME).then((cache) => cache.put(req, copy));
          }
          return res;
        })
        .catch(() => caches.match('./index.html'));
    })
  );
});
