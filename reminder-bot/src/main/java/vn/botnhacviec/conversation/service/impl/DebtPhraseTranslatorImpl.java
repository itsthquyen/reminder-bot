package vn.botnhacviec.conversation.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.common.dto.Decision;
import vn.botnhacviec.conversation.constants.ConversationWords;
import vn.botnhacviec.conversation.constants.DebtPhraseTranslatorCommands;
import vn.botnhacviec.conversation.constants.DebtPhraseTranslatorMessages;
import vn.botnhacviec.conversation.constants.DebtPhraseTranslatorPatterns;
import vn.botnhacviec.conversation.dto.PhraseStep;
import vn.botnhacviec.conversation.service.DebtPhraseTranslator;
import vn.botnhacviec.conversation.utils.EverydayText;
import vn.botnhacviec.expense.dto.DebtBalance;
import vn.botnhacviec.expense.service.ExpenseConversationService;
import vn.botnhacviec.expense.service.FinanceFocusService;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.language.utils.TextNormalizer;

import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.regex.Matcher;

@Service
public class DebtPhraseTranslatorImpl implements DebtPhraseTranslator {

    private final ExpenseConversationService spending;
    private final FinanceFocusService financeFocusService;

    public DebtPhraseTranslatorImpl(ExpenseConversationService spending, FinanceFocusService financeFocusService) {
        this.spending = spending;
        this.financeFocusService = financeFocusService;
    }

    private static String person(String name) {
        return DebtPhraseTranslatorPatterns.THANG_CON_MU_ONG.matcher(name.strip()).replaceFirst("").strip();
    }

    @Override
    public PhraseStep debts(long uid, String s, String g) {
        return Decision.firstOf(new DebtPhrase(uid, s, g), null,
                this::lentOrOwed, this::borrowed, this::repaid);
    }

    /** Câu đang đọc và những gì các bước trước đã biết. */
    private static final class DebtPhrase {
        private final long uid;
        private final String s;
        private final String g;
        private Matcher m;

        private DebtPhrase(long uid, String s, String g) {
            this.uid = uid;
            this.s = s;
            this.g = g;
        }
    }

    /** Cho vay, đang nợ. */
    private Decision<PhraseStep> lentOrOwed(DebtPhrase turn) {
        if (DebtPhraseTranslatorPatterns.HOI_VAY_MUON_DINH.matcher(turn.g).matches()) return Decision.of(null);
        // “Minh nợ mình 2 triệu”: người tên Minh, sổ nợ tự hiểu câu gốc
        if (DebtPhraseTranslatorPatterns.MINH_OWES_ME.matcher(turn.s.strip()).matches()) return Decision.of(null);
        turn.m = DebtPhraseTranslatorPatterns.VUA_DA_MOI_CHO.matcher(turn.g);
        if (turn.m.matches()) return Decision.of(PhraseStep.as(lend(turn.uid, turn.s, turn.m, 1, 2)
                + (turn.m.group(3) == null ? "" : turn.s.substring(turn.m.start(3), turn.m.end(3)))));
        turn.m = DebtPhraseTranslatorPatterns.CON_DANG_THIEU_NO.matcher(turn.g);
        if (turn.m.matches())
            return Decision.of(PhraseStep.as(DebtPhraseTranslatorCommands.TOI_NO.formatted(
                    person(turn.s.substring(turn.m.start(1), turn.m.end(1))),
                    EverydayText.compact(turn.s.substring(turn.m.start(2), turn.m.end(2))))));
        return Decision.next();
    }

    /** Vay mượn. */
    private Decision<PhraseStep> borrowed(DebtPhrase turn) {
        turn.m = DebtPhraseTranslatorPatterns.VUA_MOI_DA_VAY.matcher(turn.g);
        if (turn.m.matches() && !DebtPhraseTranslatorPatterns.THEM_TAM_TIEN_TOI.matcher(turn.m.group(1)).matches()
                && !turn.g.contains(ConversationWords.VAY_THEM))
                    return Decision.of(PhraseStep.as(DebtPhraseTranslatorCommands.VAY_CUA.formatted(
                            person(turn.s.substring(turn.m.start(1), turn.m.end(1))),
                            EverydayText.compact(turn.s.substring(turn.m.start(2), turn.m.end(2))))));
        turn.m = DebtPhraseTranslatorPatterns.DANG_CON_VUA_MOI.matcher(turn.g);
        if (turn.m.matches()) {
            int a = turn.m.group(1) != null ? 1 : 3;
            if (a == 3 && balance(turn.uid, turn.s.substring(turn.m.start(3), turn.m.end(3)), true) == null) return Decision.of(null);
            return Decision.of(PhraseStep.as(lend(turn.uid, turn.s, turn.m, a, a + 1)));
        }
        turn.m = DebtPhraseTranslatorPatterns.CUNG_VAY_MUON_MINH.matcher(turn.g);
        if (turn.m.matches() && financeFocusService.balances(turn.uid).stream()
                .anyMatch(DebtBalance::receivable)) return Decision.of(PhraseStep.as(lend(turn.uid, turn.s, turn.m, 1, 2)));
        return Decision.next();
    }

