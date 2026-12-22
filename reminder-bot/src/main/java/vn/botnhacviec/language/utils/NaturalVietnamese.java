package vn.botnhacviec.language.utils;

import java.util.regex.Pattern;

/** Expand conversational shorthand only in commands, never inside a stored note or a learned phrase. */
public final class NaturalVietnamese {
    private NaturalVietnamese() {}
    private static final Pattern FILLER=Pattern.compile(
        "(?iuU)^(?:(?:ê |này )?bot(?: ơi| oi)?[,! ]+|(?:giúp|giup|hộ|ho) (?:mình|tui|tớ|tôi|toi|t) )+");
    private static final Pattern TAIL=Pattern.compile(
        "(?iuU)(?:[, ]+(?:nha|nhé|nhá|nhe|ạ|hen|nghen|nè|với|giùm|giúp mình|giúp tôi|giùm tui|hộ mình|đi bạn|bot ơi))+$");
    private static final Pattern NEG=Pattern.compile(
        "(?iuU)\\b(?:khum|khôm|khum có|hok|hông|hổng|hem|hong|ko|khg|k0|chưa|chua|chưa hề|chưa có|không|khong|chẳng|đâu có|đâu đã|chả có|đừng|đừng có|khoan|hủy|huỷ|giả sử|giả dụ|lỡ như|có nên|định|tính sẽ|sắp|dự kiến|dự định|đang tính|mai sẽ)\\b");
    private static final Pattern MONEY=Pattern.compile("(?iuU)\\d[\\d.,]* *(?:k|tr\\d*k?|triệu|trieu|nghìn|ngàn|nghin|ngan|củ|đ|₫|đồng|vnd)\\b|\\b\\d{4,12}\\b");

    public static boolean hypothetical(String raw) {
        String text=ChatLanguage.maskProducts(raw);
        String f=ChatLanguage.fold(text);
        return MONEY.matcher(text).find() && (NEG.matcher(text).find() || DialogueVietnamese.uncertain(f) ||
                f.matches("(?s).*\\b(?:k|kh|chang|chua|dung co|dinh mua|co nen|du kien|chac la|gia su|neu nhu|tinh mua|tinh an|sap mua|se mua|mai mua|du tinh|muon mua|muon tra|muon vay|muon chi|nghe noi|bao gia|du toan)\\b.*")
                || !text.matches("(?iuU).*\\bhà[.!]*$") && f.matches(".*(?: dung khong| dung ko| phai ko| phai khong| ha| a khong| duoc khong| chua nhi| chua vay| chua a| chua| dung k| dung hong| that khong| hay sao| khong nhi)[.!?]*$"));
    }

