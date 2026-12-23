// Chỗ trống trong tình huống của 30 tính năng thuộc loại chi tiết nào.
const KINDS = {
    WHO: ['ten', 'ten2', 'nguoi', 'ng', 'ai'], WHERE: ['cho', 'noi', 'phong'],
    WHEN: ['gio', 'ngay', 'thu', 'cu', 'cap', 'di', 've'],
    MONEY: ['tien', 'nho', 'han', 'gia', 'moi', 'dien', 'nuoc'],
    AMOUNT: ['phut', 'len', 'nghi', 'hiep', 'km', 'ky', 'so', 'con', 'can', 'ha', 'tim', 'do2', 'ret', 'stk', 'sl', 'lieu', 'ty']
}
const BY_NAME = new Map(Object.entries(KINDS).flatMap(([kind, names]) => names.map(n => [n, kind])))
/** "nuoc" là giá nước ở món tiền trọ, là lượng nước uống ở món sức khỏe. */
export const kindOf = (name, feature) => name === 'nuoc' && feature === '16' ? 'AMOUNT' : BY_NAME.get(name) ?? BY_NAME.get(name.replace(/\d$/, '')) ?? 'WHAT'
