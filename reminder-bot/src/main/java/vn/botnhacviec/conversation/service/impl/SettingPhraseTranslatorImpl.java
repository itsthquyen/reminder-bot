package vn.botnhacviec.conversation.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.conversation.dto.PhraseStep;
import vn.botnhacviec.conversation.service.SettingPhraseTranslator;

import java.time.*;
import java.util.*;
import java.util.regex.Pattern;

@Service
public class SettingPhraseTranslatorImpl implements SettingPhraseTranslator {

    private static final String TIME = "(\\d{1,2}(?:[:hg]\\d{0,2}| ?gio(?: \\d{2}| ruoi)?)?(?: (?:sang|trua|chieu|toi|dem))?)";


    public SettingPhraseTranslatorImpl() {
    }

    // ------------------------------------------------------------------ cài đặt

    private static String hhmm(String f) {
        var m = Pattern.compile("(\\d{1,2})(?:[:hg]| ?gio ?)?(\\d{2}|ruoi)?(?: (sang|trua|chieu|toi|dem))?").matcher(f);
        if (!m.find()) return null;
        int h = Integer.parseInt(m.group(1)), min = m.group(2) == null ? 0 : m.group(2).equals("ruoi") ? 30 : Integer.parseInt(m.group(2));
        if (m.group(3) != null && m.group(3).matches("chieu|toi|dem") && h < 12 && h > 4) h += 12;
        if (m.group(3) != null && m.group(3).equals("dem") && h == 12) h = 0;
        return h > 23 || min > 59 ? null : String.format("%02d:%02d", h, min);
    }

