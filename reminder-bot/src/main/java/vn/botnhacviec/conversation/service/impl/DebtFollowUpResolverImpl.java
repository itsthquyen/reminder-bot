package vn.botnhacviec.conversation.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.conversation.constants.DebtFollowUpResolverCommands;
import vn.botnhacviec.conversation.constants.DebtFollowUpResolverMessages;
import vn.botnhacviec.conversation.constants.DebtFollowUpResolverPatterns;
import vn.botnhacviec.conversation.constants.FollowUpTextMessages;
import vn.botnhacviec.conversation.constants.FollowUpTextPatterns;
import vn.botnhacviec.conversation.constants.RecentKind;
import vn.botnhacviec.conversation.dto.ChoiceOption;
import vn.botnhacviec.conversation.dto.PhraseStep;
import vn.botnhacviec.conversation.dto.RecentItem;
import vn.botnhacviec.conversation.service.ChoicePromptService;
import vn.botnhacviec.conversation.service.DebtFollowUpResolver;
import vn.botnhacviec.conversation.service.EverydayPhraseService.*;
import vn.botnhacviec.conversation.utils.EverydayText;
import vn.botnhacviec.conversation.utils.FollowUpText;
import vn.botnhacviec.expense.dto.DebtBalance;
import vn.botnhacviec.expense.service.ExpenseConversationService;
import vn.botnhacviec.expense.service.FinanceFocusService;
import vn.botnhacviec.language.utils.ChatLanguage;

import java.time.*;
import java.util.*;
import java.util.regex.Pattern;

@Service
public class DebtFollowUpResolverImpl implements DebtFollowUpResolver {

    // ------------------------------------------------------------------ nợ

    private static final FollowUpText.Words PAY = FollowUpText.Words.of(FollowUpTextPatterns.BASE, DebtFollowUpResolverMessages.NO_HAN_ONG_CO_ANH);
    private static final FollowUpText.Words MORE = FollowUpText.Words.of(FollowUpTextPatterns.BASE, DebtFollowUpResolverMessages.NO_HAN_ONG_CO_HO);

    /** Sửa sổ nợ luôn có bước xác nhận, nên lời còn ngờ ngợ cũng nhận. */
    private static final FollowUpText.Words GUESSING = FollowUpText.Words.of(FollowUpTextPatterns.BASE, FollowUpTextPatterns.CHANGE, FollowUpTextMessages.KHOAN_TIEN_SO_HET_TONG, DebtFollowUpResolverMessages.GUESSING);

    private final ExpenseConversationService spending;
    private final FinanceFocusService financeFocusService;
    private final ChoicePromptService choices;

    public DebtFollowUpResolverImpl(ExpenseConversationService spending, FinanceFocusService financeFocusService, ChoicePromptService choices) {
        this.choices = choices;
        this.spending = spending;
        this.financeFocusService = financeFocusService;
    }

    /** “Sửa thành 90k” khi sổ có nhiều người mà chưa rõ đang nói về ai: đưa tên cho bấm, không đoán. */
    private PhraseStep whose(long uid, long account, String s, boolean plain) {
        String spoken = FollowUpText.spokenMoney(s);
        var amount = DebtFollowUpResolverPatterns.DEBT_PATTERN.matcher(ChatLanguage.fold(spoken));
        var open = financeFocusService.balances(uid);
        if (open.isEmpty() || !amount.find() || !FollowUpText.marked(s) || EverydayText.bareAmount(s)) return null;
        String value = EverydayText.compact(spoken.substring(amount.start(1), amount.end(1)));
        if (!FollowUpText.left(spoken.substring(0, amount.start(1)) + " " + spoken.substring(amount.end(1)), FollowUpText.MONEY_FILL, plain).isEmpty()) return null;
        return new PhraseStep(null, choices.ask(account, DebtFollowUpResolverMessages.WHOSE_DEBT.formatted(value), null, open.stream().limit(DebtFollowUpResolverMessages.MOST_NAMES)
                .map(d -> new ChoiceOption(d.name() + " · " + EverydayText.money(d.amount()), (d.receivable() ? DebtFollowUpResolverCommands.NO_TOI : DebtFollowUpResolverCommands.TOI_NO).formatted(d.name(), value))).toArray(ChoiceOption[]::new)));
    }