    /** Trả nợ. */
    private Decision<PhraseStep> repaid(DebtPhrase turn) {
        turn.m = DebtPhraseTranslatorPatterns.DA_VUA_MOI_TRA.matcher(turn.g);
        if (turn.m.matches() && !DebtPhraseTranslatorPatterns.LAI.matcher(TextNormalizer.lower(turn.s)).matches()) {
            var due = balance(turn.uid, turn.s.substring(turn.m.start(1), turn.m.end(1)), true);
            if (due != null) return Decision.of(PhraseStep.as(DebtPhraseTranslatorCommands.TRA_TOI.formatted(due.name(),
                    EverydayText.compact(turn.s.substring(turn.m.start(2), turn.m.end(2))))));
        }
        turn.m = DebtPhraseTranslatorPatterns.DA_TRA_CHO.matcher(turn.g);
        if (turn.m.matches()) {
            var owe = balance(turn.uid, turn.s.substring(turn.m.start(1), turn.m.end(1)), false);
            long n = spending.value(EverydayText.compact(turn.s.substring(turn.m.start(2), turn.m.end(2))));
            if (owe != null
                    && n > owe.amount())
                        return Decision.of(PhraseStep.say(DebtPhraseTranslatorMessages.BAN_CHI_CON_NO_SO.formatted(owe.name(),
                                EverydayText.money(owe.amount()), EverydayText.money(n - owe.amount()), owe.name())));
        }
        if (DebtPhraseTranslatorPatterns.TRA_VOI_VA_ROI.matcher(turn.g).matches())
            return Decision.of(PhraseStep.say(DebtPhraseTranslatorMessages.BAN_TACH_TUNG_LAN_TRA));
        turn.m = DebtPhraseTranslatorPatterns.TRA_UNG_DONG_MUA.matcher(turn.g);
        if (turn.m.matches())
            return Decision.of(PhraseStep.as(DebtPhraseTranslatorCommands.VAY_CUA.formatted(
                    person(turn.s.substring(turn.m.start(1), turn.m.end(1))),
                    EverydayText.compact(turn.s.substring(turn.m.start(2), turn.m.end(2))))));
        return Decision.of(null);
    }

    private String lend(long uid, String s, Matcher m, int who, int sum) {
        String name = person(s.substring(m.start(who), m.end(who))), amount = EverydayText.compact(s.substring(m.start(sum), m.end(sum)));
        var due = balance(uid, name, true);
        return due == null ? DebtPhraseTranslatorMessages.MUON_TOI.formatted(name, amount)
                : DebtPhraseTranslatorMessages.CHO_VAY_THEM.formatted(due.name(), amount);
    }

    private DebtBalance balance(long uid, String name, boolean receivable) {
        String key = ChatLanguage.fold(person(name));
        return financeFocusService.balances(uid).stream()
                .filter(b -> b.receivable() == receivable && ChatLanguage.fold(b.name()).equals(key)).findFirst().orElse(null);
    }

