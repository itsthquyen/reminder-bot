package vn.botnhacviec.conversation.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.common.dto.Decision;
import vn.botnhacviec.conversation.constants.ConversationWords;
import vn.botnhacviec.conversation.constants.ReminderPhraseTranslatorMessages;
import vn.botnhacviec.conversation.constants.ReminderPhraseTranslatorPatterns;
import vn.botnhacviec.conversation.dto.PhraseStep;
import vn.botnhacviec.conversation.service.ReminderCreationTranslator;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.language.utils.TimeWords;
import java.time.LocalDate;

@Service
public class ReminderCreationTranslatorImpl implements ReminderCreationTranslator {

    @Override
    public PhraseStep reminderCreation(String s, String f, String low, LocalDate today) {
        return Decision.firstOf(new NewReminderPhrase(s, f, low, today), null,
                this::hasTime, this::commonWays, this::wakeUp, this::finish);
    }

    /** Câu đang đọc và những gì các bước trước đã biết. */
    private static final class NewReminderPhrase {
        private String s;
        private String f;
        private final String low;
        private final LocalDate today;
        private String out;

        private NewReminderPhrase(String s, String f, String low, LocalDate today) {
            this.s = s;
            this.f = f;
            this.low = low;
            this.today = today;
        }
    }

    /** Câu có thời gian và không phải câu hỏi, câu phủ định. */
    private Decision<PhraseStep> hasTime(NewReminderPhrase turn) {
        boolean timed = ReminderPhraseTranslatorPatterns.MAI_MOT_HOM_NAY.matcher(turn.f).matches();
        if (!timed || ReminderPhraseTranslatorPatterns.MAY_GIO_LUC_NAO.matcher(turn.f).matches()
                || ReminderPhraseTranslatorPatterns.KHONG_CHUA_DUNG_KHOI.matcher(turn.low).matches()) return Decision.of(null);
        return Decision.next();
    }

    /** Các cách nhờ nhắc quen thuộc: "đặt báo thức", "cho mình cái hẹn", "thêm vào lịch". */
    private Decision<PhraseStep> commonWays(NewReminderPhrase turn) {
        turn.out = null;
        turn.s = ReminderPhraseTranslatorPatterns.XIN_VUI_LONG_LAM.matcher(turn.s).replaceFirst("");
        turn.f = ChatLanguage.fold(turn.s);
        var m = ReminderPhraseTranslatorPatterns.MINH_TOI_CAN_MUON.matcher(turn.s);
        if (m.matches()) turn.out = ReminderPhraseTranslatorMessages.NHAC_TOI.formatted(m.group(1),
                (ReminderPhraseTranslatorPatterns.DE_DI_LAM.matcher(m.group(1)).matches() ? ""
                : ReminderPhraseTranslatorMessages.BAO_THUC));
        m = ReminderPhraseTranslatorPatterns.DAT_CAI_HEN_GIO.matcher(turn.s);
        if (turn.out == null && m.matches()) turn.out =
                ReminderPhraseTranslatorMessages.NHAC_TOI_NUA.formatted(m.group(1), m.group(2),
                (m.group(3).isBlank() ? ReminderPhraseTranslatorMessages.HET_GIO : m.group(3)));
        m = ReminderPhraseTranslatorPatterns.DAT_TAO_THEM_LEN.matcher(turn.s);
        if (turn.out == null && m.matches() && !ReminderPhraseTranslatorPatterns.DAT_TAO_LICH.matcher(turn.f).matches()) turn.out =
                ReminderPhraseTranslatorMessages.NHAC_TOI_2.formatted(m.group(1));
        m = ReminderPhraseTranslatorPatterns.DAT_TAO_THEM_LEN_2.matcher(turn.s);
        if (turn.out == null && m.matches()) turn.out = ReminderPhraseTranslatorMessages.NHAC_TOI_2.formatted(m.group(1));
        m = ReminderPhraseTranslatorPatterns.THEM_MOT_VAO_LICH.matcher(turn.s);
        if (turn.out == null && m.matches()) turn.out =
                ReminderPhraseTranslatorMessages.NHAC_TOI.formatted(m.group(1), (m.group(2) == null ? "" : " " + m.group(2)));
        m = ReminderPhraseTranslatorPatterns.MINH_TOI_CAN_MUON_2.matcher(turn.s);
        if (turn.out == null && m.matches()) turn.out = ReminderPhraseTranslatorMessages.NHAC_TOI_DAY.formatted(m.group(1));
        m = ReminderPhraseTranslatorPatterns.DAT_TAO_THEM_CAI.matcher(turn.s);
        if (turn.out == null && m.matches()) turn.out =
                ReminderPhraseTranslatorMessages.NHAC_TOI_2.formatted(ReminderPhraseTranslatorPatterns.RANG_TOI_MINH_CO.matcher(m.group(1))
                .replaceFirst(""));
        return Decision.next();
    }

