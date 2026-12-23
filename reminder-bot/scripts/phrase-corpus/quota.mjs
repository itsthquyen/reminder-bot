// Chia chỉ tiêu: mỗi ý đủ số câu của nó, mỗi kiểu nói đủ số câu của nó, mà không vượt quá số câu gốc cho phép.

/** Được phép dồn một kiểu nói vào một ý tới mấy lần mức trung bình, nới dần khi còn thiếu. */
const STEPS = [1, 1.3, 1.7, 2.5, 4, 8]

const fair = (intent, want, all) => intent.quota * want / all

/** Mỗi ý làm được tối đa bao nhiêu câu cho mỗi kiểu nói. */
export function capacities(intents, styles, trial) {
    const all = Object.values(styles).reduce((a, b) => a + b)
    return new Map(intents.map(i => [i.id, Object.fromEntries(Object.entries(styles).map(([s, want]) => [s, trial(i, s, Math.ceil(fair(i, want, all) * STEPS.at(-1)))]))]))
}

/** Luồng cực đại từ ý sang kiểu nói, đi từng bậc để chỉ tiêu gần đều nhất có thể. */
export function share(intents, styles, room, problems) {
    const names = Object.keys(styles), all = Object.values(styles).reduce((a, b) => a + b)
    const flow = new Map(intents.map(i => [i.id, Object.fromEntries(names.map(s => [s, 0]))]))
    const left = new Map(intents.map(i => [i.id, i.quota])), need = {...styles}
    for (const step of STEPS) {
        const cap = (i, s) => Math.min(room.get(i.id)[s], Math.ceil(fair(i, styles[s], all) * step))
        for (const start of intents) while (left.get(start.id) > 0) {
            // Tìm đường từ ý còn thiếu câu tới kiểu nói còn thiếu câu, có thể đi vòng qua ý khác
            const seenIntent = new Map([[start.id, null]]), seenStyle = new Map(), queue = [start]
            let end = null
            while (queue.length && !end) {
                const i = queue.shift()
                for (const s of names) {
                    if (seenStyle.has(s) || flow.get(i.id)[s] >= cap(i, s)) continue
                    seenStyle.set(s, i)
                    if (need[s] > 0) { end = s; break }
                    for (const other of intents) if (!seenIntent.has(other.id) && flow.get(other.id)[s] > 0) { seenIntent.set(other.id, s); queue.push(other) }
                }
            }
            if (!end) break
            need[end]--
            left.set(start.id, left.get(start.id) - 1)
            for (let s = end; s;) {
                const i = seenStyle.get(s)
                flow.get(i.id)[s]++
                const back = seenIntent.get(i.id)
                if (back) flow.get(i.id)[back]--
                s = back
            }
        }
    }
    const lacking = intents.filter(i => left.get(i.id) > 0).map(i => `${i.id} ${left.get(i.id)}`)
    if (lacking.length) problems.push(`Chưa đủ câu gốc cho: ${lacking.join(', ')}; kiểu nói còn thiếu: ${names.filter(s => need[s]).map(s => `${s} ${need[s]}`).join(', ')}`)
    return flow
}
