package vn.botnhacviec.conversation.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.common.dto.Decision;
import vn.botnhacviec.conversation.constants.FollowUpTextPatterns;
import vn.botnhacviec.conversation.constants.MoneyFollowUpResolverCommands;
import vn.botnhacviec.conversation.constants.MoneyFollowUpResolverMessages;
import vn.botnhacviec.conversation.constants.MoneyFollowUpResolverPatterns;
import vn.botnhacviec.conversation.dto.MoneyFollowUp;
import vn.botnhacviec.conversation.dto.PhraseStep;
import vn.botnhacviec.conversation.service.ConversationMemoryService;
import vn.botnhacviec.conversation.service.RecentEntryEditService;
import vn.botnhacviec.conversation.utils.EverydayText;
import vn.botnhacviec.conversation.utils.FollowUpText;
import vn.botnhacviec.conversation.utils.MoneyMention;
import vn.botnhacviec.expense.dto.EntryView;
import vn.botnhacviec.expense.service.ExpenseConversationService;
import vn.botnhacviec.expense.service.ExpenseEntryService;
import vn.botnhacviec.expense.service.FinanceFocusService;
import vn.botnhacviec.language.utils.ChatLanguage;
import java.util.Comparator;
import java.util.List;

@Service
public class RecentEntryEditServiceImpl implements RecentEntryEditService {

    private final ExpenseConversationService spending;
    private final FinanceFocusService financeFocusService;
    private final ExpenseEntryService expenseEntryService;
    private final ConversationMemoryService conversationMemoryService;

    public RecentEntryEditServiceImpl(ExpenseConversationService spending, FinanceFocusService financeFocusService,
            ExpenseEntryService expenseEntryService, ConversationMemoryService conversationMemoryService) {
        this.spending = spending;
        this.financeFocusService = financeFocusService;
        this.expenseEntryService = expenseEntryService;
        this.conversationMemoryService = conversationMemoryService;
    }

    private static final FollowUpText.Words DAY_FILL =
            FollowUpText.Words.of(FollowUpTextPatterns.BASE, FollowUpTextPatterns.CHANGE,
            MoneyFollowUpResolverMessages.KHOAN_CUA_VAO_NGAY_MUA);

    @Override
    public Decision<PhraseStep> anotherDay(MoneyFollowUp turn) {
        // “Ghi như hôm qua” là ghi thêm khoản mới giống hôm qua, không phải dời khoản này về hôm qua
        if (MoneyFollowUpResolverPatterns.SAME_AS_A_DAY.matcher(turn.rf).matches()) return Decision.next();
        var past = MoneyFollowUpResolverPatterns.HOM_QUA_HQUA_WA.matcher(turn.g);
        if (turn.live && !(turn.talking && MoneyFollowUpResolverPatterns.CON_THE_VAY_VA.matcher(turn.rf).matches())
                && !MoneyFollowUpResolverPatterns.CON_THE_VAY_THI.matcher(turn.rf).matches() && past.find() && !past.find(past.end())) {
            past.find(0);
            String rest = turn.s.substring(0, past.start()) + " " + turn.s.substring(past.end());
            boolean all = MoneyFollowUpResolverPatterns.CA_HAI_2_BA.matcher(ChatLanguage.fold(rest)).matches();
            if (FollowUpText.left(MoneyFollowUpResolverPatterns.CA_HAI_BA_BON.matcher(rest).replaceAll(" "), DAY_FILL, turn.plain).isEmpty()) {
                String word = MoneyFollowUpResolverPatterns.NGAY.matcher(MoneyFollowUpResolverPatterns.HQUA_HOM_WA_QUA.matcher(past.group())
                        .replaceFirst("hom qua")).replaceFirst("");
                var date = EverydayText.pastDay(MoneyFollowUpResolverPatterns.DAY_NUMBER.matcher(word).matches()
                        ? word + "/" + turn.today.getMonthValue() : word, turn.today);
                if (date == null) return Decision.of(PhraseStep.say(MoneyFollowUpResolverMessages.NGAY_CHI_KHONG_HOP_LE));
                String shown = date.equals(turn.today.minusDays(1)) ? MoneyFollowUpResolverMessages.HOM_QUA : date.getDayOfMonth() + "/" + date.getMonthValue();
                var together = turn.batch.size() > 1 ? turn.batch : all ? turn.latest.stream().limit(2).toList() : List.<EntryView>of();
                if (all && together.size() > 1) {
                    together.forEach(e -> expenseEntryService.moveEntry(turn.uid, e.id(), date));
                    return Decision.of(PhraseStep.say(MoneyFollowUpResolverMessages.DA_CHUYEN_KHOAN_SANG_NGAY.formatted(together.size(),
                            EverydayText.DAY.format(date), EverydayText.labels(together.stream()
                            .sorted(Comparator.comparingLong(EntryView::id)).toList()))));
                }
                if (turn.current == null || turn.batch.size() > 1 && turn.batch.contains(turn.current)) return Decision.of(null);
                return Decision.of(financeFocusService.entryFocus(turn.uid, turn.account) == turn.current.id()
                        ? PhraseStep.as(MoneyFollowUpResolverCommands.KHOAN_NAY_LA.formatted(shown))
                        : PhraseStep.say(expenseEntryService.moveEntry(turn.uid, turn.current.id(), date)));
            }
        }
        // Xóa
        return Decision.next();
    }

