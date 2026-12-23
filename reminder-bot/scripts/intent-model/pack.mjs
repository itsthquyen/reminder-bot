// Thu nhỏ và đóng gói mô hình cho LinearModel.java.
import fs from 'node:fs'
import path from 'node:path'
import zlib from 'node:zlib'

/** Mỗi ý một hệ số, mỗi trọng số một byte: nhỏ đi bốn lần mà điểm không đổi. */
export function shrink(model) {
    const {weights, K} = model, scale = new Float32Array(K), bytes = new Int8Array(weights.length)
    for (let i = 0; i < weights.length; i++) scale[i % K] = Math.max(scale[i % K], Math.abs(weights[i]))
    for (let k = 0; k < K; k++) scale[k] = (scale[k] || 1) / 127
    for (let i = 0; i < weights.length; i++) { bytes[i] = Math.round(weights[i] / scale[i % K]); weights[i] = bytes[i] * scale[i % K] }
    return {...model, scale, bytes}
}
/** Một mô hình: số bit, tên nhãn, hệ số từng nhãn, rồi trọng số. */
export function block({labels, bits, scale, bytes}) {
    const names = Buffer.from(labels.join('\n'), 'utf8'), head = Buffer.alloc(8), scales = Buffer.alloc(scale.length * 4)
    head.writeInt32BE(bits, 0)
    head.writeInt32BE(names.length, 4)
    scale.forEach((v, k) => scales.writeFloatBE(v, k * 4))
    return Buffer.concat([head, names, scales, Buffer.from(bytes.buffer)])
}
export const zip = buffer => zlib.gzipSync(buffer, {level: 9})
export const write = (file, content) => { fs.mkdirSync(path.dirname(file), {recursive: true}); fs.writeFileSync(file, content) }
