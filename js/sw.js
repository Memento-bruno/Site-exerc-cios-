// Fullsterkur: funciona sem internet depois da primeira abertura.
// Sempre tenta a versão nova da rede; sem rede, usa a última que ficou guardada.
// Se algo der errado aqui, o pedido segue direto para a rede (o service worker nunca pode travar o app).
const CACHE = "fullsterkur-js-15";

self.addEventListener("install", () => { self.skipWaiting(); });
self.addEventListener("activate", (e) => {
  e.waitUntil((async () => {
    try {
      for (const k of await caches.keys()) if (k.startsWith("fullsterkur-") && k !== CACHE) await caches.delete(k);
    } catch (err) {}
    await self.clients.claim();
  })());
});

self.addEventListener("fetch", (e) => {
  const req = e.request;
  if (req.method !== "GET" || req.headers.has("range")) return;
  if (new URL(req.url).origin !== self.location.origin) return;
  e.respondWith((async () => {
    let res = null;
    try {
      // "no-cache": confere com o servidor, para não misturar arquivos de duas publicações.
      res = await fetch(req, { cache: "no-cache" });
    } catch (err) {
      try { res = await fetch(req); } catch (err2) { res = null; }
    }
    if (res && res.ok) {
      const copy = res.clone();
      caches.open(CACHE).then((c) => c.put(req, copy)).catch(() => {});
      return res;
    }
    try {
      const hit = await caches.match(req, { ignoreSearch: true });
      if (hit) return hit;
    } catch (err) {}
    return res || fetch(req);
  })());
});
