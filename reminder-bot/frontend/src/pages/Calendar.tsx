import { useMemo, useState } from 'react'
import { api, type CalendarEvent } from '../api'
import { Empty, PageHead, Spinner, useLoad } from '../ui'
import { QuickAdd } from './Overview'

const DOW = ['T2', 'T3', 'T4', 'T5', 'T6', 'T7', 'CN']
const MONTHS = ['Tháng 1', 'Tháng 2', 'Tháng 3', 'Tháng 4', 'Tháng 5', 'Tháng 6', 'Tháng 7', 'Tháng 8', 'Tháng 9', 'Tháng 10', 'Tháng 11', 'Tháng 12']

const iso = (d: Date) => `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`

/** Lưới tháng bắt đầu từ Thứ Hai. */
function monthGrid(year: number, month: number): Date[] {
  const first = new Date(year, month, 1)
  const offset = (first.getDay() + 6) % 7 // Thứ Hai = 0
  const start = new Date(year, month, 1 - offset)
  const days: Date[] = []
  for (let i = 0; i < 42; i++) days.push(new Date(start.getFullYear(), start.getMonth(), start.getDate() + i))
  return days
}

export default function Calendar() {
  const today = new Date()
  const [ym, setYm] = useState({ y: today.getFullYear(), m: today.getMonth() })
  const [selected, setSelected] = useState(iso(today))
  const days = useMemo(() => monthGrid(ym.y, ym.m), [ym])
  const state = useLoad(
    () => api.get<CalendarEvent[]>(`/api/app/calendar?from=${iso(days[0])}&to=${iso(days[41])}`),
    [ym.y, ym.m],
  )

  const byDay = useMemo(() => {
    const map = new Map<string, CalendarEvent[]>()
    for (const e of state.data ?? []) {
      const k = e.start.slice(0, 10)
      map.set(k, [...(map.get(k) ?? []), e])
    }
    return map
  }, [state.data])

  const move = (delta: number) => {
    const d = new Date(ym.y, ym.m + delta, 1)
    setYm({ y: d.getFullYear(), m: d.getMonth() })
  }
  const selEvents = byDay.get(selected) ?? []
  const [sy, sm, sd] = selected.split('-')

  return (
    <>
      <PageHead title="📅 Lịch" sub="Nhắc việc (kể cả nhắc lặp lại) và hạn việc nhóm.">
        <div className="inline">
          <button className="btn" onClick={() => move(-1)}>‹</button>
          <b style={{ minWidth: 130, textAlign: 'center' }}>{MONTHS[ym.m]} {ym.y}</b>
          <button className="btn" onClick={() => move(1)}>›</button>
          <button className="btn" onClick={() => { setYm({ y: today.getFullYear(), m: today.getMonth() }); setSelected(iso(today)) }}>Hôm nay</button>
        </div>
      </PageHead>

      <div className="grid" style={{ gridTemplateColumns: 'minmax(0, 1fr)' }}>
        <div className="card">
          <div className="cal-head">{DOW.map((d) => <div key={d}>{d}</div>)}</div>
          {state.data === null && !state.error ? <Spinner /> : (
            <div className="cal">
              {days.map((d) => {
                const k = iso(d)
                const evs = byDay.get(k) ?? []
                const cls = ['day', d.getMonth() !== ym.m && 'other', k === iso(today) && 'today', k === selected && 'sel']
                  .filter(Boolean).join(' ')
                return (
                  <div key={k} className={cls} onClick={() => setSelected(k)}>
                    <span className="n">{d.getDate()}</span>
                    {evs.slice(0, 3).map((e, i) => (
                      <span key={i} className={'ev' + (e.type === 'task' ? ' task' : '') + (e.status === 'DONE' ? ' done' : '')}>
                        {e.start.slice(11, 16)} {e.title}
                      </span>
                    ))}
                    {evs.length > 3 && <span className="ev more">+{evs.length - 3} nữa</span>}
                    <span className="dots">{evs.slice(0, 6).map((e, i) => <i key={i} className={e.type === 'task' ? 'task' : ''} />)}</span>
                  </div>
                )
              })}
            </div>
          )}
        </div>

        <div className="card">
          <h2>Ngày {sd}/{sm}/{sy}</h2>
          {selEvents.length === 0 ? <Empty icon="🗓️">Không có gì trong ngày này</Empty> : (
            <div className="list">
              {selEvents.map((e, i) => (
                <div className="row" key={i}>
                  <span className={'dot' + (e.type === 'task' ? ' warn' : '') + (e.status === 'DONE' ? ' ok' : '')} />
                  <div className="body">
                    <div className="title">{e.title}</div>
                    <div className="sub">
                      <span>⏰ {e.start.slice(11, 16)}</span>
                      {e.type === 'task' && <span>👥 {e.group}</span>}
                      {e.status === 'DONE' && <span className="chip ok">Xong</span>}
                      {e.status === 'overdue' && <span className="chip bad">Trễ hạn</span>}
                    </div>
                  </div>
                </div>
              ))}
            </div>
          )}
          <div style={{ marginTop: 12 }}><QuickAdd onAdded={state.reload} /></div>
        </div>
      </div>
    </>
  )
}
