/* 로희랑 아빠의 멀티 데스크펫 — 서비스 워커
   같은 출처 파일은 캐시 우선, 문서는 네트워크 우선(실패 시 캐시). */
const VERSION = 'deskpet-v1.1.0';
const CORE = [
  './', 'index.html', 'styles.css', 'app.js', 'manifest.webmanifest',
  'assets/icons/icon-192.png', 'assets/icons/icon-512.png',
  'assets/icons/icon-maskable-512.png', 'assets/icons/apple-touch-icon.png', 'assets/icons/favicon.png',
  'assets/pets/dino-idle.png', 'assets/pets/dino-jump.png', 'assets/pets/dino-rest.png',
  'assets/pets/dino-sleep.png', 'assets/pets/dino-drag.png', 'assets/pets/dino-eat.png',
  'assets/pets/cat-idle.png', 'assets/pets/cat-jump.png', 'assets/pets/cat-rest.png',
  'assets/pets/cat-sleep.png', 'assets/pets/cat-drag.png', 'assets/pets/cat-eat.png',
  'assets/pets/redpanda-idle.png', 'assets/pets/redpanda-jump.png', 'assets/pets/redpanda-rest.png',
  'assets/pets/redpanda-sleep.png', 'assets/pets/redpanda-drag.png', 'assets/pets/redpanda-eat.png',
  'assets/pets/bunny-idle.png', 'assets/pets/bunny-jump.png', 'assets/pets/bunny-rest.png',
  'assets/pets/bunny-sleep.png', 'assets/pets/bunny-drag.png', 'assets/pets/bunny-eat.png'
];

self.addEventListener('install', (event) => {
  event.waitUntil(
    caches.open(VERSION)
      .then((cache) => Promise.all(CORE.map((url) => cache.add(url).catch(() => {}))))
      .then(() => self.skipWaiting())
  );
});

self.addEventListener('activate', (event) => {
  event.waitUntil(
    caches.keys()
      .then((keys) => Promise.all(keys.filter((k) => k !== VERSION).map((k) => caches.delete(k))))
      .then(() => self.clients.claim())
  );
});

self.addEventListener('fetch', (event) => {
  const req = event.request;
  if (req.method !== 'GET') return;
  const url = new URL(req.url);

  // 페이지 이동: 네트워크 우선, 오프라인이면 캐시
  if (req.mode === 'navigate') {
    event.respondWith(
      fetch(req).then((res) => {
        const copy = res.clone();
        caches.open(VERSION).then((c) => c.put('index.html', copy)).catch(() => {});
        return res;
      }).catch(() => caches.match('index.html').then((r) => r || caches.match('./')))
    );
    return;
  }

  // 폰트 등 외부 리소스: 캐시 우선
  if (url.origin !== location.origin) {
    event.respondWith(
      caches.match(req).then((hit) => hit || fetch(req).then((res) => {
        const copy = res.clone();
        caches.open(VERSION).then((c) => c.put(req, copy)).catch(() => {});
        return res;
      }).catch(() => hit))
    );
    return;
  }

  // 코드(HTML/CSS/JS)는 네트워크 우선 → 항상 최신, 오프라인이면 캐시
  const isCode = /\.(?:html|css|js|webmanifest)$/.test(url.pathname) || url.pathname.endsWith('/');
  if (isCode) {
    event.respondWith(
      fetch(req).then((res) => {
        const copy = res.clone();
        caches.open(VERSION).then((c) => c.put(req, copy)).catch(() => {});
        return res;
      }).catch(() => caches.match(req).then((hit) => hit || caches.match('index.html')))
    );
    return;
  }

  // 이미지 등: 캐시 우선 + 백그라운드 갱신
  event.respondWith(
    caches.match(req).then((hit) => {
      const net = fetch(req).then((res) => {
        const copy = res.clone();
        caches.open(VERSION).then((c) => c.put(req, copy)).catch(() => {});
        return res;
      }).catch(() => hit);
      return hit || net;
    })
  );
});
