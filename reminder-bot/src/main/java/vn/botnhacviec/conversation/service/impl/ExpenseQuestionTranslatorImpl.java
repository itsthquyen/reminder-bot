package vn.botnhacviec.conversation.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.common.constants.TalkTimeouts;
import vn.botnhacviec.conversation.constants.EverydayTextPatterns;
import vn.botnhacviec.conversation.constants.ExpenseQuestionTranslatorCommands;
import vn.botnhacviec.conversation.constants.ExpenseQuestionTranslatorMessages;
import vn.botnhacviec.conversation.constants.ExpenseQuestionTranslatorPatterns;
import vn.botnhacviec.conversation.constants.RecentKind;
import vn.botnhacviec.conversation.constants.TopicKind;
import vn.botnhacviec.conversation.dto.PhraseStep;
import vn.botnhacviec.conversation.dto.RecentItem;
import vn.botnhacviec.conversation.service.ConversationMemoryService;
import vn.botnhacviec.conversation.service.ExpenseQuestionTranslator;
import vn.botnhacviec.conversation.utils.EverydayText;
import vn.botnhacviec.conversation.utils.MoneyMention;
import vn.botnhacviec.expense.service.ExpenseConversationService;
import vn.botnhacviec.expense.service.ExpenseReportService;
import vn.botnhacviec.expense.service.FinanceFocusService;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.user.domain.AppUser;

import java.time.*;
import java.util.*;
import java.util.regex.Pattern;

@Service
public class ExpenseQuestionTranslatorImpl implements ExpenseQuestionTranslator {

    private final ExpenseConversationService spending;
    private final FinanceFocusService financeFocusService;
    private final ExpenseReportService expenseReportService;
    private final ConversationMemoryService conversationMemoryService;
    private final TimeProvider time;

    public ExpenseQuestionTranslatorImpl(
            ExpenseConversationService spending, FinanceFocusService financeFocusService, ExpenseReportService expenseReportService,
            ConversationMemoryService conversationMemoryService,
            TimeProvider time) {
        this.spending = spending;
        this.financeFocusService = financeFocusService;
        this.expenseReportService = expenseReportService;
        this.conversationMemoryService = conversationMemoryService;
        this.time = time;
    }

