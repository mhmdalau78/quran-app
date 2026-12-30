// عامل الخدمة: بيخلي التطبيق يفتح ويقرأ من غير نت بعد أول زيارة
const SHELL = "quran-shell-v7";
const DATA = "quran-data-v7";
const ASSETS = ["/", "/index.html", "/manifest.webmanifest", "/icon-192.png", "/icon-512.png", "/icon-maskable-512.png", "/apple-touch-icon.png", "/favicon-32.png", "/fonts/kfgqpc-uthmanic-hafs.otf"];

self.addEventListener("install", e => {
  e.waitUntil(caches.open(SHELL).then(c => c.addAll(ASSETS)).then(() => self.skipWaiting()));
});

self.addEventListener("activate", e => {
  e.waitUntil(
    caches.keys()
      .then(keys => Promise.all(keys.filter(k => k !== SHELL && k !== DATA).map(k => caches.delete(k))))
      .then(() => self.clients.claim())
  );
});

self.addEventListener("fetch", e => {
  const req = e.request;
  if (req.method !== "GET") return;
  const url = new URL(req.url);

  // بيانات القرآن: الكاش الأول وبعدين يتحدث في الخلفية
  if (url.pathname.startsWith("/api/quran")) {
    e.respondWith((async () => {
      const c = await caches.open(DATA);
      const cached = await c.match(req);
      const net = fetch(req).then(r => { if (r.ok) c.put(req, r.clone()); return r; }).catch(() => null);
      return cached || (await net) || new Response(JSON.stringify({ error: "offline" }), { status: 503, headers: { "Content-Type": "application/json" } });
    })());
    return;
  }

  // صفحات التطبيق: نت الأول ولو مفيش نت نفتح النسخة المحفوظة
  if (req.mode === "navigate") {
    e.respondWith((async () => {
      try {
        const r = await fetch(req);
        const c = await caches.open(SHELL);
        c.put("/index.html", r.clone());
        return r;
      } catch {
        return (await caches.match("/index.html")) || (await caches.match("/")) || Response.error();
      }
    })());
    return;
  }

  // التلاوات المحمّلة بيتعامل معاها الكاش من جوه الصفحة، فمش بنلمسها هنا
  if (url.origin !== location.origin) return;

  // الخطوط والأيقونات وملفات ثابتة: من الكاش
  e.respondWith((async () => {
    const hit = await caches.match(req);
    if (hit) return hit;
    try {
      const r = await fetch(req);
      if (r.ok || r.type === "opaque") {
        const c = await caches.open(SHELL);
        c.put(req, r.clone());
      }
      return r;
    } catch {
      return hit || Response.error();
    }
  })());
});
