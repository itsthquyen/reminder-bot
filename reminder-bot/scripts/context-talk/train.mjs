// Dạy bộ đoán câu nói tiếp: nhìn câu cuối và hoàn cảnh, đoán việc phải làm. Chạy trong thư mục reminder-bot:
//   node scripts/context-talk/train.mjs [số đoạn dùng để dạy, mặc định tất cả]
import {execFileSync} from 'node:child_process'
import fs from 'node:fs'
import os from 'node:os'
import path from 'node:path'
import {hash, pick, random, shuffle} from '../phrase-corpus/text.mjs'
import {messy, phrases} from '../intent-model/data.mjs'
import {fit, Hasher, inContext, rank} from '../intent-model/model.mjs'
import {block, shrink, write, zip} from '../intent-model/pack.mjs'
import {borrowed, tag, trainSpans} from '../intent-model/spans.mjs'
import {filler, HERE_DIR, readOthers, readSituations, readValues} from './situations.mjs'

const ROOT = path.join(HERE_DIR, '../..'), CORPUS = ['dialogues.psv', 'dialogues-2.psv', 'dialogues-3.psv'].map(f => path.join(ROOT, 'src/test/resources/corpus/context-talk', f))
const MODEL = path.join(ROOT, 'src/main/resources/model/context-acts.bin.gz'), SPANS = path.join(ROOT, 'src/main/resources/model/context-spans.bin.gz')
const ALLOWED = path.join(ROOT, 'src/main/resources/model/context-allowed.tsv')
const PARITY = path.join(ROOT, 'src/test/resources/model/context-parity.tsv')
const LIMIT = Number(process.argv[2]) || Infinity
const OPTIONS = {bits: 16, epochs: 6}, SPAN_OPTIONS = {bits: 15, epochs: 4}
const MESSY_WEIGHT = .5, OTHER_WEIGHT = .5, SAFE_WEIGHT = 2, OTHERS = 40000, NEW_THINGS = 26000, CHECKED = 3000, ASIDE = 48000
/** Việc mới nói đủ ý, hoặc việc phần lõi đã làm tốt: không đổi câu, để phần lõi lo. */
const OTHER = 'other', LEAVE = new Set(['metric.edit', 'metric.add', 'note.add', 'expense.add', 'debt.add', 'remind.add', 'weather.rule'])
const NOTHING = 'none', IDLE = new Set(['none', 'bot.hello'])
/** Phần lõi tự biết khoản vừa ghi là thu hay chi, nên hai việc này dùng chung một câu gọn. */
const SAME = {'income.edit': 'expense.edit'}
const labelOf = act => SAME[act] ?? (LEAVE.has(act) || act === 'ask' ? OTHER : IDLE.has(act) ? NOTHING : act)

const states = new Map()
for (const line of fs.readFileSync(path.join(HERE_DIR, 'states.tsv'), 'utf8').split(/\r?\n/)) { if (!line || line[0] === '#') continue; const [id, s] = line.split('\t'); states.set(id, [...(states.get(id) ?? []), s ? s.split(',') : []]) }
const all = CORPUS.flatMap(f => fs.readFileSync(f, 'utf8').split('\n')).filter(l => l && l[0] !== '#').map(l => { const c = l.split('|'); return {code: c[0], set: c[1], id: c[2], act: c[3], kind: c[4], text: c[6].split(' >> ').at(-1)} })
const stated = r => (states.get(r.id) ?? [[]]).map(state => ({...r, state, label: labelOf(r.act)})).filter(r => r.state.length)
// Lệch một ký tự là hoàn cảnh lúc dạy khác lúc chạy mà không báo lỗi
for (const [id, list] of states) for (const s of list.flat()) if (!/^(?:(?:last|had)=[A-Z]|topic=[A-Z]|talk=[a-z-]+|debt=(?:due|owe)|wait=time)$/.test(s)) throw Error(`Hoàn cảnh lạ ở ${id}: ${JSON.stringify(s)}`)
const learn = all.filter(r => r.set === 'dạy').slice(0, LIMIT).flatMap(stated), measure = all.filter(r => r.set === 'đo').flatMap(stated)