    @Override
    public PhraseStep debtWithoutAmount(long uid, long account, String s, String f) {
        if (!DebtPhraseTranslatorPatterns.TRA_XOA_NO_BO.matcher(f).matches()
                || DebtPhraseTranslatorPatterns.CHUA_KHONG_SE_DINH.matcher(f).matches()) return null;
        if (DebtPhraseTranslatorPatterns.DA_VUA_TRA_HET.matcher(f).matches()) {
            var owed = financeFocusService.balances(uid).stream().filter(b -> !b.receivable()).toList();
            if (owed.size() == 1) return PhraseStep.as(DebtPhraseTranslatorCommands.DA_TRA_HET_NO.formatted(owed.getFirst().name()));
        }
        var m = DebtPhraseTranslatorPatterns.DA_TRA_HET_XONG.matcher(f);
        if (m.matches()) {
            var due = balance(uid, s.substring(m.start(1), m.end(1)), true);
            if (due != null) return PhraseStep.as(DebtPhraseTranslatorCommands.TRA_TOI_2.formatted(due.name(), due.amount()));
        }
        m = DebtPhraseTranslatorPatterns.DA_VUA_MOI_TRA_2.matcher(f);
        if (m.matches()) {
            var due = balance(uid, s.substring(m.start(1), m.end(1)), true);
            if (due != null) return PhraseStep.as(DebtPhraseTranslatorCommands.TRA_TOI_2.formatted(due.name(), due.amount() / 2));
        }
        // "Lan trả rồi": bộ sổ nợ luôn hỏi lại trước khi đóng cả khoản
        m = DebtPhraseTranslatorPatterns.DA_VUA_MOI_TRA_3.matcher(f);
        if (m.matches()) {
            var due = balance(uid, s.substring(m.start(1), m.end(1)), true);
            if (due != null) return PhraseStep.as(DebtPhraseTranslatorCommands.TRA_TOI_2.formatted(due.name(), due.amount()));
        }
        m = DebtPhraseTranslatorPatterns.DA_VUA_TRA_HET_2.matcher(f);
        if (m.matches()) {
            String name = DebtPhraseTranslatorPatterns.ROI.matcher(s.substring(m.start(1), m.end(1))).replaceFirst("");
            if (balance(uid, name, false) != null) return PhraseStep.as(DebtPhraseTranslatorCommands.DA_TRA_HET_NO.formatted(balance(uid, name, false).name()));
        }
        m = DebtPhraseTranslatorPatterns.DA_VUA_TRA_CHO.matcher(f);
        if (m.matches()) {
            var owe = balance(uid, s.substring(m.start(1), m.end(1)), false);
            if (owe != null) return PhraseStep.as(DebtPhraseTranslatorCommands.DA_TRA.formatted(owe.name(), owe.amount() / 2));
        }
        m = DebtPhraseTranslatorPatterns.XOA_BO_THA_HET.matcher(f);
        if (m.matches()) {
            var due = balance(uid, s.substring(m.start(1), m.end(1)), true);
            if (due != null) return PhraseStep.say(DebtPhraseTranslatorMessages.CON_NO_BAN_BOT_CHUA.formatted(due.name(),
                    EverydayText.money(due.amount()), due.name(), due.amount()));
        }
        return null;
    }

    @Override
    public PhraseStep splits(String s, String g) {
        return Decision.firstOf(new SplitPhrase(s, g), null,
                this::paidForOther, this::readSum, this::readLabel, this::readNames);
    }

    /** Câu đang đọc và những gì các bước trước đã biết. */
    private static final class SplitPhrase {
        private final String s;
        private final String g;
        private Matcher sum;
        private String amount;
        private Matcher tail;
        private String after;
        private String label;

        private SplitPhrase(String s, String g) {
            this.s = s;
            this.g = g;
        }
    }

    /** "mình trả hộ Lan vé phim 120k". */
    private Decision<PhraseStep> paidForOther(SplitPhrase turn) {
        // "ứng tiền vé xe cho Tú 250k", "mình trả hộ Lan vé phim 120k"
        var m = DebtPhraseTranslatorPatterns.VUA_DA_UNG_TRA.matcher(turn.g);
        if (m.matches()
                && !turn.g.startsWith(ConversationWords.DONG_HO_))
                    return Decision.of(PhraseStep.as(DebtPhraseTranslatorCommands.UNG_HO.formatted(
                            person(turn.s.substring(m.start(1), m.end(1))), EverydayText.compact(turn.s.substring(m.start(2), m.end(2))))));
        m = DebtPhraseTranslatorPatterns.TOI_MINH_TUI_VUA.matcher(turn.s);
        if (m.matches()) return Decision.of(PhraseStep.as(DebtPhraseTranslatorCommands.UNG_HO.formatted(m.group(1), m.group(2))));
        return Decision.next();
    }

