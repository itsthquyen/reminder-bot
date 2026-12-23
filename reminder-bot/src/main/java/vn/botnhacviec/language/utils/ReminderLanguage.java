package vn.botnhacviec.language.utils;

import vn.botnhacviec.language.constants.ReminderLanguageMessages;
import vn.botnhacviec.language.constants.ReminderLanguagePatterns;

import java.time.LocalDate;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/** Normalize scheduling phrases only, leaving task names and capitalization intact. */
public final class ReminderLanguage {
    private ReminderLanguage() {}
    private static final Map<String,Integer> DAYS=Map.of("hai",2,"ba",3,"tu",4,"nam",5,"sau",6,"bay",7,"chu nhat",8,"cn",8);
    private static final Map<String,Integer> NUMBERS=Map.ofEntries(
            Map.entry(ReminderLanguageMessages.MOT,1),Map.entry("hai",2),Map.entry("ba",3),Map.entry(ReminderLanguageMessages.BON,4),Map.entry(ReminderLanguageMessages.NAM,5),
            Map.entry(ReminderLanguageMessages.SAU,6),Map.entry(ReminderLanguageMessages.BAY,7),Map.entry(ReminderLanguageMessages.TAM,8),Map.entry(ReminderLanguageMessages.CHIN,9),Map.entry(ReminderLanguageMessages.MUOI,10),
            Map.entry(ReminderLanguageMessages.MUOI_MOT,11),Map.entry(ReminderLanguageMessages.MUOI_HAI,12),Map.entry(ReminderLanguageMessages.MUOI_LAM,15),Map.entry(ReminderLanguageMessages.HAI_MUOI,20),Map.entry(ReminderLanguageMessages.BA_MUOI,30));

    private static int day(String s) {
        String key=ReminderLanguagePatterns.THU.matcher(ChatLanguage.fold(s)).replaceFirst("");
        return key.length()==1 ? Integer.parseInt(key) : DAYS.get(key);
    }

