package vn.botnhacviec.conversation.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.conversation.dto.PhraseStep;
import vn.botnhacviec.conversation.service.DebtPhraseTranslator;
import vn.botnhacviec.conversation.utils.EverydayText;
import vn.botnhacviec.expense.dto.DebtBalance;
import vn.botnhacviec.expense.service.ExpenseConversationService;
import vn.botnhacviec.expense.service.FinanceFocusService;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.language.utils.TextNormalizer;

import java.time.*;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class DebtPhraseTranslatorImpl implements DebtPhraseTranslator {

    private static final String NAME = "((?:(?:thang|con|chi|anh|co|chu|bac|ba|ong|em|mu|quan|me|bo|sep|ban|vo|chong) )?(?:(?:co|chu|bac|ba|ong|chi|anh) )?[a-z]+(?: [a-z]+)??)";
    private static final Pattern PEOPLE = Pattern.compile("^(?:\\p{L}+(?: \\p{L}+)?)(?:(?:, ?| và | với | cùng | )(?:\\p{L}+(?: \\p{L}+)?))*$");

    private final ExpenseConversationService spending;
    private final FinanceFocusService financeFocusService;

    public DebtPhraseTranslatorImpl(ExpenseConversationService spending, FinanceFocusService financeFocusService) {
        this.spending = spending;
        this.financeFocusService = financeFocusService;
    }

    private static String person(String name) {
        return name.strip().replaceFirst(EverydayText.F + "^(?:thằng|con|mụ|ông|tạm|cho|của) (?=\\p{L})", "").strip();
    }

    @Override
    public PhraseStep debts(long uid, String s, String g) {
        if (g.matches(".*\\b(?:hoi vay|hoi muon|dinh|se|chua|khong|neu|tra gop|lai suat)\\b.*")) return null;
        var m = Pattern.compile("^(?:" + EverydayText.ME + ")?(?:vua |da |moi )?cho " + NAME + " (?:vay|muon)(?: tam| them)? " + EverydayText.AMT + "(?: tien .*|( (?:hom qua|hom kia|\\d{1,2}/\\d{1,2})))?$").matcher(g);
        if (m.matches()) return PhraseStep.as(lend(uid, s, m, 1, 2) + (m.group(3) == null ? "" : s.substring(m.start(3), m.end(3))));
        m = Pattern.compile("^(?:" + EverydayText.ME + ")(?:con |dang )?(?:thieu|no) (?:tien )?" + NAME + " " + EverydayText.AMT + "(?: tien .*)?$").matcher(g);
        if (m.matches()) return PhraseStep.as("tôi nợ " + person(s.substring(m.start(1), m.end(1))) + " " + EverydayText.compact(s.substring(m.start(2), m.end(2))));
        m = Pattern.compile("^(?:" + EverydayText.ME + ")?(?:vua |moi |da )?(?:vay|muon)(?: tam)?(?: cua| tien)? " + NAME + " " + EverydayText.AMT + "$").matcher(g);
        if (m.matches() && !m.group(1).matches("them|tam|tien|toi|minh|cua") && !g.contains("vay them")) return PhraseStep.as("vay của " + person(s.substring(m.start(1), m.end(1))) + " " + EverydayText.compact(s.substring(m.start(2), m.end(2))));
        m = Pattern.compile("^" + NAME + " (?:dang |con |vua |moi )?(?:thieu|muon|vay)(?: them)? (?:tien )?(?:cua )?(?:toi|minh|tui) " + EverydayText.AMT + "(?: tien .*)?$|^" + NAME + " (?:muon|vay) them " + EverydayText.AMT + "$").matcher(g);
        if (m.matches()) {
            int a = m.group(1) != null ? 1 : 3;
            if (a == 3 && balance(uid, s.substring(m.start(3), m.end(3)), true) == null) return null;
            return PhraseStep.as(lend(uid, s, m, a, a + 1));
        }
        m = Pattern.compile("^" + NAME + " cung (?:vay|muon)(?: (?:minh|toi|tui))? " + EverydayText.AMT + "$").matcher(g);
        if (m.matches() && financeFocusService.balances(uid).stream().anyMatch(DebtBalance::receivable)) return PhraseStep.as(lend(uid, s, m, 1, 2));
        m = Pattern.compile("^" + NAME + " (?:da |vua |moi )?(?:tra|dua|gui|chuyen|ck|chuyen khoan|thanh toan)(?: bot| truoc| lai)?(?: (?:cho )?(?:minh|toi|tui))? " + EverydayText.AMT + "(?: roi)?$").matcher(g);
        if (m.matches() && !TextNormalizer.lower(s).matches("(?U).*\\blãi\\b.*")) {
            var due = balance(uid, s.substring(m.start(1), m.end(1)), true);
            if (due != null) return PhraseStep.as(due.name() + " trả tôi " + EverydayText.compact(s.substring(m.start(2), m.end(2))));
        }
        m = Pattern.compile("^(?:" + EverydayText.ME + ")?(?:da )?tra (?:cho )?" + NAME + " " + EverydayText.AMT + "$").matcher(g);
        if (m.matches()) {
            var owe = balance(uid, s.substring(m.start(1), m.end(1)), false);
            long n = spending.value(EverydayText.compact(s.substring(m.start(2), m.end(2))));
            if (owe != null && n > owe.amount()) return PhraseStep.say("Bạn chỉ còn nợ " + owe.name() + " " + EverydayText.money(owe.amount()) + ", số này vượt " + EverydayText.money(n - owe.amount())
                    + ". Chưa ghi. Muốn trả hết, nhắn “đã trả hết nợ " + owe.name() + "”.");
        }
        if (g.matches(".*\\btra [a-z ]+ " + EverydayText.AMT + " (?:voi|va|,|roi) (?:tra )?[a-z ]+ " + EverydayText.AMT + "$"))
            return PhraseStep.say("Bạn tách từng lần trả giúp mình, mỗi người một câu, ví dụ “đã trả Huy 200k”. Chưa ghi.");
        m = Pattern.compile("^" + NAME + " (?:tra|ung|dong|mua)(?: tien)? (?:ho|giup|gium|dum) (?:toi|minh|tui)(?: tien)?(?: .+?)? " + EverydayText.AMT + "$").matcher(g);
        if (m.matches()) return PhraseStep.as("vay của " + person(s.substring(m.start(1), m.end(1))) + " " + EverydayText.compact(s.substring(m.start(2), m.end(2))));
        return null;
    }

    private String lend(long uid, String s, Matcher m, int who, int sum) {
        String name = person(s.substring(m.start(who), m.end(who))), amount = EverydayText.compact(s.substring(m.start(sum), m.end(sum)));
        var due = balance(uid, name, true);
        return due == null ? name + " mượn tôi " + amount : "cho " + due.name() + " vay thêm " + amount;
    }

    private DebtBalance balance(long uid, String name, boolean receivable) {
        String key = ChatLanguage.fold(person(name));
        return financeFocusService.balances(uid).stream().filter(b -> b.receivable() == receivable && ChatLanguage.fold(b.name()).equals(key)).findFirst().orElse(null);
    }

    @Override
    public PhraseStep debtWithoutAmount(long uid, long account, String s, String f) {
        if (!f.matches(".*\\b(?:tra|xoa no|bo no)\\b.*") || f.matches(".*\\b(?:chua|khong|se|dinh|ai|bao nhieu)\\b.*")) return null;
        if (f.matches("(?:" + EverydayText.ME + ")?(?:da |vua )?tra (?:het|xong)(?: no)?(?: roi)?")) {
            var owed = financeFocusService.balances(uid).stream().filter(b -> !b.receivable()).toList();
            if (owed.size() == 1) return PhraseStep.as("đã trả hết nợ " + owed.getFirst().name());
        }
        var m = Pattern.compile("^" + NAME + " (?:da )?tra (?:het|xong|du)(?: no| tien)?(?: (?:cho )?(?:toi|minh|tui))?(?: roi)?$").matcher(f);
        if (m.matches()) {
            var due = balance(uid, s.substring(m.start(1), m.end(1)), true);
            if (due != null) return PhraseStep.as(due.name() + " trả tôi " + due.amount() + "đ");
        }
        m = Pattern.compile("^" + NAME + " (?:da |vua |moi )?tra(?: (?:toi|minh|tui))?(?: duoc)?(?: mot| 1)? nua(?: so no| tien| so tien)?(?: roi)?$").matcher(f);
        if (m.matches()) {
            var due = balance(uid, s.substring(m.start(1), m.end(1)), true);
            if (due != null) return PhraseStep.as(due.name() + " trả tôi " + due.amount() / 2 + "đ");
        }
        // "Lan trả rồi": bộ sổ nợ luôn hỏi lại trước khi đóng cả khoản
        m = Pattern.compile("^" + NAME + " (?:da |vua |moi )?tra(?: tien| no)?(?: (?:cho )?(?:toi|minh|tui))? roi$").matcher(f);
        if (m.matches()) {
            var due = balance(uid, s.substring(m.start(1), m.end(1)), true);
            if (due != null) return PhraseStep.as(due.name() + " trả tôi " + due.amount() + "đ");
        }
        m = Pattern.compile("^(?:" + EverydayText.ME + ")?(?:da |vua )?tra (?:het|xong)(?: no)?(?: cho)? " + NAME + "(?: roi)?$").matcher(f);
        if (m.matches()) {
            String name = s.substring(m.start(1), m.end(1)).replaceFirst(EverydayText.F + " rồi$", "");
            if (balance(uid, name, false) != null) return PhraseStep.as("đã trả hết nợ " + balance(uid, name, false).name());
        }
        m = Pattern.compile("^(?:" + EverydayText.ME + ")?(?:da |vua )?tra (?:cho )?" + NAME + " (?:duoc )?(?:mot )?nua(?: so no)?(?: roi)?$").matcher(f);
        if (m.matches()) {
            var owe = balance(uid, s.substring(m.start(1), m.end(1)), false);
            if (owe != null) return PhraseStep.as("đã trả " + owe.name() + " " + owe.amount() / 2 + "đ");
        }
        m = Pattern.compile("^(?:xoa|bo|tha)(?: het)? no (?:cho |cua )?" + NAME + "$").matcher(f);
        if (m.matches()) {
            var due = balance(uid, s.substring(m.start(1), m.end(1)), true);
            if (due != null) return PhraseStep.say(due.name() + " còn nợ bạn " + EverydayText.money(due.amount()) + ". Bot chưa có thao tác xóa nợ riêng. Để đóng khoản này, nhắn “" + due.name() + " trả tôi " + due.amount() + "đ”. Chưa đổi gì.");
        }
        return null;
    }

    @Override
    public PhraseStep splits(String s, String g) {
        // "ứng tiền vé xe cho Tú 250k", "mình trả hộ Lan vé phim 120k"
        var m = Pattern.compile("^(?:" + EverydayText.ME + ")?(?:vua |da )?(?:ung|tra ho|mua ho|dong ho|tra giup)(?: tien)?(?: .+?)? cho " + NAME + " " + EverydayText.AMT + "$").matcher(g);
        if (m.matches() && !g.startsWith("dong ho ")) return PhraseStep.as("ứng hộ " + person(s.substring(m.start(1), m.end(1))) + " " + EverydayText.compact(s.substring(m.start(2), m.end(2))));
        m = Pattern.compile(EverydayText.F + "^(?:(?:tôi|mình|tui|t) )?(?:vừa |đã )?(?:trả hộ|trả giúp|mua hộ|ứng cho) ((?-i:\\p{Lu})\\p{L}*)(?: [^\\d]+)? (\\d\\S*)$").matcher(s);
        if (m.matches()) return PhraseStep.as("ứng hộ " + m.group(1) + " " + m.group(2));
        if (!g.matches(".*\\b(?:chia|share|con lai (?:minh|toi)|cung chia)\\b.*") || g.matches(".*\\b(?:chia tay|tinh ca (?:toi|minh)|ca toi|ca minh)\\b.*") || g.matches("^toi tra .* chia deu toi.*")) return null;
        var sum = Pattern.compile(EverydayText.AMT).matcher(g);
        if (!sum.find()) return null;
        String amount = EverydayText.compact(s.substring(sum.start(1), sum.end(1)));
        // Có phần riêng của từng người: "mình trả 500k tiền ăn, Nam 200k còn lại mình"
        var portion = Pattern.compile("^(?:" + EverydayText.ME + ")?(?:tra|chi|thanh toan) " + EverydayText.AMT + "(?: (.+?))?, ?" + NAME + " " + EverydayText.AMT + ",? con lai (?:minh|toi|tui)$").matcher(g);
        long rest = portion.matches() ? spending.value(amount) - spending.value(EverydayText.compact(s.substring(portion.start(4), portion.end(4)))) : 0;
        if (rest > 0)
            return PhraseStep.say("Khoản này gồm phần của bạn " + EverydayText.money(rest) + " và phần trả giúp " + person(s.substring(portion.start(3), portion.end(3))) + " " + EverydayText.money(spending.value(EverydayText.compact(s.substring(portion.start(4), portion.end(4)))))
                    + ". Bạn gửi hai câu giúp mình: “chi " + rest / 1000 + "k " + (portion.group(2) == null ? "phần của mình" : s.substring(portion.start(2), portion.end(2))) + "” và “ứng hộ "
                    + person(s.substring(portion.start(3), portion.end(3))) + " " + EverydayText.compact(s.substring(portion.start(4), portion.end(4))) + "”. Chưa ghi.");
        var tail = Pattern.compile(EverydayText.F + "\\b(?:chia|share)\\b(?: đều| đôi)?(?: (?:cho|ra|làm))?(?: (\\d{1,2})(?: người| phần)?)?(?: (?:với|cho|cùng|gồm))?(.*)$").matcher(s);
        if (!tail.find()) return null;
        String after = tail.group(2).replaceAll(EverydayText.F + "\\b(?:nhé|nha|đi)\\b", "").replaceFirst(EverydayText.AMT, "").strip();
        String head = (s.substring(0, tail.start())).strip();
        if (s.toLowerCase(Locale.ROOT).startsWith("share ")) {
            var share = Pattern.compile(EverydayText.F + "^share (?:tiền )?(.+?) \\S*\\d\\S* (?:với|cùng) (.+)$").matcher(s);
            if (!share.matches()) return null;
            head = share.group(1);
            after = share.group(2);
        }
        String label = head.replace(s.substring(sum.start(1), sum.end(1)), " ").replaceAll(EverydayText.F + "\\b(?:mình|tôi|tui|t) (?:vừa |đã )?(?:trả|thanh toán|chi)\\b|^(?:trả|chi) |\\b(?:hết|tiền)\\b|,", " ").replaceAll("\\s+", " ").strip();
        if (label.isEmpty()) label = "tiền chung";
        if (after.isEmpty()) {
            if (tail.group(1) == null) return null;
            long total = spending.value(amount);
            return PhraseStep.say("Mỗi người " + EverydayText.money(total / Integer.parseInt(tail.group(1))) + ". Để ghi, cho mình biết tên những người còn lại, ví dụ “mình trả " + amount + " " + label + " chia đều với Nam, Lan”. Chưa ghi.");
        }
        if (!PEOPLE.matcher(after).matches()) return null;
        // "Nam Hùng mình" không có dấu phẩy: mỗi từ viết hoa là một người
        String listed = after.matches(".*(?:,| và | với | cùng ).*") ? after : after.matches("(?:\\p{Lu}\\p{L}*|mình|tôi|tui)(?: (?:\\p{Lu}\\p{L}*|mình|tôi|tui))+") ? after.replace(" ", ", ") : after;
        var names = new LinkedHashSet<String>();
        for (String name : listed.split(EverydayText.F + ", ?| và | với | cùng ")) {
            String n = name.strip();
            if (n.isEmpty() || n.matches(EverydayText.F + "mình|tôi|tui|t|tớ")) continue;
            names.add(person(n));
        }
        if (names.isEmpty()) return null;
        if (tail.group(1) != null && Integer.parseInt(tail.group(1)) != names.size() + 1)
            return PhraseStep.say("Bạn chia " + tail.group(1) + " người nhưng mình thấy " + names.size() + " tên ngoài bạn. Bạn ghi lại danh sách giúp mình. Chưa ghi.");
        return PhraseStep.as("tôi trả " + amount + " " + label + " chia đều tôi, " + String.join(", ", names));
    }
}
