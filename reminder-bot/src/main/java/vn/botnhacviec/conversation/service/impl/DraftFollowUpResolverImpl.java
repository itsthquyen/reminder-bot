package vn.botnhacviec.conversation.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.conversation.service.DraftFollowUpResolver;
import vn.botnhacviec.conversation.constants.ConversationLimits;
import vn.botnhacviec.conversation.constants.ConversationWords;
import vn.botnhacviec.conversation.constants.FollowUpTextPatterns;
import vn.botnhacviec.conversation.constants.MoneyFollowUpResolverCommands;
import vn.botnhacviec.conversation.constants.MoneyFollowUpResolverMessages;
import vn.botnhacviec.conversation.constants.MoneyFollowUpResolverPatterns;
import vn.botnhacviec.conversation.dto.PhraseStep;
import vn.botnhacviec.conversation.service.ConversationMemoryService;
import vn.botnhacviec.conversation.utils.EverydayText;
import vn.botnhacviec.conversation.utils.FollowUpText;
import vn.botnhacviec.expense.dto.EntryView;
import vn.botnhacviec.expense.service.ExpenseConversationService;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.language.utils.TextNormalizer;
import java.util.List;

@Service
public class DraftFollowUpResolverImpl implements DraftFollowUpResolver {

    private final ExpenseConversationService spending;
    private final ConversationMemoryService conversationMemoryService;

    public DraftFollowUpResolverImpl(ExpenseConversationService spending, ConversationMemoryService conversationMemoryService) {
        this.spending = spending;
        this.conversationMemoryService = conversationMemoryService;
    }

    // ------------------------------------------------------------------ bản nháp nhiều khoản

    private static final FollowUpText.Words YES = FollowUpText.Words.of(FollowUpTextPatterns.BASE, MoneyFollowUpResolverMessages.LUU_GHI_DUNG_CHUAN_CHOT);

    @Override
    public PhraseStep draft(long uid, long account, String s, String g, String f) {
        var lines = spending.draft(uid, account);
        if (lines.isEmpty()) return null;
        boolean plain = FollowUpText.plain(s);
        String spoken = FollowUpText.spokenMoney(s), m = ChatLanguage.fold(spoken);
        var amount = MoneyFollowUpResolverPatterns.DRAFT_PATTERN.matcher(m);
        if (amount.find()) {
            String value = EverydayText.compact(spoken.substring(amount.start(1), amount.end(1)));
            String rest = spoken.substring(0, amount.start(1)) + " " + spoken.substring(amount.end(1));
            int row = row(lines, rest, plain);
            if (row >= 0) return new PhraseStep(null, spending.editDraft(uid, account, row, spending.value(value)));
            String label = String.join(" ", FollowUpText.left(rest,
                    FollowUpText.Words.of(FollowUpTextPatterns.BASE, MoneyFollowUpResolverMessages.THEM_QUEN_CA_CONG_MON), plain));
            if (MoneyFollowUpResolverPatterns.THEM_QUEN_CON_NUA.matcher(m).matches() && !label.isEmpty()
                    && label.split(" ").length <= ConversationLimits.MAX_LABEL_WORDS)
                return new PhraseStep(null, spending.addToDraft(uid, account, label, spending.value(value)));
            return null;
        }
        var bare = MoneyFollowUpResolverPatterns.DRAFT_PATTERN_2.matcher(g);
        if (bare.matches() && row(lines, bare.group(1), plain) >= 0
                && FollowUpText.left(s.substring(bare.end(2)), FollowUpText.Words.of(FollowUpTextPatterns.BASE), plain).isEmpty())
            return new PhraseStep(null, spending.editDraft(uid, account, row(lines, bare.group(1), plain), Long.parseLong(bare.group(2)) * 1000));
        if (MoneyFollowUpResolverPatterns.BO_XOA_KHONG_CO.matcher(g).matches()) {
            int row = row(lines, MoneyFollowUpResolverPatterns.BO_XOA_KHONG_CO_2.matcher(s).replaceAll(" "), plain);
            if (row >= 0) return new PhraseStep(null, spending.editDraft(uid, account, row, 0));
        }
        if (MoneyFollowUpResolverPatterns.YES_WORD.matcher(g).matches() && !MoneyFollowUpResolverPatterns.NO_WORD.matcher(f).matches()
                && FollowUpText.left(s, YES, plain).isEmpty()) return approve(uid, account);
        if (MoneyFollowUpResolverPatterns.NO_WORD.matcher(f).matches()
                && FollowUpText.left(s, FollowUpText.Words.of(FollowUpTextPatterns.BASE,
                MoneyFollowUpResolverMessages.LUU_GHI_HUY_KHONG_KO), plain)
                .isEmpty()) return PhraseStep.as(MoneyFollowUpResolverCommands.HUY);
        return null;
    }

    private PhraseStep approve(long uid, long account) {
        var saved = spending.approveBatch(uid, account);
        if (saved.isEmpty()) return null;
        conversationMemoryService.touchedBatch(uid, account, saved.get());
        return PhraseStep.say(saved.get());
    }

    /** Dòng của bản nháp mà cụm này nói tới, -1 nếu không rõ. */
    private static int row(List<EntryView> lines, String text, boolean plain) {
        String f = ChatLanguage.fold(text);
        var at = MoneyFollowUpResolverPatterns.DONG_CAI_KHOAN_MON.matcher(f);
        if (at.find()) {
            int i = switch (at.group(1)) { case ConversationWords.DAU_TIEN, ConversationWords.DAU,
                    ConversationWords.NHAT -> 1;
                    case ConversationWords.HAI -> 2;
                    case ConversationWords.BA -> 3;
                    case ConversationWords.BON -> 4;
                    case ConversationWords.CUOI -> lines.size(); default -> Integer.parseInt(at.group(1)); };
            return i >= 1 && i <= lines.size() ? i - 1 : -1;
        }
        String key = TextNormalizer.fold(String.join(" ", FollowUpText.left(text, FollowUpText.MONEY_FILL, plain)));
        if (key.isEmpty()) return -1;
        int hit = -1;
        for (int i = 0; i < lines.size(); i++) if ((" " + ChatLanguage.fold(lines.get(i).label()) + " ").contains(" " + key + " ")) {
            if (hit >= 0) return -1;
            hit = i;
        }
        return hit;
    }
}
