package vn.botnhacviec.debt.utils;

import vn.botnhacviec.debt.constants.DebtLanguageMessages;
import vn.botnhacviec.debt.constants.DebtLanguagePatterns;
import vn.botnhacviec.expense.utils.MoneyIntent;
import vn.botnhacviec.language.utils.ChatLanguage;

import java.util.List;
import java.util.regex.Pattern;

import static vn.botnhacviec.expense.constants.SpendingTextPatterns.MONEY;

/** Normalize a complete utterance, keeping the original spelling of the counterparty. */
public final class DebtLanguage {
    private DebtLanguage() {}

    public enum Kind { BORROW, LEND, PAY, RECEIVE, OWE, DUE, ASK_OWE, ASK_DUE, CLOSE, COLLECT }
    public record Turn(Kind kind, String name, String amount, boolean completed) {
        public String canonical() {
            String paid = completed ? DebtLanguageMessages.DA_TRA : DebtLanguageMessages.TRA;
            return switch (kind) {
                case BORROW -> DebtLanguageMessages.VAY_THEM.formatted(name, amount);
                case LEND -> DebtLanguageMessages.CHO_VAY_THEM.formatted(name, amount);
                case PAY -> paid+name+" "+amount;
                case RECEIVE -> DebtLanguageMessages.TRA_TOI.formatted(name, amount);
                case OWE -> DebtLanguageMessages.TOI_NO.formatted(name, amount);
                case DUE -> DebtLanguageMessages.NO_TOI.formatted(name, amount);
                case ASK_OWE -> DebtLanguageMessages.TOI_NO_BAO_NHIEU.formatted(name);
                case ASK_DUE -> DebtLanguageMessages.NO_TOI_BAO_NHIEU.formatted(name);
                case CLOSE -> DebtLanguageMessages.HET_NO.formatted(paid, name);
                case COLLECT -> DebtLanguageMessages.TRA_TOI_HET.formatted(name);
            };
        }
    }
    private record Rule(Kind kind, Pattern pattern, boolean amount) {
        Rule(Kind kind, String expression) {
            this(kind,Pattern.compile("^"+expression+"$"),expression.contains(DebtLanguagePatterns.AMT));
        }
    }
    private static final List<Rule> RULES = List.of(
            new Rule(Kind.ASK_DUE,DebtLanguagePatterns.NAME+" (?:van |dang |con )*(?:no|thieu|vay|muon)(?: cua)? "+DebtLanguagePatterns.SELF+" "+DebtLanguagePatterns.HOW),
            new Rule(Kind.ASK_OWE,DebtLanguagePatterns.ME+"(?:van |dang |con )*(?:no|thieu|vay|muon)(?: cua)? "+DebtLanguagePatterns.NAME+" "+DebtLanguagePatterns.HOW),
            new Rule(Kind.ASK_OWE,DebtLanguagePatterns.ME+"(?:con )?no "+DebtLanguagePatterns.HOW+" (?:cua |voi )?"+DebtLanguagePatterns.NAME),
            new Rule(Kind.COLLECT,DebtLanguagePatterns.NAME+" "+DebtLanguagePatterns.DONE+"(?:tra het|tra not|tra du|tat toan)(?: no)? (?:cho )?"+DebtLanguagePatterns.SELF),
            new Rule(Kind.COLLECT,DebtLanguagePatterns.NAME+" "+DebtLanguagePatterns.DONE+"tra (?:cho )?"+DebtLanguagePatterns.SELF+" (?:het|not|du)(?: no| tien)?"),
            new Rule(Kind.CLOSE,DebtLanguagePatterns.ME+DebtLanguagePatterns.DONE+"(?:tra het|tra not|tat toan|tra du)(?: no)? (?:cho |voi )?"+DebtLanguagePatterns.NAME),
            new Rule(Kind.RECEIVE,DebtLanguagePatterns.NAME+" "+DebtLanguagePatterns.DONE+DebtLanguagePatterns.RETURN+" (?:cho )?"+DebtLanguagePatterns.SELF+" "+DebtLanguagePatterns.AMT+"(?: tien no| tien vay| tien muon)?"),
            new Rule(Kind.RECEIVE,DebtLanguagePatterns.NAME+" "+DebtLanguagePatterns.DONE+DebtLanguagePatterns.RETURN+" "+DebtLanguagePatterns.AMT+" (?:cho )?"+DebtLanguagePatterns.SELF),
            new Rule(Kind.RECEIVE,DebtLanguagePatterns.NAME+" "+DebtLanguagePatterns.DONE+"(?:ck|chuyen|chuyen khoan|gui) (?:cho )?"+DebtLanguagePatterns.SELF+" "+DebtLanguagePatterns.AMT+" tien no"),
            new Rule(Kind.RECEIVE,DebtLanguagePatterns.ME+DebtLanguagePatterns.DONE+"(?:thu hoi(?: no)?|thu duoc no|nhan lai) (?:tu )?"+DebtLanguagePatterns.NAME+" "+DebtLanguagePatterns.AMT+"(?: tien no)?"),
            new Rule(Kind.RECEIVE,DebtLanguagePatterns.ME+DebtLanguagePatterns.DONE+"(?:thu hoi(?: no)?|thu duoc|nhan lai) "+DebtLanguagePatterns.AMT+" tien no (?:tu |cua )?"+DebtLanguagePatterns.NAME),
            new Rule(Kind.PAY,DebtLanguagePatterns.ME+DebtLanguagePatterns.DONE+DebtLanguagePatterns.RETURN+" (?:cho )?"+DebtLanguagePatterns.NAME+" "+DebtLanguagePatterns.AMT+"(?: tien no| tien vay| tien muon)?"),
            new Rule(Kind.PAY,DebtLanguagePatterns.ME+DebtLanguagePatterns.DONE+DebtLanguagePatterns.RETURN+" "+DebtLanguagePatterns.AMT+"(?: tien no)? cho "+DebtLanguagePatterns.NAME),
            new Rule(Kind.PAY,DebtLanguagePatterns.ME+DebtLanguagePatterns.DONE+"(?:ck|chuyen khoan|chuyen|gui) (?:cho )?"+DebtLanguagePatterns.NAME+" "+DebtLanguagePatterns.AMT+" tien no"),
            new Rule(Kind.DUE,DebtLanguagePatterns.NAME+" (?:van |dang |con )*(?:no|thieu) "+DebtLanguagePatterns.SELF+" "+DebtLanguagePatterns.AMT),
            new Rule(Kind.OWE,DebtLanguagePatterns.ME+"(?:van |dang |con )*(?:no|thieu) "+DebtLanguagePatterns.NAME+" "+DebtLanguagePatterns.AMT),
            new Rule(Kind.BORROW,DebtLanguagePatterns.NAME+" "+DebtLanguagePatterns.DONE+"cho "+DebtLanguagePatterns.SELF+" "+DebtLanguagePatterns.LOAN+" "+DebtLanguagePatterns.AMT),
            new Rule(Kind.LEND,DebtLanguagePatterns.NAME+" "+DebtLanguagePatterns.DONE+DebtLanguagePatterns.LOAN+" (?:cua |tu )?"+DebtLanguagePatterns.SELF+" "+DebtLanguagePatterns.AMT),
            new Rule(Kind.LEND,DebtLanguagePatterns.NAME+" "+DebtLanguagePatterns.DONE+DebtLanguagePatterns.LOAN+" "+DebtLanguagePatterns.AMT+" (?:cua |tu )"+DebtLanguagePatterns.SELF),
            new Rule(Kind.LEND,DebtLanguagePatterns.ME+DebtLanguagePatterns.DONE+"cho "+DebtLanguagePatterns.NAME+" "+DebtLanguagePatterns.LOAN+" "+DebtLanguagePatterns.AMT),
            new Rule(Kind.LEND,DebtLanguagePatterns.ME+DebtLanguagePatterns.DONE+"cho "+DebtLanguagePatterns.LOAN+" "+DebtLanguagePatterns.NAME+" "+DebtLanguagePatterns.AMT),
            new Rule(Kind.LEND,DebtLanguagePatterns.ME+DebtLanguagePatterns.DONE+"cho "+DebtLanguagePatterns.NAME+" "+DebtLanguagePatterns.AMT+" (?:vay|muon)"),
            new Rule(Kind.BORROW,DebtLanguagePatterns.ME+DebtLanguagePatterns.DONE+"(?:di )?"+DebtLanguagePatterns.LOAN+" (?:cua |tu )?"+DebtLanguagePatterns.NAME+" "+DebtLanguagePatterns.AMT),
            new Rule(Kind.BORROW,DebtLanguagePatterns.ME+DebtLanguagePatterns.DONE+DebtLanguagePatterns.LOAN+" "+DebtLanguagePatterns.AMT+" (?:cua |tu )"+DebtLanguagePatterns.NAME)
    );

