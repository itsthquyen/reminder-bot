import {api} from '../api'
import {Loading, useLoad} from '../ui'

// Biểu đồ vẽ bằng SVG thuần: không thêm thư viện, đổi màu theo giao diện sáng/tối.
export type MonthPoint={month:string;income:number;expense:number}

const full=new Intl.NumberFormat('vi-VN')
export function compact(n:number){
  const a=Math.abs(n)
  const sign=n<0?'−':''
  if(a>=1e9) return sign+(a/1e9).toFixed(1).replace(/\.0$/,'').replace('.',',')+' tỷ'
  if(a>=1e6) return sign+(a/1e6).toFixed(1).replace(/\.0$/,'').replace('.',',')+'tr'
  if(a>=1e3) return sign+Math.round(a/1e3)+'k'
  return sign+a
}

const W=600,H=230,L=44,R=8,T=14,B=34
const label=(m:string)=>m.slice(5,7)+'/'+m.slice(2,4)

export function TrendChart({months}:{months:MonthPoint[]}){
  const max=Math.max(1,...months.flatMap(m=>[m.income,Math.max(0,m.expense)]))
  const plot=H-T-B,slot=(W-L-R)/Math.max(1,months.length),bar=Math.min(26,slot/2.6)
  const y=(v:number)=>T+plot-(Math.max(0,v)/max)*plot
  const summary=months.map(m=>`${label(m.month)}: thu ${full.format(m.income)} đ, chi ${full.format(m.expense)} đ`).join('; ')
  return <svg className="chart" viewBox={`0 0 ${W} ${H}`} role="img" aria-label={'Thu và chi theo tháng. '+summary}>
    {[0,.5,1].map(f=><g key={f}>
      <line x1={L} x2={W-R} y1={T+plot-f*plot} y2={T+plot-f*plot} stroke="var(--line)"/>
      <text x={L-6} y={T+plot-f*plot+4} textAnchor="end" fontSize="11" fill="var(--muted)">{compact(max*f)}</text>
    </g>)}
    {months.map((m,i)=>{
      const cx=L+slot*i+slot/2
      return <g key={m.month}>
        <rect x={cx-bar-1} y={y(m.income)} width={bar} height={T+plot-y(m.income)} rx="3" fill="var(--ok)"><title>{`Thu ${label(m.month)}: ${full.format(m.income)} đ`}</title></rect>
        <rect x={cx+1} y={y(m.expense)} width={bar} height={T+plot-y(m.expense)} rx="3" fill="var(--bad)"><title>{`Chi ${label(m.month)}: ${full.format(m.expense)} đ`}</title></rect>
        <text x={cx} y={H-14} textAnchor="middle" fontSize="12" fill="var(--muted)">{label(m.month)}</text>
      </g>
    })}
  </svg>
}

export function DailyChart({days}:{days:{day:string;amount:number}[]}){
  const max=Math.max(1,...days.map(d=>d.amount))
  const plot=H-T-B,slot=(W-L-R)/Math.max(1,days.length),bar=Math.max(2,Math.min(22,slot*.7))
  const step=Math.max(1,Math.ceil(days.length/8))
  const summary=days.filter(d=>d.amount>0).map(d=>`${d.day.slice(8)}/${d.day.slice(5,7)}: ${full.format(d.amount)} đ`).join('; ')
  return <svg className="chart" viewBox={`0 0 ${W} ${H}`} role="img" aria-label={'Chi theo ngày. '+(summary||'Chưa có khoản chi.')}>
    {[0,.5,1].map(f=><g key={f}>
      <line x1={L} x2={W-R} y1={T+plot-f*plot} y2={T+plot-f*plot} stroke="var(--line)"/>
      <text x={L-6} y={T+plot-f*plot+4} textAnchor="end" fontSize="11" fill="var(--muted)">{compact(max*f)}</text>
    </g>)}
    {days.map((d,i)=>{
      const cx=L+slot*i+slot/2,h=(d.amount/max)*plot
      return <g key={d.day}>
        <rect x={cx-bar/2} y={T+plot-h} width={bar} height={h} rx="2" fill="var(--bad)"><title>{`${d.day.slice(8)}/${d.day.slice(5,7)}: ${full.format(d.amount)} đ`}</title></rect>
        {i%step===0 && <text x={cx} y={H-14} textAnchor="middle" fontSize="11" fill="var(--muted)">{d.day.slice(8)}/{d.day.slice(5,7)}</text>}
      </g>
    })}
  </svg>
}

/** Cộng chi ròng theo từng ngày trong khoảng (đã tách khoản nhiều phần thì tổng vẫn bằng khoản gốc). */
export function dailyExpense(entries:{day:string;income:boolean;amount:number}[],from:string,to:string){
  const map=new Map<string,number>()
  for(const e of entries) if(!e.income) map.set(e.day,(map.get(e.day)||0)+e.amount)
  const out:{day:string;amount:number}[]=[]
  const end=new Date(to+'T00:00:00Z')
  for(let d=new Date(from+'T00:00:00Z');d<=end;d.setUTCDate(d.getUTCDate()+1)){
    const key=d.toISOString().slice(0,10)
    out.push({day:key,amount:Math.max(0,map.get(key)||0)})
  }
  return out
}

export function TrendCard(){
  const state=useLoad(()=>api.get<MonthPoint[]>('/api/app/finance/trend?months=6'))
  return <section className="card">
    <h2>Thu chi 6 tháng gần nhất</h2>
    <Loading state={state}>{months=><>
      <div className="legend"><span><i style={{background:'var(--ok)'}}/>Thu</span><span><i style={{background:'var(--bad)'}}/>Chi (đã trừ hoàn)</span></div>
      <TrendChart months={months}/>
    </>}</Loading>
  </section>
}
