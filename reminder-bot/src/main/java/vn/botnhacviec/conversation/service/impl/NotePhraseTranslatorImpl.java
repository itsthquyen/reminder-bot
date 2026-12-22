package vn.botnhacviec.conversation.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.conversation.dto.PhraseStep;
import vn.botnhacviec.conversation.service.NotePhraseTranslator;
import vn.botnhacviec.conversation.utils.EverydayText;
import vn.botnhacviec.conversation.utils.MoneyMention;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.personalitem.service.PersonalItemConversationService;

import java.time.*;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class NotePhraseTranslatorImpl implements NotePhraseTranslator {

    private final PersonalItemConversationService organizer;

    public NotePhraseTranslatorImpl(PersonalItemConversationService organizer) {
        this.organizer = organizer;
    }

    @Override
    public PhraseStep notebook(long uid, String s, String f, String low) {
        Matcher m;
        // Tài liệu
        m = Pattern.compile("^(?:tim|kiem|mo|xem|lay)(?: giup| ho| lai| cho)*(?: minh| toi)? (?:file|tep|tai lieu|van ban)(?: ve)? (.+)$").matcher(f);
        if (m.matches()) return PhraseStep.as("tìm tài liệu " + s.substring(m.start(1)));
        m = Pattern.compile("^co (?:file|tep|tai lieu) (?:nao |gi )?(?:ve|lien quan den) (.+?)(?: khong| ko| k)?$").matcher(f);
        if (m.matches()) return PhraseStep.as("tìm tài liệu " + s.substring(m.start(1), m.end(1)));
        if (f.matches("(?:cho )?(?:minh |toi )?(?:xem )?(?:cac|nhung|danh sach) (?:tai lieu|file|tep)(?: da luu| cua (?:minh|toi))*")) return PhraseStep.as("danh sách tài liệu");
        if (f.matches(".*\\b(?:gui|luu|them|tai)\\b.*\\b(?:file|tep|pdf|tai lieu|word|excel)\\b.*") && (f.matches(".*\\b(?:lam sao|cach|the nao|duoc khong|doc duoc|nhu nao)\\b.*")))
            return PhraseStep.say("Bạn gửi thẳng tệp PDF, Word, Excel, TXT hoặc CSV (tối đa 1,8 MB) vào chat Telegram này. Mình lưu lại và tìm được theo nội dung, ví dụ “tìm tài liệu hợp đồng”.");
        // Hóa đơn, dự án, mục tiêu, thói quen
        if (f.matches("(?:thang nay )?(?:con )?(?:nhung |cac )?hoa don (?:nao )?(?:chua (?:dong|tra)|phai (?:dong|tra))(?: .*)?|(?:thang nay )?(?:con|co) hoa don nao.*")) return PhraseStep.as("hóa đơn tháng này");
        m = Pattern.compile("^(?:da )?(?:dong|tra|thanh toan)(?: xong)? (?:tien )?(.+?)(?: thang nay)?(?: roi| xong| xong roi)$").matcher(f);
        if (m.matches()) {
            for (String title : List.of(s.substring(m.start(1), m.end(1)), "tiền " + s.substring(m.start(1), m.end(1))))
                if (organizer.lookup(uid, "BILL", title).isPresent()) return PhraseStep.as("đã đóng " + title);
        }
        m = Pattern.compile("^(?:du an|tien do) (.+?) (?:toi dau|den dau|the nao|sao|ra sao|duoc bao nhieu)(?: roi)?(?: nhi)?$").matcher(f);
        if (m.matches() && organizer.lookup(uid, "PROJECT", s.substring(m.start(1), m.end(1))).isPresent()) return PhraseStep.as("tiến độ dự án " + s.substring(m.start(1), m.end(1)));
        if (f.matches("(?:con )?(?:nhung )?viec (?:gi|nao)(?: chua xong| con lai)?(?: trong| cua)?(?: du an)?(?: nay)?|con viec gi chua xong(?: .*)?")) return PhraseStep.as("còn việc nào");
        m = Pattern.compile("^(?:" + EverydayText.ME + ")?(?:muon |dinh |can )?(?:de danh|tiet kiem|gom)(?: duoc)? " + EverydayText.AMT + " (?:de )?(?:mua |cho )?(.+?) trong (?:vong )?(\\d{1,2}) thang$").matcher(f);
        if (m.matches()) return PhraseStep.as("mục tiêu " + s.substring(m.start(2), m.end(2)) + " " + EverydayText.compact(s.substring(m.start(1), m.end(1))) + " trong " + m.group(3) + " tháng");
        m = Pattern.compile("^(?:bo|gop|them|dut|nap)(?: them)? " + EverydayText.AMT + " (?:vao |cho )(?:quy|heo|muc tieu) (.+)$").matcher(f);
        if (m.matches()) return PhraseStep.as("góp " + EverydayText.compact(s.substring(m.start(1), m.end(1))) + " vào quỹ " + s.substring(m.start(2)));
        m = Pattern.compile("^quy (.+?) (?:duoc|co|dang co|den dau)(?: " + EverydayText.HOW_MUCH + ")?(?: roi)?$").matcher(f);
        if (m.matches()) return PhraseStep.as("tiến độ quỹ " + s.substring(m.start(1), m.end(1)));
        m = Pattern.compile("^(?:tao|lap|bat dau) (?:mot )?thoi quen (.+?)(?: moi ngay| hang ngay)?$").matcher(f);
        if (m.matches()) return PhraseStep.as("theo dõi thói quen " + s.substring(m.start(1), m.end(1)));
        m = Pattern.compile("^(?:hom nay|nay|bua nay)(?: " + EverydayText.ME.strip() + ")? ?(?:da )?(.+?)(?: xong)?(?: roi)?$").matcher(f);
        if (m.matches() && organizer.lookup(uid, "HABIT", s.substring(m.start(1), m.end(1))).isPresent()) return PhraseStep.as("hôm nay đã " + s.substring(m.start(1), m.end(1)));
        m = Pattern.compile("^(?:" + EverydayText.ME + ")?(.+?) (?:duoc )?(?:may|bao nhieu) (?:ngay|hom|buoi)(?: lien tiep)?(?: roi)?$").matcher(f);
        if (m.matches() && organizer.lookup(uid, "HABIT", s.substring(m.start(1), m.end(1))).isPresent()) return PhraseStep.as("thống kê thói quen");
        // Sinh nhật, liên hệ
        m = Pattern.compile("^(.+?) sinh nhat (?:la )?(?:khi nao|ngay nao|hom nao|bao gio|luc nao|ngay may)$").matcher(f);
        if (m.matches()) return PhraseStep.as("sinh nhật " + s.substring(0, m.end(1)) + " ngày nào?");
        m = Pattern.compile("^(?:con )?(?:(?:bao nhieu|may) (?:ngay|hom) nua|bao lau(?: nua)?)(?: la| thi)? (?:toi|den) sinh nhat (.+)$").matcher(f);
        if (m.matches()) return PhraseStep.as("còn bao lâu đến sinh nhật " + s.substring(m.start(1)));
        if (f.matches("(?:thang (?:nay|sau|toi)|sap toi|tuan nay) (?:co )?(?:sinh nhat )?(?:cua )?(?:ai|nhung ai).*sinh nhat.*|(?:thang (?:nay|sau|toi)|sap toi|tuan nay) (?:co )?sinh nhat (?:cua )?(?:ai|nhung ai).*|sinh nhat ai.*")) return PhraseStep.as("danh sách sinh nhật");
        m = Pattern.compile("^([\\p{L} ]{2,30}) la ai$").matcher(f);
        if (m.matches()) {
            var id = organizer.lookup(uid, "CONTACT", s.substring(m.start(1), m.end(1)));
            if (id.isPresent()) return PhraseStep.as("xem mục #" + id.get());
        }
        // Chuyến đi
        if (f.matches("(?:.*\\b(?:ve toi nha|ve nha|ve den nha|di ve)\\b.*[, ])?(?:ket thuc|dong|chot|xong|het) chuyen(?: di)?(?: .*)?|(?:(?:ve|toi nha|ve nha) roi[, ]+)(?:ket thuc|dong)(?: chuyen)?(?: .*)?")) return PhraseStep.as("kết thúc chuyến");
        m = Pattern.compile("^(?:" + EverydayText.ME + ")?(?:sap |chuan bi )?di (.+?)(?: \\d+ ngay)?,? (?:mo|tao|bat dau|lap) (?:so )?chuyen(?: di)?$").matcher(f);
        if (m.matches()) return PhraseStep.as("bắt đầu chuyến " + s.substring(m.start(1), m.end(1)));
        // Ghi chú không có từ "lưu"
        if (low.matches("(?U)^(?:bảo hành|hạn (?:dùng|sử dụng|nộp|đăng kiểm)|ngày bắt đầu|nhóm máu|số phòng|mã phòng|số ghế|số bàn|mật khẩu|cỡ giày|size) .+") && !f.matches(".*\\b(?:gi|nao|may|bao nhieu|dau|khi nao)$")
                && !f.matches(".*\\b(?:la gi|o dau|het han chua)\\b.*") && !ChatLanguage.password(s))
            return PhraseStep.as("ghi: " + s);
        // "mã cửa là 1234": con số này không phải tiền
        if (low.matches("(?U)^(?:mã|số) (?:cửa|cổng|khóa|khoá|phòng|nhà|két|tủ|vali|hợp đồng|đơn|đơn hàng|vé|khách hàng)\\b[\\p{L} ]{0,30}(?: là)? [\\p{L}\\d-]*\\d[\\p{L}\\d-]*$") && !MoneyMention.has(f))
            return PhraseStep.as("ghi: " + s);
        if (low.matches("(?U)^mật khẩu .+ (?:để|ghi|cất|nằm) (?:ở |trong |dưới |trên ).+") && !f.matches(".*\\bdau$")) return PhraseStep.as("ghi: " + s);
        m = Pattern.compile("^cho (?:minh |toi )?(?:xin )?(?:so|sdt|so dien thoai)(?: cua)? (?:ong |ba |anh |chi |co |chu |bac )?(.+)$|^so (?:dien thoai )?(?:cua )(.+)$").matcher(f);
        if (m.matches()) {
            int g = m.group(1) != null ? 1 : 2;
            return PhraseStep.as("/tim " + s.substring(m.start(g), m.end(g)));
        }
        return null;
    }
}