// Phản ví dụ: câu trọn nghĩa nói giữa lúc đang dở chuyện khác vẫn là việc mới
const known = [...new Set([...states.values()].flat().filter(s => s.length).map(s => s.join(',')))].map(s => s.split(','))
const outside = phrases().filter(r => r.topic === '' && !/^(?:bot|pick)\./.test(r.label) && r.text.split(' ').length > 3).map(r => r.text)
const mixedUp = shuffle(random(hash('việc mới')), outside)
const TAUGHT = Math.min(OTHERS, mixedUp.length - CHECKED)
const others = mixedUp.slice(0, TAUGHT).map((text, i) => ({text, state: pick(random(hash('hoàn cảnh ' + i)), known), label: OTHER, weight: OTHER_WEIGHT}))

// Đặt thêm một lịch, ghi thêm một khoản ngay sau cái trước là chuyện thường ngày: tưởng nhầm thành sửa cái cũ thì mất dữ liệu
const {all: situations} = readSituations(3), values = readValues(3), openers = situations.flatMap(s => s.before.flat()).filter(t => !/^[~+]/.test(t) && t.split(' ').length > 1)
const fresh = Array.from({length: NEW_THINGS}, (_, i) => { const rng = random(hash('mở đầu ' + i)); return {text: filler(values, rng)(pick(rng, openers).replace(/(\D)[1-9]\}/g, (m, c) => c + (1 + Math.floor(rng() * 3)) + '}')), state: pick(rng, known), label: OTHER, weight: 1} })
// Câu hỏi tiếp dùng làm lượt giữa (“còn mấy phút”) không phải việc mới trong chính hoàn cảnh của nó
const follow = new Set(all.map(r => r.text.toLowerCase()))
others.push(...fresh.filter(r => !follow.has(r.text.toLowerCase()) && /nhắc mình|đặt lịch|nợ mình|mình nợ|\d(?:k|tr)|nghìn|triệu|danh sách| để | cất |ghi chú|uống /.test(r.text)))

const aside = readOthers()
others.push(...Array.from({length: ASIDE}, (_, i) => { const rng = random(hash('đứng ngoài ' + i)); return {text: filler(values, rng)(pick(rng, aside)), state: pick(rng, known), label: OTHER, weight: 1.5} }).filter(r => !follow.has(r.text.toLowerCase())))

/** Mỗi mẩu hoàn cảnh chỉ đi với những việc đã gặp trong đó: không có phiên tập trung thì không thể dừng phiên. */
const allowed = new Map()
for (const r of all.flatMap(stated)) for (const s of r.state) allowed.set(s, (allowed.get(s) ?? new Set()).add(r.label))
write(ALLOWED, '# mẩu hoàn cảnh, rồi các việc có thể xảy ra. Tạo bằng scripts/context-talk/train.mjs\n' + [...allowed].map(([s, acts]) => s + '\t' + [...acts].filter(a => a !== OTHER && a !== NOTHING).sort().join(',')).sort().join('\n') + '\n')
const choose = (list, state) => list.find(([l]) => l === OTHER || l === NOTHING || state.some(s => allowed.get(s)?.has(l)))

const hasher = new Hasher(OPTIONS.bits)
const rows = [...learn.map(r => ({...r, weight: r.label === NOTHING ? SAFE_WEIGHT : 1})), ...others].flatMap((r, i) => [{x: inContext(hasher, r.text, r.state), label: r.label, weight: r.weight}, {x: inContext(hasher, messy(r.text, 'ngữ cảnh ' + i), r.state), label: r.label, weight: r.weight * MESSY_WEIGHT}])
const model = shrink(fit(hasher, rows, OPTIONS))
write(MODEL, zip(block(model)))

