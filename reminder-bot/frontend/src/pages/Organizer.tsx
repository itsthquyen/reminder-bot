import {useEffect,useRef,useState} from 'react'
import {api,auth} from '../api'
import {Loading,PageHead,useAction,useLoad,useToast} from '../ui'
import './organizer.css'

const endpoint='/api/app/organizer'
const names={MEMORY:'Bộ nhớ',CONTACT:'Liên hệ',PROJECT:'Dự án',TASK:'Công việc',BILL:'Hóa đơn',GOAL:'Tiết kiệm',HABIT:'Thói quen',DOCUMENT:'Tài liệu'}
type Kind=keyof typeof names
const tabs=(Object.keys(names) as Kind[]).filter(k=>k!=='TASK')
const stages={TODO:'Chờ làm',DOING:'Đang làm',DONE:'Hoàn thành'}
type Stage=keyof typeof stages
type Item={id:number;kind:Kind;title:string;detail:string;due:string|null;parent:number|null;blockedBy:number|null;stage:Stage;priority:number;amount:number;cycleDay:number|null;revision:number;reminder:number|null;progress:number;streak:number;days:number;logged:boolean;created:string}
type Draft=Partial<Item>&{kind:Kind}
type View={today:string;items:Item[];stats:{income:number;expense:number;previousExpense:number;forecast:number;fixed:number;unpaid:number;saved:number;largest:number;largestLabel:string}}
type History={day:string;kind:string;amount:number;id:number}
const fmt=(n:number)=>n.toLocaleString('vi-VN')+' đ'
const date=(d:string)=>d.split('-').reverse().join('/')
const clean=(s:string)=>s.toLowerCase().normalize('NFD').replace(/[\u0300-\u036f]/g,'').replaceAll('đ','d')
const select=(id:number)=>endpoint+'/'+id

function HistoryPanel({item}:{item:Item}){
  const state=useLoad(()=>api.get<History[]>(select(item.id)+'/events'),[item.id,item.revision])
  return <Loading state={state}>{rows=><>{!rows.length&&<p>Chưa có lịch sử.</p>}
    {rows.map(r=><div className="org-history" key={r.id}><span>{date(r.day)}</span><b>{r.kind==='LOG'?'Đã hoàn thành':fmt(r.amount)}</b></div>)}
    {rows.length===100&&<small>100 lần gần nhất</small>}</>}</Loading>
}

function Editor({initial,all,close,refresh}:{initial:Draft;all:Item[];close:()=>void;refresh:()=>void}){
  const [d,set]=useState(initial)
  const {busy,run}=useAction()
  const k=d.kind
  const task=k==='TASK'
  async function save(){
    const data={kind:k,title:d.title?.trim(),detail:d.detail||'',due:d.due||null,amount:d.amount||0,cycleDay:d.cycleDay??null,
      parent:d.parent??null,blockedBy:d.blockedBy??null,revision:d.revision,priority:d.priority||2}
    if(await run(()=>d.id?api.put(select(d.id),data):api.post(endpoint,data),'Đã lưu '+names[k].toLowerCase())){close();refresh()}
  }
  return <dialog ref={el=>{if(el&&!el.open)el.showModal()}} className="card org-modal" onCancel={close} aria-label={names[k]}>
    <form onSubmit={e=>{e.preventDefault();void save()}}>
      <h2>{d.id?'Sửa':'Thêm'} {names[k].toLowerCase()}</h2>
      <label className="field">{k==='CONTACT'?'Họ tên':'Tên'}<input className="input" required autoFocus maxLength={160} value={d.title||''} onChange={e=>set({...d,title:e.target.value})}/></label>
      <label className="field">{k==='CONTACT'?'Quan hệ và thông tin liên hệ':'Nội dung'}<textarea className="input" rows={3} maxLength={3000} value={d.detail||''} onChange={e=>set({...d,detail:e.target.value})}/></label>
      {['GOAL','BILL'].includes(k)&&<label className="field">Số tiền (đồng)<input required type="number" min="1" max="999999999999" step="1" className="input" value={d.amount||''} onChange={e=>set({...d,amount:Number(e.target.value)})}/></label>}
      {task&&<button type="button" className="btn small" onClick={()=>set({...d,detail:(d.detail?d.detail+'\n':'')+'[ ] '})}>＋ Dòng kiểm tra trong nội dung</button>}
      {k==='CONTACT'&&<label className="field">Sinh nhật (ngày/tháng)<input className="input" type="text" placeholder="20/10" pattern="[0-9]{2}/[0-9]{2}" defaultValue={d.due?date(d.due).slice(0,5):''} onChange={e=>set({...d,due:e.target.value?'2000-'+e.target.value.split('/').reverse().join('-'):null})}/><small>Nhắc lúc 8h vào sinh nhật sắp tới</small></label>}
      {(task||k==='GOAL')&&<label className="field">Hạn hoàn thành<input className="input" type="date" value={d.due||''} onChange={e=>set({...d,due:e.target.value||null})}/></label>}
      {(k==='BILL'||k==='HABIT')&&<label className="field">{k==='BILL'?'Ngày đóng mỗi tháng (1–31)':'Giờ nhắc hằng ngày (0–23, để trống nếu không cần)'}<input type="number" required={k==='BILL'} className="input" min={k==='BILL'?1:0} max={k==='BILL'?31:23} value={d.cycleDay??''} onChange={e=>set({...d,cycleDay:e.target.value?Number(e.target.value):null})}/></label>}
      {task&&<>
        <label className="field">Ưu tiên<select className="input" value={d.priority||2} onChange={e=>set({...d,priority:Number(e.target.value)})}>
          <option value={1}>Cao</option><option value={2}>Vừa</option><option value={3}>Thấp</option>
        </select></label>
        <label className="field">Phải hoàn thành trước<select className="input" value={d.blockedBy||''} onChange={e=>set({...d,blockedBy:Number(e.target.value)||null})}>
          <option value="">Không phụ thuộc</option>{all.filter(x=>x.parent===d.parent&&x.id!==d.id).map(x=><option key={x.id} value={x.id}>{x.title}</option>)}
        </select></label>
      </>}
      <div className="inline"><button type="button" className="btn" onClick={close}>Hủy</button><button className="btn primary" disabled={busy}>Lưu</button></div>
    </form>
  </dialog>
}

