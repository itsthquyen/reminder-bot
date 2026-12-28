package vn.botnhacviec.conversation.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.common.dto.Decision;
import vn.botnhacviec.conversation.constants.ConversationWords;
import vn.botnhacviec.conversation.constants.DebtFollowUpResolverCommands;
import vn.botnhacviec.conversation.constants.DebtFollowUpResolverMessages;
import vn.botnhacviec.conversation.constants.DebtFollowUpResolverPatterns;
import vn.botnhacviec.conversation.constants.FollowUpTextMessages;
import vn.botnhacviec.conversation.constants.FollowUpTextPatterns;
import vn.botnhacviec.conversation.constants.RecentKind;
import vn.botnhacviec.conversation.dto.ChoiceOption;
import vn.botnhacviec.conversation.dto.PhraseStep;
import vn.botnhacviec.conversation.service.ChoicePromptService;
import vn.botnhacviec.conversation.service.DebtFollowUpResolver;
import vn.botnhacviec.conversation.utils.EverydayText;
import vn.botnhacviec.conversation.utils.FollowUpText;
import vn.botnhacviec.expense.dto.DebtBalance;
import vn.botnhacviec.expense.service.FinanceFocusService;
import vn.botnhacviec.focus.dto.RecentItem;
import vn.botnhacviec.language.utils.ChatLanguage;

import java.util.regex.Matcher;
import java.time.LocalDateTime;

@Service
public class DebtFollowUpResolverImpl implements DebtFollowUpResolver {

    // ------------------------------------------------------------------ nợ

    private static final FollowUpText.Words PAY = FollowUpText.Words.of(FollowUpTextPatterns.BASE, DebtFollowUpResolverMessages.NO_HAN_ONG_CO_ANH);
    private static final FollowUpText.Words MORE = FollowUpText.Words.of(FollowUpTextPatterns.BASE, DebtFollowUpResolverMessages.NO_HAN_ONG_CO_HO);

    /** Sửa sổ nợ luôn có bước xác nhận, nên lời còn ngờ ngợ cũng nhận. */
    private static final FollowUpText.Words GUESSING =
            FollowUpText.Words.of(FollowUpTextPatterns.BASE, FollowUpTextPatterns.CHANGE, FollowUpTextMessages.KHOAN_TIEN_SO_HET_TONG,
            DebtFollowUpResolverMessages.GUESSING);

    private final FinanceFocusService financeFocusService;
    private final ChoicePromptService choices;

    public DebtFollowUpResolverImpl(FinanceFocusService financeFocusService, ChoicePromptService choices) {
        this.choices = choices;
        this.financeFocusService = financeFocusService;
    }

    /** “Sửa thành 90k” khi sổ có nhiều người mà chưa rõ đang nói về ai: đưa tên cho bấm, không đoán. */
    private PhraseStep whose(long uid, long account, String s, boolean plain) {
        String spoken = FollowUpText.spokenMoney(s);
        var amount = DebtFollowUpResolverPatterns.DEBT_PATTERN.matcher(ChatLanguage.fold(spoken));
        var open = financeFocusService.balances(uid);
        if (open.isEmpty() || !amount.find() || !FollowUpText.marked(s) || EverydayText.bareAmount(s)) return null;
        String value = EverydayText.compact(spoken.substring(amount.start(1), amount.end(1)));
        if (!FollowUpText.left(spoken.substring(0, amount.start(1)) + " " + spoken.substring(amount.end(1)), FollowUpText.MONEY_FILL, plain)
                .isEmpty()) return null;
        return new PhraseStep(null, choices.ask(account, DebtFollowUpResolverMessages.WHOSE_DEBT.formatted(value), null, open.stream()
                .limit(DebtFollowUpResolverMessages.MOST_NAMES)
                .map(d -> new ChoiceOption(d.name() + " · " + EverydayText.money(d.amount()),
                        (d.receivable() ? DebtFollowUpResolverCommands.NO_TOI : DebtFollowUpResolverCommands.TOI_NO)
                        .formatted(d.name(), value))).toArray(ChoiceOption[]::new)));
    }

    @Override
    public PhraseStep debt(long uid, long account, RecentItem recent, String s, String g, LocalDateTime now) {
        return Decision.firstOf(new DebtTalk(uid, account, recent, s, g, now), null,
                this::findDebt, this::remindDebt, this::withAmount, this::withoutAmount);
    }

