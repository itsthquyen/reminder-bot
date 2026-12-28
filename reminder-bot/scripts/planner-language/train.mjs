/** Train a contextual linear ranker over annotated Vietnamese utterances.
 * The decoder can only select actions with an aligned slot template.
 * No test resources or user data are read here. */
import {readFileSync,writeFileSync} from 'node:fs'
const file=name=>new URL(name,import.meta.url)
const fold=s=>s.normalize('NFD').replace(/\p{M}/gu,'').toLowerCase().replaceAll('đ','d').trim()
const samples={
 d:['hôm nay','ngày mai','thứ sáu','ngày kia','mai','25/12','thứ 4','12/9'],
 t:['8h','9h30','14:20','10 giờ','7 giờ sáng','2h chiều','15h','17:00'],
 m:['20 phút','1 tiếng','45p','30 phút','một giờ','90 phút','1 tiếng rưỡi','nửa tiếng'],
 p:['70k','500 nghìn','2 triệu','1tr5','100.000đ','320k','3tr','40000'],
 q:['500g','1kg','2 hộp','250ml','3 l','5kg','2 g','8 cái'],
 n:['1','3','5','8','12','2','4','7'],
 x:['Lan','học đàn','khám răng','trực sáng','cơm','dự án mới','vé xe','họp nhóm']
}
const rows=[],templates=new Set()
let seed=2806
function rng(){ seed=(Math.imul(seed,1664525)+1013904223)>>>0; return seed/4294967296 }
const pick=a=>a[Math.floor(rng()*a.length)]
const actions=readFileSync(file('../../src/main/java/vn/botnhacviec/planner/constants/PlannerActions.java'),'utf8')
const ids=new Set()
for(const line of readFileSync(file('examples.txt'),'utf8').split(/\r?\n/)){
 if(!line.trim()||line.startsWith('#'))continue
 const [key,...examples]=line.split('|')
 const label=key.split('>').at(-1)
 const context=key.includes('>')?key.split('>')[0]:'_'
 const id=actions.match(new RegExp('of\\("'+label+'".*?"(\\d{2,3})(?:\\||")'))?.[1]
 if(!id) throw Error('Unknown action '+key)
 ids.add(+id)
 for(const example of examples){
   // Draw independent slot values, retaining boundaries and the previous intent.
   for(let i=0;i<24;i++){
     const fields=[]
     const text=example.replace(/\{([dtmpqnx]?)(\d)\}/g,(_,kind,index)=>{
       const value=pick(samples[kind||'x'])
       fields.push([value,kind||'x',index])
       return '\u0001'+(fields.length-1)+'\u0002'
     })
     const template=fold(text).replace(/\u0001(\d+)\u0002/g,(_,n)=>'{'+fields[n][1]+fields[n][2]+'}')
     templates.add([context,label,template].join('\t'))
     const sentence=fold(text.replace(/\u0001(\d+)\u0002/g,(_,n)=>fields[n][0]))
     rows.push({context,label,sentence})
   }
 }
}
for(let i=68;i<=117;i++)if(!ids.has(i))throw Error('Missing '+i)
function features({context,sentence}){
 const words=sentence.replace(/\d+/g,'#').split(/\s+/)
 const set=new Set(['@'+context])
 let last='^'
 for(const word of [...words,'$']){
   set.add(word);set.add(last+'_'+word)
   if(context!=='_') set.add(context+'/'+word)
   last=word
 }
 return [...set]
}
const weights=new Map()
for(const row of rows)row.x=features(row)
const update=(x,label,delta)=>{
 if(!weights.has(x))weights.set(x,new Map())
 const w=weights.get(x)
 w.set(label,(w.get(label)||0)+delta)
}
for(let epoch=0;epoch<10;epoch++){
 for(let i=rows.length-1;i>0;i--){let j=Math.floor(rng()*(i+1));[rows[i],rows[j]]=[rows[j],rows[i]]}
 let errors=0
 for(const {x,label} of rows){
   const scores=new Map()
   for(const f of x)for(const [key,w] of weights.get(f)||[]) scores.set(key,(scores.get(key)||0)+w)
   let chosen='',best=-Infinity
   for(const [k,v] of scores)if(v>best){chosen=k;best=v}
   if(chosen===label)continue
   errors++
   for(const f of x){update(f,label,1);if(chosen)update(f,chosen,-1)}
 }
 if(epoch===9)console.log({features:ids.size,examples:rows.length,templates:templates.size,lastEpochErrors:errors})
}
const out=Array.from(templates,line=>'T\t'+line)
for(const [x,w] of weights)for(const [key,n] of w)if(n)out.push(['W',x,key,n].join('\t'))
writeFileSync(file('../../src/main/resources/model/planner-vi.tsv'),out.sort().join('\n')+'\n')
