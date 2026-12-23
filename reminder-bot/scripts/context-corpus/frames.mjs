// Đọc các tình huống trong frames/, dùng chung cho bộ hội thoại 33.000 đoạn và bộ 60.000 dòng nói nhiều kiểu.
import fs from 'node:fs'
import path from 'node:path'
import {fileURLToPath} from 'node:url'

const HERE = path.dirname(fileURLToPath(import.meta.url))
const HELD_OUT_PERCENT = 20
export const hash = s => { let h = 2166136261; for (const c of s) { h ^= c.codePointAt(0); h = Math.imul(h, 16777619) } return h >>> 0 }

// ── Đọc tình huống ────────────────────────────────────────────────────────────────
export const SLOT = /\{([a-z]+\d?)(\d)(#?)\}/g
export const slotsOf = text => new Set([...text.matchAll(SLOT)].map(m => m[1] + m[2]))
export const problems = []

export function readFrames() {
    const shared = {}, features = []
    let feature, group
    for (const file of fs.readdirSync(path.join(HERE, 'frames')).sort()) {
        for (const line of fs.readFileSync(path.join(HERE, 'frames', file), 'utf8').split(/\r?\n/)) {
            const head = line.match(/^#(\d\d) ([a-z0-9-]+) \| (.+)$/)
            if (head) { features.push(feature = {id: head[1], slug: head[2], title: head[3], slots: {}, groups: []}); continue }
            if (line.startsWith('$')) {
                const [name, values] = [line.slice(1, line.indexOf('=')), line.slice(line.indexOf('=') + 1)]
                ;(feature ? feature.slots : shared)[name] = values.split('|').map(v => { const [show, value] = v.split('~'); return {show, value: value ?? show} })
            } else if (line.startsWith('## ')) feature.groups.push(group = {name: line.slice(3), openers: [], frames: []})
            else if (line.startsWith('@ ')) group.openers.push(line.slice(2))
            else if (line.startsWith('- ')) {
                const at = line.lastIndexOf(' => ')
                if (at < 0) { problems.push(`${feature.id}: thiếu đáp án: ${line}`); continue }
                group.frames.push({text: line.slice(2, at), expect: line.slice(at + 4)})
            }
        }
    }
    for (const f of features) f.slots = {...shared, ...f.slots}
    return features
}


/** Cất riêng theo CẢ tình huống, để câu cất đi không phải là bản chép của câu mở. Phần này không được dùng để dạy. */
export function heldFrames(feature) {
    const frames = feature.groups.flatMap(g => g.frames.map(f => ({...f, key: g.name + f.text, usable: g.openers.some(o => [...slotsOf(f.expect)].filter(s => !slotsOf(f.text).has(s)).every(s => slotsOf(o).has(s)))}))).filter(f => f.usable)
    return new Set([...frames].sort((a, b) => hash(a.key) - hash(b.key)).slice(0, Math.round(frames.length * HELD_OUT_PERCENT / 100)).map(f => f.key))
}
