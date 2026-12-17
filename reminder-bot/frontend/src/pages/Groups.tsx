import { api, type GroupSummary, type Task } from '../api'
import { Empty, Loading, PageHead, useLoad } from '../ui'
import { TaskRow } from './Overview'

export default function Groups() {
  const groups = useLoad(() => api.get<GroupSummary[]>('/api/app/groups'))
  const tasks = useLoad(() => api.get<Task[]>('/api/app/tasks'))
  return (
    <>
      <PageHead title="👥 Nhóm" sub="Các nhóm Telegram có bot. Thêm bot vào nhóm rồi gõ /help trong nhóm để bắt đầu." />
      <Loading state={groups}>
        {(list) => list.length === 0 ? (
          <div className="card"><Empty icon="👥">Bạn chưa ở nhóm nào có bot. Thêm bot vào một nhóm Telegram nhé!</Empty></div>
        ) : (
          <div className="grid cols-3" style={{ marginBottom: 16 }}>
            {list.map((g) => {
              const total = g.open + g.done7 || 1
              return (
                <a key={g.id} href={`#/groups/${g.id}`} className="card">
                  <h2>{g.name} <span className="chip">{g.role === 'OWNER' ? 'Trưởng nhóm' : 'Thành viên'}</span></h2>
                  <div className="progress" style={{ marginBottom: 10 }}>
                    <div style={{ width: `${(g.done7 / total) * 100}%`, background: 'var(--ok)' }} />
                    <div style={{ width: `${((g.open - g.overdue) / total) * 100}%`, background: 'var(--brand)' }} />
                    <div style={{ width: `${(g.overdue / total) * 100}%`, background: 'var(--bad)' }} />
                  </div>
                  <div className="inline">
                    <span className="chip ok">✅ {g.done7} xong</span>
                    <span className="chip brand">⏳ {g.open - g.overdue} đang làm</span>
                    {g.overdue > 0 && <span className="chip bad">🔴 {g.overdue} trễ</span>}
                  </div>
                </a>
              )
            })}
          </div>
        )}
      </Loading>
      <div className="card">
        <h2>📌 Việc được giao cho bạn</h2>
        <Loading state={tasks}>
          {(list) => list.length === 0 ? <Empty icon="🎉">Không có việc nào đang chờ</Empty>
            : <div className="list">{list.map((t) => <TaskRow key={t.id} t={t} onChange={() => { tasks.reload(); groups.reload() }} />)}</div>}
        </Loading>
      </div>
    </>
  )
}
