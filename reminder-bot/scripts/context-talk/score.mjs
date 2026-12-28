// Cho bot chạy các đoạn hội thoại thật trên máy này rồi cộng điểm. Chạy trong thư mục reminder-bot, sau khi biên dịch test:
//   node scripts/context-talk/score.mjs [do|khoa|day] [lấy 1 trên n đoạn] [--tat không dùng bộ đoán ngữ cảnh] [--bo2 bộ 50.000 đoạn] [--bo3 bộ 100.000 đoạn] [--hoan-canh ghi lại states.tsv]
import {spawn} from 'node:child_process'
import fs from 'node:fs'
import path from 'node:path'
import {HERE_DIR} from './situations.mjs'

const set = process.argv[2] ?? 'do', step = Number(process.argv[3] ?? 1), PARTS = 6, FILE = process.argv.includes('--bo3') ? 'dialogues-3.psv' : process.argv.includes('--bo2') ? 'dialogues-2.psv' : '', target = path.join(HERE_DIR, '../../target')
const ours = kind => fs.readdirSync(target).filter(f => f.startsWith(`context-${kind}-${set}-`)).map(f => path.join(target, f))
for (const kind of ['summary', 'report', 'states']) ours(kind).forEach(f => fs.rmSync(f))
const codes = await Promise.all(Array.from({length: PARTS}, (_, i) => new Promise(done => spawn('mvn', ['-q', '-B', 'surefire:test', '-Dtest=ContextDialogueTest', `-Dcontext.set=${set}`, `-Dcontext.step=${step * PARTS}`, `-Dcontext.offset=${i * step}`, ...(FILE ? [`-Dcontext.file=src/test/resources/corpus/context-talk/${FILE}`] : []), ...(process.argv.includes('--tat') ? ['-DCONTEXT_GUESS_ENABLED=false'] : [])], {shell: true, stdio: 'ignore'}).on('close', done))))
if (codes.some(Boolean)) console.log('Có phần chạy lỗi, xem target/surefire-reports')
const lines = kind => ours(kind).flatMap(f => fs.readFileSync(f, 'utf8').split(/\r?\n/).filter(Boolean).map(l => l.split('\t')))
const sum = new Map()
for (const [group, name, ...n] of lines('summary')) { const key = group + '\t' + name, old = sum.get(key) ?? [0, 0, 0]; sum.set(key, old.map((v, i) => v + Number(n[i]))) }
for (const [key, [right, missed, wrong]] of [...sum].sort()) { const [group, name] = key.split('\t'), all = right + missed + wrong; if (group !== 'việc' || right < all) console.log(`${group.padEnd(5)} ${name.padEnd(38)} đúng ${String(right).padStart(5)} (${(100 * right / all).toFixed(1).padStart(5)}%) · chưa hiểu ${missed} · sai ${wrong}`) }
if (process.argv.includes('--hoan-canh')) {
    const file = path.join(HERE_DIR, 'states.tsv'), head = fs.readFileSync(file, 'utf8').split('\n')[0]
    // Hoàn cảnh hiếm gặp là do bot hiểu nhầm câu mở đầu, không đem dạy
    const seen = new Map(), total = new Map()
    for (const [id, state = ''] of lines('states')) { const key = id + '\t' + state; seen.set(key, (seen.get(key) ?? 0) + 1); total.set(id, (total.get(id) ?? 0) + 1) }
    const kept = fs.readFileSync(file, 'utf8').split(/\r?\n/).slice(1).filter(l => l && !total.has(l.split('\t')[0]))
    fs.writeFileSync(file, head + '\n' + [...kept, ...[...seen].filter(([key, n]) => key.split('\t')[1] && n >= total.get(key.split('\t')[0]) * .2).map(([key]) => key)].sort().join('\n') + '\n')
}
