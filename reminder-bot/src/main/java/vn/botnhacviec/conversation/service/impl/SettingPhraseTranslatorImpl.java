package vn.botnhacviec.conversation.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.common.dto.Decision;
import vn.botnhacviec.conversation.constants.ConversationWords;
import vn.botnhacviec.conversation.constants.SettingPhraseTranslatorCommands;
import vn.botnhacviec.conversation.constants.SettingPhraseTranslatorMessages;
import vn.botnhacviec.conversation.constants.SettingPhraseTranslatorPatterns;
import vn.botnhacviec.conversation.dto.PhraseStep;
import vn.botnhacviec.conversation.service.SettingPhraseTranslator;

@Service
public class SettingPhraseTranslatorImpl implements SettingPhraseTranslator {

    public SettingPhraseTranslatorImpl() {
    }

    // ------------------------------------------------------------------ cài đặt

    private static String hhmm(String f) {
        var m = SettingPhraseTranslatorPatterns.GIO_RUOI_SANG_TRUA.matcher(f);
        if (!m.find()) return null;
        int h = Integer.parseInt(m.group(1)), min = m.group(2) == null ? 0 : m.group(2).equals(ConversationWords.RUOI) ? 30 : Integer.parseInt(m.group(2));
        if (m.group(3) != null && SettingPhraseTranslatorPatterns.CHIEU_TOI_DEM.matcher(m.group(3)).matches() && h < 12 && h > 4) h += 12;
        if (m.group(3) != null && m.group(3).equals(ConversationWords.DEM) && h == 12) h = 0;
        return h > 23 || min > 59 ? null : String.format("%02d:%02d", h, min);
    }

    @Override
    public PhraseStep settings(String f, String low) {
        return Decision.firstOf(new SettingPhrase(f, low), null,
                this::quietHours, this::briefing, this::account);
    }

    /** Câu đang đọc và những gì các bước trước đã biết. */
    private static final class SettingPhrase {
        private final String f;
        private final String low;

        private SettingPhrase(String f, String low) {
            this.f = f;
            this.low = low;
        }
    }

    /** Giờ yên lặng. */
    private Decision<PhraseStep> quietHours(SettingPhrase turn) {
        var quiet = SettingPhraseTranslatorPatterns.DUNG_KHONG_KHOI_TAT.matcher(turn.f);
        if (quiet.matches()) {
            String a = hhmm(quiet.group(1));
            String b = hhmm(quiet.group(2));
            if (a != null && b != null) return Decision.of(PhraseStep.as("/yenlang " + a + "-" + b));
        }
        if (SettingPhraseTranslatorPatterns.TAT_BO_HUY_XOA.matcher(turn.f).matches()) return Decision.of(PhraseStep.as("/yenlang tat"));
        if (SettingPhraseTranslatorPatterns.BAN_DEM_BUOI_TOI.matcher(turn.f).matches())
            return Decision.of(PhraseStep.say(SettingPhraseTranslatorMessages.BAN_MUON_BOT_YEN_LANG));
        return Decision.next();
    }

    /** Bản tin và tóm tắt buổi sáng. */
    private Decision<PhraseStep> briefing(SettingPhrase turn) {
        if (SettingPhraseTranslatorPatterns.TAT_DUNG_NGUNG_BO.matcher(turn.f).matches()) return Decision.of(PhraseStep.as("/bantin tat"));
        var both = SettingPhraseTranslatorPatterns.BAT_DAT_MO_GUI.matcher(turn.f);
        if (both.matches()) {
            String a = hhmm(both.group(1));
            String b = hhmm(SettingPhraseTranslatorPatterns.TOI_CHIEU_DEM_SANG.matcher(both.group(2)).matches() ? both.group(2) : both.group(2) + " toi");
            if (a != null && b != null) return Decision.of(PhraseStep.as("/bantin " + a + " " + b));
        }
        var single = SettingPhraseTranslatorPatterns.BAT_DAT_MO_GUI_2.matcher(turn.f);
        if (single.matches() && hhmm(single.group(1)) != null) return Decision.of(PhraseStep.as("/bantin " + hhmm(single.group(1)) + " giu"));
        var morning = SettingPhraseTranslatorPatterns.DOI_CHUYEN_SUA_GIO.matcher(turn.f);
        if (morning.matches() && hhmm(morning.group(1)) != null) return Decision.of(PhraseStep.as("/bantin " + hhmm(morning.group(1)) + " giu"));
        var digest = SettingPhraseTranslatorPatterns.DOI_CHUYEN_DAT_GIO.matcher(turn.f);
        if (digest.matches() && hhmm(digest.group(1)) != null) return Decision.of(PhraseStep.as("/tomtat " + hhmm(digest.group(1))));
        if (SettingPhraseTranslatorPatterns.TAT_BO_DUNG_TOM.matcher(turn.f).matches()) return Decision.of(PhraseStep.as("/tomtat tat"));
        var daily = SettingPhraseTranslatorPatterns.THOI_TIET_TIN_TUC.matcher(turn.f);
        if (daily.matches() && !SettingPhraseTranslatorPatterns.NHAC.matcher(turn.f).matches()) {
            var clock = SettingPhraseTranslatorPatterns.GIO_RUOI.matcher(turn.f);
            if (clock.find() && hhmm(clock.group()) != null) return Decision.of(PhraseStep.as("/bantin " + hhmm(clock.group()) + " giu"));
        }
        return Decision.next();
    }

    /** Khóa chat, mã PIN, xuất dữ liệu, liên kết. */
    private Decision<PhraseStep> account(SettingPhrase turn) {
        if (SettingPhraseTranslatorPatterns.KHOA_LOCK_BOT_CHAT.matcher(turn.f).matches()) return Decision.of(PhraseStep.as("/khoa"));
        if (SettingPhraseTranslatorPatterns.MINH_TOI_MUON_DAT.matcher(turn.f).matches()) return Decision.of(PhraseStep.as("/pin"));
        if (SettingPhraseTranslatorPatterns.CHO_MINH_TOI_XIN.matcher(turn.f).matches())
            return Decision.of(PhraseStep.as("/dangnhap"));
        if (SettingPhraseTranslatorPatterns.XUAT_TAI_EXPORT_SAO.matcher(turn.f).matches())
            return Decision.of(PhraseStep.say(SettingPhraseTranslatorMessages.LAM_TREN_WEB_DE_CO.formatted(
                    (turn.f.startsWith(ConversationWords.XOA) || turn.f.startsWith(ConversationWords.HUY)
                    ? SettingPhraseTranslatorMessages.XOA_TAI_KHOAN : SettingPhraseTranslatorMessages.XUAT_DU_LIEU))));
        if (SettingPhraseTranslatorPatterns.XEM_CAI_DAT_HIEN.matcher(turn.f).matches()) return Decision.of(PhraseStep.as("/caidat"));
        if (SettingPhraseTranslatorPatterns.BOT_BAN_LUU_GIU.matcher(turn.f).matches())
            return Decision.of(PhraseStep.as("/privacy"));
        if (SettingPhraseTranslatorPatterns.CACH_MUON_LAM_SAO.matcher(turn.f).matches()) return Decision.of(PhraseStep.as("/lienket"));
        if (SettingPhraseTranslatorPatterns.QUEN_HET_DI_MAY.matcher(turn.f)
                .matches()) return Decision.of(PhraseStep.as(SettingPhraseTranslatorCommands.QUEN_NGU_CANH));
        if (SettingPhraseTranslatorPatterns.BAN_BOT_MAY_DA.matcher(turn.f).matches()) return Decision.of(PhraseStep.as("/dahoc"));
        return Decision.of(null);
    }
}
