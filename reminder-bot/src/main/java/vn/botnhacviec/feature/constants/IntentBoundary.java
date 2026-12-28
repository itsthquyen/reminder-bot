package vn.botnhacviec.feature.constants;

import java.util.regex.Pattern;
import vn.botnhacviec.language.utils.ChatLanguage;

/** Ambiguous descriptions must not silently become stored data. */
public final class IntentBoundary {
    private IntentBoundary() {}
    private static final Pattern DESCRIPTION=Pattern.compile(
            "^(?:thang|con|anh|chi|ban|ong|ba|sep) .{1,45} nhac (?:dai|hoai) nhu .+"
            +"|^(?:noi chung|dai khai|tom lai) (?:la |thi )?.+"
            +"|^luu y (?:khi |cach |ve |su dung |dung |luc ).+"
            +"|^(?:cai |chiec )?.{1,50} duoc (?:dat|cat|de) (?:o|tai|trong) .+"
            +"|^.{1,70} (?:hom qua|hom kia|tuan truoc) la (?:do|mon|thu) (?:den )?tu .+");
    private static final Pattern WORKPLACE=Pattern.compile("^[\\p{L}]{2,20}(?: [\\p{L}]{2,16})? (?:lam|lam viec) (?:o|tai|cho) (?:[a-z]*bank|bidv|vcb|acb|mbb?|tpb|vib|agribank|techcombank)$");
    private static final Pattern TELL=Pattern.compile("^(?:bao|nhan|noi) (?:giup |gium )?(?:cho )?[a-z]+(?: [a-z]+)? la (?:mk|minh|toi|em|anh|tui) .+");
    private static final Pattern MULTI=Pattern.compile(".*\\b(?:sd tk|tai khoan|tk) [^ ]+ [+-][0-9.,]+.*\\b(?:sd tk|tai khoan|tk) [^ ]+ [+-][0-9.,]+.*");
    private static final Pattern ALLOCATION=Pattern.compile("^(?:tien )?luong .+[, ] (?:de danh|tiet kiem|chia|cat) (?:mot nua|phan nua|\\d+%).*");
    private static final Pattern MOVE=Pattern.compile("^(?:len|dat|xep) lich lai .+ sang .+");
    private static final Pattern LIST=Pattern.compile("^(?:luu|them|dua) (?:cuoc hen|lich hen|viec|buoi hop|lich hoc)(?: .+)? vao danh sach$");
    private static final Pattern BANK_CHANGE=Pattern.compile("^(?:doi|chuyen) (?:sang|qua) [a-z]+ \\d{6,20}$");
    public static final Pattern ORDINAL=Pattern.compile("^(?:cai|viec|lich) (dau(?: tien)?|thu hai|thu ba|cuoi) (?:cu )?nhac (?:lai )?(?:moi |cu )?(\\d{1,3}) ?(?:phut|p) (?:mot|1) lan$");
    public static final Pattern DAY_PEAK=Pattern.compile("^(?:thang nay )?ngay nao (?:minh )?(?:tieu|chi|xai|ton)(?: tien)? nhieu nhat(?: thang nay)?$");
    public static final Pattern FILLER=Pattern.compile("(?iu)^(?:ờ|ừm|ừ|à)[, ]+");
    public static final Pattern LANDLORD=Pattern.compile("^(?:doi (?:thanh|lai) gui(?: cho)?|gui cho|doi nguoi nhan (?:thanh|la)) (chu nha|chu tro)$");

    public static String clarify(String raw,boolean qr) {
        String s=ChatLanguage.fold(raw).replaceFirst("[.!?]+$","").strip();
        if(DESCRIPTION.matcher(s).matches() || WORKPLACE.matcher(s).matches())
            return "Mình chưa lưu câu này. Nếu muốn lưu, bạn nhắn “ghi chú” rồi thêm nội dung nhé.";
        if(TELL.matcher(s).matches()) return "Bạn muốn mình soạn tin để bạn gửi hay đặt lời nhắc? Mình chưa gửi cho ai.";
        if(MULTI.matcher(s).matches()) return "Mình thấy nhiều giao dịch trong một tin. Gửi riêng từng giao dịch để tránh ghi nhầm nhé.";
        if(ALLOCATION.matcher(s).matches()) return "Bạn muốn chia khoản lương đã có hay ghi thêm thu nhập mới? Mình chưa ghi tiền.";
        if(MOVE.matcher(s).matches()) return "Bạn muốn dời lịch nào? Hãy nói “dời lịch” kèm tên, ngày và giờ mới nhé.";
        if(LIST.matcher(s).matches()) return "Bạn muốn lưu vào danh sách nào? Mình chưa thêm gì.";
        if(qr && BANK_CHANGE.matcher(s).matches()) return "Bạn muốn đổi tài khoản nhận tiền mặc định hay chỉ dùng cho mã QR lần này?";
        return null;
    }
}
