import { useState } from 'react'
import { FinancePreview } from './Finance'
import { api, type Overview as O, type Reminder, type Task } from '../api'
import { Empty, Loading, NotePhoto, useAction, useLoad } from '../ui'

function greeting() {
  const h = new Date().getHours()
  return h < 11 ? 'Chào buổi sáng' : h < 14 ? 'Chào buổi trưa' : h < 18 ? 'Chào buổi chiều' : 'Chào buổi tối'
}

export function QuickAdd({ onAdded }: { onAdded: () => void }) {
  const [text, setText] = useState('')
  const { busy, run } = useAction()
  const submit = async () => {
    if (!text.trim()) return
    const ok = await run(async () => {
      const r = await api.post<Reminder>('/api/app/reminders', { text })
      return r
    }, 'Đã đặt nhắc')
    if (ok) {
      setText('')
      onAdded()
    }
  }
  return (
    <div className="inline">
      <input className="input" placeholder='Gõ như nhắn tin: "mai 8h nộp bài", "mỗi sáng 7h uống thuốc"…'
        value={text} onChange={(e) => setText(e.target.value)} onKeyDown={(e) => e.key === 'Enter' && submit()} />
      <button className="btn primary" disabled={busy || !text.trim()} onClick={submit}>＋ Thêm nhắc</button>
    </div>
  )
}

export function ReminderRow({ r, onChange }: { r: Reminder; onChange: () => void }) {
  const { busy, run } = useAction()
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
      </div>
      <div className="actions">
        {!r.recurring && (
          <button className="btn icon" title="Xong" disabled={busy}
            onClick={() => run(() => api.post(`/api/app/reminders/${r.id}/done`), 'Đã xong 🎉').then(onChange)}>✔️</button>
        )}
        <button className="btn icon danger" title="Xóa" disabled={busy}
          onClick={() => confirm(`Xóa nhắc "${r.content}"?`) && run(() => api.del(`/api/app/reminders/${r.id}`), 'Đã xóa').then(onChange)}>🗑️</button>
      </div>
    </div>
  )
}

export function TaskRow({ t, onChange, showGroup = true }: { t: Task; onChange: () => void; showGroup?: boolean }) {
  const { busy, run } = useAction()
  const chip = t.status === 'done' ? <span className="chip ok">Xong</span>
    : t.status === 'overdue' ? <span className="chip bad">Trễ hạn</span> : <span className="chip brand">Đang làm</span>
  return (
    <div className="row">
      <span className={'dot ' + (t.status === 'done' ? 'ok' : t.status === 'overdue' ? 'bad' : '')} />
      <div className="body">
        <div className="title" style={t.status === 'done' ? { textDecoration: 'line-through', opacity: 0.6 } : undefined}>
          #{t.id} {t.title}
        </div>
        <div className="sub">
          {chip}
          <span>👤 {t.assignee}</span>
          {t.deadline && <span>⏰ {t.deadline}</span>}
          {showGroup && <span>👥 {t.group}</span>}
        </div>
      </div>
      {t.status !== 'done' && (
        <div className="actions">
          <button className="btn small" disabled={busy}
            onClick={() => run(() => api.post(`/api/app/tasks/${t.id}/done`), 'Đã xong, đã báo nhóm 🎉').then(onChange)}>✔️ Xong</button>
        </div>
      )}
    </div>
  )
}

export default function Overview() {
  const state = useLoad(() => api.get<O>('/api/app/overview'))
  return (
    <Loading state={state}>
      {(o) => (
        <>
          <div className="page-head">
            <div>
              <h1>{greeting()}, {o.me.name}! 👋</h1>
              <p>Hôm nay bạn có {o.today.length} việc cần nhớ.</p>
            </div>
          </div>

          <div className="card" style={{ marginBottom: 16 }}>
            <QuickAdd onAdded={state.reload} />
          </div>

          <div className="grid cols-4" style={{ marginBottom: 16 }}>
            <a href="#/reminders" className="card stat"><div className="ico">⏰</div><div><b>{o.pendingCount}</b><span>Nhắc đang chờ</span></div></a>
            <a href="#/groups" className="card stat"><div className="ico">📌</div><div><b>{o.myTasks.length}</b><span>Việc nhóm của bạn</span></div></a>
            <a href="#/notes" className="card stat"><div className="ico">🗂️</div><div><b>{o.noteCount}</b><span>Ghi chú & ảnh</span></div></a>
            <a href="#/groups" className="card stat"><div className="ico">👥</div><div><b>{o.groupCount}</b><span>Nhóm</span></div></a>
          </div>

          <FinancePreview/>
          <div className="grid cols-2">
            <div className="card">
              <h2>📅 Hôm nay</h2>
              {o.today.length === 0 ? <Empty icon="🌤️">Hôm nay không có nhắc nào</Empty>
                : <div className="list">{o.today.map((r) => <ReminderRow key={r.id} r={r} onChange={state.reload} />)}</div>}
            </div>
            <div className="card">
              <h2>⏭️ Sắp tới <a className="more" href="#/reminders">Xem tất cả →</a></h2>
              {o.upcoming.length === 0 ? <Empty icon="📭">Chưa có nhắc nào. Thêm ở ô phía trên!</Empty>
                : <div className="list">{o.upcoming.map((r) => <ReminderRow key={r.id} r={r} onChange={state.reload} />)}</div>}
            </div>
            <div className="card">
              <h2>📌 Việc nhóm của bạn <a className="more" href="#/groups">Các nhóm →</a></h2>
              {o.myTasks.length === 0 ? <Empty icon="🎉">Không có việc nhóm nào đang chờ</Empty>
                : <div className="list">{o.myTasks.map((t) => <TaskRow key={t.id} t={t} onChange={state.reload} />)}</div>}
            </div>
            <div className="card">
              <h2>🗂️ Ghi chú gần đây <a className="more" href="#/notes">Tất cả →</a></h2>
              {o.recentNotes.length === 0 ? <Empty icon="📝">Nhắn "ghi: …" hoặc gửi ảnh cho bot để lưu</Empty> : (
                <div className="list">
                  {o.recentNotes.map((n) => (
                    <div className="row" key={n.id}>
                      {n.photo ? <NotePhoto id={n.id} className="thumb-sm" /> : <span style={{ fontSize: 20 }}>📝</span>}
                      <div className="body">
                        <div className="title" style={{ fontWeight: 500 }}>
                          {(n.content ?? n.aiText ?? 'Ảnh không chú thích').slice(0, 90)}
                        </div>
                        <div className="sub">#{n.id} · {n.createdAt}</div>
                      </div>
                    </div>
                  ))}
                </div>
              )}
            </div>
          </div>
        </>
      )}
    </Loading>
  )
}