    public static boolean validName(String name) {
        // Keep accented proper names distinct from time words and transaction verbs.
        String f=ChatLanguage.fold(DebtLanguagePatterns.TUAN_TAM_THANG_TIEN.matcher(name).replaceAll("ten"));
        return !DebtLanguagePatterns.BLOCKED_NAME.matcher(f).find() && !DebtLanguagePatterns.TOI_TUI_TO_EM.matcher(f).matches()
                && !DebtLanguagePatterns.MINH_TO_NO_NGUOI.matcher(name).matches();
    }

    public static boolean uncertain(String f) {
        return DebtLanguagePatterns.DEBT_WORDS.matcher(f).find() && DebtLanguagePatterns.UNCERTAIN.matcher(f).find();
    }

    public static boolean isLoan(String text) {
        return DebtLanguagePatterns.VAY_MUON_NO_THIEU.matcher(text).matches();
    }

    public static String queryAlias(String f) {
        if (DebtLanguagePatterns.XEM_TONG_SO_DANH.matcher(f).matches()
                || DebtLanguagePatterns.DANG_CON_VAY_MUON.matcher(f).matches())
            return DebtLanguageMessages.TOI_NO_AI;
        if (DebtLanguagePatterns.XEM_TONG_SO_DANH_2.matcher(f).matches()
                || DebtLanguagePatterns.NHUNG_AI_DANG_CON.matcher(f).matches()
                || DebtLanguagePatterns.DANG_DA_CHO_NHUNG.matcher(f).matches())
            return DebtLanguageMessages.AI_NO_TOI;
        if (DebtLanguagePatterns.XEM_BAO_CAO_TONG.matcher(f).matches())
            return DebtLanguageMessages.CONG_NO;
        return null;
    }

