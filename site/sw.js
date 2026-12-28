// Bildirim geldiğinde hangi ilaçların beklediğini sunucudan sorar ve gösterir.
self.addEventListener('install', () => self.skipWaiting());
self.addEventListener('activate', e => e.waitUntil(self.clients.claim()));
self.addEventListener('fetch', () => {});
self.addEventListener('push', e => e.waitUntil((async () => {
  let l = null; try { l = await (await fetch('api.php?bekleyen=1', { cache: 'no-store' })).json() } catch (x) {}
  const bos = Array.isArray(l) && !l.length;
  await self.registration.showNotification(bos ? 'Bildirimler çalışıyor' : 'İLAÇ SAATİ', { body: bos ? 'Şu an bekleyen ilaç yok.' : Array.isArray(l) ? l.join('\n') : 'Listeye bakmak için basın.', icon: 'ikon-192.png', badge: 'ikon-192.png', tag: 'ilac', renotify: true, requireInteraction: !bos, vibrate: [900, 300, 900, 300, 900, 300, 900] });
})()));
self.addEventListener('notificationclick', e => { e.notification.close(); e.waitUntil((async () => {
  for (const c of await self.clients.matchAll({ type: 'window', includeUncontrolled: true })) if (c.url.startsWith(self.registration.scope)) return c.focus();
  return self.clients.openWindow('./');
})()) });