    @Override
    public Decision<PhraseStep> changeCurrent(MoneyFollowUp turn) {
        if (!turn.live) return Decision.of(null);
        if (turn.current != null) {
            if (MoneyFollowUpResolverPatterns.CAI_KHOAN_NAY_DO.matcher(turn.g).matches()
                    || MoneyFollowUpResolverPatterns.MINH_NHAN_DUOC_THU.matcher(turn.rf).matches())
                return Decision.of(PhraseStep.say(expenseEntryService.flipEntry(turn.uid, turn.current.id(), true)));
            var rename = MoneyFollowUpResolverPatterns.DOI_SUA_GHI_DAT.matcher(turn.rf);
            if (rename.matches()
                    && !MoneyMention.has(rename.group(1)))
                        return Decision.of(PhraseStep.as(MoneyFollowUpResolverCommands.SUA_KHOAN_THANH.formatted(turn.current.id(),
                                turn.raw.strip().substring(rename.start(1), rename.end(1)))));
            var remark = MoneyFollowUpResolverPatterns.THEM_GHI_CHU_LA.matcher(turn.rf);
            if (remark.matches()
                    && !MoneyMention.has(remark.group(1)))
                        return Decision.of(PhraseStep.as(MoneyFollowUpResolverCommands.SUA_KHOAN_THANH_2.formatted(turn.current.id(),
                                turn.current.label(), turn.raw.strip().substring(remark.start(1), remark.end(1)))));
            var tag = MoneyFollowUpResolverPatterns.XEP_CHUYEN_CHO_PHAN.matcher(turn.g);
            if (tag.matches()) {
                String category = spending.exactCategory(tag.group(1));
                if (category != null) return Decision.of(financeFocusService.entryFocus(turn.uid, turn.account) == turn.current.id()
                        ? PhraseStep.as(MoneyFollowUpResolverCommands.KHOAN_NAY_LA.formatted(category))
                        : PhraseStep.say(expenseEntryService.tagEntry(turn.uid, turn.current.id(), category)));
            }
            // "thêm ly nữa": mua thêm đúng món đó
            if (MoneyFollowUpResolverPatterns.THEM_LAN_NUA_HET.matcher(turn.g).matches() && spending.categoryIn(turn.g) == null
                    && !MoneyFollowUpResolverPatterns.HAS_TWO_DIGITS.matcher(turn.g).matches()
                    && FollowUpText.left(turn.s, FollowUpText.Words.of(FollowUpTextPatterns.BASE,
                    MoneyFollowUpResolverMessages.THEM_MOT_1_CAI_LY), turn.plain).isEmpty()
                    && !MoneyFollowUpResolverPatterns.THOI_THEM_LAI_DI.matcher(turn.g).matches())
                return Decision.of(PhraseStep.as((turn.current.income() ? "thu " : "chi ") + turn.current.label() + " " + turn.current.amount() + "đ"));
        }
        return Decision.next();
    }

    @Override
    public Decision<PhraseStep> askWhat(MoneyFollowUp turn) {
        if (turn.current != null && MoneyFollowUpResolverPatterns.GHI_SAI_NHAM_LON.matcher(turn.g).matches())
            return Decision.of(conversationMemoryService.awaitAmount(turn.account,
                    MoneyFollowUpResolverMessages.KHOAN_DANG_LA_DUNG_BAO.formatted(turn.current.label(),
                    EverydayText.money(turn.current.amount())), turn.current.id()));
        if (MoneyFollowUpResolverPatterns.THU_TRU_CHI_CON.matcher(turn.g)
                .matches()) return Decision.of(PhraseStep.as(MoneyFollowUpResolverCommands.CON_BAO_NHIEU_TIEN));
        // Hỏi tổng ngay sau khi ghi
        if (spending.categoryIn(turn.g) == null && !MoneyFollowUpResolverPatterns.TONG_CHI_TAT_CA.matcher(turn.g).matches()
                && MoneyFollowUpResolverPatterns.BAO_NHIEU_NHIU_BN.matcher(turn.g).matches()
                && FollowUpText.left(turn.s, FollowUpText.Words.of(FollowUpTextPatterns.BASE,
                MoneyFollowUpResolverMessages.TONG_CONG_BAO_NHIEU_NHIU), turn.plain).isEmpty())
            return Decision.of(PhraseStep.as(MoneyFollowUpResolverCommands.TONG_CHI_HOM_NAY));
        return Decision.of(null);
    }
}