async function fileRequest(path:string,file?:File) {
  const data=new FormData()
  if(file)data.set('file',file)
  const response=await fetch(endpoint+'/files'+path,{method:file?'POST':'GET',body:file?data:undefined,headers:{Authorization:'Bearer '+auth.token}})
  if(!response.ok)throw Error((await response.json().catch(()=>({}))).error||'Không xử lý được tệp. Kiểm tra định dạng và dung lượng.')
  return response
}

function Microphone({upload}:{upload:(file:File)=>void}){
  const ref=useRef<MediaRecorder|null>(null)
  const [recording,setRecording]=useState(false)
  const toast=useToast()
  useEffect(()=>()=>{if(ref.current){ref.current.onstop=null;ref.current.stream.getTracks().forEach(t=>t.stop())}},[])
  async function record(){
    if(recording){ref.current?.stop();return}
    let stream:MediaStream|undefined
    try{
      if(!navigator.mediaDevices?.getUserMedia||!window.MediaRecorder)throw Error('unsupported')
      stream=await navigator.mediaDevices.getUserMedia({audio:true})
      const mimeType=['audio/webm;codecs=opus','audio/ogg;codecs=opus'].find(t=>MediaRecorder.isTypeSupported(t))
      if(!mimeType)throw Error('unsupported')
      const recorder=new MediaRecorder(stream,{mimeType,audioBitsPerSecond:48000})
      ref.current=recorder
      const parts:Blob[]=[]
      recorder.ondataavailable=e=>parts.push(e.data)
      recorder.onstop=()=>{
        recorder.stream.getTracks().forEach(t=>t.stop())
        setRecording(false);ref.current=null
        upload(new File(parts,'voice.webm',{type:mimeType}))
      }
      recorder.start()
      setRecording(true)
      setTimeout(()=>{if(recorder.state==='recording')recorder.stop()},29000)
    }catch{stream?.getTracks().forEach(t=>t.stop());toast('Không thể mở mic. Kiểm tra quyền hoặc chọn tệp âm thanh.',true)}
  }
  return <button type="button" className="btn" onClick={record}>{recording?'Dừng và chuyển thành chữ':'Ghi âm tối đa 30 giây'}</button>
}

