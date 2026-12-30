import { useEffect, useState } from 'react'
import { api } from '../api'
import { telegramApp } from '../telegram'
import { useAction } from '../ui'

const supported = 'serviceWorker' in navigator && 'PushManager' in window && 'Notification' in window
const iphone = /iPhone|iPad/.test(navigator.userAgent)

const fromBase64 = (text: string) =>
  Uint8Array.from(atob(text.replace(/-/g, '+').replace(/_/g, '/')), (c) => c.charCodeAt(0))

/** Bật lời nhắc ngay trên trình duyệt này, dùng khi không vào được Telegram. */
export default function PushCard() {
  const [on, setOn] = useState(false)
  const { busy, run } = useAction()

  useEffect(() => {
    if (!supported) return
    navigator.serviceWorker.getRegistration('/app/')
      .then((r) => r?.pushManager.getSubscription())
      .then((s) => setOn(!!s))
      .catch(() => undefined)
  }, [])

  const enable = async () => {
    if ((await Notification.requestPermission()) !== 'granted') throw new Error('Trình duyệt chưa cho phép thông báo. Bạn bật lại trong cài đặt của trang này nhé.')
    const registration = await navigator.serviceWorker.register('/app/sw.js', { scope: '/app/' })
    await navigator.serviceWorker.ready
    const { key } = await api.get<{ key: string }>('/api/app/push/key')
    const sub = await registration.pushManager.subscribe({ userVisibleOnly: true, applicationServerKey: fromBase64(key) })
    const json = sub.toJSON()
    try {
      await api.post('/api/app/push/on', { endpoint: sub.endpoint, p256dh: json.keys?.p256dh, auth: json.keys?.auth })
    } catch (e) {
      await sub.unsubscribe()
      throw e
    }
    setOn(true)
  }

  const disable = async () => {
    const registration = await navigator.serviceWorker.getRegistration('/app/')
    const sub = await registration?.pushManager.getSubscription()
    if (sub) {
      await api.post('/api/app/push/off', { endpoint: sub.endpoint })
      await sub.unsubscribe()
    }
    setOn(false)
  }

  return (
    <section className="card" style={{ marginBottom: 16 }}>
      <h2>📲 Nhắc trên trình duyệt này</h2>
      <p className="hint">Lời nhắc hiện thẳng trên máy, kể cả khi bạn không vào được Telegram.</p>
      {telegramApp() ? <p className="hint">Mở trang này bằng Chrome hoặc Safari để bật. Trong Telegram không dùng được.</p>
        : !supported ? <p className="hint">{iphone ? 'Trên iPhone: bấm Chia sẻ → Thêm vào MH chính, rồi mở bot từ biểu tượng đó để bật.' : 'Trình duyệt này chưa hỗ trợ thông báo.'}</p>
        : on ? <button className="btn" disabled={busy} onClick={() => void run(disable, 'Đã tắt trên máy này')}>Tắt trên máy này</button>
        : <button className="btn primary" disabled={busy} onClick={() => void run(enable, 'Đã bật. Bạn sẽ thấy một thông báo thử.')}>Bật thông báo</button>}
    </section>
  )
}