    public static Turn parse(String text) {
        // “Minh” is a name. Mask it with the same length before matching “mình”.
        String f=ChatLanguage.fold(DebtLanguagePatterns.MINH.matcher(text).replaceAll("xxxx"));
        if (!DebtLanguagePatterns.DEBT_WORDS.matcher(f).find() || uncertain(f) || DebtLanguagePatterns.MUON_VAY_TRA_LAI.matcher(text).matches()) return null;
        boolean done=DebtLanguagePatterns.DONE_WORDS.matcher(f).find();
        f=DebtLanguagePatterns.ROI_DO_XONG_RUI.matcher(f).replaceFirst("");
        for (var rule : RULES) {
            var m=rule.pattern.matcher(f);
            if(!m.matches()) continue;
            String name=text.substring(m.start("who"),m.end("who"));
            if(!validName(name)) continue;
            String sum=rule.amount?m.group("sum"):"";
            if(rule.amount && !MONEY.matcher(sum).matches()) return null;
            return new Turn(rule.kind,name,sum,done);
        }
        return null;
    }

    public static String collectorName(String text) {
        String f=ChatLanguage.fold(DebtLanguagePatterns.MINH.matcher(text).replaceAll("xxxx"));
        var m=DebtLanguagePatterns.MISSING_AMOUNT.matcher(f);
        if(!m.matches() || uncertain(f)) return null;
        String name=text.substring(m.start("who"),m.end("who"));
        return validName(name) ? name : null;
    }

    public static Turn unnamedRecipient(String text) {
        String f=ChatLanguage.fold(text);
        var m=DebtLanguagePatterns.PARTIAL.matcher(f);
        if(!m.matches() || uncertain(f)) return null;
        String name=text.substring(m.start("who"),m.end("who"));
        if(!validName(name) || !MoneyIntent.money(m.group("sum"))) return null;
        return new Turn(Kind.RECEIVE,name,m.group("sum"),false);
    }
}
