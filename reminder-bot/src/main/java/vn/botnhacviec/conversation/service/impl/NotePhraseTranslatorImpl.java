package vn.botnhacviec.conversation.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.common.dto.Decision;
import vn.botnhacviec.conversation.constants.NotePhraseTranslatorCommands;
import vn.botnhacviec.conversation.constants.NotePhraseTranslatorMessages;
import vn.botnhacviec.conversation.constants.NotePhraseTranslatorPatterns;
import vn.botnhacviec.conversation.dto.PhraseStep;
import vn.botnhacviec.conversation.service.NotePhraseTranslator;
import vn.botnhacviec.conversation.utils.EverydayText;
import vn.botnhacviec.conversation.utils.MoneyMention;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.personalitem.constants.PersonalItemKind;
import vn.botnhacviec.personalitem.service.PersonalItemConversationService;

import java.util.List;
import java.util.regex.Matcher;

@Service
public class NotePhraseTranslatorImpl implements NotePhraseTranslator {

    private final PersonalItemConversationService organizer;

    public NotePhraseTranslatorImpl(PersonalItemConversationService organizer) {
        this.organizer = organizer;
    }

    @Override
    public PhraseStep notebook(long uid, String s, String f, String low) {
        return Decision.firstOf(new NotebookPhrase(uid, s, f, low), null,
                this::documents, this::projectsAndBills, this::goalsAndHabits, this::peopleAndTrips, this::plainNotes);
    }

    /** Câu đang đọc và những gì các bước trước đã biết. */
    private static final class NotebookPhrase {
        private final long uid;
        private final String s;
        private final String f;
        private final String low;
        private Matcher m;

        private NotebookPhrase(long uid, String s, String f, String low) {
            this.uid = uid;
            this.s = s;
            this.f = f;
            this.low = low;
        }
    }

    /** Tài liệu. */
    private Decision<PhraseStep> documents(NotebookPhrase turn) {
        // Tài liệu
        turn.m = NotePhraseTranslatorPatterns.TIM_KIEM_MO_XEM.matcher(turn.f);
        if (turn.m.matches()) return Decision.of(PhraseStep.as(NotePhraseTranslatorCommands.TIM_TAI_LIEU.formatted(turn.s.substring(turn.m.start(1)))));
        turn.m = NotePhraseTranslatorPatterns.CO_FILE_TEP_TAI.matcher(turn.f);
        if (turn.m.matches())
            return Decision.of(PhraseStep.as(NotePhraseTranslatorCommands.TIM_TAI_LIEU.formatted(turn.s.substring(turn.m.start(1), turn.m.end(1)))));
        if (NotePhraseTranslatorPatterns.CHO_MINH_TOI_XEM.matcher(turn.f)
                .matches()) return Decision.of(PhraseStep.as(NotePhraseTranslatorCommands.DANH_SACH_TAI_LIEU));
        if (NotePhraseTranslatorPatterns.GUI_LUU_THEM_TAI.matcher(turn.f).matches()
                && (NotePhraseTranslatorPatterns.LAM_SAO_CACH_THE.matcher(turn.f).matches()))
            return Decision.of(PhraseStep.say(NotePhraseTranslatorMessages.BAN_GUI_THANG_TEP_PDF));
        return Decision.next();
    }