function Inbox({refresh}:{refresh:()=>void}){
  const [mode,setMode]=useState('file')
  const [text,setText]=useState('')
  const [command,setCommand]=useState('')
  const [draft,setDraft]=useState<{text:string;token:string}|null>(null)
  const {busy,run}=useAction()
  async function process(file:File){
    setText('');setCommand('');setDraft(null)
    await run(async()=>{
      if(file.size>1800000)throw Error('Tệp vượt giới hạn 1,8 MB.')
      const result=await (await fileRequest(mode==='file'?'':'/read?mode='+mode,file)).json()
      if(mode==='file'){refresh();setText(result.detail||'Đã lưu bản gốc. Không có văn bản đọc được.')}
      else {setText(result.text);setCommand(result.suggestion)}
    },mode==='file'?'Đã lưu tài liệu':'Đã đọc, chưa ghi giao dịch')
  }
  return <section className="card">
    <h2>Nhập dữ liệu</h2>
    <div className="inline">{[['file','Lưu tài liệu'],['receipt','Đọc hóa đơn'],['voice','Giọng nói']].map(([id,label])=>
      <button key={id} disabled={busy} className={'btn small '+(id===mode?'primary':'')} onClick={()=>{setMode(id);setText('');setCommand('');setDraft(null)}}>{label}</button>)}</div>
    <p className="hint">{mode==='file'?'PDF có chữ, DOCX, XLSX, CSV hoặc TXT. Lưu bản gốc và lập chỉ mục tối đa 30.000 ký tự.':mode==='voice'?'OGG, WebM hoặc WAV tối đa 30 giây. Giọng nói được gửi tới máy chủ của bot để nhận dạng.':'Chọn ảnh biên lai rõ chữ. Máy chủ cần Tesseract tiếng Việt.'} Tối đa 1,8 MB.</p>
    {mode==='voice'&&!busy&&<Microphone upload={f=>void process(f)}/>}
    <input key={mode} aria-label="Chọn tệp" type="file" disabled={busy} accept={mode==='file'?'.pdf,.docx,.xlsx,.txt,.csv':mode==='voice'?'.ogg,.webm,.wav':'image/png,image/jpeg'} onChange={e=>{const file=e.target.files?.[0];if(file)void process(file);e.target.value=''}}/>
    {busy&&<p role="status">Đang xử lý…</p>}
    {text&&<pre>{text}</pre>}
    {text&&mode==='file'&&<button className="btn small" onClick={()=>{
      const rows=text.trim().split(/\r?\n/).map(row=>row.trim().split(/[\t,;]/).map(x=>x.trim()))
      if(rows[0]?.[0]?.toLowerCase()==='loại')rows.shift()
      if(rows.length>12 || rows.some(c=>c.length!==3||!/^(thu|chi)$/i.test(c[0])||!c[1]||!(/^[1-9][0-9]{0,11}$/).test(c[2]))) {
        setCommand('');setText('Cần 1–12 dòng, ba cột Loại, Nội dung, Số tiền. Ví dụ chi,ăn sáng,30000. Tệp gốc vẫn được giữ.');return
      }
      setCommand(rows.map(c=>c[0]+' '+c[1]+' '+c[2]+'đ').join('; '));setMode('receipt')
    }}>Chuẩn bị giao dịch từ bảng 3 cột</button>}
    {text&&mode!=='file'&&<>
      <label className="field">Kiểm tra câu giao dịch<input className="input" value={command} onChange={e=>{setCommand(e.target.value);setDraft(null)}}/></label>
      <p className="hint">Chỉ áp dụng cho thu chi. Khi AI bật, câu này được gửi cho Claude sau khi thay số tiền bằng mã.</p>
      {draft?<><pre>{draft.text}</pre><button disabled={busy} className="btn primary" onClick={()=>run(async()=>{
        await api.post('/api/app/wallets/'+draft.token+'/confirm');setDraft(null);setCommand('');setText('');refresh()
      },'Đã ghi sổ')}>Xác nhận ghi sổ</button></>:<button disabled={busy||!command.trim()} className="btn" onClick={()=>run(async()=>{
        setDraft(await api.post('/api/app/wallets/preview',{text:'/ai '+command}))
      })}>Xem trước giao dịch</button>}
      <button className="btn" onClick={()=>{setDraft(null);setText('');setCommand('')}}>Bỏ qua</button>
    </>}
  </section>
}

