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
  const magic=(await readFile(input)).subarray(0,4).toString('hex')
  const format=({'4f676753':'ogg','1a45dfa3':'webm','52494646':'wav'})[magic]
  if(!format)throw Error('Expected OGG, WebM or WAV')
  const samples=execFileSync(ffmpeg.path,['-v','error','-nostdin','-protocol_whitelist','file,pipe','-f',format,'-i',input,
    '-t','31','-ar','16000','-ac','1','-f','f32le','pipe:1'],{windowsHide:true,maxBuffer:2100000})
  if(!samples.length||samples.length>16000*30*4)throw Error('Audio must be 1–30 seconds')
  // viet-asr (Apache-2.0) chạy bằng sherpa-onnx, hoàn toàn trên máy này
  const {default:sherpa}=await import('sherpa-onnx-node')
  const dir=path('./models/viet-asr/')
  const recognizer=new sherpa.OfflineRecognizer({featConfig:{sampleRate:16000,featureDim:80},modelConfig:{
    transducer:{encoder:dir+'encoder.int8.onnx',decoder:dir+'decoder.int8.onnx',joiner:dir+'joiner.int8.onnx'},
    tokens:dir+'tokens.txt',modelType:'transducer',provider:'cpu',numThreads:2}})
  const stream=recognizer.createStream()
  stream.acceptWaveform({sampleRate:16000,samples:new Float32Array(samples.buffer.slice(samples.byteOffset,samples.byteOffset+samples.byteLength))})
  recognizer.decode(stream)
  text=recognizer.getResult(stream).text
  if(/(.{6,60})\1{3,}/u.test(text)) throw Error('Repetitive transcript')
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