    @Override
    public PhraseStep settings(String f, String low) {
        var quiet = Pattern.compile("^(?:dung|khong|khoi|tat)?.*(?:lam phien|yen lang|nhan (?:tin )?cho (?:minh|toi|tui)).* tu " + TIME + " (?:den|toi) " + TIME + ".*$").matcher(f);
        if (quiet.matches()) {
            String a = hhmm(quiet.group(1)), b = hhmm(quiet.group(2));
            if (a != null && b != null) return PhraseStep.as("/yenlang " + a + "-" + b);
        }
        if (f.matches("(?:tat|bo|huy|xoa)(?: che do| gio)* yen lang(?: di)?")) return PhraseStep.as("/yenlang tat");
        if (f.matches("(?:ban dem|buoi toi|dem) (?:dung|khong|khoi) (?:nhan|nhac|lam phien|gui).*"))
            return PhraseStep.say("Bạn muốn bot yên lặng từ mấy giờ tới mấy giờ? Ví dụ nhắn “/yenlang 22:00-06:00” để đặt giờ yên lặng ban đêm.");
        if (f.matches("(?:tat|dung|ngung|bo|huy|khong|dung co|thoi)(?: (?:gui|nhan))?(?: cho (?:minh|toi))? ban tin(?: nua| di| nay)*")) return PhraseStep.as("/bantin tat");
        var both = Pattern.compile("^(?:bat|dat|mo|gui)(?: cho (?:minh|toi))? ban tin (?:luc |buoi )?(?:sang )?" + TIME + "(?: sang)?(?: va| voi|,) (?:luc |buoi )?(?:toi )?" + TIME + ".*$").matcher(f);
        if (both.matches()) {
            String a = hhmm(both.group(1)), b = hhmm(both.group(2).matches(".*(?:toi|chieu|dem|sang).*") ? both.group(2) : both.group(2) + " toi");
            if (a != null && b != null) return PhraseStep.as("/bantin " + a + " " + b);
        }
        var single = Pattern.compile("^(?:bat|dat|mo|gui)(?: cho (?:minh|toi))? ban tin(?: buoi)?(?: sang)?(?: luc| vao)? " + TIME + "(?: sang)?(?: moi ngay| hang ngay)?$").matcher(f);
        if (single.matches() && hhmm(single.group(1)) != null) return PhraseStep.as("/bantin " + hhmm(single.group(1)) + " giu");
        var morning = Pattern.compile("^(?:doi |chuyen |sua )?(?:gio )?ban tin (?:buoi )?sang (?:sang |thanh |qua |luc )?" + TIME + "$").matcher(f);
        if (morning.matches() && hhmm(morning.group(1)) != null) return PhraseStep.as("/bantin " + hhmm(morning.group(1)) + " giu");
        var digest = Pattern.compile("^(?:doi |chuyen |dat )?(?:gio )?tom tat (?:buoi sang )?(?:sang |thanh |qua |luc |vao )" + TIME + "$").matcher(f);
        if (digest.matches() && hhmm(digest.group(1)) != null) return PhraseStep.as("/tomtat " + hhmm(digest.group(1)));
        if (f.matches("(?:tat|bo|dung) (?:tom tat|ban tom tat)(?: buoi sang| di)*")) return PhraseStep.as("/tomtat tat");
        var daily = Pattern.compile("^(?=.*(?:thoi tiet|tin tuc|tom tat|ban tin|viec trong ngay))(?=.*(?:moi sang|moi ngay|sang nao cung|ngay nao cung|hang ngay|buoi sang)).*?" + TIME + ".*$").matcher(f);
        if (daily.matches() && !f.matches(".*\\bnhac\\b.*")) {
            var clock = Pattern.compile("\\d{1,2}(?:[:hg]\\d{0,2}| gio(?: \\d{2}| ruoi)?)").matcher(f);
            if (clock.find() && hhmm(clock.group()) != null) return PhraseStep.as("/bantin " + hhmm(clock.group()) + " giu");
        }
        if (f.matches("(?:khoa|lock) (?:bot|chat|tai khoan)(?: cua (?:minh|toi))?(?: lai)?(?: di)?")) return PhraseStep.as("/khoa");
        if (f.matches("(?:(?:minh|toi) )?(?:muon )?(?:(?:dat|tao|doi|them|cai)(?: lai)? ma pin|(?:dat|tao|cai) pin)(?: (?:cho|bao mat|moi|bot|tai khoan).*)?")) return PhraseStep.as("/pin");
        if (f.matches("(?:cho (?:minh|toi) )?(?:xin |lay |gui )?(?:link|duong dan) (?:dang nhap|vao web|web)(?: web)?.*|(?:mo|vao|xem) (?:trang )?web(?: .*)?|dang nhap(?: web)?"))
            return PhraseStep.as("/dangnhap");
        if (f.matches("(?:xuat|tai|export|sao luu)(?: het| toan bo| tat ca)? (?:du lieu|thong tin)(?: .*)?|(?:xoa|huy)(?: het)? tai khoan(?: .*)?"))
            return PhraseStep.say((f.startsWith("xoa") || f.startsWith("huy") ? "Xóa tài khoản" : "Xuất dữ liệu")
                    + " làm trên web để có PIN bảo vệ. Nhắn /dangnhap, vào Cài đặt → Bảo mật và dữ liệu.");
        if (f.matches("(?:xem )?cai dat(?: hien tai| cua (?:minh|toi)| the nao| nhu nao| ra sao| dang)*")) return PhraseStep.as("/caidat");
        if (f.matches("(?:bot |ban )?(?:luu|giu|cat) (?:du lieu|thong tin)(?: cua (?:minh|toi))? (?:o dau|the nao|bao lau).*|du lieu (?:cua (?:minh|toi) )?(?:co an toan|luu o dau|co bi lo).*"))
            return PhraseStep.as("/privacy");
        if (f.matches("(?:cach |muon |lam sao )?(?:lien ket|ket noi)(?: tai khoan)? (?:voi )?(?:zalo|telegram)(?: .*)?")) return PhraseStep.as("/lienket");
        if (f.matches("quen (?:het |di )?(?:may |nhung )?(?:cai|thu|gi|chuyen) (?:vua |moi )?(?:noi|nay)(?: di| nay)?|quen (?:het|ngu canh)(?: di)?")) return PhraseStep.as("quên ngữ cảnh");
        if (f.matches("(?:ban|bot|may) (?:da )?hoc (?:duoc )?(?:nhung )?gi(?: roi)?|(?:xem )?(?:cac )?mau (?:da|cau) (?:hoc|day)")) return PhraseStep.as("/dahoc");
        return null;
    }
}
