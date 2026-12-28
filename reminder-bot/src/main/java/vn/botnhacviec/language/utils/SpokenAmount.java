package vn.botnhacviec.language.utils;

import vn.botnhacviec.language.constants.SpokenAmountMessages;
import vn.botnhacviec.language.constants.SpokenAmountPatterns;

import java.util.List;

/** Only complete amounts with explicit units at the end of a transaction. */
public final class SpokenAmount {
    private SpokenAmount() {}
    private static final List<String> DIGITS=List.of(SpokenAmountMessages.KHONG,SpokenAmountMessages.MOT,SpokenAmountMessages.HAI,
            SpokenAmountMessages.BA,SpokenAmountMessages.BON,SpokenAmountMessages.NAM,SpokenAmountMessages.SAU,SpokenAmountMessages.BAY,
            SpokenAmountMessages.TAM,SpokenAmountMessages.CHIN);

    public static String expand(String text) {
        var m=SpokenAmountPatterns.END.matcher(text);
        if(!m.find()) return text;
        String lead=text.substring(0,m.start(1));
        if(!SpokenAmountPatterns.INTENT.matcher(ChatLanguage.fold(lead)).find() || SpokenAmountPatterns.HAS_DIGIT_OR_HASH.matcher(lead).matches()) return text;
        String words=TextNormalizer.lower(m.group(1)).replace(SpokenAmountMessages.CU,SpokenAmountMessages.TRIEU)
                .replace(SpokenAmountMessages.NGAN,SpokenAmountMessages.NGHIN);
        boolean half=words.endsWith(SpokenAmountMessages.RUOI);
        if(half) words=words.substring(0,words.length()-SpokenAmountMessages.RUOI.length()).strip();
        long result=0;
        int million=words.indexOf(SpokenAmountMessages.TRIEU_2);
        if(million>=0) {
            int high=number(words.substring(0,million));
            if(high<=0) return text;
            result=high*1000000L;
            words=words.substring(million+SpokenAmountMessages.TRIEU_2.length()).strip();
            if(words.isEmpty() && half) result+=500000;
        }
        if(!words.isEmpty()) {
            if(words.endsWith(SpokenAmountMessages.NGHIN_2)) {
                int low=number(words.substring(0,words.length()-SpokenAmountMessages.NGHIN_2.length()));
                if(low<=0) return text;
                result+=low*1000L+(half?500:0);
            } else if(result==0 && half && words.endsWith(SpokenAmountMessages.TRAM)) {
                int n=number(words);
                if(n<=0) return text;
                result=n*1000L+50000;
            } else return text;
        }
        return result==0?text:lead+result+SpokenAmountMessages.DONG;
    }

    private static int number(String words) {
        String[] a=words.split(" ");
        int i=0,n=0;
        if(a.length>=2 && a[1].equals(SpokenAmountMessages.TRAM_2)) {
            int first=DIGITS.indexOf(a[0]);
            if(first<1) return -1;
            n=first*100;
            i=2;
            if(i==a.length) return n;
            if(a[i].equals(SpokenAmountMessages.LINH) || a[i].equals(SpokenAmountMessages.LE)) {
                if(a.length!=4) return -1;
                int digit=DIGITS.indexOf(a[3]);
                return digit>0?n+digit:-1;
            }
        }
        if(a[i].equals(SpokenAmountMessages.MUOI)) {n+=10;i++;}
        else if(i+1<a.length && a[i+1].equals(SpokenAmountMessages.MUOI_2)) {
            int tens=DIGITS.indexOf(a[i]);
            if(tens<2) return -1;
            n+=tens*10;
            i+=2;
        } else if(n>0) return -1;
        if(i==a.length) return n;
        if(i+1!=a.length) return -1;
        int unit=switch(a[i]) {
            case SpokenAmountMessages.MOT_CUOI -> n%100>=20?1:-1;
            case SpokenAmountMessages.TU_CUOI -> n%100>=20?4:-1;
            case SpokenAmountMessages.LAM_CUOI -> n%100>=10?5:-1;
            default -> DIGITS.indexOf(a[i]);
        };
        return unit>0?n+unit:-1;
    }
}
