package vn.botnhacviec.planner.constants;

import java.util.*;
import java.util.regex.*;
import static vn.botnhacviec.language.utils.ChatLanguage.fold;

public final class Commands {
    private Commands() {}
    public static final List<String> EXAMPLES = List.of(
            "hẹn|mai 09:00|45|họp",
            "kiểm tra|mai 09:15|30",
            "giờ trống|mai|90",
            "đệm|1|20",
            "dời|1|mai 14:00",
            "dời loạt|mai|+2|đón con",
            "riêng|1|14:00",
            "chu kỳ|mai|08:00-16:00,20:00-06:00,-|2",
            "đi nghỉ|mai|+5|tưới cây",
            "quá hạn",
            "việc|báo giá|15|1|+3|bán hàng",
            "rảnh|15",
            "chia buổi|đồ án|180|6|+7",
            "sau|gửi|duyệt",
            "mẫu|lưu|khai giảng",
            "đếm ngược|giao hàng|+7|đóng gói:1,nhập hàng:3",
            "chờ|duyệt|Lan|+3",
            "tập trung|báo giá|25",
            "vượt giờ|2",
            "tải việc|+7",
            "đặt cọc|shop|500k",
            "hoàn đơn|1|80k",
            "tách đơn|siêu thị|500k|đồ ăn:350k,đồ nhà:150k",
            "đối chiếu|hôm nay",
            "kiểm ví|820k|kiểm kê",
            "ứng hộ|văn phòng|600k",
            "quyết toán|Đà Nẵng",
            "dòng tiền|+10",
            "nếu mua|2tr|+10",
            "khóa sổ|2026-09",
            "kho|gạo|3|5kg",
            "mức mua|gạo|2kg",
            "món|cơm|4|gạo:400g,thịt:300g",
            "thực đơn|cơm:6",
            "so giá|gạo|750g:90k,1kg:115k|chợ",
            "chỉ số|điện|1520|1410",
            "thùng|B3|phòng mới|sách,bút",
            "hành lý|biển|4|áo*,kính",
            "thú cưng|Mít|sáng",
            "đón trẻ|bé A|mai|nhận",
            "mở ca|trực|mai 08:00|120|3",
            "đổi ca|trực|chiều|2",
            "xếp hàng|trực",
            "chốt|B|đủ phiếu",
            "sau họp|B|lập báo cáo:2:mai",
            "chi quỹ|thiết bị|1500k",
            "chia sẻ|chợ|2|+3|gạo và rau",
            "tiến độ",
            "lịch sử|trực",
            "thiết bị|thêm|máy cũ");
    public static final Pattern APPOINTMENT=Pattern.compile("^(?:hen |nhac minh )?(mai|hom nay) (\\d{1,2})[h:](\\d{2})? (.+?) (?:khoang |trong )?(mot|\\d+) (tieng|gio|phut)[.!]?$");
    public static final Pattern FREE=Pattern.compile("^(mai|hom nay) ranh luc nao.*? (\\d+) phut\\??$");
    public static final Pattern SPARE=Pattern.compile("^(?:gio )?co (\\d+) phut thi lam gi\\??$");
    public static final Pattern TIME=Pattern.compile("^(\\d{1,2})[h:](\\d{2})?$");
    public static final Pattern COST=Pattern.compile("^(\\d+(?:[.,]\\d{1,3})?)(k|tr|d)?$");
    public static final Pattern UNIT=Pattern.compile("^(\\d+(?:[.,]\\d{1,3})?)\\s*(kg|g|l|ml|cai|hop|qua|tui|chai)$");
    public static final Pattern INDEX=Pattern.compile("\\d{1,3}");
    public static final String SPLIT="\\s*\\|\\s*";
    public static int number(String name) {
        if (INDEX.matcher(name).matches()) return Integer.parseInt(name);
        for(int i=0;i<EXAMPLES.size();i++) {
            String example=EXAMPLES.get(i);
            if(fold(example.split(SPLIT)[0]).equals(fold(name))) return i+68;
        }
        return -1;
    }
    private static final Pattern CHANGE=Pattern.compile("^(?:(?:doi|doi sang|chuyen sang|sua thanh) )?(sang|chieu|toi|\\d{1,2}[h:]\\d{0,2})(?: di)?(?:,? (?:nho )?chua (\\d+) phut(?: truoc do)?(?: de chuan bi)?)?[.!]?$");
    private static final Pattern DURATION=Pattern.compile("^(?:doi thanh|sua thanh|chi) (\\d+) phut(?: thoi)?[.!]?$");
    private static final Pattern BUFFER=Pattern.compile("^(?:nho )?chua (\\d+) phut (?:di duong|chuan bi)[.!]?$");
    private static final Pattern PURCHASE=Pattern.compile("^neu (?:minh )?mua .+? (\\d+(?:[.,]\\d+)?)\\s*(trieu|tr|k)(?: thi sao)?\\??$");
    private static final Pattern STOCK=Pattern.compile("^nha con (\\d+) (?:tui|hop|chai) (.+?),? moi (?:tui|hop|chai) (\\d+\\s*(?:kg|g|l|ml))[.!]?$");
    private static final Pattern MINIMUM=Pattern.compile("^(?:nha )?con duoi (\\d+\\s*(?:kg|g|l|ml)) (.+?) thi them vao danh sach di cho(?: nhe)?[.!]?$");
    private static final Pattern METER=Pattern.compile("^(dien|nuoc) thang nay (\\d+),? thang truoc (\\d+)[.!]?$");
    private static final Pattern SESSIONS=Pattern.compile("^chia (\\d+) gio (.+?) thanh (\\d+) buoi (?:trong )?7 ngay(?: toi)?[.!]?$");
    private static final Pattern UNLINK=Pattern.compile("^ngat lich tren (.+?)[.!]?$");
    private static final Pattern LOCK_MONTH=Pattern.compile("^khoa so thang (\\d{1,2})/(\\d{4})[.!]?$");
    private static final Pattern HOME_PRICE=Pattern.compile("^(?:goi )?(\\d+(?:kg|g|ml|l)) gia (\\d+k) hay (\\d+(?:kg|g|ml|l)) gia (\\d+k) re hon\\??$");

