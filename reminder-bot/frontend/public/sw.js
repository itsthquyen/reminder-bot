// Chỉ giữ khung giao diện trên máy. KHÔNG giữ dữ liệu từ /api: tiền bạc và ghi chú luôn lấy từ máy chủ,
// để mất điện thoại cũng không lộ.
const CACHE = 'nhac-viec-khung-v1'
const MAX_ASSETS = 8
const SHELL = ['/app/offline.html', '/app/icon-192.png']

self.addEventListener('install', event => {
  event.waitUntil(caches.open(CACHE).then(cache => cache.addAll(SHELL)).then(() => self.skipWaiting()))
})

self.addEventListener('activate', event => {
  event.waitUntil(caches.keys().then(names => Promise.all(names.filter(n => n !== CACHE).map(n => caches.delete(n)))).then(() => self.clients.claim()))
})

self.addEventListener('fetch', event => {
  const url = new URL(event.request.url)
  if (event.request.method !== 'GET' || url.origin !== location.origin || !url.pathname.startsWith('/app/')) return
  // Trang: luôn lấy bản mới trước, mất mạng mới hiện trang báo
  if (event.request.mode === 'navigate') {
    event.respondWith(fetch(event.request).catch(() => caches.match('/app/offline.html')))
    return
  }
  // Tệp giao diện có mã băm trong tên nên giữ lâu được; bản mới có tên khác nên không bị kẹt bản cũ
  if (url.pathname.startsWith('/app/assets/')) {
    event.respondWith(caches.open(CACHE).then(async cache => {
      const hit = await cache.match(event.request)
      if (hit) return hit
      const fresh = await fetch(event.request)
      if (fresh.ok) {
        await cache.put(event.request, fresh.clone())
        // Bỏ bớt tệp của các bản cũ
        const old = (await cache.keys()).filter(r => new URL(r.url).pathname.startsWith("/app/assets/"))
        for (const r of old.slice(0, Math.max(0, old.length - MAX_ASSETS))) await cache.delete(r)
      }
      return fresh
    }))
    return
  }
  event.respondWith(fetch(event.request).catch(() => caches.match(event.request)))
})

// Lời nhắc tới khi trang đang đóng. Nội dung đã mã hóa trên đường đi, chỉ trình duyệt này đọc được.
self.addEventListener('push', event => {
  let data = {}
  try { data = event.data ? event.data.json() : {} } catch { /* tin hỏng thì vẫn báo chung */ }
  event.waitUntil(self.registration.showNotification(data.title || '⏰ Nhắc việc', {
    body: data.body || 'Bạn có lời nhắc đến giờ.', icon: '/app/icon-192.png', badge: '/app/icon-192.png', data: '/app/#/reminders',
  }))
})

self.addEventListener('notificationclick', event => {
  event.notification.close()
  event.waitUntil(self.clients.matchAll({ type: 'window', includeUncontrolled: true }).then(open => {
    const page = open.find(c => new URL(c.url).pathname.startsWith('/app/'))
    return page ? page.focus() : self.clients.openWindow(event.notification.data)
  }))
})
