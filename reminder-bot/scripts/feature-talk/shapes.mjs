// Đọc câu gốc tự viết cho 30 tính năng.
import fs from 'node:fs'
import path from 'node:path'

/** "[xem|mở] lịch" → hai câu. "[{ten1}]" là tên người nói trong nhóm nên giữ nguyên. */
export function expand(text) {
    const at = text.search(/\[[^\][]*\|[^\][]*\]/)
    if (at < 0) return [text.replace(/\s+/g, ' ').trim()]
    const end = text.indexOf(']', at)
    return text.slice(at + 1, end).split('|').flatMap(option => expand(text.slice(0, at) + option + text.slice(end + 1)))
}

/** #mã, @nhóm, rồi "VIỆC: câu / câu". Dấu / trong số đo và ngày tháng không có khoảng trắng hai bên. */
export function readShapes(folder, problems) {
    const byFeature = new Map()
    for (const file of fs.readdirSync(folder).sort()) {
        let list, group
        for (const line of fs.readFileSync(path.join(folder, file), 'utf8').split(/\r?\n/)) {
            const head = line.match(/^#(\d\d)$/), at = line.match(/^@(\d)$/), row = line.match(/^([A-Z_]+): (.+)$/)
            if (head) byFeature.set(head[1], list = byFeature.get(head[1]) ?? [])
            else if (at) group = Number(at[1])
            else if (row) for (const text of row[2].split(' / ')) list.push({group, action: row[1], text: text.trim()})
            else if (line && !line.startsWith('# ')) problems.push(`${file}: không hiểu dòng ${line.slice(0, 60)}`)
        }
    }
    return byFeature
}
