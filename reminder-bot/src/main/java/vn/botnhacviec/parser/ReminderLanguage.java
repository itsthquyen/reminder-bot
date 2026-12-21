package vn.botnhacviec.parser;

import java.time.LocalDate;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/** Normalize scheduling phrases only, leaving task names and capitalization intact. */
final class ReminderLanguage {
    private ReminderLanguage() {}
    private static final String FLAG="(?iuU)";
    private static final String WD="(?:(?:thứ|thu) *(?:[2-7]|hai|ba|tư|tu|năm|nam|sáu|sau|bảy|bay)|t[2-7]|chủ nhật|chu nhat|cn)";
    private static final Pattern RANGE=Pattern.compile(FLAG+"\\b(?:(?:từ|tu) )?("+WD+") *(?:đến|den|tới|toi|–|-) *("+WD+")\\b");
    private static final Map<String,Integer> DAYS=Map.of("hai",2,"ba",3,"tu",4,"nam",5,"sau",6,"bay",7,"chu nhat",8,"cn",8);
    private static final Pattern NEXT_MONTH=Pattern.compile(FLAG+"\\b(?:(?:ngày|ngay|mùng|mung) (\\d{1,2})|(đầu|dau|cuối|cuoi)) (?:tháng|thang) (sau|tới|toi|này|nay)\\b");
    private static final Pattern AMPM=Pattern.compile(FLAG+"\\b(1[0-2]|0?[1-9])(?:[:hg]([0-5]\\d))? *(am|pm)\\b");
    private static final Pattern NUMBER=Pattern.compile(FLAG+"\\b(một|hai|ba|bốn|năm|sáu|bảy|tám|chín|mười|mười một|mười hai|mười lăm|hai mươi|ba mươi) (?=giờ\\b|tiếng\\b|phút\\b|rưỡi\\b)");
    private static final Map<String,Integer> NUMBERS=Map.ofEntries(
            Map.entry("một",1),Map.entry("hai",2),Map.entry("ba",3),Map.entry("bốn",4),Map.entry("năm",5),
            Map.entry("sáu",6),Map.entry("bảy",7),Map.entry("tám",8),Map.entry("chín",9),Map.entry("mười",10),
            Map.entry("mười một",11),Map.entry("mười hai",12),Map.entry("mười lăm",15),Map.entry("hai mươi",20),Map.entry("ba mươi",30));

    private static int day(String s) {
        String key=ChatLanguage.fold(s).replaceFirst("^(?:thu *|t)","");
        return key.length()==1 ? Integer.parseInt(key) : DAYS.get(key);
    }