    /** Hóa đơn, dự án. */
    private Decision<PhraseStep> projectsAndBills(NotebookPhrase turn) {
        // Hóa đơn, dự án, mục tiêu, thói quen
        if (NotePhraseTranslatorPatterns.THANG_NAY_CON_NHUNG.matcher(turn.f)
                .matches()) return Decision.of(PhraseStep.as(NotePhraseTranslatorCommands.HOA_DON_THANG_NAY));
        turn.m = NotePhraseTranslatorPatterns.DA_DONG_TRA_THANH.matcher(turn.f);
        if (turn.m.matches()) {
            for (String title : List.of(turn.s.substring(turn.m.start(1), turn.m.end(1)),
                    NotePhraseTranslatorMessages.TIEN.formatted(turn.s.substring(turn.m.start(1), turn.m.end(1)))))
                if (organizer.lookup(turn.uid, PersonalItemKind.BILL, title)
                        .isPresent()) return Decision.of(PhraseStep.as(NotePhraseTranslatorCommands.DA_DONG.formatted(title)));
        }
        turn.m = NotePhraseTranslatorPatterns.DU_AN_TIEN_DO.matcher(turn.f);
        if (turn.m.matches() && organizer.lookup(turn.uid, PersonalItemKind.PROJECT, turn.s.substring(turn.m.start(1), turn.m.end(1)))
                .isPresent())
                    return Decision.of(PhraseStep.as(NotePhraseTranslatorCommands.TIEN_DO_DU_AN.formatted(turn.s.substring(turn.m.start(1), turn.m.end(1)))));
        if (NotePhraseTranslatorPatterns.CON_NHUNG_VIEC_GI.matcher(turn.f)
                .matches()) return Decision.of(PhraseStep.as(NotePhraseTranslatorCommands.CON_VIEC_NAO));
        return Decision.next();
    }

    /** Mục tiêu, thói quen. */
    private Decision<PhraseStep> goalsAndHabits(NotebookPhrase turn) {
        turn.m = NotePhraseTranslatorPatterns.MUON_DINH_CAN_DE.matcher(turn.f);
        if (turn.m.matches())
            return Decision.of(PhraseStep.as(NotePhraseTranslatorCommands.MUC_TIEU_TRONG_THANG.formatted(
                    turn.s.substring(turn.m.start(2), turn.m.end(2)),
                    EverydayText.compact(turn.s.substring(turn.m.start(1), turn.m.end(1))), turn.m.group(3))));
        turn.m = NotePhraseTranslatorPatterns.BO_GOP_THEM_DUT.matcher(turn.f);
        if (turn.m.matches())
            return Decision.of(PhraseStep.as(NotePhraseTranslatorCommands.GOP_VAO_QUY.formatted(
                    EverydayText.compact(turn.s.substring(turn.m.start(1), turn.m.end(1))), turn.s.substring(turn.m.start(2)))));
        turn.m = NotePhraseTranslatorPatterns.QUY_DUOC_CO_DANG.matcher(turn.f);
        if (turn.m.matches())
            return Decision.of(PhraseStep.as(NotePhraseTranslatorCommands.TIEN_DO_QUY.formatted(turn.s.substring(turn.m.start(1), turn.m.end(1)))));
        turn.m = NotePhraseTranslatorPatterns.TAO_LAP_BAT_DAU.matcher(turn.f);
        if (turn.m.matches())
            return Decision.of(PhraseStep.as(NotePhraseTranslatorCommands.THEO_DOI_THOI_QUEN.formatted(turn.s.substring(turn.m.start(1), turn.m.end(1)))));
        turn.m = NotePhraseTranslatorPatterns.DONE_TODAY.matcher(turn.f);
        if (turn.m.matches() && organizer.lookup(turn.uid, PersonalItemKind.HABIT, turn.s.substring(turn.m.start(1), turn.m.end(1)))
                .isPresent())
                    return Decision.of(PhraseStep.as(NotePhraseTranslatorCommands.HOM_NAY_DA.formatted(turn.s.substring(turn.m.start(1), turn.m.end(1)))));
        turn.m = NotePhraseTranslatorPatterns.DUOC_MAY_BAO_NHIEU.matcher(turn.f);
        if (turn.m.matches() && organizer.lookup(turn.uid, PersonalItemKind.HABIT, turn.s.substring(turn.m.start(1), turn.m.end(1)))
                .isPresent()) return Decision.of(PhraseStep.as(NotePhraseTranslatorCommands.THONG_KE_THOI_QUEN));
        return Decision.next();
    }