    /** Câu đang đọc và những gì các bước trước đã biết. */
    private static final class DebtTalk {
        private final long uid;
        private final long account;
        private final RecentItem recent;
        private String s;
        private String g;
        private final LocalDateTime now;
        private DebtBalance last;
        private boolean plain;
        private String who;
        private String spoken;
        private String m;
        private Matcher amount;
        private String value;
        private String rest;
        private String rf;

        private DebtTalk(long uid, long account, RecentItem recent, String s, String g, LocalDateTime now) {
            this.uid = uid;
            this.account = account;
            this.recent = recent;
            this.s = s;
            this.g = g;
            this.now = now;
        }
    }

    /** Đang nói về khoản nợ của ai. */
    private Decision<PhraseStep> findDebt(DebtTalk turn) {
        if (financeFocusService.awaiting(turn.uid, turn.account)) return Decision.of(null);
        // “Khoản nợ lúc nãy là 250k”: gọi đích danh thì đã rẽ sang chuyện khác vẫn sửa được
        var called = DebtFollowUpResolverPatterns.THE_DEBT.matcher(turn.s);
        if (called.lookingAt() && called.end() < turn.s.length()) {
            turn.s = turn.s.substring(called.end()).strip();
            turn.g = ChatLanguage.fold(turn.s);
        } else if (!RecentKind.DEBT.equals(turn.recent.last())) return Decision.of(null);
        if (financeFocusService.balances(turn.uid).stream().anyMatch(DebtBalance::receivable)
                && DebtFollowUpResolverPatterns.CON_NHUNG_AI_NUA.matcher(turn.g)
                .matches()) return Decision.of(PhraseStep.as(DebtFollowUpResolverCommands.AI_NO_TOI));
        turn.last = financeFocusService.lastBalance(turn.uid, turn.account).orElse(null);
        turn.plain = FollowUpText.plain(turn.s);
        if (turn.last == null) return Decision.of(whose(turn.uid, turn.account, turn.s, turn.plain));
        return Decision.next();
    }

    /** "thứ 6 nhắc mình đòi nó": bot phải nhớ "nó" là ai. */
    private Decision<PhraseStep> remindDebt(DebtTalk turn) {
        turn.who = turn.last.name();
        turn.spoken = FollowUpText.spokenMoney(turn.s);
        turn.m = ChatLanguage.fold(turn.spoken);
        // "thứ 6 nhắc mình đòi nó": bot phải nhớ "nó" là ai
        if (DebtFollowUpResolverPatterns.NHAC.matcher(turn.g).matches()) {
            var ask = DebtFollowUpResolverPatterns.NHAC_MINH_TOI_TUI.matcher(turn.g);
            if (ask.matches()) return Decision.of(PhraseStep.as(turn.s.substring(0, ask.end(1)).strip() + " "
                    + turn.s.substring(ask.start(2), ask.end(2)) + " "
                    + (ask.group(2).equals(ConversationWords.TRA) ? "" : DebtFollowUpResolverCommands.NO) + turn.who + " "
                    + turn.last.amount() / 1000 + "k"));
            return Decision.of(null);
        }
        return Decision.next();
    }

    /** Câu có số tiền. */
    private Decision<PhraseStep> withAmount(DebtTalk turn) {
        turn.amount = DebtFollowUpResolverPatterns.DEBT_PATTERN.matcher(turn.m);
        if (turn.amount.find()) {
            return amountSaid(turn);
        }
        return Decision.next();
    }

    /** Số tiền là để vay thêm, trả bớt, sửa số nợ hay của người khác. */
    private Decision<PhraseStep> amountSaid(DebtTalk turn) {
        return Decision.tryEach(turn, this::changeDebt, this::anotherDebtor);
    }

