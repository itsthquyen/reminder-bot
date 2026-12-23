// Dạy bộ đoán ý và bộ nhặt chi tiết từ 30.000 dòng câu nói và câu thật MASSIVE, rồi đóng gói cho Java.
// Chạy trong thư mục reminder-bot:  node scripts/intent-model/train.mjs
import {execFileSync} from 'node:child_process'
import fs from 'node:fs'
import os from 'node:os'
import path from 'node:path'
import {fileURLToPath} from 'node:url'
import {guess, train} from './model.mjs'
import {block, shrink, write, zip} from './pack.mjs'
import {featureLines, trainFeatures} from './train-features.mjs'
import {borrowed, readMarked, tag, trainSpans} from './spans.mjs'
import {messy, OUTSIDE, phrases, realTrain, relabel} from './data.mjs'

const HERE = path.dirname(fileURLToPath(import.meta.url)), ROOT = path.join(HERE, '../..')
const MODEL = path.join(ROOT, 'src/main/resources/model/intents.bin.gz'), PARITY = path.join(ROOT, 'src/test/resources/model/intent-parity.tsv')
const SPANS = path.join(ROOT, 'src/main/resources/model/spans.bin.gz'), SPAN_PARITY = path.join(ROOT, 'src/test/resources/model/span-parity.tsv')
const OPTIONS = {bits: 15, epochs: 8}, SPAN_OPTIONS = {bits: 16, epochs: 4}
const MESSY_WEIGHT = .6
/** Câu bẫy ít mà quan trọng: hiểu nhầm là ghi bậy. */
const TRAP_WEIGHT = 2.5
const PARITY_ROWS = 300

/** Mỗi câu học hai lần: bản gốc và bản gõ vội. */
const withMess = rows => rows.flatMap((r, i) => [r, {...r, text: messy(r.text, r.code ?? r.text + i), weight: MESSY_WEIGHT * (r.weight ?? 1)}])


const mine = phrases().map(r => r.label === OUTSIDE && r.style !== 'câu thật' ? {...r, weight: TRAP_WEIGHT} : r)
const model = shrink(train(withMess([...mine, ...relabel(train(withMess(mine), OPTIONS), realTrain())]), OPTIONS))
write(MODEL, zip(block(model)))
const step = Math.floor(mine.length / PARITY_ROWS)
write(PARITY, '# chủ đề|câu|số mẩu chữ|ý chắc nhất|độ chắc\n' + mine.filter((_, i) => i % step === 0).map(r => { const [[label, sure]] = guess(model, r.text, r.topic); return [r.topic, r.text, model.hasher.features(r.text, r.topic).length, label, sure.toFixed(4)].join('|') }).join('\n') + '\n')

const marked = path.join(os.tmpdir(), 'phrase-marks.tsv')
execFileSync(process.execPath, [path.join(HERE, '../phrase-corpus/build.mjs'), '--danh-dau', marked])
const real = fs.readFileSync(path.join(HERE, '../phrase-corpus/real-outside.txt'), 'utf8').split('\n').filter(l => l && l[0] !== '#').map(l => l.replace(/[^\p{L}\s]/gu, '').toLowerCase())
const lines = readMarked(marked).filter(r => r.intent !== OUTSIDE)
fs.rmSync(marked)
const inFeatures = featureLines()
const spans = shrink(trainSpans([...lines, ...['a', 'b', 'c'].flatMap(turn => lines.map((r, i) => borrowed(r, real, turn + i))), ...inFeatures, ...inFeatures.map((r, i) => borrowed(r, real, 'món' + i))], SPAN_OPTIONS))
write(SPANS, zip(block(spans)))
const gap = Math.floor(lines.length / PARITY_ROWS)
write(SPAN_PARITY, '# ý|câu|nhãn từng chữ\n' + lines.filter((_, i) => i % gap === 0).map((r, i) => { const text = borrowed(r, real, 'so ' + i).marked.replace(/[\uE000-\uE00F]/g, ''); return [r.intent, text, tag(spans, text, r.intent).map(t => t.label).join(' ')].join('|') }).join('\n') + '\n')
console.log(`${spans.K} loại chi tiết, ${(fs.statSync(SPANS).size / 1e6).toFixed(1)} MB`)
trainFeatures()
console.log(`${model.K} ý, ${(fs.statSync(MODEL).size / 1e6).toFixed(1)} MB`)
if (process.argv[2]) await (await import(path.isAbsolute(process.argv[2]) ? 'file:///' + process.argv[2] : process.argv[2])).default(model)