    @Override
    public PhraseStep questions(AppUser user, long account, String s, String f, String low, LocalDate today) {
        long uid = user.getId();
        if (MoneyMention.has(f) || ExpenseQuestionTranslatorPatterns.NHAC_GHI_CHU_LUU.matcher(f).matches()) return null;
        String when = EverydayText.period(f, today);
        // Ngân sách
        String category = spending.categoryIn(f);
        if (ExpenseQuestionTranslatorPatterns.CON_DUOC_TIEU_XAI.matcher(f).matches() || ExpenseQuestionTranslatorPatterns.CON_LAI_BAO_NHIEU.matcher(f).matches() && category != null)
            return PhraseStep.as(category == null ? ExpenseQuestionTranslatorCommands.NGAN_SACH : ExpenseQuestionTranslatorCommands.NGAN_SACH_CON_BAO_NHIEU.formatted(category));
        if (ExpenseQuestionTranslatorPatterns.QUA_TAY_VUNG_TIEU.matcher(f).matches() && ExpenseQuestionTranslatorPatterns.KHONG_CHUA_KO.matcher(f).matches()) return PhraseStep.as("/taichinh");
        // Chuyến đi
        if (ExpenseQuestionTranslatorPatterns.TONG_CHI_CA_CHUYEN.matcher(f).matches()) return PhraseStep.as(ExpenseQuestionTranslatorCommands.TONG_CHI_CHUYEN_NAY);
        if (ExpenseQuestionTranslatorPatterns.CAC_MAY_NHUNG_CHUYEN.matcher(f).matches()) return PhraseStep.as(ExpenseQuestionTranslatorCommands.DANH_SACH_CHUYEN);
        // Ví
        if (ExpenseQuestionTranslatorPatterns.VI_NAO_CAI_CON.matcher(f).matches()) return PhraseStep.as(ExpenseQuestionTranslatorCommands.DANH_SACH_VI);
        for (String wallet : spending.walletNames(uid))
            if (f.matches("(?:vi )?" + Pattern.quote(ChatLanguage.fold(wallet)) + " con(?: lai)? " + EverydayTextPatterns.HOW_MUCH + "|(?:con|the|vay) (?:vi )?" + Pattern.quote(ChatLanguage.fold(wallet)) + "(?: thi sao| sao| the nao)?")) return PhraseStep.as(ExpenseQuestionTranslatorCommands.VI_CON_BAO_NHIEU.formatted(wallet));
        // Nợ
        if (ExpenseQuestionTranslatorPatterns.NHUNG_AI_VAN_CON.matcher(f).matches()) return PhraseStep.as(ExpenseQuestionTranslatorCommands.AI_NO_TOI);
        if (ExpenseQuestionTranslatorPatterns.NO_NAN_CONG_TINH.matcher(f).matches()) return PhraseStep.as(ExpenseQuestionTranslatorCommands.CONG_NO);
        if (ExpenseQuestionTranslatorPatterns.KHOAN_CAI_MON_NO.matcher(f).matches()) {
            var all = financeFocusService.balances(uid);
            if (all.size() == 1) return PhraseStep.as(all.getFirst().receivable() ? ExpenseQuestionTranslatorCommands.CON_NO_TOI_BAO_NHIEU.formatted(all.getFirst().name()) : ExpenseQuestionTranslatorCommands.TOI_CON_NO_BAO_NHIEU.formatted(all.getFirst().name()));
            return PhraseStep.as(ExpenseQuestionTranslatorCommands.CONG_NO);
        }
        // Vừa nói chuyện chi tiêu thì "hôm nay bao nhiêu" là hỏi tổng chi
        if (!when.isEmpty() && RecentKind.EXPENSE.equals(conversationMemoryService.recent(account).last()) && ExpenseQuestionTranslatorPatterns.THE_VAY_CON_HOM.matcher(f).matches()) return PhraseStep.as(ExpenseQuestionTranslatorCommands.TONG_CHI.formatted(when));
        // Khoản lớn nhất, trung bình
        if (ExpenseQuestionTranslatorPatterns.KHOAN_MUC_CAI_THU.matcher(f).matches())
            return biggest(uid, account, when.isEmpty() ? ExpenseQuestionTranslatorMessages.THANG_NAY : when, today);
        if (ExpenseQuestionTranslatorPatterns.TRUNG_BINH_QUAN_TIEU.matcher(f).matches()) return PhraseStep.say(expenseReportService.average(uid, today));
        if (ExpenseQuestionTranslatorPatterns.CHI_TIEU_THANG_NAY.matcher(f).matches())
            return PhraseStep.as(ExpenseQuestionTranslatorCommands.THANG_NAY_TOI_TIEU_NHIEU);
        if (ExpenseQuestionTranslatorPatterns.CHO_MINH_TOI_XEM.matcher(f).matches()) return PhraseStep.as("thu chi " + when);
        if (ExpenseQuestionTranslatorPatterns.CHO_MINH_TOI_XEM_2.matcher(f).matches() && !when.isEmpty()
                || ExpenseQuestionTranslatorPatterns.HOM_NAY_QUA_KIA.matcher(f).matches()) return PhraseStep.as(ExpenseQuestionTranslatorCommands.CHI_TIET_THU.formatted(when));
        if (ExpenseQuestionTranslatorPatterns.DOT_XAI_TIEU_NUONG.matcher(f).matches() && category == null
                && !ExpenseQuestionTranslatorPatterns.THU_KIEM_LUONG_NO.matcher(f).matches()) return PhraseStep.as(ExpenseQuestionTranslatorCommands.TONG_CHI.formatted((when.isEmpty() ? ExpenseQuestionTranslatorMessages.HOM_NAY : when)));
        return null;
    }

    @Override
    public PhraseStep biggest(long uid, long account, String when, LocalDate today) {
        var id = expenseReportService.largestId(uid, when, today);
        var old = conversationMemoryService.recent(account);
        id.ifPresent(x -> conversationMemoryService.remember(account, new RecentItem(old.reminder(), x, old.note(), RecentKind.EXPENSE, time.now().getEpochSecond()), TalkTimeouts.RECENT_ITEM_SECONDS));
        conversationMemoryService.topic(account, TopicKind.EXPENSE_REPORT, when);
        return PhraseStep.say(expenseReportService.largest(uid, when, today));
    }
}
