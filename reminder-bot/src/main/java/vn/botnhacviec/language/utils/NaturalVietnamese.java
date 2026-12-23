package vn.botnhacviec.language.utils;

import vn.botnhacviec.language.constants.NaturalVietnameseMessages;
import vn.botnhacviec.language.constants.NaturalVietnamesePatterns;

/** Expand conversational shorthand only in commands, never inside a stored note or a learned phrase. */
public final class NaturalVietnamese {
    private NaturalVietnamese() {}

    public static boolean hypothetical(String raw) {
        String text=ChatLanguage.maskProducts(raw);
        String f=ChatLanguage.fold(text);
        return NaturalVietnamesePatterns.MONEY.matcher(text).find() && (NaturalVietnamesePatterns.NEG.matcher(text).find() || DialogueVietnamese.uncertain(f) ||
                NaturalVietnamesePatterns.KH_CHANG_CHUA_DUNG.matcher(f).matches()
                || !NaturalVietnamesePatterns.HA.matcher(text).matches() && NaturalVietnamesePatterns.DUNG_KHONG_KO_PHAI.matcher(f).matches());
    }

    public static String expand(String raw) {
        if(raw.startsWith("/") || raw.contains("\n") || ChatLanguage.sensitive(raw)) return raw;
        String text=NaturalVietnamesePatterns.FILLER.matcher(TextNormalizer.nfc(raw)).replaceFirst("").strip();
        text=NaturalVietnamesePatterns.DAT_TAO_BAO_THUC.matcher(text).replaceFirst(NaturalVietnameseMessages.NHAC);
        String f=ChatLanguage.fold(text);
        if(NaturalVietnamesePatterns.GHI_LUU_CHU_NHO.matcher(f).matches()) return text;
        boolean q=text.endsWith("?");
        String s=NaturalVietnamesePatterns.TAIL.matcher(NaturalVietnamesePatterns.EXPAND_PATTERN.matcher(text).replaceFirst("")).replaceFirst("").strip();
        String key=ChatLanguage.fold(s);
        if (!q && !hypothetical(s)) {
            var reminder = NaturalVietnamesePatterns.MAI_NGAY_HNAY_HOM.matcher(key);
            if (reminder.matches()) {
                String day = reminder.group(1);
                if (NaturalVietnamesePatterns.EXPAND_PATTERN_2.matcher(day).matches()) day = NaturalVietnameseMessages.THU.formatted(day.substring(1));
                return NaturalVietnameseMessages.NHAC_2.formatted((day.equals("hnay") ? NaturalVietnameseMessages.HOM_NAY : day), reminder.group(2), s.substring(reminder.start(3)));
            }
            var yesterday = NaturalVietnamesePatterns.HOM_QUA_HQUA_HQA.matcher(key);
            if (yesterday.matches() && !NaturalVietnamesePatterns.THU_NO_TRA_VAY.matcher(key).matches())
                return NaturalVietnameseMessages.CHI_HOM_QUA.formatted(s.substring(yesterday.start(1)));
            var pair = NaturalVietnamesePatterns.VUA_MOI_AN_SANG.matcher(key);
            if (pair.matches()) {
                // Cùng đơn vị k với món đầu. Luôn qua bản xem trước nhiều dòng, không tự ghi.
                if (pair.group(4).isEmpty() && pair.group(3).length() > 3) return text;
                return NaturalVietnameseMessages.CHI_CA_PHE.formatted(s.substring(pair.start(1),pair.end(1)), pair.group(2), pair.group(3));
            }
        }
        if(!q && !key.startsWith("huy ") && !NaturalVietnamesePatterns.NHAC_HEN_GIO_GHI.matcher(key).matches() && !key.contains("#")) {
            String priced=SpokenAmount.expand(s);
            if(!priced.equals(s)) {
                s=priced;
                key=ChatLanguage.fold(s);
                text=s;
            }
        }
        String turn=DialogueVietnamese.expand(s,key,q);
        if(turn!=null) return turn;
        if(NaturalVietnamesePatterns.OKE_OKIE_OKI_OKELA.matcher(key).matches())
            return q?raw:NaturalVietnameseMessages.DONG;
        if(NaturalVietnamesePatterns.THOI_BO_KHOI_DI.matcher(key).matches()) return NaturalVietnameseMessages.HUY;
        if(NaturalVietnamesePatterns.THE_VAY_CON_HO.matcher(key).matches()) return NaturalVietnameseMessages.CON_HOM_QUA;
        if(NaturalVietnamesePatterns.THE_VAY_CON_HNAY.matcher(key).matches()) return NaturalVietnameseMessages.CON_HOM_NAY;
        if(NaturalVietnamesePatterns.THE_VAY_CON_THANG.matcher(key).matches()) return NaturalVietnameseMessages.CON_THANG_TRUOC;
        if(NaturalVietnamesePatterns.THE_VAY_CON_TUAN.matcher(key).matches()) return NaturalVietnameseMessages.CON_TUAN_TRUOC;
        if(NaturalVietnamesePatterns.THE_VAY_CON_BAO.matcher(key).matches()) return NaturalVietnameseMessages.CON_BAO_NHIEU;
        if(NaturalVietnamesePatterns.MINH_TUI_TOI_EM.matcher(key).matches()) return NaturalVietnameseMessages.TOI_NO_AI;
        if(NaturalVietnamesePatterns.CON_NHUNG_AI_DANG.matcher(key).matches()) return NaturalVietnameseMessages.AI_NO_TOI;
        if(NaturalVietnamesePatterns.XEM_KIEM_TRA_CAC.matcher(key).matches()) return NaturalVietnameseMessages.DANH_SACH_VI;
        if(NaturalVietnamesePatterns.HOAN_TAC_BO_HUY.matcher(key).matches()) return q?raw:NaturalVietnameseMessages.HOAN_TAC_UNG_HO;
        if(NaturalVietnamesePatterns.NHAC_HEN_GIO_DAT.matcher(key).matches()) {
            if(NaturalVietnamesePatterns.NEG.matcher(s).find() && NaturalVietnamesePatterns.DUNG_KHONG_HOK_KHUM.matcher(key).matches()) return NaturalVietnameseMessages.KHONG_NHAC;
            return NaturalVietnamesePatterns.PHUT_PH_SAU.matcher(NaturalVietnamesePatterns.NUA_TIENG_SAU.matcher(NaturalVietnamesePatterns.BUA_MOT_NGAY.matcher(NaturalVietnamesePatterns.NHAC_GIUM_DUM_GIUP.matcher(NaturalVietnamesePatterns.NHO_NHAC.matcher(NaturalVietnamesePatterns.NHO_NHAC_MINH_TUI.matcher(s).replaceFirst(NaturalVietnameseMessages.NHAC_TOI)).replaceFirst(NaturalVietnameseMessages.NHAC)).replaceFirst(NaturalVietnameseMessages.NHAC_TOI)).replaceAll(NaturalVietnameseMessages.NGAY_KIA)).replaceAll(NaturalVietnameseMessages.EXPAND_TEXT_30_PHUT_NUA)).replaceAll(NaturalVietnameseMessages.EXPAND_TEXT_1_PHUT_NUA)+(q?"?":"");
        }
        if(NaturalVietnamesePatterns.BAO_NHIEU_NHIU_BN.matcher(key).matches() && !NaturalVietnamesePatterns.MONEY.matcher(s).find()) {
            String when=NaturalVietnamesePatterns.HQUA_QUA_HOM_WA.matcher(key).matches()?NaturalVietnameseMessages.HOM_QUA:
                    NaturalVietnamesePatterns.THANG_ROI_TRC_TRUOC.matcher(key).matches()?NaturalVietnameseMessages.THANG_TRUOC:
                    key.contains("thang nay")?NaturalVietnameseMessages.THANG_NAY:key.contains("tuan nay")?NaturalVietnameseMessages.TUAN_NAY:
                    NaturalVietnamesePatterns.HNAY_HOMNAY_NAY_BUA.matcher(key).matches()?NaturalVietnameseMessages.HOM_NAY:"";
            if(!when.isEmpty() && !NaturalVietnamesePatterns.CHUYEN_VI_NGAN_SACH.matcher(key).matches() && !key.contains("/")) {
                if(NaturalVietnamesePatterns.AN_UONG_TIEN_COM.matcher(key).matches()) return NaturalVietnameseMessages.TIEN_AN_BAO_NHIEU.formatted(when);
                if(NaturalVietnamesePatterns.DI_LAI_LUU_TRU.matcher(key).matches()) return NaturalVietnamesePatterns.HQUA_HQA_QUA.matcher(NaturalVietnamesePatterns.HNAY_HOMNAY.matcher(s).replaceAll(NaturalVietnameseMessages.HOM_NAY)).replaceAll(NaturalVietnameseMessages.HOM_QUA)+"?";
                if(NaturalVietnamesePatterns.TIEU_CHI_XAI_TON.matcher(key).matches()) return NaturalVietnameseMessages.TONG_CHI.formatted(when);
                if(NaturalVietnamesePatterns.THU_KIEM_DUOC_NHAN.matcher(key).matches()) return NaturalVietnameseMessages.TONG_THU.formatted(when);
            }
        }
        if(!NaturalVietnamesePatterns.MONEY.matcher(s).find() || hypothetical(text) || q) return text;
        s=NaturalVietnamesePatterns.DO_XAG_XG.matcher(s).replaceAll(NaturalVietnameseMessages.DO_XANG);
        String value=NaturalVietnamesePatterns.TR_CU_NGHIN_NGAN.matcher(NaturalVietnamesePatterns.DO_XAG_XG_XA.matcher(NaturalVietnamesePatterns.GRAB_BIKE_GRABBIKE_XE.matcher(NaturalVietnamesePatterns.CAFE_CA_PHE_FE.matcher(NaturalVietnamesePatterns.COM_TRUA_NAY.matcher(NaturalVietnamesePatterns.LUONG_DA_VE_ROI.matcher(NaturalVietnamesePatterns.TOI_TUI_MINH_EM.matcher(NaturalVietnamesePatterns.TOI_TUI_MINH_EM_2.matcher(NaturalVietnamesePatterns.TUI_MINH_TO_TOI.matcher(NaturalVietnamesePatterns.HNAY_HOMNAY_BUA_NAY.matcher(NaturalVietnamesePatterns.HQUA_QUA_HOM_WA_2.matcher(NaturalVietnamesePatterns.TUI_MINH_TO_TOI_2.matcher(NaturalVietnamesePatterns.TUI_MINH_TO_TOI_3.matcher(NaturalVietnamesePatterns.TUI_MINH_TO_TOI_4.matcher(NaturalVietnamesePatterns.TUI_MINH_TO_TOI_5.matcher(NaturalVietnamesePatterns.TUI_MINH_MOI_TO.matcher(s).replaceFirst(NaturalVietnameseMessages.DA_TRA)).replaceFirst(NaturalVietnameseMessages.DA_TRA)).replaceFirst(NaturalVietnameseMessages.TOI_NO)).replaceFirst(NaturalVietnameseMessages.NHAM)).replaceFirst("$1 ")).replaceFirst(NaturalVietnameseMessages.HOM_QUA_2)).replaceFirst(NaturalVietnameseMessages.HOM_NAY_2)).replaceFirst("chi ")).replaceFirst(NaturalVietnameseMessages.UNG_HO)).replaceFirst(NaturalVietnameseMessages.UNG_HO)).replaceFirst(NaturalVietnameseMessages.LUONG_VE)).replaceFirst(NaturalVietnameseMessages.AN_TRUA)).replaceFirst(NaturalVietnameseMessages.CA_PHE)).replaceFirst("grab ")).replaceFirst(NaturalVietnameseMessages.DO_XANG_2)).replaceFirst("$1");
        if(NaturalVietnamesePatterns.TUI_MINH_TOI_EM.matcher(value).matches() && NaturalVietnamesePatterns.ROI_RUI_XONG_DO.matcher(s).matches())
            value=NaturalVietnamesePatterns.TUI_MINH_TOI_EM_2.matcher(value).replaceFirst(NaturalVietnameseMessages.DA_TRA);
        return value;
    }
}