    /** Vay thêm, trả bớt hoặc sửa số nợ của người đang nói. */
    private Decision<PhraseStep> changeDebt(DebtTalk turn) {
        turn.value = EverydayText.compact(turn.spoken.substring(turn.amount.start(1), turn.amount.end(1)));
        turn.rest = turn.spoken.substring(0, turn.amount.start(1)) + " " + turn.spoken.substring(turn.amount.end(1));
        if (turn.amount.find()) return Decision.of(null);
        turn.rf = ChatLanguage.fold(turn.rest);
        if (DebtFollowUpResolverPatterns.DA_VUA_MOI_NHAN.matcher(turn.g).matches()
                || DebtFollowUpResolverPatterns.NHAM_LON_SAI_LUC.matcher(turn.rf).matches()
                && financeFocusService.lastDebtWasPayment(turn.uid, turn.account)) return Decision.of(null);
        if (DebtFollowUpResolverPatterns.VAY_MUON_LAY_THEM.matcher(turn.rf).matches() || turn.last.receivable()
                && DebtFollowUpResolverPatterns.THEM.matcher(turn.rf).matches() && FollowUpText.left(turn.rest, MORE, turn.plain).isEmpty())
            return Decision.of(PhraseStep.as(turn.last.receivable()
                    ? DebtFollowUpResolverCommands.CHO_VAY_THEM.formatted(turn.who, turn.value)
                    : DebtFollowUpResolverCommands.VAY_THEM.formatted(turn.who, turn.value)));
        if (DebtFollowUpResolverPatterns.TRA_DUA_GUI_CHUYEN.matcher(turn.rf).matches() && FollowUpText.left(turn.rest, PAY, turn.plain).isEmpty())
            return Decision.of(PhraseStep.as(turn.last.receivable() ? DebtFollowUpResolverCommands.TRA_TOI.formatted(turn.who, turn.value)
                    : DebtFollowUpResolverCommands.DA_TRA.formatted(turn.who, turn.value)));
        if (FollowUpText.left(turn.rest, GUESSING, turn.plain).isEmpty() && !financeFocusService.lastDebtWasPayment(turn.uid, turn.account))
            return Decision.of(PhraseStep.as(turn.last.receivable() ? DebtFollowUpResolverCommands.NO_TOI.formatted(turn.who, turn.value)
                    : DebtFollowUpResolverCommands.TOI_NO.formatted(turn.who, turn.value)));
        return Decision.next();
    }

    /** "Hoa cũng vay 300k", "còn Hoa 300k". */
    private Decision<PhraseStep> anotherDebtor(DebtTalk turn) {
        // "Hoa cũng vay 300k", "còn Hoa 300k"
        var other = FollowUpText.left(turn.rest, FollowUpText.Words.of(FollowUpTextPatterns.BASE,
                DebtFollowUpResolverMessages.CUNG_NUA_VAY_MUON_CA), turn.plain);
        if (!other.isEmpty() && other.size() <= 3 && DebtFollowUpResolverPatterns.CUNG_NUA_CON_THI.matcher(turn.rf).matches() && turn.last.receivable()) {
            String name = String.join(" ", other);
            var original = DebtFollowUpResolverPatterns.exactly(name).matcher(turn.rest);
            if (original.find() && Character.isUpperCase(original.group()
                    .charAt(0))) return Decision.of(PhraseStep.as(DebtFollowUpResolverCommands.MUON_TOI.formatted(original.group(),
                    turn.value)));
        }
        return Decision.of(null);
    }

    /** "trả hết rồi", "còn bao nhiêu". */
    private Decision<PhraseStep> withoutAmount(DebtTalk turn) {
        String unnamed = ChatLanguage.fold(turn.s).equals(ChatLanguage.fold(turn.who)) ? turn.s
                : DebtFollowUpResolverPatterns.toPerson(turn.who).matcher(turn.s).replaceFirst("");
        if (DebtFollowUpResolverPatterns.TRA_DUA_GUI_CHUYEN_2.matcher(turn.g).matches()
                && DebtFollowUpResolverPatterns.HET_DU_XONG_ROI.matcher(turn.g).matches()
                && !DebtFollowUpResolverPatterns.CHUA_KHONG_MAI_SE.matcher(turn.g).matches()
                && FollowUpText.left(unnamed, FollowUpText.Words.of(FollowUpTextPatterns.BASE,
                        DebtFollowUpResolverMessages.NO_HAN_ONG_CO_HO_2), turn.plain).isEmpty())
            return Decision.of(PhraseStep.as(turn.last.receivable()
                    ? DebtFollowUpResolverCommands.TRA_TOI_2.formatted(turn.who, turn.last.amount())
                    : DebtFollowUpResolverCommands.DA_TRA_HET_NO.formatted(turn.who)));
        if (DebtFollowUpResolverPatterns.BAO_NHIEU_NHIU_MAY.matcher(turn.g).matches()
                && FollowUpText.left(turn.s, FollowUpText.Words.of(FollowUpTextPatterns.BASE,
                DebtFollowUpResolverMessages.NO_HAN_ONG_CO_HO_3), turn.plain).isEmpty()
                && !DebtFollowUpResolverPatterns.MOI_NGUOI_TONG_CONG.matcher(turn.g).matches())
            return Decision.of(PhraseStep.as(turn.last.receivable() ? DebtFollowUpResolverCommands.CON_NO_TOI_BAO_NHIEU.formatted(turn.who)
                    : DebtFollowUpResolverCommands.TOI_CON_NO_BAO_NHIEU.formatted(turn.who)));
        return Decision.of(null);
    }
}
