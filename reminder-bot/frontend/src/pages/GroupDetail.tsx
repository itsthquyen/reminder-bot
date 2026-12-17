import { useState } from 'react'
import { api, type GroupDetail as G, type Me, type Task } from '../api'
import { Empty, Loading, PageHead, useAction, useLoad } from '../ui'

function GroupTask({ t, canManage, meId, onChange }: { t: Task; canManage: boolean; meId: number; onChange: () => void }) {
  const { busy, run } = useAction()
  const mine = t.assigneeId === meId
  return (
    <div className="row">
      <span className={'dot ' + (t.status === 'done' ? 'ok' : t.status === 'overdue' ? 'bad' : '')} />
      <div className="body">
        <div className="title" style={t.status === 'done' ? { textDecoration: 'line-through', opacity: 0.6 } : undefined}>
          #{t.id} {t.title}
        </div>
        <div className="sub">
          {t.status === 'done' ? <span className="chip ok">Xong</span>
            : t.status === 'overdue' ? <span className="chip bad">Trễ hạn</span> : <span className="chip brand">Đang làm</span>}
          <span>👤 {t.assignee}{mine ? ' (bạn)' : ''}</span>
          {t.deadline && <span>⏰ {t.deadline}</span>}
        </div>
      </div>
      {t.status !== 'done' && (
        <div className="actions">
          {(mine || canManage) && (
            <button className="btn small" disabled={busy}
              onClick={() => run(() => api.post(`/api/app/tasks/${t.id}/done`), 'Đã xong, đã báo nhóm 🎉').then(onChange)}>✔️ Xong</button>
          )}
          {canManage && (
            <button className="btn icon danger" title="Hủy việc" disabled={busy}
              onClick={() => confirm(`Hủy việc #${t.id}?`) && run(() => api.post(`/api/app/tasks/${t.id}/cancel`), 'Đã hủy').then(onChange)}>🗑️</button>
          )}
        </div>
      )}
    </div>
  )
}

export default function GroupDetail({ id, me }: { id: number; me: Me }) {
  const state = useLoad(() => api.get<G>(`/api/app/groups/${id}`), [id])
  const [text, setText] = useState('')
  const [assignee, setAssignee] = useState<string>('')
  const [filter, setFilter] = useState<'open' | 'all' | 'mine'>('open')
  const { busy, run } = useAction()

  const assign = async () => {
    const ok = await run(() => api.post(`/api/app/groups/${id}/tasks`, {
      text, assigneeId: assignee ? Number(assignee) : null,
    }), 'Đã giao việc và báo vào nhóm')
    if (ok) {
      setText('')
      state.reload()
    }
  }

  return (
    <Loading state={state}>
      {(g) => {
        const canManage = g.role === 'OWNER' || g.role === 'ADMIN'
        const done = g.tasks.filter((t) => t.status === 'done').length
        const overdue = g.tasks.filter((t) => t.status === 'overdue').length
        const open = g.tasks.length - done
        const total = g.tasks.length || 1
        const shown = g.tasks.filter((t) => filter === 'all' || (filter === 'open' ? t.status !== 'done' : t.assigneeId === me.id))
        return (
          <>
            <PageHead title={`👥 ${g.name}`} sub={`${g.members.length} thành viên · bạn là ${canManage ? 'trưởng nhóm' : 'thành viên'}`}>
              <a className="btn" href="#/groups">← Các nhóm</a>
            </PageHead>

            <div className="grid cols-4" style={{ marginBottom: 16 }}>
              <div className="card stat"><div className="ico">⏳</div><div><b>{open - overdue}</b><span>Đang làm</span></div></div>
              <div className="card stat"><div className="ico">🔴</div><div><b>{overdue}</b><span>Trễ hạn</span></div></div>
              <div className="card stat"><div className="ico">✅</div><div><b>{done}</b><span>Xong (7 ngày)</span></div></div>
              <div className="card stat"><div className="ico">👤</div><div><b>{g.members.length}</b><span>Thành viên</span></div></div>
            </div>
            <div className="progress" style={{ marginBottom: 16 }}>
              <div style={{ width: `${(done / total) * 100}%`, background: 'var(--ok)' }} />
              <div style={{ width: `${((open - overdue) / total) * 100}%`, background: 'var(--brand)' }} />
              <div style={{ width: `${(overdue / total) * 100}%`, background: 'var(--bad)' }} />
            </div>

            <div className="card" style={{ marginBottom: 16 }}>
              <h2>➕ Giao việc</h2>
              <div className="inline">
                <input className="input" placeholder='Việc + hạn, vd: "làm slide thứ 5 20h"' value={text}
                  onChange={(e) => setText(e.target.value)} onKeyDown={(e) => e.key === 'Enter' && text.trim() && assign()} />
                <select className="input" style={{ flex: '0 0 200px' }} value={assignee} onChange={(e) => setAssignee(e.target.value)}>
                  <option value="">Giao cho: chính mình</option>
                  {g.members.filter((m) => m.userId !== me.id).map((m) => <option key={m.userId} value={m.userId}>{m.name}</option>)}
                </select>
                <button className="btn primary" disabled={busy || !text.trim()} onClick={assign}>Giao</button>
              </div>
              <p className="hint" style={{ margin: '8px 0 0' }}>Người được giao được nhắc trước hạn 1 ngày và 2 giờ. Bot báo vào nhóm Telegram.</p>
            </div>

            <div className="grid" style={{ gridTemplateColumns: 'minmax(0, 2fr) minmax(0, 1fr)' }}>
              <div className="card">
                <h2>
                  Việc của nhóm
                  <span className="inline">
                    {(['open', 'mine', 'all'] as const).map((f) => (
                      <button key={f} className={'btn small' + (filter === f ? ' primary' : '')} onClick={() => setFilter(f)}>
                        {f === 'open' ? 'Chưa xong' : f === 'mine' ? 'Của tôi' : 'Tất cả'}
                      </button>
                    ))}
                  </span>
                </h2>
                {shown.length === 0 ? <Empty icon="🎉">Không có việc nào</Empty> : (
                  <div className="list">
                    {shown.map((t) => <GroupTask key={t.id} t={t} canManage={canManage} meId={me.id} onChange={state.reload} />)}
                  </div>
                )}
              </div>
              <div className="card">
                <h2>Thành viên</h2>
                <div className="list">
                  {g.members.map((m) => {
                    const mine = g.tasks.filter((t) => t.assigneeId === m.userId)
                    return (
                      <div className="row" key={m.userId}>
                        <span style={{ fontSize: 20 }}>{m.role === 'OWNER' ? '👑' : '👤'}</span>
                        <div className="body">
                          <div className="title">{m.name}{m.userId === me.id ? ' (bạn)' : ''}</div>
                          <div className="sub">
                            <span>✅ {mine.filter((t) => t.status === 'done').length}</span>
                            <span>⏳ {mine.filter((t) => t.status !== 'done').length}</span>
                          </div>
                        </div>
                      </div>
                    )
                  })}
                </div>
              </div>
            </div>
          </>
        )
      }}
    </Loading>
  )
}
