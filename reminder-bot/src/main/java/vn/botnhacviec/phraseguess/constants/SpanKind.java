package vn.botnhacviec.phraseguess.constants;

/** Loại chi tiết trong câu. Tên trùng với nhãn trong scripts/phrase-corpus/slots.mjs. */
public enum SpanKind {
    WHAT, WHO, WHEN, WHERE, MONEY, AMOUNT;

    /** Chữ không thuộc chi tiết nào. */
    public static final String NOTHING = "O";
}