    /** "6h sáng gọi mình dậy". */
    private Decision<PhraseStep> wakeUp(NewReminderPhrase turn) {
        var wake = ReminderPhraseTranslatorPatterns.WAKE.matcher(turn.f);
        if (turn.out == null && !turn.f.contains(ConversationWords.NHAC) && wake.matches()
                && ReminderPhraseTranslatorPatterns.DANH_THUC_GOI_KEU.matcher(turn.low).matches()
                && (wake.group(2) != null || turn.low.contains(ReminderPhraseTranslatorMessages.DANH_THUC)
                || ReminderPhraseTranslatorPatterns.GOI_KEU_MINH_TOI.matcher(turn.low).matches())) {
            String task = wake.group(3).isBlank() || wake.group(2) == null && turn.low.contains(ReminderPhraseTranslatorMessages.DANH_THUC)
                    ? ReminderPhraseTranslatorMessages.DAY : wake.group(2) == null ? "" : ReminderPhraseTranslatorMessages.DAY;
            String lead = turn.s.substring(0, wake.end(1)).strip();
            String rest = turn.s.substring(wake.start(3)).strip();
            lead = ReminderPhraseTranslatorPatterns.TOI_MINH_CAN_MUON.matcher(ReminderPhraseTranslatorPatterns.NHO.matcher(lead)
                    .replaceFirst("")).replaceFirst("").strip();
            turn.out = ReminderPhraseTranslatorMessages.NHAC_TOI_2.formatted((lead + " "
                    + (task.isBlank() ? rest : ReminderPhraseTranslatorPatterns.LUC_VAO_MAI_SANG.matcher(rest).matches()
                    ? ReminderPhraseTranslatorMessages.DAY_2.formatted(rest) : task + rest)).strip());
        }
        return Decision.next();
    }

    /** Câu cuối cùng gửi cho bộ đặt lịch. */
    private Decision<PhraseStep> finish(NewReminderPhrase turn) {
        String check = turn.out == null ? turn.s : turn.out;
        if (!ReminderPhraseTranslatorPatterns.NHAC_DAT_LICH_HEN.matcher(ChatLanguage.fold(check)).matches()) return Decision.of(null);
        var refusal = TimeWords.refusal(check, turn.today);
        if (refusal.isPresent()) return Decision.of(PhraseStep.say(refusal.get()));
        // "8h tối nay xem bóng đá nhắc trước 15 phút", "... nhắc mình nhé": lời nhắc nằm ở cuối câu
        if (turn.out == null && ReminderPhraseTranslatorPatterns.NHAC_NHO_DAT_HEN.matcher(turn.f).matches()) turn.out =
                ReminderPhraseTranslatorMessages.NHAC_TOI_2.formatted(
                        ReminderPhraseTranslatorPatterns.NHAC_MINH_TOI_TRUOC.matcher(
                        ReminderPhraseTranslatorPatterns.NHO_NHAC_MINH_TOI.matcher(turn.s).replaceFirst("")).replaceFirst(" "));
        return Decision.of(turn.out == null ? null : PhraseStep.as(turn.out));
    }
}
