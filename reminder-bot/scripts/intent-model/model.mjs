// Bộ đoán ý: hồi quy logistic trên mẩu chữ. Phần features() phải giống hệt TextFeatures.java, có test so hai bên.

export const fold = s => s.normalize('NFD').replace(/\p{M}/gu, '').replace(/đ/g, 'd').replace(/Đ/g, 'D').toLowerCase()

export class Hasher {
    constructor(bits) { this.mask = (1 << bits) - 1; this.size = 1 << bits }
    of(s) { let h = 2166136261; for (let i = 0; i < s.length; i++) { h ^= s.charCodeAt(i); h = Math.imul(h, 16777619) } return (h ^ (h >>> 15)) & this.mask }

    /** Từ, cặp từ, cụm chữ cái, có dấu lẫn không dấu. Con số thay bằng # để không học thuộc số. */
    features(text, topic = '') {
        const clean = text.normalize('NFC').toLowerCase().replace(/\d+[\d.,:/hk%]*/g, '#').replace(/[^\p{L}#\s]/gu, ' ').replace(/\s+/g, ' ').trim()
        const bare = fold(clean), out = new Set(), add = s => out.add(this.of(s)), w = clean.split(' '), p = bare.split(' ')
        for (let i = 0; i < w.length; i++) {
            add('w ' + w[i]); add('p ' + p[i])
            if (i) { add('W ' + w[i - 1] + ' ' + w[i]); add('P ' + p[i - 1] + ' ' + p[i]) }
            if (i > 1) add('3 ' + p[i - 2] + ' ' + p[i - 1] + ' ' + p[i])
        }
        add('first ' + p[0] + ' ' + (p[1] || '')); add('last ' + p.at(-1)); add('length ' + Math.min(12, p.length >> 1))
        const padded = ' ' + bare + ' '
        for (let n = 3; n <= 5; n++) for (let i = 0; i + n <= padded.length; i++) add('c' + padded.slice(i, i + n))
        if (topic) add('topic ' + topic)
        return Int32Array.from(out)
    }
}

/** Câu nói tiếp trong một hoàn cảnh. Phải giống TextFeatures.inContext. */
export function inContext(hasher, text, state) {
    const out = new Set(hasher.features(text)), add = s => out.add(hasher.of(s)), sorted = [...state].sort()
    const p = fold(text.normalize('NFC').toLowerCase().replace(/\d+[\d.,:/hk%]*/g, '#').replace(/[^\p{L}#\s]/gu, ' ').replace(/\s+/g, ' ').trim()).split(' ')
    add('state ' + sorted.join(','))
    for (const s of sorted) { add('s ' + s); for (let i = 0; i < p.length; i++) { add('x ' + s + '|' + p[i]); if (i) add('X ' + s + '|' + p[i - 1] + ' ' + p[i]) } }
    return Int32Array.from(out)
}

function score(weights, x, K, p) {
    p.fill(0)
    for (const f of x) { const b = f * K; for (let k = 0; k < K; k++) p[k] += weights[b + k] }
    const n = 1 / Math.sqrt(x.length)
    let max = -Infinity, sum = 0
    for (let k = 0; k < K; k++) { p[k] *= n; if (p[k] > max) max = p[k] }
    for (let k = 0; k < K; k++) sum += p[k] = Math.exp(p[k] - max)
    for (let k = 0; k < K; k++) p[k] /= sum
}

/** rows: {label, text, topic, weight}. Có hạt giống nên chạy lại ra đúng mô hình cũ. */
export function train(rows, options) {
    const hasher = new Hasher(options.bits)
    return fit(hasher, rows.map(r => ({x: hasher.features(r.text, r.topic), label: r.label, weight: r.weight})), options)
}

export function fit(hasher, rows, {bits, epochs = 8, rate = .5, seed = 7}) {
    const labels = [...new Set(rows.map(r => r.label))].sort(), id = new Map(labels.map((l, i) => [l, i])), K = labels.length
    const weights = new Float32Array(hasher.size * K), X = rows.map(r => r.x), Y = rows.map(r => id.get(r.label)), G = rows.map(r => r.weight ?? 1)
    let s = seed
    const random = () => (s = (Math.imul(s, 1103515245) + 12345) & 0x7fffffff) / 0x80000000
    const order = rows.map((_, i) => i), p = new Float64Array(K)
    for (let e = 0; e < epochs; e++) {
        for (let i = order.length - 1; i > 0; i--) { const j = Math.floor(random() * (i + 1)); [order[i], order[j]] = [order[j], order[i]] }
        const step = rate / (1 + e * .4)
        for (const i of order) {
            const x = X[i], n = step * G[i] / Math.sqrt(x.length)
            score(weights, x, K, p)
            for (let k = 0; k < K; k++) { const g = n * ((k === Y[i] ? 1 : 0) - p[k]); if (Math.abs(g) >= 1e-5) for (const f of x) weights[f * K + k] += g }
        }
    }
    return {hasher, labels, weights, K, bits}
}

/** Mọi ý kèm độ chắc, chắc nhất đứng đầu. */
export function guess(model, text, topic) {
    const p = new Float64Array(model.K)
    score(model.weights, model.hasher.features(text, topic), model.K, p)
    return ranked(model, p)
}
const ranked = (model, p) => [...p].map((v, k) => [model.labels[k], v]).sort((a, b) => b[1] - a[1])
export function rank(model, x) { const p = new Float64Array(model.K); score(model.weights, x, model.K, p); return ranked(model, p) }
export function best(model, x) { const p = new Float64Array(model.K); score(model.weights, x, model.K, p); return ranked(model, p)[0] }
