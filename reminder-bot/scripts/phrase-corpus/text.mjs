// Việc lặt vặt với chữ và số ngẫu nhiên có hạt giống, dùng chung cho các bước ghép câu.

export const hash = s => { let h = 2166136261; for (const c of s) { h ^= c.codePointAt(0); h = Math.imul(h, 16777619) } return h >>> 0 }
export const random = seed => () => { seed |= 0; seed = seed + 0x6D2B79F5 | 0; let t = Math.imul(seed ^ seed >>> 15, 1 | seed); t = t + Math.imul(t ^ t >>> 7, 61 | t) ^ t; return ((t ^ t >>> 14) >>> 0) / 4294967296 }
export const pick = (rng, list) => list[Math.floor(rng() * list.length)]
export const chance = (rng, p) => rng() < p
export const shuffle = (rng, list) => { const a = [...list]; for (let i = a.length - 1; i > 0; i--) { const j = Math.floor(rng() * (i + 1)); [a[i], a[j]] = [a[j], a[i]] } return a }

export const fold = s => s.normalize('NFD').replace(/[\u0300-\u036f]/g, '').replace(/đ/g, 'd').replace(/Đ/g, 'D')
/** Chữ thường, bỏ dấu câu, giữ ký hiệu chỗ trống {tien}. */
export const plain = s => s.normalize('NFC').toLowerCase().replace(/[^\p{L}\d{}]+/gu, ' ').trim()
export const words = s => plain(s).split(' ')
export const tidy = s => s.replace(/\s+/g, ' ').replace(/ ([,.?!;:])/g, '$1').replace(/,(?=[,.?!])/g, '').replace(/^[ ,]+|[ ,]+$/g, '')

const PLACE = /(\{\w+\})/
/** Đổi từ theo bảng, một lượt, từ dài trước. Không đụng tới chỗ trống. Trả về câu mới và số chỗ đã đổi. */
export function swap(text, table, rng, probability = 1, limit = 99) {
    let changed = 0
    const out = text.split(PLACE).map(piece => PLACE.test(piece) ? piece : piece.replace(table.pattern, (found) => {
        const options = table.entries.get(found.toLowerCase())
        if (!options || changed >= limit || !chance(rng, probability)) return found
        const next = pick(rng, options)
        if (next !== found.toLowerCase()) changed++
        return next
    })).join('')
    return {text: out, changed}
}

/** "từ thường|cách một/cách hai" → bảng cho {@link swap}. */
export function tableOf(lines) {
    const entries = new Map(lines.map(l => { const [from, to] = l.split('|'); return [from, to.split('/')] }))
    const keys = [...entries.keys()].sort((a, b) => b.length - a.length).map(k => k.replace(/[.*+?^${}()|[\]\\]/g, '\\$&'))
    return {entries, pattern: new RegExp(`(?<![\\p{L}\\d])(?:${keys.join('|')})(?![\\p{L}\\d])`, 'giu')}
}

const DIGITS = ['không', 'một', 'hai', 'ba', 'bốn', 'năm', 'sáu', 'bảy', 'tám', 'chín']
/** 35 → "ba mươi lăm"; 1250 → "một nghìn hai trăm năm mươi". */
export function spell(n) {
    if (n < 10) return DIGITS[n]
    if (n < 20) return `mười${n % 10 ? ' ' + (n % 10 === 5 ? 'lăm' : DIGITS[n % 10]) : ''}`
    if (n < 100) return `${DIGITS[Math.floor(n / 10)]} mươi${n % 10 ? ' ' + (n % 10 === 5 ? 'lăm' : n % 10 === 1 ? 'mốt' : n % 10 === 4 ? 'tư' : DIGITS[n % 10]) : ''}`
    if (n < 1000) return `${DIGITS[Math.floor(n / 100)]} trăm${n % 100 ? (n % 100 < 10 ? ' linh ' : ' ') + spell(n % 100) : ''}`
    if (n < 1e6) return `${spell(Math.floor(n / 1000))} nghìn${n % 1000 ? ' ' + spell(n % 1000) : ''}`
    return `${spell(Math.floor(n / 1e6))} triệu${n % 1e6 ? ' ' + spell(n % 1e6) : ''}`
}