// Bộ nhặt chi tiết riêng cho câu nói tiếp
const file = path.join(os.tmpdir(), 'context-marks.tsv')
const marking = CORPUS.map((f, i) => { const n = all.filter(r => r.code[0] === 'CDE'[i]).length, out = file + i; execFileSync(process.execPath, [path.join(HERE_DIR, 'build.mjs'), String(n), out, ...(i ? [`--bo${i + 1}`] : [])], {stdio: 'ignore'}); const text = fs.readFileSync(out, 'utf8'); fs.rmSync(out); return text }).join('\n')
const real = fs.readFileSync(path.join(HERE_DIR, '../phrase-corpus/real-outside.txt'), 'utf8').split('\n').filter(l => l && l[0] !== '#').map(l => l.replace(/[^\p{L}\s]/gu, '').toLowerCase())
const marks = marking.split('\n').map(l => l.split('\t')).filter(c => c[0] === 'dạy').slice(0, LIMIT).map(c => ({intent: SAME[c[2]] ?? c[2], marked: c[3]}))
const spans = shrink(trainSpans([...marks, ...marks.map((r, i) => borrowed(r, real, 'nc' + i))], SPAN_OPTIONS))
write(SPANS, zip(block(spans)))

const sample = shuffle(random(hash('mẫu')), measure.length ? measure : learn).slice(0, 200)
write(PARITY, '# hoàn cảnh|câu|việc chắc nhất|độ chắc|nhãn từng chữ\n' + sample.map(r => { const [[label, sure]] = rank(model, inContext(hasher, r.text, r.state)); return [r.state.join(','), r.text, label, sure.toFixed(4), tag(spans, r.text, SAME[r.act] ?? r.act).map(t => t.label).join(' ')].join('|') }).join('\n') + '\n')

let right = 0, sure = 0, sureRight = 0, harm = 0
const mixed = new Map()
for (const r of measure) { const [label, p] = choose(rank(model, inContext(hasher, r.text, r.state)), r.state); if (label === r.label) right++; if (p >= .9) { sure++; if (label === r.label) sureRight++; else if (label !== OTHER) harm++ } if (label !== r.label) { const k = `${r.label} → ${label}${p >= .9 ? ' (chắc)' : ''}`; mixed.set(k, [...(mixed.get(k) ?? []), r.text]) } }
console.log(`${learn.length} dòng dạy, ${others.length} phản ví dụ, ${model.K} việc · tập đo: đúng ${(100 * right / measure.length).toFixed(1)}% · chắc từ 0,9: ${(100 * sure / measure.length).toFixed(1)}% số câu, trong đó đúng ${(100 * sureRight / sure).toFixed(1)}%, đoán chắc mà nhầm việc ${(100 * harm / measure.length).toFixed(1)}%`)
if (process.argv.includes('--loi')) for (const [k, v] of [...mixed].sort((a, b) => b[1].length - a[1].length).slice(0, 45)) console.log(`${v.length} ${k}: ${v.slice(0, 4).join(' / ')}`)
for (const [low, high] of [[.5, .65], [.65, .8], [.8, .9], [.9, 1.01]]) { const band = measure.map(r => [r, choose(rank(model, inContext(hasher, r.text, r.state)), r.state)]).filter(([, [l, p]]) => p >= low && p < high && l !== OTHER && l !== NOTHING); console.log(`độ chắc ${low}–${Math.min(high, 1)}: ${band.length} câu, đúng ${(100 * band.filter(([r, [l]]) => l === r.label).length / band.length).toFixed(1)}%`) }
const strangers = mixedUp.slice(TAUGHT, TAUGHT + CHECKED).map((text, i) => ({text, state: pick(random(hash('lạ ' + i)), known)})), taken = strangers.map(r => [r, choose(rank(model, inContext(hasher, r.text, r.state)), r.state)]).filter(([, [l, p]]) => l !== OTHER && l !== NOTHING && p >= .5)
console.log(`${strangers.length} việc mới chưa từng dạy: tưởng nhầm là câu nói tiếp ${taken.length} (chắc từ 0,8: ${taken.filter(([, [, p]]) => p >= .8).length})`)
if (process.argv.includes('--loi')) for (const [r, [l, p]] of taken.slice(0, 25)) console.log(`  ${r.state} · ${r.text} → ${l} ${p.toFixed(2)}`)
console.log(`${((fs.statSync(MODEL).size + fs.statSync(SPANS).size) / 1e6).toFixed(1)} MB`)
