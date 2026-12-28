package vn.botnhacviec.conversation.service.impl;

import org.springframework.stereotype.Service;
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
        if (DebtPhraseTranslatorPatterns.HOI_VAY_MUON_DINH.matcher(g).matches()) return null;
        // “Minh nợ mình 2 triệu”: người tên Minh, sổ nợ tự hiểu câu gốc
        if (DebtPhraseTranslatorPatterns.MINH_OWES_ME.matcher(s.strip()).matches()) return null;
        var m = DebtPhraseTranslatorPatterns.VUA_DA_MOI_CHO.matcher(g);
        if (m.matches()) return PhraseStep.as(lend(uid, s, m, 1, 2) + (m.group(3) == null ? "" : s.substring(m.start(3), m.end(3))));
        m = DebtPhraseTranslatorPatterns.CON_DANG_THIEU_NO.matcher(g);
        if (m.matches()) return PhraseStep.as(DebtPhraseTranslatorCommands.TOI_NO.formatted(person(s.substring(m.start(1), m.end(1))), EverydayText.compact(s.substring(m.start(2), m.end(2)))));
        m = DebtPhraseTranslatorPatterns.VUA_MOI_DA_VAY.matcher(g);
        if (m.matches() && !DebtPhraseTranslatorPatterns.THEM_TAM_TIEN_TOI.matcher(m.group(1)).matches() && !g.contains(ConversationWords.VAY_THEM)) return PhraseStep.as(DebtPhraseTranslatorCommands.VAY_CUA.formatted(person(s.substring(m.start(1), m.end(1))), EverydayText.compact(s.substring(m.start(2), m.end(2)))));
        m = DebtPhraseTranslatorPatterns.DANG_CON_VUA_MOI.matcher(g);
        if (m.matches()) {
            int a = m.group(1) != null ? 1 : 3;
            if (a == 3 && balance(uid, s.substring(m.start(3), m.end(3)), true) == null) return null;
            return PhraseStep.as(lend(uid, s, m, a, a + 1));
        }
        m = DebtPhraseTranslatorPatterns.CUNG_VAY_MUON_MINH.matcher(g);
        if (m.matches() && financeFocusService.balances(uid).stream().anyMatch(DebtBalance::receivable)) return PhraseStep.as(lend(uid, s, m, 1, 2));
        m = DebtPhraseTranslatorPatterns.DA_VUA_MOI_TRA.matcher(g);
        if (m.matches() && !DebtPhraseTranslatorPatterns.LAI.matcher(TextNormalizer.lower(s)).matches()) {
            var due = balance(uid, s.substring(m.start(1), m.end(1)), true);
            if (due != null) return PhraseStep.as(DebtPhraseTranslatorCommands.TRA_TOI.formatted(due.name(), EverydayText.compact(s.substring(m.start(2), m.end(2)))));
        }
        m = DebtPhraseTranslatorPatterns.DA_TRA_CHO.matcher(g);
        if (m.matches()) {
            var owe = balance(uid, s.substring(m.start(1), m.end(1)), false);
            long n = spending.value(EverydayText.compact(s.substring(m.start(2), m.end(2))));
            if (owe != null && n > owe.amount()) return PhraseStep.say(DebtPhraseTranslatorMessages.BAN_CHI_CON_NO_SO.formatted(owe.name(), EverydayText.money(owe.amount()), EverydayText.money(n - owe.amount()), owe.name()));
        }
        if (DebtPhraseTranslatorPatterns.TRA_VOI_VA_ROI.matcher(g).matches())
            return PhraseStep.say(DebtPhraseTranslatorMessages.BAN_TACH_TUNG_LAN_TRA);
        m = DebtPhraseTranslatorPatterns.TRA_UNG_DONG_MUA.matcher(g);
        if (m.matches()) return PhraseStep.as(DebtPhraseTranslatorCommands.VAY_CUA.formatted(person(s.substring(m.start(1), m.end(1))), EverydayText.compact(s.substring(m.start(2), m.end(2)))));
        return null;
    }

    private String lend(long uid, String s, Matcher m, int who, int sum) {
        String name = person(s.substring(m.start(who), m.end(who))), amount = EverydayText.compact(s.substring(m.start(sum), m.end(sum)));
        var due = balance(uid, name, true);
        return due == null ? DebtPhraseTranslatorMessages.MUON_TOI.formatted(name, amount) : DebtPhraseTranslatorMessages.CHO_VAY_THEM.formatted(due.name(), amount);
    }

    private DebtBalance balance(long uid, String name, boolean receivable) {
        String key = ChatLanguage.fold(person(name));
        return financeFocusService.balances(uid).stream().filter(b -> b.receivable() == receivable && ChatLanguage.fold(b.name()).equals(key)).findFirst().orElse(null);
    }

    @Override
    public PhraseStep debtWithoutAmount(long uid, long account, String s, String f) {
        if (!DebtPhraseTranslatorPatterns.TRA_XOA_NO_BO.matcher(f).matches() || DebtPhraseTranslatorPatterns.CHUA_KHONG_SE_DINH.matcher(f).matches()) return null;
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
            if (due != null) return PhraseStep.say(DebtPhraseTranslatorMessages.CON_NO_BAN_BOT_CHUA.formatted(due.name(), EverydayText.money(due.amount()), due.name(), due.amount()));
        }
        return null;
    }

    @Override
    public PhraseStep splits(String s, String g) {
        // "ứng tiền vé xe cho Tú 250k", "mình trả hộ Lan vé phim 120k"
        var m = DebtPhraseTranslatorPatterns.VUA_DA_UNG_TRA.matcher(g);
        if (m.matches() && !g.startsWith(ConversationWords.DONG_HO_)) return PhraseStep.as(DebtPhraseTranslatorCommands.UNG_HO.formatted(person(s.substring(m.start(1), m.end(1))), EverydayText.compact(s.substring(m.start(2), m.end(2)))));
        m = DebtPhraseTranslatorPatterns.TOI_MINH_TUI_VUA.matcher(s);
        if (m.matches()) return PhraseStep.as(DebtPhraseTranslatorCommands.UNG_HO.formatted(m.group(1), m.group(2)));
        if (!DebtPhraseTranslatorPatterns.CHIA_SHARE_CON_LAI.matcher(g).matches() || DebtPhraseTranslatorPatterns.CHIA_TAY_TINH_CA.matcher(g).matches() || DebtPhraseTranslatorPatterns.TOI_TRA_CHIA_DEU.matcher(g).matches()) return null;
        var sum = DebtPhraseTranslatorPatterns.SPLITS_PATTERN.matcher(g);
        if (!sum.find()) return null;
        String amount = EverydayText.compact(s.substring(sum.start(1), sum.end(1)));
        // Có phần riêng của từng người: "mình trả 500k tiền ăn, Nam 200k còn lại mình"
        var portion = DebtPhraseTranslatorPatterns.TRA_CHI_THANH_TOAN.matcher(g);
        long rest = portion.matches() ? spending.value(amount) - spending.value(EverydayText.compact(s.substring(portion.start(4), portion.end(4)))) : 0;
        if (rest > 0)
            return PhraseStep.say(DebtPhraseTranslatorMessages.KHOAN_NAY_GOM_PHAN_CUA.formatted(EverydayText.money(rest), person(s.substring(portion.start(3), portion.end(3))), EverydayText.money(spending.value(EverydayText.compact(s.substring(portion.start(4), portion.end(4))))), rest / 1000, (portion.group(2) == null ? DebtPhraseTranslatorMessages.PHAN_CUA_MINH : s.substring(portion.start(2), portion.end(2))), person(s.substring(portion.start(3), portion.end(3))), EverydayText.compact(s.substring(portion.start(4), portion.end(4)))));
        var tail = DebtPhraseTranslatorPatterns.CHIA_SHARE_DEU_DOI.matcher(s);
        if (!tail.find()) return null;
        String after = DebtPhraseTranslatorPatterns.SPLITS_PATTERN.matcher(DebtPhraseTranslatorPatterns.NHE_NHA_DI.matcher(tail.group(2)).replaceAll("")).replaceFirst("").strip();
        String head = (s.substring(0, tail.start())).strip();
        if (s.toLowerCase(Locale.ROOT).startsWith(ConversationWords.SHARE_)) {
            var share = DebtPhraseTranslatorPatterns.SHARE_TIEN_VOI_CUNG.matcher(s);
            if (!share.matches()) return null;
            head = share.group(1);
            after = share.group(2);
        }
        String label = DebtPhraseTranslatorPatterns.MINH_TOI_TUI_VUA.matcher(head.replace(s.substring(sum.start(1), sum.end(1)), " ")).replaceAll(" ").replaceAll("\\s+", " ").strip();
        if (label.isEmpty()) label = DebtPhraseTranslatorMessages.TIEN_CHUNG;
        if (after.isEmpty()) {
            if (tail.group(1) == null) return null;
            long total = spending.value(amount);
            return PhraseStep.say(DebtPhraseTranslatorMessages.MOI_NGUOI_DE_GHI_CHO.formatted(EverydayText.money(total / Integer.parseInt(tail.group(1))), amount, label));
        }
        if (!DebtPhraseTranslatorPatterns.PEOPLE.matcher(after).matches()) return null;
        // "Nam Hùng mình" không có dấu phẩy: mỗi từ viết hoa là một người
        String listed = DebtPhraseTranslatorPatterns.VA_VOI_CUNG.matcher(after).matches() ? after : DebtPhraseTranslatorPatterns.MINH_TOI_TUI.matcher(after).matches() ? after.replace(" ", ", ") : after;
        var names = new LinkedHashSet<String>();
        for (String name : DebtPhraseTranslatorPatterns.VA_VOI_CUNG_2.split(listed)) {
            String n = name.strip();
            if (n.isEmpty() || DebtPhraseTranslatorPatterns.MINH_TOI_TUI_TO.matcher(n).matches()) continue;
            names.add(person(n));
        }
        if (names.isEmpty()) return null;
        if (tail.group(1) != null && Integer.parseInt(tail.group(1)) != names.size() + 1)
            return PhraseStep.say(DebtPhraseTranslatorMessages.BAN_CHIA_NGUOI_NHUNG_MINH.formatted(tail.group(1), names.size()));
        return PhraseStep.as(DebtPhraseTranslatorCommands.TOI_TRA_CHIA_DEU.formatted(amount, label, String.join(", ", names)));
    }
}
