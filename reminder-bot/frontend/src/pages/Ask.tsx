import { useEffect, useRef, useState } from 'react'
import { api, type AskResult, type Me } from '../api'
import { Lightbox, NotePhoto, PageHead, useToast } from '../ui'

interface Msg { me: boolean; text: string; photos?: number[] }

const SAMPLES = ['Mật khẩu wifi nhà mình là gì?', 'Tuần này mình có việc gì?', 'Gửi lại ảnh hóa đơn điện', 'Lần trước thay dầu xe ở đâu?']

export default function Ask({ me }: { me: Me }) {
  const [msgs, setMsgs] = useState<Msg[]>([{
    me: false,
    text: me.aiEnabled
      ? `Chào ${me.name}! Hỏi mình bất cứ điều gì về những thông tin bạn đã lưu, lịch nhắc và việc nhóm.`
      : 'Trợ lý đang chạy ở chế độ tìm theo từ khóa (chưa bật AI). Gõ từ khóa có trong ghi chú, vd "wifi", "cccd".',
  }])
  const [q, setQ] = useState('')
  const [busy, setBusy] = useState(false)
  const [lightbox, setLightbox] = useState<string | null>(null)
  const toast = useToast()
  const end = useRef<HTMLDivElement>(null)

  // Dùng khối {} để không trả về giá trị: trình duyệt mới cho scrollIntoView trả về Promise,
  // React sẽ tưởng đó là hàm dọn dẹp và báo lỗi khi rời trang.
  useEffect(() => {
    end.current?.scrollIntoView({ behavior: 'smooth' })
  }, [msgs])

  const send = async (text: string) => {
    if (!text.trim() || busy) return
    setMsgs((m) => [...m, { me: true, text }])
    setQ('')
    setBusy(true)
    try {
      const r = await api.post<AskResult>('/api/app/ask', { text })
      setMsgs((m) => [...m, { me: false, text: r.texts.join('\n\n') || '…', photos: r.photos }])
    } catch (e) {
      toast((e as Error).message, true)
    } finally {
      setBusy(false)
    }
  }

  return (
    <>
      <PageHead title="🧠 Hỏi trợ lý" sub="Trợ lý chỉ trả lời dựa trên thông tin bạn đã lưu.">
        <span className={'chip ' + (me.aiEnabled ? 'ok' : 'warn')}>{me.aiEnabled ? '● AI đang bật' : '● Chưa bật AI'}</span>
      </PageHead>
      <div className="card">
        <div className="chat">
          {msgs.map((m, i) => (
            <div key={i} className={'msg ' + (m.me ? 'me' : 'bot')}>
              {m.text}
              {m.photos?.map((id) => <NotePhoto key={id} id={id} onOpen={setLightbox} />)}
            </div>
          ))}
          {busy && <div className="msg bot">Đang nghĩ…</div>}
          <div ref={end} />
        </div>
        <div className="inline" style={{ marginBottom: 10 }}>
          {SAMPLES.map((s) => <button key={s} className="btn small" onClick={() => send(s)}>{s}</button>)}
        </div>
        <div className="inline">
          <input className="input" placeholder="Hỏi gì đó…" value={q} onChange={(e) => setQ(e.target.value)}
            onKeyDown={(e) => e.key === 'Enter' && send(q)} />
          <button className="btn primary" disabled={busy || !q.trim()} onClick={() => send(q)}>Gửi</button>
        </div>
      </div>
      <Lightbox url={lightbox} onClose={() => setLightbox(null)} />
    </>
  )
}
