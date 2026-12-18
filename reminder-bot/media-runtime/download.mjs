import {execFile} from 'node:child_process'
import {promisify} from 'node:util'
import {readFile,writeFile,mkdir,rename,unlink} from 'node:fs/promises'
import {createHash} from 'node:crypto'
import {fileURLToPath} from 'node:url'
process.chdir(fileURLToPath(new URL('.',import.meta.url)))
const root='models/whisper-tiny/'
const base='https://huggingface.co/onnx-community/whisper-tiny/resolve/ff4177021cc41f7db950912b73ea4fdf7d01d8e7/'
const run=promisify(execFile)
const curl=async(args)=>run('curl',['-fsSL','--retry','2','--max-time','180',...args],{windowsHide:true})
await mkdir(root+'onnx',{recursive:true})
for(const file of ['config.json','generation_config.json','preprocessor_config.json','tokenizer_config.json','tokenizer.json']){
 await curl([base+file,'-o',root+file+'.tmp'])
 JSON.parse(await readFile(root+file+'.tmp','utf8'))
 await rename(root+file+'.tmp',root+file)
}
const parts=[
 ['encoder_model',10124990,'2af4a414ca47aa30f61246017e5fe82b0a8d229281d1255ba666a2a7f6b84d19'],
 ['decoder_model_merged',30719241,'25e807a962b6349356d0ea5d0dfe530b7e5bf0e2a484aeca0359d03143faddd3']
]
for(const [name,size,hash] of parts){
 const filename='onnx/'+name+'_quantized.onnx'
 const block=1024*1024, data=Buffer.alloc(size)
 let offset=0
 async function worker(){
   while(offset<size){
     const start=offset;offset+=block
     const end=Math.min(start+block,size)-1
     const tmp=root+filename+'.part'+start
     await curl(['--range',start+'-'+end,base+filename,'-o',tmp])
     const chunk=await readFile(tmp)
     if(chunk.length!==end-start+1)throw Error('Invalid range '+start+' '+chunk.length)
     chunk.copy(data,start);await unlink(tmp)
   }
 }
 await Promise.all(Array.from({length:6},worker))
 if(createHash('sha256').update(data).digest('hex')!==hash) throw Error('Checksum mismatch')
 await writeFile(root+filename,data)
 console.log('Verified '+filename)
}
