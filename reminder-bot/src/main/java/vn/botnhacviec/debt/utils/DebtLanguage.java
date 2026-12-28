package vn.botnhacviec.debt.utils;

import vn.botnhacviec.debt.constants.DebtLanguageMessages;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.ledger.utils.MoneyIntent;

import java.util.List;
import java.util.regex.Pattern;

import static vn.botnhacviec.debt.constants.DebtLanguagePatterns.*;

import static vn.botnhacviec.language.constants.SpendingTextPatterns.MONEY;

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
            this(kind,Pattern.compile("^"+expression+"$"),expression.contains(AMT));
        }
    }
    private static final List<Rule> RULES = List.of(
            new Rule(Kind.ASK_DUE,
                    NAME+" (?:van |dang |con )*(?:no|thieu|vay|muon)(?: cua)? "+SELF+" "+HOW),
            new Rule(Kind.ASK_OWE,
                    ME+"(?:van |dang |con )*(?:no|thieu|vay|muon)(?: cua)? "+NAME+" "+HOW),
            new Rule(Kind.ASK_OWE,ME+"(?:con )?no "+HOW+" (?:cua |voi )?"+NAME),
            new Rule(Kind.COLLECT,
                    NAME+" "+DONE+"(?:tra het|tra not|tra du|tat toan)(?: no)? (?:cho )?"+SELF),
            new Rule(Kind.COLLECT,
                    NAME+" "+DONE+"tra (?:cho )?"+SELF+" (?:het|not|du)(?: no| tien)?"),
            new Rule(Kind.CLOSE,
                    ME+DONE+"(?:tra het|tra not|tat toan|tra du)(?: no)? (?:cho |voi )?"+NAME),
            new Rule(Kind.RECEIVE,
                    NAME+" "+DONE+RETURN+" (?:cho )?"+SELF+" "+AMT+"(?: tien no| tien vay| tien muon)?"),
            new Rule(Kind.RECEIVE,
                    NAME+" "+DONE+RETURN+" "+AMT+" (?:cho )?"+SELF),
            new Rule(Kind.RECEIVE,
                    NAME+" "+DONE+"(?:ck|chuyen|chuyen khoan|gui) (?:cho )?"+SELF+" "+AMT+" tien no"),
            new Rule(Kind.RECEIVE,
                    ME+DONE+"(?:thu hoi(?: no)?|thu duoc no|nhan lai) (?:tu )?"+NAME+" "+AMT+"(?: tien no)?"),
            new Rule(Kind.RECEIVE,
                    ME+DONE+"(?:thu hoi(?: no)?|thu duoc|nhan lai) "+AMT+" tien no (?:tu |cua )?"+NAME),
            new Rule(Kind.PAY,
                    ME+DONE+RETURN+" (?:cho )?"+NAME+" "+AMT+"(?: tien no| tien vay| tien muon)?"),
            new Rule(Kind.PAY,
                    ME+DONE+RETURN+" "+AMT+"(?: tien no)? cho "+NAME),
            new Rule(Kind.PAY,
                    ME+DONE+"(?:ck|chuyen khoan|chuyen|gui) (?:cho )?"+NAME+" "+AMT+" tien no"),
            new Rule(Kind.DUE,NAME+" (?:van |dang |con )*(?:no|thieu) "+SELF+" "+AMT),
            new Rule(Kind.OWE,ME+"(?:van |dang |con )*(?:no|thieu) "+NAME+" "+AMT),
            new Rule(Kind.BORROW,
                    NAME+" "+DONE+"cho "+SELF+" "+LOAN+" "+AMT),
            new Rule(Kind.LEND,
                    NAME+" "+DONE+LOAN+" (?:cua |tu )?"+SELF+" "+AMT),
            new Rule(Kind.LEND,
                    NAME+" "+DONE+LOAN+" "+AMT+" (?:cua |tu )"+SELF),
            new Rule(Kind.LEND,
                    ME+DONE+"cho "+NAME+" "+LOAN+" "+AMT),
            new Rule(Kind.LEND,
                    ME+DONE+"cho "+LOAN+" "+NAME+" "+AMT),
            new Rule(Kind.LEND,ME+DONE+"cho "+NAME+" "+AMT+" (?:vay|muon)"),
            new Rule(Kind.BORROW,
                    ME+DONE+"(?:di )?"+LOAN+" (?:cua |tu )?"+NAME+" "+AMT),
            new Rule(Kind.BORROW,
                    ME+DONE+LOAN+" "+AMT+" (?:cua |tu )"+NAME)
    );

    public static boolean validName(String name) {
        // Keep accented proper names distinct from time words and transaction verbs.
        String f=ChatLanguage.fold(TUAN_TAM_THANG_TIEN.matcher(name).replaceAll("ten"));
        return !BLOCKED_NAME.matcher(f).find() && !TOI_TUI_TO_EM.matcher(f).matches()
                && !MINH_TO_NO_NGUOI.matcher(name).matches();
    }

    public static boolean uncertain(String f) {
        return DEBT_WORDS.matcher(f).find() && UNCERTAIN.matcher(f).find();
    }

    public static boolean isLoan(String text) {
        return VAY_MUON_NO_THIEU.matcher(text).matches();
    }

    public static String queryAlias(String f) {
        if (XEM_TONG_SO_DANH.matcher(f).matches()
                || DANG_CON_VAY_MUON.matcher(f).matches())
            return DebtLanguageMessages.TOI_NO_AI;
        if (XEM_TONG_SO_DANH_2.matcher(f).matches()
                || NHUNG_AI_DANG_CON.matcher(f).matches()
                || DANG_DA_CHO_NHUNG.matcher(f).matches())
            return DebtLanguageMessages.AI_NO_TOI;
        if (XEM_BAO_CAO_TONG.matcher(f).matches())
            return DebtLanguageMessages.CONG_NO;
        return null;
    }

    public static Turn parse(String text) {
        // “Minh” is a name. Mask it with the same length before matching “mình”.
        String f=ChatLanguage.fold(MINH.matcher(text).replaceAll("xxxx"));
        if (!DEBT_WORDS.matcher(f).find() || uncertain(f) || MUON_VAY_TRA_LAI.matcher(text).matches()) return null;
        boolean done=DONE_WORDS.matcher(f).find();
        f=ROI_DO_XONG_RUI.matcher(f).replaceFirst("");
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
        String f=ChatLanguage.fold(MINH.matcher(text).replaceAll("xxxx"));
        var m=MISSING_AMOUNT.matcher(f);
        if(!m.matches() || uncertain(f)) return null;
        String name=text.substring(m.start("who"),m.end("who"));
        return validName(name) ? name : null;
    }

    public static Turn unnamedRecipient(String text) {
        String f=ChatLanguage.fold(text);
        var m=PARTIAL.matcher(f);
        if(!m.matches() || uncertain(f)) return null;
        String name=text.substring(m.start("who"),m.end("who"));
        if(!validName(name) || !MoneyIntent.money(m.group("sum"))) return null;
        return new Turn(Kind.RECEIVE,name,m.group("sum"),false);
    }
}
