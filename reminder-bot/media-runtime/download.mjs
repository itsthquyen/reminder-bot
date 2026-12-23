// Tải mô hình nhận giọng nói viet-asr (Apache-2.0) đúng một phiên bản đã kiểm mã. Chạy khi cài đặt, không chạy lúc nhận tin.
import {writeFile,readFile,mkdir} from 'node:fs/promises'
import {createHash} from 'node:crypto'
import {fileURLToPath} from 'node:url'
process.chdir(fileURLToPath(new URL('.',import.meta.url)))
const root='models/viet-asr/'
const base='https://huggingface.co/dangvansam/viet-asr/resolve/fe418359e096585707032c023cb4c0b0ff67f43e/int8/'
const files=[
 ['tokens.txt',106912,'bcf511255ff5a63c6572885accac84265203fba0be304b7243cb912c3975d1e4'],
 ['decoder.int8.onnx',4478997,'7158b5a057fc56a03df5a95ebc5307d5a58bd67c3180b80c4068056104a9d41c'],
 ['joiner.int8.onnx',4228494,'857ed7495ac0d7b109fe881a45ed56e0b54de279adc35c9364bfc721358f599a'],
 ['encoder.int8.onnx',72828389,'571b7801b887b1ec65630ef3adcf6c3fed610ccdaf4b8c4f8af9d2bbe558331d']
]
const sha=data=>createHash('sha256').update(data).digest('hex')
async function part(url,start,end){
 for(let attempt=1;;attempt++){
  try{
   const res=await fetch(url,{headers:{range:'bytes='+start+'-'+end},signal:AbortSignal.timeout(60000)})
   if(!res.ok)throw Error('HTTP '+res.status)
   const chunk=Buffer.from(await res.arrayBuffer())
   if(chunk.length!==end-start+1)throw Error('Invalid range '+start+' '+chunk.length)
   return chunk
  }catch(e){if(attempt===6)throw e}
 }
}
await mkdir(root,{recursive:true})
for(const [name,size,hash] of files){
 const had=await readFile(root+name).catch(()=>null)
 if(had&&sha(had)===hash){console.log('Ready '+name);continue}
 const block=1024*1024,data=Buffer.alloc(size)
 let offset=0
 await Promise.all(Array.from({length:6},async()=>{
  while(offset<size){
   const start=offset;offset+=block
   ;(await part(base+name,start,Math.min(start+block,size)-1)).copy(data,start)
  }
 }))
 if(sha(data)!==hash)throw Error('Checksum mismatch '+name)
 await writeFile(root+name,data)
 console.log('Verified '+name)
}