    public static String follow(String previous,String said) {
        String[] parts=previous.split(SPLIT);
        if(number(parts[0])!=68 || parts.length<4) return null;
        var duration=DURATION.matcher(said);
        var buffer=BUFFER.matcher(said);
        var change=CHANGE.matcher(said);
        if(duration.matches()) parts[2]=duration.group(1);
        else if(buffer.matches()) {
            parts=Arrays.copyOf(parts,5);
            parts[4]=buffer.group(1);
        } else if(change.matches()) {
            var time=switch(change.group(1)) {
                case "sang" -> "09:00";
                case "chieu" -> "14:00";
                case "toi" -> "19:00";
                default -> change.group(1);
            };
            parts[1]=parts[1].substring(0,parts[1].lastIndexOf(' ')+1)+time;
            if(change.group(2)!=null) {
                parts=Arrays.copyOf(parts,5);
                parts[4]=change.group(2);
            }
        } else return null;
        return String.join("|",parts);
    }

    public static String natural(String text) {
        String normalized=fold(text);
        if(text.contains("|") || text.contains("\n")) return null;
        if(CHANGE.matcher(normalized).matches() || DURATION.matcher(normalized).matches()
                || BUFFER.matcher(normalized).matches() || normalized.equals("thoi")) return "~"+normalized;
        if(normalized.equals("con viec gi ton?") || normalized.equals("con viec gi ton")) return "77";
        var m=PURCHASE.matcher(normalized);
        if(m.matches()) return "96|"+m.group(1)+(m.group(2).equals("k")?"k":"tr")+"|+7";
        m=STOCK.matcher(normalized);
        if(m.matches()) return "98|"+m.group(2)+"|"+m.group(1)+"|"+m.group(3).replace(" ","");
        m=MINIMUM.matcher(normalized);
        if(m.matches()) return "99|"+m.group(2)+"|"+m.group(1).replace(" ","");
        m=METER.matcher(normalized);
        if(m.matches()) return "103|"+m.group(1)+"|"+m.group(2)+"|"+m.group(3);
        m=SESSIONS.matcher(normalized);
        if(m.matches()) return "80|"+m.group(2)+"|"+Math.multiplyExact(Integer.parseInt(m.group(1)),60)+"|"+m.group(3)+"|+7";
        m=UNLINK.matcher(normalized);
        if(m.matches()) return "117|ngat|"+m.group(1);
        m=LOCK_MONTH.matcher(normalized);
        if(m.matches()) return "97|"+m.group(2)+"-"+"%02d".formatted(Integer.parseInt(m.group(1)));
        m=HOME_PRICE.matcher(normalized);
        if(m.matches()) return "102|goi|"+m.group(1)+":"+m.group(2)+","+m.group(3)+":"+m.group(4);
        m=APPOINTMENT.matcher(normalized);
        if(m.matches() && !normalized.contains("?") && !normalized.contains(" neu ")) {
            long count="mot".equals(m.group(5))?1:Integer.parseInt(m.group(5));
            return "68|"+m.group(1)+" "+m.group(2)+":"+Objects.requireNonNullElse(m.group(3),"00")
                    +"|"+count*("phut".equals(m.group(6))?1:60)+"|"+text.substring(m.start(4),m.end(4));
        }
        m=FREE.matcher(normalized);
        if(m.matches()) return "70|"+m.group(1)+"|"+m.group(2);
        m=SPARE.matcher(normalized);
        if(m.matches()) return "79|"+m.group(1);
        return null;
    }
}