    /** Tổng tiền và phần riêng của từng người. */
    private Decision<PhraseStep> readSum(SplitPhrase turn) {
        if (!DebtPhraseTranslatorPatterns.CHIA_SHARE_CON_LAI.matcher(turn.g).matches()
                || DebtPhraseTranslatorPatterns.CHIA_TAY_TINH_CA.matcher(turn.g).matches()
                || DebtPhraseTranslatorPatterns.TOI_TRA_CHIA_DEU.matcher(turn.g).matches()) return Decision.of(null);
        turn.sum = DebtPhraseTranslatorPatterns.SPLITS_PATTERN.matcher(turn.g);
        if (!turn.sum.find()) return Decision.of(null);
        turn.amount = EverydayText.compact(turn.s.substring(turn.sum.start(1), turn.sum.end(1)));
        // Có phần riêng của từng người: "mình trả 500k tiền ăn, Nam 200k còn lại mình"
        var portion = DebtPhraseTranslatorPatterns.TRA_CHI_THANH_TOAN.matcher(turn.g);
        long rest = portion.matches()
                ? spending.value(turn.amount) - spending.value(EverydayText.compact(turn.s.substring(portion.start(4), portion.end(4))))
                : 0;
        if (rest > 0)
            return Decision.of(PhraseStep.say(DebtPhraseTranslatorMessages.KHOAN_NAY_GOM_PHAN_CUA.formatted(EverydayText.money(rest),
                    person(turn.s.substring(portion.start(3), portion.end(3))),
                    EverydayText.money(spending.value(EverydayText.compact(turn.s.substring(portion.start(4), portion.end(4))))),
                    rest / 1000, (portion.group(2) == null ? DebtPhraseTranslatorMessages.PHAN_CUA_MINH
                    : turn.s.substring(portion.start(2), portion.end(2))), person(turn.s.substring(portion.start(3), portion.end(3))),
                    EverydayText.compact(turn.s.substring(portion.start(4), portion.end(4))))));
        turn.tail = DebtPhraseTranslatorPatterns.CHIA_SHARE_DEU_DOI.matcher(turn.s);
        if (!turn.tail.find()) return Decision.of(null);
        return Decision.next();
    }

    /** Chia khoản gì. */
    private Decision<PhraseStep> readLabel(SplitPhrase turn) {
        turn.after = DebtPhraseTranslatorPatterns.SPLITS_PATTERN.matcher(DebtPhraseTranslatorPatterns.NHE_NHA_DI.matcher(turn.tail.group(2))
                .replaceAll("")).replaceFirst("").strip();
        String head = (turn.s.substring(0, turn.tail.start())).strip();
        if (turn.s.toLowerCase(Locale.ROOT).startsWith(ConversationWords.SHARE_)) {
            var share = DebtPhraseTranslatorPatterns.SHARE_TIEN_VOI_CUNG.matcher(turn.s);
            if (!share.matches()) return Decision.of(null);
            head = share.group(1);
            turn.after = share.group(2);
        }
        turn.label = DebtPhraseTranslatorPatterns.MINH_TOI_TUI_VUA.matcher(head.replace(turn.s.substring(turn.sum.start(1),
                turn.sum.end(1)), " ")).replaceAll(" ").replaceAll("\\s+", " ").strip();
        if (turn.label.isEmpty()) turn.label = DebtPhraseTranslatorMessages.TIEN_CHUNG;
        return Decision.next();
    }

    /** Chia với ai: mỗi từ viết hoa là một người. */
    private Decision<PhraseStep> readNames(SplitPhrase turn) {
        if (turn.after.isEmpty()) {
            if (turn.tail.group(1) == null) return Decision.of(null);
            long total = spending.value(turn.amount);
            return Decision.of(PhraseStep.say(DebtPhraseTranslatorMessages.MOI_NGUOI_DE_GHI_CHO.formatted(
                    EverydayText.money(total / Integer.parseInt(turn.tail.group(1))), turn.amount, turn.label)));
        }
        if (!DebtPhraseTranslatorPatterns.PEOPLE.matcher(turn.after).matches()) return Decision.of(null);
        // "Nam Hùng mình" không có dấu phẩy: mỗi từ viết hoa là một người
        String listed = DebtPhraseTranslatorPatterns.VA_VOI_CUNG.matcher(turn.after).matches() ? turn.after
                : DebtPhraseTranslatorPatterns.MINH_TOI_TUI.matcher(turn.after).matches() ? turn.after.replace(" ", ", ") : turn.after;
        var names = new LinkedHashSet<String>();
        for (String name : DebtPhraseTranslatorPatterns.VA_VOI_CUNG_2.split(listed)) {
            String n = name.strip();
            if (n.isEmpty() || DebtPhraseTranslatorPatterns.MINH_TOI_TUI_TO.matcher(n).matches()) continue;
            names.add(person(n));
        }
        if (names.isEmpty()) return Decision.of(null);
        if (turn.tail.group(1) != null && Integer.parseInt(turn.tail.group(1)) != names.size() + 1)
            return Decision.of(PhraseStep.say(DebtPhraseTranslatorMessages.BAN_CHIA_NGUOI_NHUNG_MINH.formatted(turn.tail.group(1), names.size())));
        return Decision.of(PhraseStep.as(DebtPhraseTranslatorCommands.TOI_TRA_CHIA_DEU.formatted(turn.amount, turn.label, String.join(", ", names))));
    }
}
