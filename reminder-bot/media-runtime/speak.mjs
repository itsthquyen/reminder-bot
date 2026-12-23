// Đọc chữ thành tiếng ngay trên máy này bằng sherpa-onnx, giọng Piper vi_VN-vais1000-medium.
// Giọng dựng từ bộ VAIS-1000, giấy phép CC BY 4.0: https://ieee-dataport.org/documents/vais-1000-vietnamese-speech-synthesis-corpus
import {readFile,rm} from 'node:fs/promises'
import {fileURLToPath} from 'node:url'
import {execFileSync} from 'node:child_process'
const [input,output,speed='100',volume='100']=process.argv.slice(2)
if(!input||!output)throw Error('input output speed volume')
const dir=fileURLToPath(new URL('./models/vais1000/',import.meta.url))
const text=(await readFile(input,'utf8')).trim().slice(0,1000)
const {default:sherpa}=await import('sherpa-onnx-node')
const tts=new sherpa.OfflineTts({model:{vits:{model:dir+'vi_VN-vais1000-medium.onnx',tokens:dir+'tokens.txt',dataDir:dir+'espeak-ng-data'},numThreads:2,provider:'cpu'},maxNumSentences:1})
const audio=tts.generate({text,sid:0,speed:Number(speed)/100})
const wave=output+'.wav'
sherpa.writeWave(wave,{samples:audio.samples,sampleRate:audio.sampleRate})
const {default:ffmpeg}=await import('@ffmpeg-installer/ffmpeg')
execFileSync(ffmpeg.path,['-v','error','-nostdin','-y','-i',wave,'-af','volume='+Number(volume)/100,'-c:a','libopus','-b:a','32k',output],{windowsHide:true})
await rm(wave)