    static String normalize(String raw, LocalDate today) {
        String s=ChatLanguage.reminder(TextNormalizer.nfc(raw).strip().replaceAll("\\s+"," "))
                .replaceFirst(FLAG+"^(?:hãy |hay |làm ơn |lam on )?(?:tạo |tao |đặt |dat )?(?:lời nhắc|loi nhac|báo thức|bao thuc|lịch nhắc|lich nhac|nhắc lại|nhac lai)(?: (?:cho|giúp|giùm|hộ|giup|gium|ho))? +","nhắc ")
                .replaceFirst(FLAG+"^(?:hãy |hay |làm ơn |lam on |nhớ |nho )?(?:nhắc|nhac)(?: (?:cho|giúp|giùm|hộ|dùm|giup|gium|ho|dum))? (?:tôi|toi|minh|mình|tui|tớ|em|t|mk)(?: (?:giúp|giùm|hộ|dùm|với|giup|gium|dum))? +","nhắc ")
                .replaceFirst(FLAG+"^(?:hãy|làm ơn|lam on) (?=nhắc|nhac)","")
                .replaceFirst(FLAG+"(?:,? (?:nhé|nha|với|giùm mình|giúp tôi|cho mình|được không|được ko))?[?!.]+$","")
                .replaceAll(FLAG+"\\b(?:ngày mốt|ngay mot|bữa mốt|bua mot)\\b","ngày kia")
                .replaceAll(FLAG+"\\b(?:vào|vao) (?:lúc |luc )?(?=\\d{1,2}(?:h|g|:| giờ)|thứ |chủ nhật|ngày |mỗi |buổi )","")
                .replaceAll(FLAG+"\\b(?:lặp lại|lap lai|định kỳ|dinh ky) (?:vào |vao )?(?=(?:mỗi|moi|hằng|hàng|hang|cứ|cu) )","")
                .replaceAll(FLAG+"\\b(?:cứ|cu) (?:mỗi|moi) ","mỗi ")
                .replaceAll(FLAG+"\\b(?:cứ|cu) (?=thứ |thu |t[2-7]|cn\\b|chủ nhật|sáng |tối |chiều |trưa )","mỗi ")
                .replaceAll(FLAG+"\\b(?:mỗi ngày|hàng ngày|hằng ngày|ngày nào cũng|moi ngay|hang ngay) (?:trừ|tru) (?:thứ 7 và chủ nhật|thứ bảy và chủ nhật|cuối tuần|t7 va cn|t7 và cn)\\b","thứ 2,3,4,5,6")
                .replaceAll(FLAG+"\\b(?:mỗi ngày|hàng ngày|hằng ngày|moi ngay|hang ngay) (?:trừ|tru) (?:chủ nhật|chu nhat|cn)\\b","thứ 2,3,4,5,6,7")
                .replaceAll(FLAG+"\\b(?:mỗi|moi|hàng|hằng|hang) (?:cuối tuần|cuoi tuan)\\b","thứ 7 và chủ nhật hàng tuần")
                .replaceAll(FLAG+"\\b(?:đầu mỗi tuần|dau moi tuan|đầu tuần hàng tuần|đầu tuần hằng tuần)\\b","mỗi thứ hai")
                .replaceAll(FLAG+"\\b(?:thứ |thu )?([23])[-,]([45])[-,]([67])\\b","thứ $1,$2,$3")
                .replaceAll(FLAG+"\\b(?:(?:mỗi|các|hằng|hàng|moi|cac|hang) )?(?:ngày làm việc|ngay lam viec|ngày trong tuần|ngay trong tuan|ngày thường|ngay thuong)\\b","thứ 2,3,4,5,6")
                .replaceAll(FLAG+"\\b(?:từ |tu )?(?:thứ |thu )?2 (?:đến|den|tới|toi) 6\\b","thứ 2,3,4,5,6")
                .replaceAll(FLAG+"\\b(?:ngày |ngay )?(?:cuối|cuoi)(?: cùng| cung)? (?:của |cua )?(?:(?:mỗi|moi) tháng|moi thang|(?:tháng|thang) (?:hàng tháng|hằng tháng|hang thang|nào cũng|nao cung))\\b","ngày 31 hàng tháng")
                .replaceAll(FLAG+"\\b(?:đầu|dau) (?:mỗi tháng|moi thang)\\b","ngày 1 hàng tháng")
                .replaceAll(FLAG+"\\b(?:mùng|mồng|mung|mong) (?=\\d{1,2}\\b)","ngày ")
                .replaceAll(FLAG+"\\b(?:tháng nào cũng|thang nao cung) (?:vào |vao )?","hàng tháng ")
                .replaceAll(FLAG+"\\b(?:mỗi|hàng|hằng|hang|moi) (?:tuần|tuan) (?:vào |vao )?(?="+WD+"\\b)","mỗi ")
                .replaceAll(FLAG+"\\b("+WD+") (?:nào cũng|nao cung)\\b","mỗi $1")
                .replaceAll(FLAG+"\\b(sáng|trưa|chiều|tối|đêm|sang|trua|chieu|toi|dem) (?:nào cũng|nao cung)\\b","mỗi $1")
                .replaceAll(FLAG+"\\b(?:mỗi|moi) (sáng|trưa|chiều|tối|đêm) ("+WD+")\\b","mỗi $2 $1")
                .replaceAll(FLAG+"\\b(?:cách ngày|cach ngay|hai ngày một lần)\\b","mỗi 2 ngày")
                .replaceAll(FLAG+"\\b(?:cứ |cu |mỗi |moi )?(\\d+) *(phút|phut|tiếng|tieng|giờ|gio|ngày|ngay|tuần|tuan) (?:một|mot|1) (?:lần|lan)\\b","mỗi $1 $2")
                .replaceAll(FLAG+"\\b(?:mỗi|cứ|moi|cu) (?:nửa tiếng|nửa giờ|nua tieng|nua gio)\\b","mỗi 30 phút")
                .replaceAll(FLAG+"\\b(?:sau |trong )(?:nửa tiếng|nửa giờ|nua tieng|nua gio)(?: nữa| nua)?\\b","30 phút nữa")
                .replaceAll(FLAG+"\\b(?:nửa tiếng|nửa giờ|nua tieng|nua gio) (?:nữa|nua)\\b","30 phút nữa")
                .replaceAll(FLAG+"\\b(?:đúng|dung) (?=\\d{1,2}(?:h|g|:| giờ))","")
                .replaceAll(FLAG+"\\b(?:lúc |luc )?(\\d{1,2})r (?=sáng|trưa|chiều|tối|sang|trua|chieu|toi)","$1h30 ")
                .replaceAll(FLAG+"\\b(?:cứ|cu|mỗi|moi) (?:giờ|tiếng|gio|tieng) (?:một lần|1 lần|mot lan)\\b","mỗi 1 giờ")
                .replaceAll(FLAG+"\\b(?:sau|trong) (\\d+) *(?:ph|phút|phut|p|mins?)\\b","sau $1 phút")
                .replaceAll(FLAG+"\\b(\\d+) *(?:phút|phut|ph|p) sau\\b","$1 phút nữa")
                .replaceAll(FLAG+"\\b(\\d+) *(?:tiếng|tieng|giờ|gio|h) sau\\b","$1 tiếng nữa")
                .replaceAll(FLAG+"\\b(?:nhắc|nhac|báo|bao) (?:mình |tôi |toi |minh )?trước (?=\\d)","nhắc trước ")
                .replaceAll(FLAG+"\\b(?:báo|bao) truoc (?=\\d)","nhắc trước ");
        s=NUMBER.matcher(s).replaceAll(m->NUMBERS.get(TextNormalizer.lower(m.group(1)))+" ");
        s=s.replaceAll(FLAG+"\\b(\\d{1,2}) (?:rưỡi|ruoi)\\b","$1 giờ rưỡi")
                .replaceAll(FLAG+"\\b(\\d{1,2}) giờ (?:mười lăm|15) (?:phút )?(?=sáng|trưa|chiều|tối)","$1h15 ");
        s=AMPM.matcher(s).replaceAll(m->{
            int h=Integer.parseInt(m.group(1))%12+(m.group(3).equalsIgnoreCase("pm")?12:0);
            return h+"h"+(m.group(2)==null?"":m.group(2))+(h>=1 && h<=5?" sáng":"");
        });
        s=RANGE.matcher(s).replaceAll(m->{
            int a=day(m.group(1)), b=day(m.group(2));
            return IntStream.rangeClosed(0,Math.floorMod(b-a,7)).map(i->(a-2+i)%7+2)
                    .mapToObj(i->i==8?"chủ nhật":"thứ "+i).collect(Collectors.joining(", "));
        });
        return NEXT_MONTH.matcher(s).replaceAll(m->{
            var month=java.time.YearMonth.from(today).plusMonths(ChatLanguage.fold(m.group(3)).equals("nay")?0:1);
            int d=m.group(1)!=null?Integer.parseInt(m.group(1)):ChatLanguage.fold(m.group(2)).equals("dau")?1:month.lengthOfMonth();
            return d+"/"+month.getMonthValue()+"/"+month.getYear();
        });
    }
}
