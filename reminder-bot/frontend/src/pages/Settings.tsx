import { useEffect, useState } from 'react'
import { Security } from './Account'
import PushCard from './PushCard'
import { api, type Settings as S } from '../api'
import { Loading, PageHead, useAction, useLoad } from '../ui'

const CHANNEL: Record<string, string> = { TELEGRAM: '✈️ Telegram', ZALO: '💬 Zalo', ZALO_BOT: '💬 Zalo Bot', MESSENGER: '💭 Messenger' }

export default function Settings({ onLogout }: { onLogout: () => void }) {
  const state = useLoad(() => api.get<S>('/api/app/settings'))
  const [digest, setDigest] = useState('')
  const [digestOn, setDigestOn] = useState(true)
  const [qFrom, setQFrom] = useState('')
  const [qTo, setQTo] = useState('')
  const [quietOn, setQuietOn] = useState(false)
  const { busy, run } = useAction()

  useEffect(() => {
    const s = state.data
    if (!s) return
    setDigestOn(!!s.digestTime)
    setDigest(s.digestTime ?? '07:00')
    setQuietOn(!!s.quietFrom)
    setQFrom(s.quietFrom ?? '23:00')
    setQTo(s.quietTo ?? '06:00')
  }, [state.data])

  const save = () => run(() => api.put('/api/app/settings', {
    digestTime: digestOn ? digest : null,
    quietFrom: quietOn ? qFrom : null,
    quietTo: quietOn ? qTo : null,
  }), 'Đã lưu cài đặt').then(state.reload)

  return (
    <>
      <PageHead title="⚙️ Cài đặt" />
      <Security/>
      <PushCard/>
      <section className="card" style={{marginBottom:16}}>
        <h2>📱 Tự ghi từ tin ngân hàng</h2>
        <p className="hint">Cài một lần trên điện thoại, từ đó tiêu tiền là bot tự biết.</p>
        <a className="btn" href="#/phone">Nối điện thoại</a>
      </section>
      <section className="card" style={{marginBottom:16}}>
        <h2>Ngữ cảnh hội thoại</h2>
        <p className="hint">Xác nhận có hiệu lực 5 phút. Bot nhớ thu chi và việc nhóm 15 phút, ghi chú và lịch vừa xem tối đa 30 phút.</p>
        <button className="btn" disabled={busy} onClick={()=>{
          if(window.confirm('Bỏ các bản nháp và lựa chọn đang chờ trên các kênh đã liên kết? Sổ nợ, giao dịch, ghi chú và lịch đã lưu vẫn giữ nguyên.'))
            void run(()=>api.del('/api/app/account/context'),'Đã quên ngữ cảnh tạm trên các kênh')
        }}>Quên ngữ cảnh tạm</button>
      </section>
      <Loading state={state}>
        {(s) => (
          <div className="grid cols-2">
            <div className="card">
              <h2>🔔 Thông báo</h2>
              <div className="field" style={{ marginBottom: 16 }}>
                <label><input type="checkbox" checked={digestOn} onChange={(e) => setDigestOn(e.target.checked)} /> Tóm tắt việc trong ngày mỗi sáng</label>
                <input className="input" type="time" value={digest} disabled={!digestOn} onChange={(e) => setDigest(e.target.value)} />
              </div>
              <div className="field" style={{ marginBottom: 16 }}>
                <label><input type="checkbox" checked={quietOn} onChange={(e) => setQuietOn(e.target.checked)} /> Giờ yên lặng (không nhắc, dời tới hết giờ)</label>
                <div className="inline">
                  <input className="input" type="time" value={qFrom} disabled={!quietOn} onChange={(e) => setQFrom(e.target.value)} />
                  <span>đến</span>
                  <input className="input" type="time" value={qTo} disabled={!quietOn} onChange={(e) => setQTo(e.target.value)} />
                </div>
              </div>
              <button className="btn primary" disabled={busy} onClick={save}>Lưu cài đặt</button>
            </div>

            <div className="card">
              <h2>👤 Tài khoản</h2>
              <div className="list">
                <div className="row"><div className="body"><div className="sub">Tên</div><div className="title">{s.name ?? '—'}</div></div></div>
                <div className="row"><div className="body"><div className="sub">Múi giờ</div><div className="title">{s.timezone}</div></div></div>
                <div className="row"><div className="body"><div className="sub">Gói</div><div className="title">{s.plan === 'FREE' ? 'Miễn phí' : s.plan}</div></div></div>
                <div className="row">
                  <div className="body">
                    <div className="sub">Trợ lý AI</div>
                    <div className="title">{s.aiEnabled ? `Đang bật (${s.aiModel})` : 'Chưa bật — đang tìm theo từ khóa'}</div>
                  </div>
                </div>
              </div>
              <h2 style={{ marginTop: 16 }}>🔗 Nền tảng đã liên kết</h2>
              <div className="list">
                {s.accounts.map((a, i) => (
                  <div className="row" key={i}>
                    <div className="body">
                      <div className="title">{CHANNEL[a.channel] ?? a.channel} {a.username ? `@${a.username}` : ''}</div>
                      <div className="sub">
                        {a.primary && <span className="chip brand">Chính</span>}
                        {a.dmOpen ? <span className="chip ok">Nhận nhắc riêng</span> : <span className="chip warn">Chưa nhắn riêng với bot</span>}
                      </div>
                    </div>
                  </div>
                ))}
              </div>
              <p className="hint">{s.accounts.length ? 'Nhắn /lienket cho bot để xem cách liên kết kênh.' : 'Tài khoản web chưa có kênh nhận thông báo. Lịch chỉ hiển thị trên web.'}</p>
              <button className="btn danger" onClick={onLogout}>Đăng xuất</button>
            </div>
          </div>
        )}
      </Loading>
    </>
  )
}