export default function Organizer(){
  const state=useLoad(()=>api.get<View>(endpoint))
  const [tab,setTab]=useState<Kind>('MEMORY')
  const [draft,edit]=useState<Draft|null>(null)
  const [project,choose]=useState<number>()
  const [q,search]=useState('')
  const [history,show]=useState<number>()
  const [content,read]=useState('')
  const {busy,run}=useAction()
  const toast=useToast()
  async function change(i:Item,action:string){
    let amount=0
    if(action==='UNDO_PAY'&&!window.confirm('Hoàn tác khoản chi hóa đơn của tháng hiện tại?'))return
    if(action==='PAY'&&!window.confirm('Ghi chi '+fmt(i.amount)+' cho '+i.title+' trong tháng hiện tại từ ví mặc định?'))return
    if(action==='ADD'||action==='WITHDRAW'){
      const input=window.prompt((action==='ADD'?'Góp vào':'Rút khỏi')+' mục tiêu, đơn vị đồng. Không thay đổi số dư ví.')
      if(!input)return
      if(!/^[1-9]\d{0,11}$/.test(input)){toast('Kiểm tra số tiền.',true);return}
      amount=Number(input)
    }
    await run(()=>api.post(select(i.id)+'/action',{revision:i.revision,action,amount}),'Đã cập nhật')
    state.reload()
  }
  async function remove(i:Item){
    if(!window.confirm('Xóa '+i.title+' và lịch sử liên quan? Các giao dịch đã ghi vẫn được giữ.'))return
    await run(()=>api.del(select(i.id)+'?revision='+i.revision),'Đã xóa')
    state.reload()
  }
  function tools(i:Item){
    return <div className="inline">
      {i.kind!=='DOCUMENT'&&<button className="btn small" onClick={()=>edit(i)}>Sửa</button>}
      {['HABIT','BILL','GOAL'].includes(i.kind)&&<button className="btn small" onClick={()=>show(history===i.id?undefined:i.id)}>Lịch sử</button>}
      <button className="btn small danger" disabled={busy} onClick={()=>remove(i)}>Xóa</button>
    </div>
  }
  return <div className="organizer">
    <PageHead title="Sổ cá nhân" sub="Bộ nhớ, công việc và những mục tiêu của bạn">
      <button className="btn" onClick={state.reload}>Làm mới</button>
    </PageHead>
    <nav className="org-tabs" aria-label="Sổ cá nhân">{tabs.map(k=><button key={k} className="btn" aria-pressed={tab===k} onClick={()=>{setTab(k);search('');read('');show(undefined)}}>{names[k]}</button>)}</nav>
    <Loading state={state}>{v=>{
      const items=v.items.filter(i=>i.kind===tab&&clean(i.title+' '+i.detail).includes(clean(q.trim())))
      const active=items.find(i=>i.id===project)||items[0]
      const tasks=active?v.items.filter(i=>i.parent===active.id).sort((a,b)=>a.priority-b.priority||a.id-b.id):[]
      const done=tasks.filter(i=>i.stage==='DONE').length
      const stats=v.stats
      return <>
        {tab==='DOCUMENT'&&<Inbox refresh={state.reload}/>}
        {['GOAL','BILL'].includes(tab)&&<section className="card"><h2>Tài chính tháng này</h2>
          <div className="org-metrics">{[['Thu nhập',stats.income],['Chi ròng',stats.expense],['Cùng kỳ tháng trước',stats.previousExpense],['Ước tính cuối tháng',stats.forecast],['Cố định chưa đóng',stats.unpaid],['Đã tích lũy các quỹ',stats.saved]].map(([label,n])=><div key={label}><small>{label}</small><strong>{fmt(Number(n))}</strong></div>)}</div>
          {!!stats.income&&<p>Tỷ lệ thu còn lại {Math.round((stats.income-stats.expense)*100/stats.income)}%</p>}
          {stats.largest>0&&<p>Khoản chi gốc lớn nhất · {stats.largestLabel} · {fmt(stats.largest)}</p>}
          <p className="hint">Dự báo theo chi bình quân ngày. Các quỹ chỉ theo dõi tiến độ và không trừ tiền trong ví.</p></section>}
        <section className="card">
          <div className="org-heading"><h2>{names[tab]} · {items.length}</h2>{tab!=='DOCUMENT'&&<button className="btn primary" onClick={()=>edit({kind:tab})}>Thêm {names[tab].toLowerCase()}</button>}</div>
          <input className="input" aria-label="Tìm trong danh sách" placeholder="Tìm tên hoặc nội dung…" type="search" value={q} onChange={e=>search(e.target.value)}/>
          {!items.length&&<p className="hint">{q?'Không có kết quả.':'Chưa có dữ liệu. Thêm mục đầu tiên trên web hoặc nhắn /sotay trong chat riêng.'}</p>}
          {tab==='PROJECT'&&active?<><div className="org-heading">
            <select className="input" aria-label="Chọn dự án" value={active.id} onChange={e=>choose(Number(e.target.value))}>{items.map(i=><option key={i.id} value={i.id}>{i.title}</option>)}</select>{tools(active)}</div>
            <p>{active.detail}</p>
            <div className="org-heading"><b>{done}/{tasks.length} việc hoàn thành · {tasks.length?Math.round(done*100/tasks.length):0}%</b>
              <button className="btn" onClick={()=>edit({kind:'TASK',parent:active.id})}>Thêm công việc</button></div>
            <progress max={tasks.length||1} value={done} aria-label="Tiến độ dự án"/>
            <div className="org-board">{(Object.keys(stages) as Stage[]).map(stage=><section key={stage}>
              <h3>{stages[stage]} · {tasks.filter(t=>t.stage===stage).length}</h3>
              {tasks.filter(t=>t.stage===stage).map(t=><article key={t.id}>
                <small>#{t.id} · Ưu tiên {['','cao','vừa','thấp'][t.priority]}</small>
                <h3>{t.title}</h3>{t.detail.split('\n').map((line,index)=>/^\[[x ]\] /.test(line)?
                  <label className="org-check" key={index}><input type="checkbox" checked={line.startsWith('[x]')} disabled={busy||t.stage==='DONE'} onChange={()=>run(()=>api.post(select(t.id)+'/action',{revision:t.revision,action:'CHECK',amount:index})).then(state.reload)}/>{line.slice(4)}</label>:<div key={index}>{line}</div>)}
                {t.due&&<p className={t.due<v.today&&stage!=='DONE'?'outflow':''}>Hạn {date(t.due)}</p>}
                {t.blockedBy&&<p className="hint">Sau việc #{t.blockedBy}</p>}
                <select className="input" aria-label={'Trạng thái '+t.title} disabled={busy} value={stage} onChange={e=>change(t,e.target.value)}>
                  {Object.entries(stages).map(([id,name])=><option key={id} value={id}>{name}</option>)}
                </select>{tools(t)}
              </article>)}</section>)}</div>
          </>:items.map(i=><article key={i.id} className="org-item">
            <div className="org-heading"><b>{i.title} <small>#{i.id}</small></b>{tools(i)}</div>
            {i.detail&&<div className="org-detail">{i.detail}</div>}
            {i.due&&<p className={i.due<v.today&&!i.logged?'outflow':'hint'}>{tab==='CONTACT'?'Sinh nhật tới':'Hạn'} · {date(i.due)}{i.reminder?' · Đã đặt nhắc':''}</p>}
            {tab==='BILL'&&<div className="org-heading"><b>{fmt(i.amount)} / tháng</b><button className="btn" disabled={busy} onClick={()=>change(i,i.logged?'UNDO_PAY':'PAY')}>{i.logged?'Hoàn tác thanh toán':'Ghi thanh toán'}</button>{i.logged&&<span>Đã đóng</span>}</div>}
            {tab==='GOAL'&&<><progress max={i.amount} value={i.progress} aria-label={i.title}/><div className="org-heading"><b>{fmt(i.progress)} / {fmt(i.amount)}</b><div className="inline">
              <button className="btn small" disabled={busy||i.progress===i.amount} onClick={()=>change(i,'ADD')}>Góp thêm</button>
              <button className="btn small" disabled={busy||!i.progress} onClick={()=>change(i,'WITHDRAW')}>Rút bớt</button></div></div></>}
            {tab==='HABIT'&&<div className="org-heading"><span>Chuỗi {i.streak} ngày · Tháng này {i.days} ngày{i.cycleDay!=null?' · Nhắc lúc '+i.cycleDay+'h':''}</span>
              <button className="btn" disabled={busy} onClick={()=>change(i,i.logged?'UNLOG':'LOG')}>{i.logged?'Bỏ đánh dấu hôm nay':'Xong hôm nay'}</button></div>}
            {tab==='DOCUMENT'&&<div className="inline">
              <button className="btn" onClick={()=>run(async()=>read((await api.get<Item>(select(i.id))).detail||'Không có văn bản.'))}>Đọc nội dung</button>
              <button className="btn" onClick={()=>run(async()=>{const response=await fileRequest('/'+i.id);const url=URL.createObjectURL(await response.blob());const a=document.createElement('a');a.href=url;a.download=i.title;a.click();setTimeout(()=>URL.revokeObjectURL(url),10000)})}>Tải bản gốc</button>
            </div>}
            {history===i.id&&<HistoryPanel item={i}/>}
          </article>)}
          {tab==='DOCUMENT'&&content&&<><button className="btn small" onClick={()=>read('')}>Đóng nội dung</button><pre>{content}</pre></>}
        </section>
        {draft&&<Editor initial={draft} all={v.items} close={()=>edit(null)} refresh={state.reload}/>}
      </>
    }}</Loading>
  </div>
}
