import { useEffect, useState } from 'react'
import { api, type PhoneSetup } from '../api'
import { Loading, PageHead, useAction, useLoad, useToast } from '../ui'

type Kind = 'android' | 'iphone'

const POLL_MS = 4000
/** Nội dung macro gửi đi; MacroDroid tự thay các chỗ trong ngoặc bằng thông báo thật. */
const ANDROID_BODY = '{not_app_name} {not_title} {notification}'

function guessPhone(): Kind {
  return /iPhone|iPad|Macintosh/.test(navigator.userAgent) ? 'iphone' : 'android'
}

function ago(seconds: number): string {
  if (seconds < 60) return 'vừa xong'
  if (seconds < 3600) return `${Math.floor(seconds / 60)} phút trước`
  if (seconds < 86400) return `${Math.floor(seconds / 3600)} giờ trước`
  return `${Math.floor(seconds / 86400)} ngày trước`
}

function Copy({ text, label = 'Chép' }: { text: string; label?: string }) {
  const toast = useToast()
  const copy = async () => {
    try {
      await navigator.clipboard.writeText(text)
      toast('Đã chép')
    } catch {
      toast('Trình duyệt không cho chép. Bạn bấm giữ vào dòng chữ để chép tay nhé.', true)
    }
  }
  return <button className="btn small" onClick={() => void copy()}>📋 {label}</button>
}

function Status({ setup }: { setup: PhoneSetup }) {
  if (setup.lastAt !== null) return (
    <section className="card phone-status ok" role="status">
      <b>✅ Đã nối. Tin gần nhất tới {ago(setup.now - setup.lastAt)}.</b>
      {setup.unread && <p className="hint">Hôm nay có tin mà bot không đọc ra số tiền. Bạn dán tin đó vào khung chat, che bớt số tài khoản, để bot thử đọc lại.</p>}
    </section>
  )
  return (
    <section className="card phone-status" role="status">
      <b>{setup.made ? '⏳ Đang chờ tin đầu tiên từ điện thoại' : 'Chưa nối'}</b>
      <p className="hint">{setup.made ? 'Làm xong các bước rồi bấm chạy thử, dòng này tự đổi. Không cần tải lại trang.'
        : 'Cài một lần. Từ đó tiêu tiền là bot biết, không phải gõ từng khoản.'}</p>
    </section>
  )
}

function AndroidSteps({ address }: { address: string }) {
  const { busy, run } = useAction()
  const [sent, setSent] = useState(false)
  const send = () => run(() => api.post('/api/app/phone-feed/file', { address }), 'Đã gửi tệp vào khung chat').then(ok => ok && setSent(true))
  return (
    <>
      <ol className="steps">
        <li>Cài ứng dụng <b>MacroDroid</b> từ CH Play, mở lên một lần, cho phép đọc thông báo khi được hỏi.</li>
        <li>
          Lấy tệp cài sẵn, trong đó đã có địa chỉ của bạn và 18 ngân hàng phổ biến.
          <div><button className="btn primary" disabled={busy} onClick={() => void send()}>{sent ? 'Gửi lại tệp' : '📨 Gửi tệp vào khung chat'}</button></div>
        </li>
        <li>Mở khung chat với bot, bấm vào tệp <b>bot-tin-ngan-hang.macro</b>, chọn mở bằng MacroDroid. Điện thoại không hỏi thì vào MacroDroid → <b>Export/Import</b> → <b>Import</b>, rồi chọn tệp đó trong thư mục tải về.</li>
        <li>Lưu macro, rồi bấm chạy thử. Dòng trên đầu trang này sẽ chuyển sang ✅.</li>
      </ol>
      <p className="hint">Máy Xiaomi, Oppo, Vivo hay tắt ứng dụng chạy nền: vào cài đặt pin, cho MacroDroid chạy không giới hạn.</p>
      <details>
        <summary>Không mở được tệp, hoặc ngân hàng chưa có trong tệp</summary>
        <ol className="steps">
          <li>Trong MacroDroid, thêm macro. Phần <b>Trigger</b> chọn Notification → Notification Received → chọn ứng dụng ngân hàng → Any text.</li>
          <li>Phần <b>Action</b> chọn HTTP Request, kiểu POST, dán địa chỉ vào ô URL. <div><Copy text={address} label="Chép địa chỉ" /></div></li>
          <li>Vẫn trong HTTP Request, mở <b>Content Body</b>, kiểu <code>text/plain</code>, dán dòng này:
            <div className="address"><code>{ANDROID_BODY}</code></div><Copy text={ANDROID_BODY} label="Chép dòng này" /></li>
          <li>Đặt tên, lưu lại, rồi bấm chạy thử.</li>
        </ol>
      </details>
    </>
  )
}

