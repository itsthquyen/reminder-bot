import { useEffect, useState } from 'react'
import { api, type Note } from '../api'
import { Empty, Lightbox, NotePhoto, PageHead, Spinner, useAction } from '../ui'

export default function Notes() {
  const [q, setQ] = useState('')
  const [query, setQuery] = useState('')
  const [notes, setNotes] = useState<Note[] | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [tick, setTick] = useState(0)
  const [text, setText] = useState('')
  const [lightbox, setLightbox] = useState<string | null>(null)
  const [kind, setKind] = useState<'all' | 'TEXT' | 'PHOTO'>('all')
  const { busy, run } = useAction()

  // tìm sau khi ngừng gõ 300ms
  useEffect(() => {
    const t = setTimeout(() => setQuery(q), 300)
    return () => clearTimeout(t)
  }, [q])

  useEffect(() => {
    setNotes(null)
    api.get<Note[]>('/api/app/notes' + (query.trim() ? `?q=${encodeURIComponent(query.trim())}` : ''))
      .then((n) => { setNotes(n); setError(null) })
      .catch((e: Error) => setError(e.message))
  }, [query, tick])

  const add = async () => {
    if (!text.trim()) return
    if (await run(() => api.post('/api/app/notes', { text }), 'Đã lưu ghi chú')) {
      setText('')
      setTick((t) => t + 1)
    }
  }

  const shown = (notes ?? []).filter((n) => kind === 'all' || n.kind === kind)

  return (
    <>
      <PageHead title="🗂️ Ghi chú & ảnh" sub="Thông tin bạn lưu cho trợ lý. Nội dung được mã hóa khi lưu.">
        <a className="btn primary" href="#/ask">🧠 Hỏi trợ lý</a>
      </PageHead>

      <div className="grid cols-2" style={{ marginBottom: 16 }}>
        <div className="card">
          <h2>📝 Ghi chú mới</h2>
          <textarea className="input" placeholder="Vd: Mật khẩu wifi nhà Nam là 12345678" value={text}
            onChange={(e) => setText(e.target.value)}
            onKeyDown={(e) => { if (e.key === 'Enter' && (e.ctrlKey || e.metaKey)) add() }} />
          <div className="inline" style={{ marginTop: 10, justifyContent: 'space-between' }}>
            <span className="hint">📸 Lưu ảnh: gửi ảnh cho bot trên Telegram (kèm chú thích)</span>
            <button className="btn primary" disabled={busy || !text.trim()} onClick={add}>Lưu</button>
          </div>
        </div>
        <div className="card">
          <h2>🔎 Tìm kiếm</h2>
          <input className="input" placeholder="Từ khóa, có dấu hay không đều được: wifi, cccd, hóa đơn…" value={q}
            onChange={(e) => setQ(e.target.value)} />
          <div className="inline" style={{ marginTop: 10 }}>
            {(['all', 'TEXT', 'PHOTO'] as const).map((k) => (
              <button key={k} className={'btn small' + (kind === k ? ' primary' : '')} onClick={() => setKind(k)}>
                {k === 'all' ? 'Tất cả' : k === 'TEXT' ? '📝 Chữ' : '📸 Ảnh'}
              </button>
            ))}
          </div>
        </div>
      </div>

      {error ? <div className="card empty">⚠️ {error}</div> : notes === null ? <Spinner /> : shown.length === 0 ? (
        <div className="card">
          <Empty icon={query ? '🔎' : '📭'}>{query ? `Không thấy ghi chú nào có "${query}"` : 'Chưa có ghi chú nào'}</Empty>
        </div>
      ) : (
        <div className="notes">
          {shown.map((n) => (
            <div className="card note" key={n.id}>
              {n.photo && <NotePhoto id={n.id} className="thumb" onOpen={setLightbox} />}
              {n.content && <div className="text">{n.content}</div>}
              {n.aiText && <div className="ai">🔍 {n.aiText}</div>}
              {!n.content && !n.aiText && <div className="hint">Ảnh không chú thích</div>}
              <div className="meta">
                <span>{n.photo ? '📸' : '📝'} #{n.id} · {n.createdAt}</span>
                <button className="btn icon danger" title="Xóa vĩnh viễn" disabled={busy}
                  onClick={() => confirm(`Xóa vĩnh viễn ghi chú #${n.id}? Không khôi phục được.`)
                    && run(() => api.del(`/api/app/notes/${n.id}`), 'Đã xóa').then(() => setTick((t) => t + 1))}>🗑️</button>
              </div>
            </div>
          ))}
        </div>
      )}
      <Lightbox url={lightbox} onClose={() => setLightbox(null)} />
    </>
  )
}
