package vn.botnhacviec.language.utils;

import java.util.List;
import java.util.regex.Pattern;

/** Only complete amounts with explicit units at the end of a transaction. */
public final class SpokenAmount {
    private SpokenAmount() {}
    private static final List<String> DIGITS=List.of("không","một","hai","ba","bốn","năm","sáu","bảy","tám","chín");
    private static final Pattern END=Pattern.compile("(?iuU)(?:^| )((?:(?:một|hai|ba|bốn|tư|năm|lăm|sáu|bảy|tám|chín|mốt|mười|mươi|trăm|linh|lẻ|triệu|củ|ngàn|nghìn|rưỡi) ){1,14}(?:ngàn|nghìn|triệu|củ|rưỡi))(?: đồng)?$");
    private static final Pattern INTENT=Pattern.compile("\\b(?:an|uong|mua|chi|thu|tra|vay|muon|thieu|no|luong|thuong|nhan|taxi|ca phe|cf|do xang|grab|tieu|xai|phi|com|bun|pho|banh|doi|sua|nham|het|gia)\\b");

    public static String expand(String text) {
        var m=END.matcher(text);
        if(!m.find()) return text;
        String lead=text.substring(0,m.start(1));
        if(!INTENT.matcher(ChatLanguage.fold(lead)).find() || lead.matches(".*[\\d#].*")) return text;
        String words=TextNormalizer.lower(m.group(1)).replace("củ","triệu").replace("ngàn","nghìn");
        boolean half=words.endsWith(" rưỡi");
        if(half) words=words.substring(0,words.length()-" rưỡi".length()).strip();
        long result=0;
        int million=words.indexOf(" triệu");
        if(million>=0) {
            int high=number(words.substring(0,million));
            if(high<=0) return text;
            result=high*1000000L;
            words=words.substring(million+" triệu".length()).strip();
            if(words.isEmpty() && half) result+=500000;
        }
        if(!words.isEmpty()) {
            if(words.endsWith(" nghìn")) {
                int low=number(words.substring(0,words.length()-" nghìn".length()));
                if(low<=0) return text;
                result+=low*1000L+(half?500:0);
            } else if(result==0 && half && words.endsWith(" trăm")) {
                int n=number(words);
                if(n<=0) return text;
                result=n*1000L+50000;
            } else return text;
        }
        return result==0?text:lead+result+"đ";
    }

    private static int number(String words) {
        String[] a=words.split(" ");
        int i=0,n=0;
        if(a.length>=2 && a[1].equals("trăm")) {
            int first=DIGITS.indexOf(a[0]);
            if(first<1) return -1;
            n=first*100;
            i=2;
            if(i==a.length) return n;
            if(a[i].equals("linh") || a[i].equals("lẻ")) {
                if(a.length!=4) return -1;
                int digit=DIGITS.indexOf(a[3]);
                return digit>0?n+digit:-1;
            }
        }
        if(a[i].equals("mười")) {n+=10;i++;}
        else if(i+1<a.length && a[i+1].equals("mươi")) {
            int tens=DIGITS.indexOf(a[i]);
            if(tens<2) return -1;
            n+=tens*10;
            i+=2;
        } else if(n>0) return -1;
        if(i==a.length) return n;
        if(i+1!=a.length) return -1;
        int unit=switch(a[i]) {
            case "mốt" -> n%100>=20?1:-1;
            case "tư" -> n%100>=20?4:-1;
            case "lăm" -> n%100>=10?5:-1;
            default -> DIGITS.indexOf(a[i]);
        };
        return unit>0?n+unit:-1;
    }
}
