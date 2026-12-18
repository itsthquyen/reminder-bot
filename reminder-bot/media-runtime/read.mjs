// Local recognition only. Do not allow a provider to fetch a missing model at request time.
import {writeFile,copyFile,mkdir,readFile} from 'node:fs/promises'
import {fileURLToPath} from 'node:url'
import {execFileSync} from 'node:child_process'
const [mode,input,output]=process.argv.slice(2)
const path=s=>fileURLToPath(new URL(s,import.meta.url))
if(!input||!output||!['voice','receipt'].includes(mode))throw Error('mode input output')
let text=''
if(mode==='voice'){
  const {default:ffmpeg}=await import('@ffmpeg-installer/ffmpeg')
  const {env,pipeline}=await import('@huggingface/transformers')
  env.allowRemoteModels=false
  env.localModelPath=path('./models/')
  const magic=(await readFile(input)).subarray(0,4).toString('hex')
  const format=({'4f676753':'ogg','1a45dfa3':'webm','52494646':'wav'})[magic]
  if(!format)throw Error('Expected OGG, WebM or WAV')
  const samples=execFileSync(ffmpeg.path,['-v','error','-nostdin','-protocol_whitelist','file,pipe','-f',format,'-i',input,
    '-t','31','-ar','16000','-ac','1','-f','f32le','pipe:1'],{windowsHide:true,maxBuffer:2100000})
  if(!samples.length||samples.length>16000*30*4)throw Error('Audio must be 1–30 seconds')
  const model=await pipeline('automatic-speech-recognition','whisper-tiny',{dtype:'q8',device:'cpu',
    session_options:{intraOpNumThreads:2,interOpNumThreads:1}})
  try{
    const audio=new Float32Array(samples.buffer,samples.byteOffset,samples.byteLength/4)
    text=(await model(audio,{language:'vi',task:'transcribe',max_new_tokens:180,no_repeat_ngram_size:5})).text
    if(/(.{6,60})\1{3,}/u.test(text)) throw Error('Repetitive transcript')
  }finally{await model.dispose()}
}else{
  const {createWorker}=await import('tesseract.js')
  const dir=path('./models/tessdata/');await mkdir(dir,{recursive:true})
  const languages=await Promise.all(['vie','eng'].map(async code=>{
    const file=path('./node_modules/@tesseract.js-data/'+code+'/4.0.0_best_int/'+code+'.traineddata.gz')
    await copyFile(file,dir+code+'.traineddata.gz')
    return code
  }))
  const worker=await createWorker(languages,1,{cacheMethod:'none',gzip:true,langPath:dir})
  try{text=(await worker.recognize(input)).data.text}finally{await worker.terminate()}
}
await writeFile(output,text.trim(),'utf8')
