package vn.botnhacviec.conversation.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.conversation.constants.EverydayTextPatterns;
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

import java.time.*;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class NotePhraseTranslatorImpl implements NotePhraseTranslator {

    private final PersonalItemConversationService organizer;

    public NotePhraseTranslatorImpl(PersonalItemConversationService organizer) {
        this.organizer = organizer;
    }

    @Override
    public PhraseStep notebook(long uid, String s, String f, String low) {
        Matcher m;
        // Tài liệu
        m = NotePhraseTranslatorPatterns.TIM_KIEM_MO_XEM.matcher(f);
        if (m.matches()) return PhraseStep.as(NotePhraseTranslatorCommands.TIM_TAI_LIEU.formatted(s.substring(m.start(1))));
        m = NotePhraseTranslatorPatterns.CO_FILE_TEP_TAI.matcher(f);
        if (m.matches()) return PhraseStep.as(NotePhraseTranslatorCommands.TIM_TAI_LIEU.formatted(s.substring(m.start(1), m.end(1))));
        if (NotePhraseTranslatorPatterns.CHO_MINH_TOI_XEM.matcher(f).matches()) return PhraseStep.as(NotePhraseTranslatorCommands.DANH_SACH_TAI_LIEU);
        if (NotePhraseTranslatorPatterns.GUI_LUU_THEM_TAI.matcher(f).matches() && (NotePhraseTranslatorPatterns.LAM_SAO_CACH_THE.matcher(f).matches()))
            return PhraseStep.say(NotePhraseTranslatorMessages.BAN_GUI_THANG_TEP_PDF);
        // Hóa đơn, dự án, mục tiêu, thói quen
        if (NotePhraseTranslatorPatterns.THANG_NAY_CON_NHUNG.matcher(f).matches()) return PhraseStep.as(NotePhraseTranslatorCommands.HOA_DON_THANG_NAY);
        m = NotePhraseTranslatorPatterns.DA_DONG_TRA_THANH.matcher(f);
        if (m.matches()) {
            for (String title : List.of(s.substring(m.start(1), m.end(1)), NotePhraseTranslatorMessages.TIEN.formatted(s.substring(m.start(1), m.end(1)))))
                if (organizer.lookup(uid, PersonalItemKind.BILL, title).isPresent()) return PhraseStep.as(NotePhraseTranslatorCommands.DA_DONG.formatted(title));
        }
        m = NotePhraseTranslatorPatterns.DU_AN_TIEN_DO.matcher(f);
        if (m.matches() && organizer.lookup(uid, PersonalItemKind.PROJECT, s.substring(m.start(1), m.end(1))).isPresent()) return PhraseStep.as(NotePhraseTranslatorCommands.TIEN_DO_DU_AN.formatted(s.substring(m.start(1), m.end(1))));
        if (NotePhraseTranslatorPatterns.CON_NHUNG_VIEC_GI.matcher(f).matches()) return PhraseStep.as(NotePhraseTranslatorCommands.CON_VIEC_NAO);
        m = NotePhraseTranslatorPatterns.MUON_DINH_CAN_DE.matcher(f);
        if (m.matches()) return PhraseStep.as(NotePhraseTranslatorCommands.MUC_TIEU_TRONG_THANG.formatted(s.substring(m.start(2), m.end(2)), EverydayText.compact(s.substring(m.start(1), m.end(1))), m.group(3)));
        m = NotePhraseTranslatorPatterns.BO_GOP_THEM_DUT.matcher(f);
        if (m.matches()) return PhraseStep.as(NotePhraseTranslatorCommands.GOP_VAO_QUY.formatted(EverydayText.compact(s.substring(m.start(1), m.end(1))), s.substring(m.start(2))));
        m = NotePhraseTranslatorPatterns.QUY_DUOC_CO_DANG.matcher(f);
        if (m.matches()) return PhraseStep.as(NotePhraseTranslatorCommands.TIEN_DO_QUY.formatted(s.substring(m.start(1), m.end(1))));
        m = NotePhraseTranslatorPatterns.TAO_LAP_BAT_DAU.matcher(f);
        if (m.matches()) return PhraseStep.as(NotePhraseTranslatorCommands.THEO_DOI_THOI_QUEN.formatted(s.substring(m.start(1), m.end(1))));
        m = Pattern.compile("^(?:hom nay|nay|bua nay)(?: " + EverydayTextPatterns.ME.strip() + ")? ?(?:da )?(.+?)(?: xong)?(?: roi)?$").matcher(f);
        if (m.matches() && organizer.lookup(uid, PersonalItemKind.HABIT, s.substring(m.start(1), m.end(1))).isPresent()) return PhraseStep.as(NotePhraseTranslatorCommands.HOM_NAY_DA.formatted(s.substring(m.start(1), m.end(1))));
        m = NotePhraseTranslatorPatterns.DUOC_MAY_BAO_NHIEU.matcher(f);
        if (m.matches() && organizer.lookup(uid, PersonalItemKind.HABIT, s.substring(m.start(1), m.end(1))).isPresent()) return PhraseStep.as(NotePhraseTranslatorCommands.THONG_KE_THOI_QUEN);
        // Sinh nhật, liên hệ
        m = NotePhraseTranslatorPatterns.SINH_NHAT_LA_KHI.matcher(f);
        if (m.matches()) return PhraseStep.as(NotePhraseTranslatorCommands.SINH_NHAT_NGAY_NAO.formatted(s.substring(0, m.end(1))));
        m = NotePhraseTranslatorPatterns.CON_BAO_NHIEU_MAY.matcher(f);
        if (m.matches()) return PhraseStep.as(NotePhraseTranslatorCommands.CON_BAO_LAU_DEN_SINH.formatted(s.substring(m.start(1))));
        if (NotePhraseTranslatorPatterns.THANG_NAY_SAU_TOI.matcher(f).matches()) return PhraseStep.as(NotePhraseTranslatorCommands.DANH_SACH_SINH_NHAT);
        m = NotePhraseTranslatorPatterns.NOTEBOOK_PATTERN_2_30_LA_AI.matcher(f);
        if (m.matches()) {
            var id = organizer.lookup(uid, PersonalItemKind.CONTACT, s.substring(m.start(1), m.end(1)));
            if (id.isPresent()) return PhraseStep.as(NotePhraseTranslatorCommands.XEM_MUC.formatted(id.get()));
        }
        // Chuyến đi
        if (NotePhraseTranslatorPatterns.VE_TOI_NHA_DEN.matcher(f).matches()) return PhraseStep.as(NotePhraseTranslatorCommands.KET_THUC_CHUYEN);
        m = NotePhraseTranslatorPatterns.SAP_CHUAN_BI_DI.matcher(f);
        if (m.matches()) return PhraseStep.as(NotePhraseTranslatorCommands.BAT_DAU_CHUYEN.formatted(s.substring(m.start(1), m.end(1))));
        // Ghi chú không có từ "lưu"
        if (NotePhraseTranslatorPatterns.BAO_HANH_HAN_DUNG.matcher(low).matches() && !NotePhraseTranslatorPatterns.GI_NAO_MAY_BAO.matcher(f).matches()
                && !NotePhraseTranslatorPatterns.LA_GI_DAU_HET.matcher(f).matches() && !ChatLanguage.password(s))
            return PhraseStep.as("ghi: " + s);
        // "mã cửa là 1234": con số này không phải tiền
        if (NotePhraseTranslatorPatterns.MA_SO_CUA_CONG.matcher(low).matches() && !MoneyMention.has(f))
            return PhraseStep.as("ghi: " + s);
        if (NotePhraseTranslatorPatterns.MAT_KHAU_DE_GHI.matcher(low).matches() && !NotePhraseTranslatorPatterns.DAU.matcher(f).matches()) return PhraseStep.as("ghi: " + s);
        m = NotePhraseTranslatorPatterns.CHO_MINH_TOI_XIN.matcher(f);
        if (m.matches()) {
            int g = m.group(1) != null ? 1 : 2;
            return PhraseStep.as("/tim " + s.substring(m.start(g), m.end(g)));
        }
        return null;
    }
}
