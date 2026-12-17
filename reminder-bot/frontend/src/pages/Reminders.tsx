import { useState } from 'react'
import { api, type Reminder } from '../api'
import { Empty, Loading, PageHead, useAction, useLoad } from '../ui'
import { QuickAdd } from './Overview'

function EditableRow({ r, onChange }: { r: Reminder; onChange: () => void }) {
  const [editing, setEditing] = useState(false)
  const [text, setText] = useState('')
  const { busy, run } = useAction()

  const save = async () => {
    const ok = await run(() => api.put(`/api/app/reminders/${r.id}`, { text }), 'Đã sửa')
    if (ok) {
      setEditing(false)
      onChange()
    }
  }

  return (
    <div className="row">
      <span className={'dot' + (r.recurring ? ' warn' : '')} />
      <div className="body">
        <div className="title">{r.content}</div>
        <div className="sub">
          <span>⏰ {r.when}</span>
          {r.recurrence && <span>🔁 {r.recurrence}</span>}
          {r.remindBefore && <span>🔔 trước {r.remindBefore}</span>}
        </div>
        {editing && (
          <div className="inline" style={{ marginTop: 8 }}>
            <input className="input" autoFocus placeholder='Thời gian mới (và nội dung), vd: "thứ 6 14h" hoặc "mai 9h nộp báo cáo"'
              value={text} onChange={(e) => setText(e.target.value)}
              onKeyDown={(e) => { if (e.key === 'Enter') save(); if (e.key === 'Escape') setEditing(false) }} />
            <button className="btn primary small" disabled={busy || !text.trim()} onClick={save}>Lưu</button>
            <button className="btn small" onClick={() => setEditing(false)}>Hủy</button>
          </div>
        )}
      </div>
      <div className="actions">
        {!r.recurring && (
          <button className="btn icon" title="Xong" disabled={busy}
            onClick={() => run(() => api.post(`/api/app/reminders/${r.id}/done`), 'Đã xong 🎉').then(onChange)}>✔️</button>
        )}
        <button className="btn icon" title="Sửa" onClick={() => { setText(''); setEditing(!editing) }}>✏️</button>
        <button className="btn icon danger" title="Xóa" disabled={busy}
          onClick={() => confirm(`Xóa nhắc "${r.content}"?`) && run(() => api.del(`/api/app/reminders/${r.id}`), 'Đã xóa').then(onChange)}>🗑️</button>
      </div>
    </div>
  )
}

export default function Reminders() {
  const state = useLoad(() => api.get<Reminder[]>('/api/app/reminders'))
  const [filter, setFilter] = useState<'all' | 'once' | 'repeat'>('all')
  return (
    <>
      <PageHead title="⏰ Nhắc việc" sub="Gõ như nhắn tin cho bot — mình tự hiểu ngày giờ." />
      <div className="card" style={{ marginBottom: 16 }}>
        <QuickAdd onAdded={state.reload} />
        <p className="hint" style={{ margin: '10px 0 0' }}>
          Ví dụ: <i>30 phút nữa gọi mẹ</i> · <i>thứ 6 tuần sau 14h30 thi</i> · <i>20/12 8h thi, nhắc trước 1 ngày</i> ·{' '}
          <i>thứ 2, 4, 6 lúc 18h học tiếng Anh</i>
        </p>
      </div>
      <Loading state={state}>
        {(list) => {
          const shown = list.filter((r) => filter === 'all' || (filter === 'repeat') === r.recurring)
          return (
            <div className="card">
              <h2>
                Sắp tới ({list.length})
                <span className="inline">
                  {(['all', 'once', 'repeat'] as const).map((f) => (
                    <button key={f} className={'btn small' + (filter === f ? ' primary' : '')} onClick={() => setFilter(f)}>
                      {f === 'all' ? 'Tất cả' : f === 'once' ? 'Một lần' : '🔁 Lặp lại'}
                    </button>
                  ))}
                </span>
              </h2>
              {shown.length === 0 ? <Empty icon="📭">Không có nhắc nào</Empty>
                : <div className="list">{shown.map((r) => <EditableRow key={r.id} r={r} onChange={state.reload} />)}</div>}
            </div>
          )
        }}
      </Loading>
    </>
  )
}