function IphoneSteps({ address }: { address: string }) {
  return (
    <>
      <p className="hint">Cần iOS 27, từ iPhone 11 trở lên. iOS cũ hơn: ở bước 1 chọn Tin nhắn thay cho Thông báo, dùng được khi ngân hàng gửi SMS.</p>
      <ol className="steps">
        <li>Mở <b>Phím tắt</b> → <b>Tự động hóa</b> → dấu <b>+</b> → <b>Thông báo</b> → chọn ứng dụng ngân hàng, để trống phần lọc, chọn chạy ngay.</li>
        <li>Thêm tác vụ <b>Lấy nội dung của URL</b>, dán địa chỉ. <div><Copy text={address} label="Chép địa chỉ" /></div></li>
        <li>Bấm mũi tên cạnh tác vụ: phương thức <code>POST</code>, nội dung yêu cầu <code>JSON</code>, thêm trường văn bản tên là <code>text</code>, giá trị chọn biến <b>Thông báo</b>. <div><Copy text="text" label="Chép tên trường" /></div></li>
        <li>Bấm Xong. Trong Cài đặt → Thông báo, ứng dụng ngân hàng phải để hiện bản xem trước.</li>
        <li>Trong Phím tắt, bấm chạy thử. Dòng trên đầu trang này sẽ chuyển sang ✅.</li>
      </ol>
    </>
  )
}

/** Cài một lần để điện thoại tự chuyển tin ngân hàng, xem được ngay là tin đã tới chưa. */
export default function Phone() {
  const state = useLoad(() => api.get<PhoneSetup>('/api/app/phone-feed'))
  const [kind, setKind] = useState<Kind>(guessPhone)
  const [address, setAddress] = useState<string | null>(null)
  const { busy, run } = useAction()

  useEffect(() => {
    const timer = window.setInterval(() => { if (document.visibilityState === 'visible') state.reload() }, POLL_MS)
    return () => window.clearInterval(timer)
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [])

  const create = () => run(async () => setAddress((await api.post<{ address: string }>('/api/app/phone-feed/address')).address)).then(state.reload)
  const auto = (on: boolean) => run(() => api.post('/api/app/phone-feed/auto', { on }), on ? 'Đã bật tự ghi' : 'Từ giờ bot hỏi trước khi ghi').then(state.reload)

  return (
    <>
      <PageHead title="📱 Nối điện thoại" sub="Điện thoại tự chuyển tin báo của ngân hàng tới bot. Miễn phí, không qua bên thứ ba." />
      <Loading state={state}>
        {(s) => !s.available ? <div className="card">Phần này đang tắt, người quản lý bot chưa bật.</div> : (
          <div className="phone">
            <Status setup={s} />
            <section className="card">
              <h2>1. Địa chỉ riêng của bạn</h2>
              {address ? <>
                <div className="address"><code>{address}</code></div>
                <p className="hint">🔑 Địa chỉ này là bí mật và chỉ hiện ở lần này: ai có nó thì gửi được giao dịch giả vào sổ của bạn.</p>
              </> : <>
                <p className="hint">{s.made ? 'Bạn đã có một địa chỉ. Tạo địa chỉ mới thì địa chỉ chưa nhận tin nào sẽ ngừng dùng.'
                  : 'Điện thoại gửi tin tới địa chỉ này. Mỗi người một địa chỉ khác nhau.'}</p>
                <button className={s.made ? 'btn' : 'btn primary'} disabled={busy} onClick={() => void create()}>{s.made ? 'Tạo địa chỉ mới' : 'Tạo địa chỉ'}</button>
              </>}
            </section>
            {address && <section className="card">
              <h2>2. Cài trên điện thoại</h2>
              <div className="inline" role="group" aria-label="Loại điện thoại">
                <button className={kind === 'android' ? 'btn primary' : 'btn'} aria-pressed={kind === 'android'} onClick={() => setKind('android')}>🤖 Android</button>
                <button className={kind === 'iphone' ? 'btn primary' : 'btn'} aria-pressed={kind === 'iphone'} onClick={() => setKind('iphone')}>🍎 iPhone</button>
              </div>
              {kind === 'android' ? <AndroidSteps address={address} /> : <IphoneSteps address={address} />}
            </section>}
            <section className="card">
              <h2>{address ? '3. ' : '2. '}Để bot tự ghi</h2>
              <p className="hint">{s.auto ? 'Đang bật: tiền ra là bot ghi luôn, 21:00 gửi một bảng để bạn sửa nhóm hoặc bỏ khoản sai.'
                : 'Đang tắt: mỗi giao dịch bot hỏi bạn trước khi ghi.'}</p>
              <button className={s.auto ? 'btn' : 'btn primary'} disabled={busy} onClick={() => void auto(!s.auto)}>{s.auto ? 'Tắt tự ghi' : 'Bật tự ghi'}</button>
            </section>
          </div>
        )}
      </Loading>
    </>
  )
}