    /** Sinh nhật, liên hệ, chuyến đi. */
    private Decision<PhraseStep> peopleAndTrips(NotebookPhrase turn) {
        // Sinh nhật, liên hệ
        turn.m = NotePhraseTranslatorPatterns.SINH_NHAT_LA_KHI.matcher(turn.f);
        if (turn.m.matches()) return Decision.of(PhraseStep.as(NotePhraseTranslatorCommands.SINH_NHAT_NGAY_NAO.formatted(turn.s.substring(0, turn.m.end(1)))));
        turn.m = NotePhraseTranslatorPatterns.CON_BAO_NHIEU_MAY.matcher(turn.f);
        if (turn.m.matches()) return Decision.of(PhraseStep.as(NotePhraseTranslatorCommands.CON_BAO_LAU_DEN_SINH.formatted(turn.s.substring(turn.m.start(1)))));
        if (NotePhraseTranslatorPatterns.THANG_NAY_SAU_TOI.matcher(turn.f)
                .matches()) return Decision.of(PhraseStep.as(NotePhraseTranslatorCommands.DANH_SACH_SINH_NHAT));
        turn.m = NotePhraseTranslatorPatterns.NOTEBOOK_PATTERN_2_30_LA_AI.matcher(turn.f);
        if (turn.m.matches()) {
            var id = organizer.lookup(turn.uid, PersonalItemKind.CONTACT, turn.s.substring(turn.m.start(1), turn.m.end(1)));
            if (id.isPresent()) return Decision.of(PhraseStep.as(NotePhraseTranslatorCommands.XEM_MUC.formatted(id.get())));
        }
        // Chuyến đi
        if (NotePhraseTranslatorPatterns.VE_TOI_NHA_DEN.matcher(turn.f)
                .matches()) return Decision.of(PhraseStep.as(NotePhraseTranslatorCommands.KET_THUC_CHUYEN));
        turn.m = NotePhraseTranslatorPatterns.SAP_CHUAN_BI_DI.matcher(turn.f);
        if (turn.m.matches())
            return Decision.of(PhraseStep.as(NotePhraseTranslatorCommands.BAT_DAU_CHUYEN.formatted(turn.s.substring(turn.m.start(1), turn.m.end(1)))));
        return Decision.next();
    }

    /** Ghi chú không có từ "lưu". */
    private Decision<PhraseStep> plainNotes(NotebookPhrase turn) {
        // Ghi chú không có từ "lưu"
        if (NotePhraseTranslatorPatterns.BAO_HANH_HAN_DUNG.matcher(turn.low).matches() && !NotePhraseTranslatorPatterns.GI_NAO_MAY_BAO.matcher(turn.f).matches()
                && !NotePhraseTranslatorPatterns.LA_GI_DAU_HET.matcher(turn.f).matches() && !ChatLanguage.password(turn.s))
            return Decision.of(PhraseStep.as("ghi: " + turn.s));
        // "mã cửa là 1234": con số này không phải tiền
        if (NotePhraseTranslatorPatterns.MA_SO_CUA_CONG.matcher(turn.low).matches() && !MoneyMention.has(turn.f))
            return Decision.of(PhraseStep.as("ghi: " + turn.s));
        if (NotePhraseTranslatorPatterns.MAT_KHAU_DE_GHI.matcher(turn.low).matches()
                && !NotePhraseTranslatorPatterns.DAU.matcher(turn.f).matches()) return Decision.of(PhraseStep.as("ghi: " + turn.s));
        turn.m = NotePhraseTranslatorPatterns.CHO_MINH_TOI_XIN.matcher(turn.f);
        if (turn.m.matches()) {
            int g = turn.m.group(1) != null ? 1 : 2;
            return Decision.of(PhraseStep.as("/tim " + turn.s.substring(turn.m.start(g), turn.m.end(g))));
        }
        return Decision.of(null);
    }
}
