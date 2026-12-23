package vn.botnhacviec.conversation.constants;

import java.util.regex.Pattern;

/** Các câu ngắn cần đổi cách nói một chút là bộ xử lý có sẵn hiểu được. */
public final class PlainQuestionPatterns {

    /** “hạn nộp báo cáo là thứ 6”. */
    public static final Pattern DEADLINE = Pattern.compile("^(?:han(?: chot| cuoi)?|deadline) (?:(nop|dong|gui|tra|lam|dang ky) )?(.+?) la (.+)$");
    /** “mã giảm giá SALE50 hết hạn thứ 2 tuần sau”. */
    public static final Pattern EXPIRES = Pattern.compile("^((?:ma|voucher|khuyen mai|uu dai|phieu|ve|the|goi)\\b.*?) (?:het han|dao han|den han)(?: vao| ngay)? (.+)$");
    public static final Pattern OWES_HOW_MUCH = Pattern.compile("^(\\p{L}+(?: \\p{L}+){0,3}) con no(?: minh| toi| tui)? bao nhieu(?: tien)?$");
    public static final Pattern NOT_A_PERSON = Pattern.compile("(?:toi|minh|tui|the|vay|gio|thang nay|tong|ai|con|no|ho|moi nguoi|tat ca|ca lop|nguoi ta|(?:anh|chi|ong|ba|co|ban|em) (?:ay|ta)|bon no)\\b.*");
    public static final Pattern WALLET_LEFT = Pattern.compile("^(?:cac |trong )?vi(?: cua minh| cua toi| minh)?(?: dang)? con (?:lai )?bao nhieu(?: tien)?$");
    private static final String ALARM = "(?:bao thuc|chuong bao|chuong hen gio)";
    public static final Pattern ALARM_WORD = Pattern.compile(".*\\b(?:" + ALARM + "|danh thuc)\\b.*");
    public static final Pattern ALARM_CANCEL = Pattern.compile("^(?:hay |vui long |lam on |ban )*(?:tat|bo|huy|xoa|ngung|dung|loai bo|go)\\b.*|^(?:toi |minh )?(?:khong|dung)(?: can| muon)? (?:danh thuc|bao thuc)\\b.*|.*\\b(?:tat|huy|xoa) (?:cac |het |tat ca |nhung )*" + ALARM + "\\b.*");
    public static final Pattern ALARM_QUERY = Pattern.compile(".*\\b(?:may gio|khi nao|nhung .* nao|bao nhieu|cho (?:toi|minh) (?:biet|xem)|co .* nao|liet ke|xem|kiem tra|danh sach|hien)\\b.*|.*\\b(?:khong|chua|gi|nao)$");
    public static final Pattern ALARM_WHEN = Pattern.compile("\\b(?:(?:sang|trua|chieu|toi) )?(?:(?:ngay )?mai|hom nay|cuoi tuan|chu nhat|thu (?:hai|ba|tu|nam|sau|bay|[2-7]))\\b|\\b(?:sang|trua|chieu|toi) nay\\b");
    /** “hủy lịch chủ nhật”, “xóa hết việc ngày mai”. */
    public static final Pattern CANCEL_DAY = Pattern.compile("^(?:huy|xoa|bo)(?: het| tat ca| cac)* (?:lich|viec|hen|lich hen|lich nhac)(?: cua| vao| trong)? ((?:(?:sang|trua|chieu|toi) )?(?:(?:ngay )?mai|hom nay|cuoi tuan(?: nay)?|chu nhat|thu (?:hai|ba|tu|nam|sau|bay|[2-7])|(?:ngay )?\\d{1,2}/\\d{1,2}))$");
    public static final Pattern ALARM_SET = Pattern.compile("^(?:hay |vui long |lam on |ban |toi muon )*(?:dat|cai|them|tao|bat|sua|doi|hen|chinh|thiet lap)\\b.*");
    /** Câu trả lời ngắn kèm từ đệm: “ê đồng ý”, “đồng ý nhé”. */
    public static final Pattern SHORT_ANSWER = Pattern.compile("^(?:dong y|xac nhan|ok|co|dung|dung roi|khong|huy|thoi|luu|luu di)$");
    public static final int MAX_EXPANDED_LENGTH = 60;

    private PlainQuestionPatterns() {
    }
}