    public static String normalize(String raw, LocalDate today) {
        String s=ReminderLanguagePatterns.BAO_TRUOC.matcher(ReminderLanguagePatterns.NHAC_BAO_MINH_TOI.matcher(ReminderLanguagePatterns.TIENG_GIO_SAU.matcher(ReminderLanguagePatterns.PHUT_PH_SAU.matcher(ReminderLanguagePatterns.SAU_TRONG_PH_PHUT.matcher(ReminderLanguagePatterns.CU_MOI_GIO_TIENG.matcher(ReminderLanguagePatterns.LUC_SANG_TRUA_CHIEU.matcher(ReminderLanguagePatterns.DUNG_GIO.matcher(ReminderLanguagePatterns.NUA_TIENG_GIO.matcher(ReminderLanguagePatterns.SAU_TRONG_NUA_TIENG.matcher(ReminderLanguagePatterns.MOI_CU_NUA_TIENG.matcher(ReminderLanguagePatterns.CU_MOI_PHUT_TIENG.matcher(ReminderLanguagePatterns.CACH_NGAY_HAI_MOT.matcher(ReminderLanguagePatterns.MOI_SANG_TRUA_CHIEU.matcher(ReminderLanguagePatterns.SANG_TRUA_CHIEU_TOI.matcher(ReminderLanguagePatterns.NAO_CUNG.matcher(ReminderLanguagePatterns.MOI_HANG_TUAN_VAO.matcher(ReminderLanguagePatterns.THANG_NAO_CUNG_VAO.matcher(ReminderLanguagePatterns.MUNG_MONG.matcher(ReminderLanguagePatterns.DAU_MOI_THANG.matcher(ReminderLanguagePatterns.NGAY_CUOI_CUNG_CUA.matcher(ReminderLanguagePatterns.TU_THU_2_DEN.matcher(ReminderLanguagePatterns.MOI_CAC_HANG_NGAY.matcher(ReminderLanguagePatterns.THU_2.matcher(ReminderLanguagePatterns.DAU_MOI_TUAN_HANG.matcher(ReminderLanguagePatterns.MOI_HANG_CUOI_TUAN.matcher(ReminderLanguagePatterns.MOI_NGAY_HANG_TRU.matcher(ReminderLanguagePatterns.MOI_NGAY_HANG_NAO.matcher(ReminderLanguagePatterns.CU_THU_CN_CHU.matcher(ReminderLanguagePatterns.CU_MOI.matcher(ReminderLanguagePatterns.LAP_LAI_DINH_KY.matcher(ReminderLanguagePatterns.VAO_LUC_GIO_THU.matcher(ReminderLanguagePatterns.NGAY_MOT_BUA.matcher(ReminderLanguagePatterns.NHE_NHA_VOI_GIUM.matcher(ReminderLanguagePatterns.HAY_LAM_ON_NHAC.matcher(ReminderLanguagePatterns.HAY_LAM_ON_NHO.matcher(ReminderLanguagePatterns.HAY_LAM_ON_TAO.matcher(ChatLanguage.reminder(TimeWords.normalize(raw,today))).replaceFirst(ReminderLanguageMessages.NHAC)).replaceFirst(ReminderLanguageMessages.NHAC)).replaceFirst("")).replaceFirst("")).replaceAll(ReminderLanguageMessages.NGAY_KIA)).replaceAll("")).replaceAll("")).replaceAll(ReminderLanguageMessages.MOI)).replaceAll(ReminderLanguageMessages.MOI)).replaceAll(ReminderLanguageMessages.THU_2_3_4_5)).replaceAll(ReminderLanguageMessages.THU_2_3_4_5_2)).replaceAll(ReminderLanguageMessages.THU_7_VA_CHU_NHAT)).replaceAll(ReminderLanguageMessages.MOI_THU_HAI)).replaceAll(ReminderLanguageMessages.THU_1_2_3)).replaceAll(ReminderLanguageMessages.THU_2_3_4_5)).replaceAll(ReminderLanguageMessages.THU_2_3_4_5)).replaceAll(ReminderLanguageMessages.NGAY_31_HANG_THANG)).replaceAll(ReminderLanguageMessages.NGAY_1_HANG_THANG)).replaceAll(ReminderLanguageMessages.NGAY)).replaceAll(ReminderLanguageMessages.HANG_THANG)).replaceAll(ReminderLanguageMessages.MOI)).replaceAll(ReminderLanguageMessages.MOI_1)).replaceAll(ReminderLanguageMessages.MOI_1)).replaceAll(ReminderLanguageMessages.MOI_2_1)).replaceAll(ReminderLanguageMessages.MOI_2_NGAY)).replaceAll(ReminderLanguageMessages.MOI_1_2)).replaceAll(ReminderLanguageMessages.MOI_30_PHUT)).replaceAll(ReminderLanguageMessages.NORMALIZE_TEXT_30_PHUT_NUA)).replaceAll(ReminderLanguageMessages.NORMALIZE_TEXT_30_PHUT_NUA)).replaceAll("")).replaceAll("$1h30 ")).replaceAll(ReminderLanguageMessages.MOI_1_GIO)).replaceAll(ReminderLanguageMessages.SAU_1_PHUT)).replaceAll(ReminderLanguageMessages.NORMALIZE_TEXT_1_PHUT_NUA)).replaceAll(ReminderLanguageMessages.NORMALIZE_TEXT_1_TIENG_NUA)).replaceAll(ReminderLanguageMessages.NHAC_TRUOC)).replaceAll(ReminderLanguageMessages.NHAC_TRUOC);
        s=ReminderLanguagePatterns.NUMBER.matcher(s).replaceAll(m->NUMBERS.get(TextNormalizer.lower(m.group(1)))+" ");
        s=ReminderLanguagePatterns.GIO_MUOI_LAM_15.matcher(ReminderLanguagePatterns.RUOI.matcher(s).replaceAll(ReminderLanguageMessages.NORMALIZE_TEXT_1_GIO_RUOI)).replaceAll("$1h15 ");
        s=ReminderLanguagePatterns.AMPM.matcher(s).replaceAll(m->{
            int h=Integer.parseInt(m.group(1))%12+(m.group(3).equalsIgnoreCase("pm")?12:0);
            return h+"h"+(m.group(2)==null?"":m.group(2))+(h>=1 && h<=5?ReminderLanguageMessages.SANG:"");
        });
        s=ReminderLanguagePatterns.RANGE.matcher(s).replaceAll(m->{
            int a=day(m.group(1)), b=day(m.group(2));
            return IntStream.rangeClosed(0,Math.floorMod(b-a,7)).map(i->(a-2+i)%7+2)
                    .mapToObj(i->i==8?ReminderLanguageMessages.CHU_NHAT:ReminderLanguageMessages.THU.formatted(i)).collect(Collectors.joining(", "));
        });
        return ReminderLanguagePatterns.NEXT_MONTH.matcher(s).replaceAll(m->{
            var month=java.time.YearMonth.from(today).plusMonths(ChatLanguage.fold(m.group(3)).equals("nay")?0:1);
            int d=m.group(1)!=null?Integer.parseInt(m.group(1)):ChatLanguage.fold(m.group(2)).equals("dau")?1:month.lengthOfMonth();
            return d+"/"+month.getMonthValue()+"/"+month.getYear();
        });
    }
}