    public static String expand(String raw) {
        if(raw.startsWith("/") || raw.contains("\n") || ChatLanguage.sensitive(raw)) return raw;
        String text=FILLER.matcher(TextNormalizer.nfc(raw)).replaceFirst("").strip();
        text=text.replaceFirst("(?iuU)^(?:(?:đặt|dat|tạo|tao) )?(?:báo thức|bao thuc|lời nhắc|loi nhac|lịch nhắc|lich nhac)(?: cho)? (?=.+\\d|\\d|mai |mỗi |hằng |hàng )","nhắc ");
        String f=ChatLanguage.fold(text);
        if(f.matches("^(?:ghi:|luu |ghi chu|ghi nho|note:|hoc:|tim |ai:|nhac lai cho|mat khau|pass |doi ten vi).*")) return text;
        boolean q=text.endsWith("?");
        String s=TAIL.matcher(text.replaceFirst("[.!?]+$","")).replaceFirst("").strip();
        String key=ChatLanguage.fold(s);
        if (!q && !hypothetical(s)) {
            var reminder = Pattern.compile("^(mai|ngay mai|hnay|hom nay|t[2-7]) (\\d{1,2}[hg]\\d{0,2}) (?:nhac|nhak|nhacc|nhca) (?:t|toi|minh|tui) (.+)$").matcher(key);
            if (reminder.matches()) {
                String day = reminder.group(1);
                if (day.matches("t[2-7]")) day = "thứ " + day.substring(1);
                return "nhắc " + (day.equals("hnay") ? "hôm nay" : day) + " " + reminder.group(2)
                        + " " + s.substring(reminder.start(3));
            }
            var yesterday = Pattern.compile("^(?:hom qua|hqua|hqa) (?:quen ghi|quen luu) (\\d+(?:k|tr|d)) (.+)$").matcher(key);
            if (yesterday.matches() && !key.matches(".*\\b(?:thu|no|tra|vay|muon|luong|chuyen|nhan|cho)\\b.*"))
                return "chi " + s.substring(yesterday.start(1)) + " hôm qua";
            var pair = Pattern.compile("^(?:vua |moi )?(an sang|an trua|an toi) (?:het )?(\\d+k) (?:vs|voi|va) (?:cf|cafe|ca phe) (\\d+)(k?)$").matcher(key);
            if (pair.matches()) {
                // Cùng đơn vị k với món đầu. Luôn qua bản xem trước nhiều dòng, không tự ghi.
                if (pair.group(4).isEmpty() && pair.group(3).length() > 3) return text;
                return "chi " + s.substring(pair.start(1),pair.end(1)) + " " + pair.group(2) + "\nchi cà phê " + pair.group(3) + "k";
            }
        }
        if(!q && !key.startsWith("huy ") && !key.matches(".*\\b(?:nhac|hen gio|ghi chu|luu|tim|lich|doi ten|tieu de)\\b.*") && !key.contains("#")) {
            String priced=SpokenAmount.expand(s);
            if(!priced.equals(s)) {
                s=priced;
                key=ChatLanguage.fold(s);
                text=s;
            }
        }
        String turn=DialogueVietnamese.expand(s,key,q);
        if(turn!=null) return turn;
        if(key.matches("(?:oke|okie|oki|okela|chot|chot di|chot luon|luu di|luu luon|dung roi)"))
            return q?raw:"đồng ý";
        if(key.matches("thoi bo|thoi khoi|bo di|huy di|thoi dung|khoi luu|thoi khong luu|dung ghi|huy bo|bo qua di")) return "hủy";
        if(key.matches("(?:the |vay )?(?:con )?(?:ho[mn] qua|hqua|h qua|hqa|hom wa|bua qua)(?: thi sao| sao| nua)?")) return "còn hôm qua?";
        if(key.matches("(?:the |vay )?(?:con )?(?:hnay|homnay|bua nay)(?: thi sao| sao)?")) return "còn hôm nay?";
        if(key.matches("(?:the |vay )?(?:con )?(?:thang roi|thang vua roi|thang trc|thang truoc)(?: thi sao| sao)?")) return "còn tháng trước?";
        if(key.matches("(?:the |vay )?(?:con )?(?:tuan roi|tuan trc|tuan truoc)(?: thi sao| sao)?")) return "còn tuần trước?";
        if(key.matches("(?:the |vay )?(?:con )?(?:bao nhieu|bn|bnh|bnhiu|bao nhieu nua|bao nhieu vay|bao nhiu|may dong|lai bn|lai bao nhieu)")) return "còn bao nhiêu?";
        if(key.matches("(?:(?:minh|tui|toi|t|em|to) )?(?:dang |con )?no (?:nhung )?ai(?: vay| nhi| bao nhieu| bn| may tien| het bao nhieu| z)?")) return "tôi nợ ai?";
        if(key.matches("(?:con |nhung )?ai (?:dang |con )?no (?:minh|tui|toi|t|em|to)(?: vay| nhi| bao nhieu| bn| z)?")) return "ai nợ tôi?";
        if(key.matches("(?:xem |kiem tra )?(?:cac vi|so du cac vi|vi cua toi|vi cua minh|tien trong cac vi|co nhung vi nao)")) return "danh sách ví";
        if(key.matches("(?:hoan tac|bo|huy) (?:lan |khoan )?(?:ung ho|chia tien|chia hoa don|hoa don chung)(?: vua roi| hoi nay| luc nay| gan nhat)?")) return q?raw:"hoàn tác ứng hộ";
        if(key.matches(".*\\b(?:nhac|hen gio|dat lich|remind)\\b.*")) {
            if(NEG.matcher(s).find() && key.matches("^(?:dung|khong|hok|khum|khoan|ko|hem|hong) .*")) return "không nhắc";
            return s.replaceFirst("(?iuU)^(?:nhớ |nho )?(?:nhắc|nhac) (?:mình|tui|tớ|toi|tôi|em|t)(?: giùm| dùm| với| nha) ", "nhắc tôi ")
                    .replaceFirst("(?iuU)^(?:nhớ nhắc|nho nhac) ","nhắc ")
                    .replaceFirst("(?iuU)^(?:nhắc|nhac) (?:giùm|dùm|giúp|hộ|gium|dum) (?:mình|tui|tôi|toi|tớ|em|t) ","nhắc tôi ")
                    .replaceAll("(?iuU)\\b(?:bữa mốt|ngày mốt|ngay mot)\\b","ngày kia")
                    .replaceAll("(?iuU)\\b(?:nửa tiếng nữa|30p sau)\\b","30 phút nữa")
                    .replaceAll("(?iuU)\\b(\\d{1,3}) *(?:phút|phut|p|ph) sau\\b","$1 phút nữa")+(q?"?":"");
        }
        if(key.matches(".*\\b(?:bao nhieu|bao nhiu|bn|bnh|bnhiu|het may tien|may dong|may tien|het nhieu|nhieu tien|tong cong)\\b.*") && !MONEY.matcher(s).find()) {
            String when=key.matches(".*\\b(hqua|h qua|hom qua|hom wa|hqa|bua qua)\\b.*")?"hôm qua":
                    key.matches(".*\\b(thang roi|thang trc|thang truoc)\\b.*")?"tháng trước":
                    key.contains("thang nay")?"tháng này":key.contains("tuan nay")?"tuần này":
                    key.matches(".*\\b(hnay|homnay|nay|bua nay)\\b.*")?"hôm nay":"";
            if(!when.isEmpty() && !key.matches(".*\\b(?:chuyen|vi|ngan sach|han muc|no|nhac|an sang|an trua|an toi|thu chi|con lai|tat ca|chi tiet|lich su|so voi)\\b.*") && !key.contains("/")) {
                if(key.matches(".*\\b(?:an uong|tien an|tien com)\\b.*")) return "tiền ăn "+when+" bao nhiêu?";
                if(key.matches(".*\\b(?:di lai|luu tru|sinh hoat|mua sam)\\b.*")) return s.replaceAll("(?iuU)\\b(?:hnay|homnay)\\b","hôm nay").replaceAll("(?iuU)\\b(?:hqua|hqa|h qua)\\b","hôm qua")+"?";
                if(key.matches(".*\\b(?:tieu|chi|xai|ton|tieu het|dot het)\\b.*")) return "tổng chi "+when+"?";
                if(key.matches(".*\\b(?:thu|kiem duoc|nhan duoc|tien vao)\\b.*")) return "tổng thu "+when+"?";
            }
        }
        if(!MONEY.matcher(s).find() || hypothetical(text) || q) return text;
        s=s.replaceAll("(?iuU)\\bđổ (?:xăg|xg)\\b","đổ xăng");
        String value=s.replaceFirst("(?iuU)^(?:tui|mình|mình mới|tớ|tôi|toi|t|em) (?:vừa |mới |đã )?(?:ck|chuyển khoản) trả ","đã trả ")
                .replaceFirst("(?iuU)^(?:tui |mình |tớ |tôi |toi |t |em )?(?:vừa mới|mới vừa|vừa|mới|đã|vua|moi|da) (?:trả cho|trả lại cho|tra cho|thanh toán nợ|trả nợ cho) ","đã trả ")
                .replaceFirst("(?iuU)^(?:tui |mình |tớ |tôi |toi |t |em )?(?:đang còn|vẫn còn|vẫn|đang|còn|dang con|van con) (?:nợ|no) ","tôi nợ ")
                .replaceFirst("(?iuU)^(?:tui |mình |tớ |tôi |toi |t |em )?(?:trót |lỡ )?(?:ghi nhầm|gõ nhầm|nhầm rồi|sai rồi|à nhầm|nham roi|a nham)[, ]+(?:là |phải là |chỉ )?","à nhầm ")
                .replaceFirst("(?iuU)^(?:tui |mình |tớ |tôi |toi |t |em )?(?:ghi giúp|ghi dùm|ghi hộ|ghi giùm) (?:mình |tôi |tui |t )?(?:khoản )?(chi|thu) ","$1 ")
                .replaceFirst("(?iuU)^(?:hqua|h qua|hom wa|hqa|hôm wa|bữa qua) ","hôm qua ")
                .replaceFirst("(?iuU)^(?:hnay|homnay|bữa nay) ","hôm nay ")
                .replaceFirst("(?iuU)^(?:tui |mình |tớ |tôi |t |em )?(?:xài|tiêu mất|hết mất|mất toi|đã xài|vừa xài|xai) ","chi ")
                .replaceFirst("(?iuU)^(?:tôi |tui |mình |em |t )?(?:vừa |đã |mới )?ứng giùm ","ứng hộ ")
                .replaceFirst("(?iuU)^(?:tôi |tui |mình |em |t )?(?:vừa |đã |mới )?trả dùm ","ứng hộ ")
                .replaceFirst("(?iuU)^(?:lương đã về|lương về rồi|đã nhận lương|vừa lĩnh lương|mới nhận lương|thực lãnh|lãnh lương) ","lương về ")
                .replaceFirst("(?iuU)^(?:cơm trưa|cơm trưa nay) ","ăn trưa ")
                .replaceFirst("(?iuU)^(?:cafe|cà phê|cà fê|cà fe|cf|cfe|càfé) ","cà phê ")
                .replaceFirst("(?iuU)^(?:grab bike|grabbike|xe công nghệ|xe ôm công nghệ) ","grab ")
                .replaceFirst("(?iuU)^(?:đổ xăg|đổ xg|đổ xă ng|đổ xăng xe) ","đổ xăng ")
                .replaceFirst("(?iuU)(\\d(?:k|tr|đ|củ|nghìn|ngàn)) (?:rồi|rùi|r|xong|xong rồi|rồi đó|ròi)$","$1");
        if(value.matches("(?iuU)^(?:tui |mình |tôi |t |em )?(?:trả|tra) .+") && s.matches("(?iuU).* (?:rồi|rùi|r|xong|xong rồi|rồi đó|ròi)$"))
            value=value.replaceFirst("(?iuU)^(?:tui |mình |tôi |t |em )?(?:trả|tra) ","đã trả ");
        return value;
    }
}