    @Override
    public PhraseStep debt(long uid, long account, RecentItem recent, String s, String g, LocalDateTime now) {
        if (financeFocusService.awaiting(uid, account)) return null;
        // “Khoản nợ lúc nãy là 250k”: gọi đích danh thì đã rẽ sang chuyện khác vẫn sửa được
        var called = DebtFollowUpResolverPatterns.THE_DEBT.matcher(s);
        if (called.lookingAt() && called.end() < s.length()) {
            s = s.substring(called.end()).strip();
            g = ChatLanguage.fold(s);
        } else if (!RecentKind.DEBT.equals(recent.last())) return null;
        if (financeFocusService.balances(uid).stream().anyMatch(DebtBalance::receivable) && DebtFollowUpResolverPatterns.CON_NHUNG_AI_NUA.matcher(g).matches()) return PhraseStep.as(DebtFollowUpResolverCommands.AI_NO_TOI);
        var last = financeFocusService.lastBalance(uid, account).orElse(null);
        boolean plain = FollowUpText.plain(s);
        if (last == null) return whose(uid, account, s, plain);
        String who = last.name(), spoken = FollowUpText.spokenMoney(s), m = ChatLanguage.fold(spoken);
        // "thứ 6 nhắc mình đòi nó": bot phải nhớ "nó" là ai
        if (DebtFollowUpResolverPatterns.NHAC.matcher(g).matches()) {
            var ask = DebtFollowUpResolverPatterns.NHAC_MINH_TOI_TUI.matcher(g);
            if (ask.matches()) return PhraseStep.as(s.substring(0, ask.end(1)).strip() + " " + s.substring(ask.start(2), ask.end(2)) + " " + (ask.group(2).equals("tra") ? "" : DebtFollowUpResolverCommands.NO) + who + " " + last.amount() / 1000 + "k");
            return null;
        }
        var amount = DebtFollowUpResolverPatterns.DEBT_PATTERN.matcher(m);
        if (amount.find()) {
            String value = EverydayText.compact(spoken.substring(amount.start(1), amount.end(1)));
            String rest = spoken.substring(0, amount.start(1)) + " " + spoken.substring(amount.end(1));
            if (amount.find()) return null;
            String rf = ChatLanguage.fold(rest);
            if (DebtFollowUpResolverPatterns.DA_VUA_MOI_NHAN.matcher(g).matches() || DebtFollowUpResolverPatterns.NHAM_LON_SAI_LUC.matcher(rf).matches() && financeFocusService.lastDebtWasPayment(uid, account)) return null;
            if (DebtFollowUpResolverPatterns.VAY_MUON_LAY_THEM.matcher(rf).matches() || last.receivable() && DebtFollowUpResolverPatterns.THEM.matcher(rf).matches() && FollowUpText.left(rest, MORE, plain).isEmpty())
                return PhraseStep.as(last.receivable() ? DebtFollowUpResolverCommands.CHO_VAY_THEM.formatted(who, value) : DebtFollowUpResolverCommands.VAY_THEM.formatted(who, value));
            if (DebtFollowUpResolverPatterns.TRA_DUA_GUI_CHUYEN.matcher(rf).matches() && FollowUpText.left(rest, PAY, plain).isEmpty())
                return PhraseStep.as(last.receivable() ? DebtFollowUpResolverCommands.TRA_TOI.formatted(who, value) : DebtFollowUpResolverCommands.DA_TRA.formatted(who, value));
            if (FollowUpText.left(rest, GUESSING, plain).isEmpty() && !financeFocusService.lastDebtWasPayment(uid, account))
                return PhraseStep.as(last.receivable() ? DebtFollowUpResolverCommands.NO_TOI.formatted(who, value) : DebtFollowUpResolverCommands.TOI_NO.formatted(who, value));
            // "Hoa cũng vay 300k", "còn Hoa 300k"
            var other = FollowUpText.left(rest, FollowUpText.Words.of(FollowUpTextPatterns.BASE, DebtFollowUpResolverMessages.CUNG_NUA_VAY_MUON_CA), plain);
            if (!other.isEmpty() && other.size() <= 3 && DebtFollowUpResolverPatterns.CUNG_NUA_CON_THI.matcher(rf).matches() && last.receivable()) {
                String name = String.join(" ", other);
                var original = Pattern.compile("(?iu)" + Pattern.quote(name)).matcher(rest);
                if (original.find() && Character.isUpperCase(original.group().charAt(0))) return PhraseStep.as(DebtFollowUpResolverCommands.MUON_TOI.formatted(original.group(), value));
            }
            return null;
        }
        String unnamed = ChatLanguage.fold(s).equals(ChatLanguage.fold(who)) ? s : Pattern.compile("(?iuU)(?<!\\p{L})cho " + Pattern.quote(who) + "(?!\\p{L})").matcher(s).replaceFirst("");
        if (DebtFollowUpResolverPatterns.TRA_DUA_GUI_CHUYEN_2.matcher(g).matches() && DebtFollowUpResolverPatterns.HET_DU_XONG_ROI.matcher(g).matches() && !DebtFollowUpResolverPatterns.CHUA_KHONG_MAI_SE.matcher(g).matches()
                && FollowUpText.left(unnamed, FollowUpText.Words.of(FollowUpTextPatterns.BASE, DebtFollowUpResolverMessages.NO_HAN_ONG_CO_HO_2), plain).isEmpty())
            return PhraseStep.as(last.receivable() ? DebtFollowUpResolverCommands.TRA_TOI_2.formatted(who, last.amount()) : DebtFollowUpResolverCommands.DA_TRA_HET_NO.formatted(who));
        if (DebtFollowUpResolverPatterns.BAO_NHIEU_NHIU_MAY.matcher(g).matches() && FollowUpText.left(s, FollowUpText.Words.of(FollowUpTextPatterns.BASE, DebtFollowUpResolverMessages.NO_HAN_ONG_CO_HO_3), plain).isEmpty() && !DebtFollowUpResolverPatterns.MOI_NGUOI_TONG_CONG.matcher(g).matches())
            return PhraseStep.as(last.receivable() ? DebtFollowUpResolverCommands.CON_NO_TOI_BAO_NHIEU.formatted(who) : DebtFollowUpResolverCommands.TOI_CON_NO_BAO_NHIEU.formatted(who));
        return null;
    }
}
