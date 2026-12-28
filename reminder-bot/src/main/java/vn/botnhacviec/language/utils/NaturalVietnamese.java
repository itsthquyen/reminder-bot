package vn.botnhacviec.language.utils;

import vn.botnhacviec.common.dto.Decision;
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
        return Decision.firstOf(new SpokenText(raw), null,
                NaturalVietnamese::readText, NaturalVietnamese::remindersFirst, NaturalVietnamese::shortReplies,
                NaturalVietnamese::askForLists, NaturalVietnamese::askTotals, NaturalVietnamese::moneyWords);
    }

    /** Câu đang đọc và những gì các bước trước đã biết. */
    private static final class SpokenText {
        private final String raw;
        private String text;
        private boolean q;
        private String s;
        private String key;

        private SpokenText(String raw) {
            this.raw = raw;
        }
    }

    /** Câu lệnh, nhiều dòng, thông tin nhạy cảm: để nguyên. */
    private static Decision<String> readText(SpokenText said) {
        if(said.raw.startsWith("/") || said.raw.contains("\n") || ChatLanguage.sensitive(said.raw)) return Decision.of(said.raw);
        said.text=NaturalVietnamesePatterns.FILLER.matcher(TextNormalizer.nfc(said.raw)).replaceFirst("").strip();
        said.text=NaturalVietnamesePatterns.DAT_TAO_BAO_THUC.matcher(said.text).replaceFirst(NaturalVietnameseMessages.NHAC);
        String f=ChatLanguage.fold(said.text);
        if(NaturalVietnamesePatterns.GHI_LUU_CHU_NHO.matcher(f).matches()) return Decision.of(said.text);
        said.q=said.text.endsWith("?");
        said.s=NaturalVietnamesePatterns.TAIL.matcher(NaturalVietnamesePatterns.ENDING_PUNCTUATION.matcher(said.text).replaceFirst(""))
                .replaceFirst("").strip();
        said.key=ChatLanguage.fold(said.s);
        return Decision.next();
    }

    /** Các cách nhờ nhắc nói tắt. */
    private static Decision<String> remindersFirst(SpokenText said) {
        if (!said.q && !hypothetical(said.s)) {
            var reminder = NaturalVietnamesePatterns.MAI_NGAY_HNAY_HOM.matcher(said.key);
            if (reminder.matches()) {
                String day = reminder.group(1);
                if (NaturalVietnamesePatterns.WEEKDAY_SHORT.matcher(day).matches()) day = NaturalVietnameseMessages.THU.formatted(day.substring(1));
                return Decision.of(NaturalVietnameseMessages.NHAC_2.formatted((day.equals("hnay") ? NaturalVietnameseMessages.HOM_NAY
                        : day), reminder.group(2), said.s.substring(reminder.start(3))));
            }
            var yesterday = NaturalVietnamesePatterns.HOM_QUA_HQUA_HQA.matcher(said.key);
            if (yesterday.matches() && !NaturalVietnamesePatterns.THU_NO_TRA_VAY.matcher(said.key).matches())
                return Decision.of(NaturalVietnameseMessages.CHI_HOM_QUA.formatted(said.s.substring(yesterday.start(1))));
            var pair = NaturalVietnamesePatterns.VUA_MOI_AN_SANG.matcher(said.key);
            if (pair.matches()) {
                // Cùng đơn vị k với món đầu. Luôn qua bản xem trước nhiều dòng, không tự ghi.
                if (pair.group(4).isEmpty() && pair.group(3).length() > 3) return Decision.of(said.text);
                return Decision.of(NaturalVietnameseMessages.CHI_CA_PHE.formatted(said.s.substring(pair.start(1),pair.end(1)), pair.group(2), pair.group(3)));
            }
        }
        if(!said.q && !said.key.startsWith("huy ") && !NaturalVietnamesePatterns.NHAC_HEN_GIO_GHI.matcher(said.key).matches() && !said.key.contains("#")) {
            String priced=SpokenAmount.expand(said.s);
            if(!priced.equals(said.s)) {
                said.s=priced;
                said.key=ChatLanguage.fold(said.s);
                said.text=said.s;
            }
        }
        return Decision.next();
    }

    /** Câu nói tiếp thật ngắn: "còn hôm qua", "thôi bỏ đi". */
    private static Decision<String> shortReplies(SpokenText said) {
        String turn=DialogueVietnamese.expand(said.s,said.key,said.q);
        if(turn!=null) return Decision.of(turn);
        if(NaturalVietnamesePatterns.OKE_OKIE_OKI_OKELA.matcher(said.key).matches())
            return Decision.of(said.q?said.raw:NaturalVietnameseMessages.DONG);
        if(NaturalVietnamesePatterns.THOI_BO_KHOI_DI.matcher(said.key).matches()) return Decision.of(NaturalVietnameseMessages.HUY);
        if(NaturalVietnamesePatterns.THE_VAY_CON_HO.matcher(said.key).matches()) return Decision.of(NaturalVietnameseMessages.CON_HOM_QUA);
        if(NaturalVietnamesePatterns.THE_VAY_CON_HNAY.matcher(said.key).matches()) return Decision.of(NaturalVietnameseMessages.CON_HOM_NAY);
        if(NaturalVietnamesePatterns.THE_VAY_CON_THANG.matcher(said.key).matches()) return Decision.of(NaturalVietnameseMessages.CON_THANG_TRUOC);
        if(NaturalVietnamesePatterns.THE_VAY_CON_TUAN.matcher(said.key).matches()) return Decision.of(NaturalVietnameseMessages.CON_TUAN_TRUOC);
        if(NaturalVietnamesePatterns.THE_VAY_CON_BAO.matcher(said.key).matches()) return Decision.of(NaturalVietnameseMessages.CON_BAO_NHIEU);
        return Decision.next();
    }

    /** Hỏi nợ, hỏi ví, hoàn tác, xem lịch. */
    private static Decision<String> askForLists(SpokenText said) {
        if(NaturalVietnamesePatterns.MINH_TUI_TOI_EM.matcher(said.key).matches()) return Decision.of(NaturalVietnameseMessages.TOI_NO_AI);
        if(NaturalVietnamesePatterns.CON_NHUNG_AI_DANG.matcher(said.key).matches()) return Decision.of(NaturalVietnameseMessages.AI_NO_TOI);
        if(NaturalVietnamesePatterns.XEM_KIEM_TRA_CAC.matcher(said.key).matches()) return Decision.of(NaturalVietnameseMessages.DANH_SACH_VI);
        if(NaturalVietnamesePatterns.HOAN_TAC_BO_HUY.matcher(said.key).matches()) return Decision.of(said.q?said.raw:NaturalVietnameseMessages.HOAN_TAC_UNG_HO);
        if(NaturalVietnamesePatterns.NHAC_HEN_GIO_DAT.matcher(said.key).matches()) {
            if(NaturalVietnamesePatterns.NEG.matcher(said.s).find()
                    && NaturalVietnamesePatterns.DUNG_KHONG_HOK_KHUM.matcher(said.key)
                    .matches()) return Decision.of(NaturalVietnameseMessages.KHONG_NHAC);
            return Decision.of(Rewrite.apply(said.s,
                    Rewrite.first(NaturalVietnamesePatterns.NHO_NHAC_MINH_TUI, NaturalVietnameseMessages.NHAC_TOI),
                    Rewrite.first(NaturalVietnamesePatterns.NHO_NHAC, NaturalVietnameseMessages.NHAC),
                    Rewrite.first(NaturalVietnamesePatterns.NHAC_GIUM_DUM_GIUP, NaturalVietnameseMessages.NHAC_TOI),
                    Rewrite.every(NaturalVietnamesePatterns.BUA_MOT_NGAY, NaturalVietnameseMessages.NGAY_KIA),
                    Rewrite.every(NaturalVietnamesePatterns.NUA_TIENG_SAU, NaturalVietnameseMessages.EXPAND_TEXT_30_PHUT_NUA),
                    Rewrite.every(NaturalVietnamesePatterns.PHUT_PH_SAU, NaturalVietnameseMessages.EXPAND_TEXT_1_PHUT_NUA))+(said.q?"?":""));
        }
        return Decision.next();
    }

    /** "hôm qua hết bao nhiêu". */
    private static Decision<String> askTotals(SpokenText said) {
        if(NaturalVietnamesePatterns.BAO_NHIEU_NHIU_BN.matcher(said.key).matches() && !NaturalVietnamesePatterns.MONEY.matcher(said.s).find()) {
            String when=NaturalVietnamesePatterns.HQUA_QUA_HOM_WA.matcher(said.key).matches()?NaturalVietnameseMessages.HOM_QUA:
                    NaturalVietnamesePatterns.THANG_ROI_TRC_TRUOC.matcher(said.key).matches()?NaturalVietnameseMessages.THANG_TRUOC:
                    said.key.contains("thang nay")?NaturalVietnameseMessages.THANG_NAY:said.key.contains("tuan nay")?NaturalVietnameseMessages.TUAN_NAY:
                    NaturalVietnamesePatterns.HNAY_HOMNAY_NAY_BUA.matcher(said.key).matches()?NaturalVietnameseMessages.HOM_NAY:"";
            if(!when.isEmpty() && !NaturalVietnamesePatterns.CHUYEN_VI_NGAN_SACH.matcher(said.key).matches() && !said.key.contains("/")) {
                if(NaturalVietnamesePatterns.AN_UONG_TIEN_COM.matcher(said.key)
                        .matches()) return Decision.of(NaturalVietnameseMessages.TIEN_AN_BAO_NHIEU.formatted(when));
                if(NaturalVietnamesePatterns.DI_LAI_LUU_TRU.matcher(said.key)
                        .matches()) return Decision.of(NaturalVietnamesePatterns.HQUA_HQA_QUA.matcher(
                                NaturalVietnamesePatterns.HNAY_HOMNAY.matcher(said.s).replaceAll(NaturalVietnameseMessages.HOM_NAY))
                                .replaceAll(NaturalVietnameseMessages.HOM_QUA)+"?");
                if(NaturalVietnamesePatterns.TIEU_CHI_XAI_TON.matcher(said.key)
                        .matches()) return Decision.of(NaturalVietnameseMessages.TONG_CHI.formatted(when));
                if(NaturalVietnamesePatterns.THU_KIEM_DUOC_NHAN.matcher(said.key)
                        .matches()) return Decision.of(NaturalVietnameseMessages.TONG_THU.formatted(when));
            }
        }
        return Decision.next();
    }

    /** Từ lóng về tiền: "đổ xăg 50k". */
    private static Decision<String> moneyWords(SpokenText said) {
        if(!NaturalVietnamesePatterns.MONEY.matcher(said.s).find() || hypothetical(said.text) || said.q) return Decision.of(said.text);
        said.s=NaturalVietnamesePatterns.DO_XAG_XG.matcher(said.s).replaceAll(NaturalVietnameseMessages.DO_XANG);
        String value=Rewrite.apply(said.s,
                Rewrite.first(NaturalVietnamesePatterns.TUI_MINH_MOI_TO, NaturalVietnameseMessages.DA_TRA),
                Rewrite.first(NaturalVietnamesePatterns.TUI_MINH_TO_TOI_5, NaturalVietnameseMessages.DA_TRA),
                Rewrite.first(NaturalVietnamesePatterns.TUI_MINH_TO_TOI_4, NaturalVietnameseMessages.TOI_NO),
                Rewrite.first(NaturalVietnamesePatterns.TUI_MINH_TO_TOI_3, NaturalVietnameseMessages.NHAM),
                Rewrite.first(NaturalVietnamesePatterns.TUI_MINH_TO_TOI_2, "$1 "),
                Rewrite.first(NaturalVietnamesePatterns.HQUA_QUA_HOM_WA_2, NaturalVietnameseMessages.HOM_QUA_2),
                Rewrite.first(NaturalVietnamesePatterns.HNAY_HOMNAY_BUA_NAY, NaturalVietnameseMessages.HOM_NAY_2),
                Rewrite.first(NaturalVietnamesePatterns.TUI_MINH_TO_TOI, "chi "),
                Rewrite.first(NaturalVietnamesePatterns.TOI_TUI_MINH_EM_2, NaturalVietnameseMessages.UNG_HO),
                Rewrite.first(NaturalVietnamesePatterns.TOI_TUI_MINH_EM, NaturalVietnameseMessages.UNG_HO),
                Rewrite.first(NaturalVietnamesePatterns.LUONG_DA_VE_ROI, NaturalVietnameseMessages.LUONG_VE),
                Rewrite.first(NaturalVietnamesePatterns.COM_TRUA_NAY, NaturalVietnameseMessages.AN_TRUA),
                Rewrite.first(NaturalVietnamesePatterns.CAFE_CA_PHE_FE, NaturalVietnameseMessages.CA_PHE),
                Rewrite.first(NaturalVietnamesePatterns.GRAB_BIKE_GRABBIKE_XE, "grab "),
                Rewrite.first(NaturalVietnamesePatterns.DO_XAG_XG_XA, NaturalVietnameseMessages.DO_XANG_2),
                Rewrite.first(NaturalVietnamesePatterns.TR_CU_NGHIN_NGAN, "$1"));
        if(NaturalVietnamesePatterns.TUI_MINH_TOI_EM.matcher(value).matches() && NaturalVietnamesePatterns.ROI_RUI_XONG_DO.matcher(said.s).matches())
            value=NaturalVietnamesePatterns.TUI_MINH_TOI_EM_2.matcher(value).replaceFirst(NaturalVietnameseMessages.DA_TRA);
        return Decision.of(value);
    }
}
