package vn.botnhacviec.debt.utils;

import vn.botnhacviec.expense.utils.MoneyIntent;
import vn.botnhacviec.language.utils.ChatLanguage;

import java.util.List;
import java.util.regex.Pattern;

import static vn.botnhacviec.expense.utils.SpendingText.MONEY;

/** Normalize a complete utterance, keeping the original spelling of the counterparty. */
public final class DebtLanguage {
    private DebtLanguage() {}
    private static final String SELF = "(?:toi|minh|tui|to|em|t)";
    private static final String ME = "(?:"+SELF+" )?";
    private static final String DONE = "(?:(?:da|vua|moi|vua moi|moi vua|co) )?";
    private static final String NAME = "(?<who>[a-z]+(?:[ '-][a-z]+){0,6}?)";
    private static final String LOAN = "(?:vay|muon|vay muon)(?: tien)?(?: them)?";
    private static final String RETURN = "(?:(?:gui|chuyen|chuyen khoan|ck|dua) )?tra(?: lai| bot| truoc| them| mot phan| dan| not)?(?: no)?";
    private static final String AMT = "(?<sum>\\d[\\d.,]*(?: *(?:k|tr|trieu|ngan|nghin|d|dong|vnd|₫))?)";
    private static final String HOW = "(?:bao nhieu(?: tien)?|bao nhiu|nhieu|bn|bnh|bnhiu|may dong|may tien)(?: nua)?(?: roi| vay| nhi| the| ta| z)?";
    private static final Pattern BLOCKED_NAME = Pattern.compile("\\b(?:co the|cho|no|tra|vay|muon|them|bot|het|not|lai|cua|tu|tien|ai|bao nhieu|chua|khong|va|voi|hoac|giup|dum|gium|ho|xin|hoi|hen|se|sap|dinh|can|tinh|tam|duoc|dang|roi|xong|nhac|ghi|luc|hom|ngay|thang|tuan|nhan|chuyen|ck|phai|goc|lai suat)\\b");
    private static final Pattern UNCERTAIN = Pattern.compile("\\b(?:hua|hen|khat|xin no|dinh vay|dinh cho|dinh tra|tinh vay|tinh cho|tinh tra|can vay|can muon|co nen|co the|hinh nhu|tam tinh|xin gia han|doi luong|khi nao|neu|se|sap|chac|chua|khong|ko|du tinh|du dinh|du kien|muon vay|muon tra|hoi vay|hoi muon|xin vay|xin muon|cho muon ho|vay ho|vay gium|tra ho|tra gium|tra dum|dung ten|ngay mai|tuan sau|thang sau|mai moi|duoc khong|duoc ko|duoc chua)\\b");
    private static final Pattern DEBT_WORDS = Pattern.compile("\\b(?:no|vay|muon|thieu|tra|thu hoi|thu duoc|nhan lai|tat toan)\\b");
    private static final Pattern DONE_WORDS = Pattern.compile("\\b(?:da|vua|moi|roi|rui|xong)\\b");

    public enum Kind { BORROW, LEND, PAY, RECEIVE, OWE, DUE, ASK_OWE, ASK_DUE, CLOSE, COLLECT }
    public record Turn(Kind kind, String name, String amount, boolean completed) {
        public String canonical() {
            String paid = completed ? "đã trả " : "trả ";
            return switch (kind) {
                case BORROW -> "vay thêm "+name+" "+amount;
                case LEND -> "cho "+name+" vay thêm "+amount;
                case PAY -> paid+name+" "+amount;
                case RECEIVE -> name+" trả tôi "+amount;
                case OWE -> "tôi nợ "+name+" "+amount;
                case DUE -> name+" nợ tôi "+amount;
                case ASK_OWE -> "tôi nợ "+name+" bao nhiêu";
                case ASK_DUE -> name+" nợ tôi bao nhiêu";
                case CLOSE -> paid+"hết nợ "+name;
                case COLLECT -> name+" trả tôi hết";
            };
        }
    }
    private record Rule(Kind kind, Pattern pattern, boolean amount) {
        Rule(Kind kind, String expression) {
            this(kind,Pattern.compile("^"+expression+"$"),expression.contains(AMT));
        }
    }
    private static final List<Rule> RULES = List.of(
            new Rule(Kind.ASK_DUE,NAME+" (?:van |dang |con )*(?:no|thieu|vay|muon)(?: cua)? "+SELF+" "+HOW),
            new Rule(Kind.ASK_OWE,ME+"(?:van |dang |con )*(?:no|thieu|vay|muon)(?: cua)? "+NAME+" "+HOW),
            new Rule(Kind.ASK_OWE,ME+"(?:con )?no "+HOW+" (?:cua |voi )?"+NAME),
            new Rule(Kind.COLLECT,NAME+" "+DONE+"(?:tra het|tra not|tra du|tat toan)(?: no)? (?:cho )?"+SELF),
            new Rule(Kind.COLLECT,NAME+" "+DONE+"tra (?:cho )?"+SELF+" (?:het|not|du)(?: no| tien)?"),
            new Rule(Kind.CLOSE,ME+DONE+"(?:tra het|tra not|tat toan|tra du)(?: no)? (?:cho |voi )?"+NAME),
            new Rule(Kind.RECEIVE,NAME+" "+DONE+RETURN+" (?:cho )?"+SELF+" "+AMT+"(?: tien no| tien vay| tien muon)?"),
            new Rule(Kind.RECEIVE,NAME+" "+DONE+RETURN+" "+AMT+" (?:cho )?"+SELF),
            new Rule(Kind.RECEIVE,NAME+" "+DONE+"(?:ck|chuyen|chuyen khoan|gui) (?:cho )?"+SELF+" "+AMT+" tien no"),
            new Rule(Kind.RECEIVE,ME+DONE+"(?:thu hoi(?: no)?|thu duoc no|nhan lai) (?:tu )?"+NAME+" "+AMT+"(?: tien no)?"),
            new Rule(Kind.RECEIVE,ME+DONE+"(?:thu hoi(?: no)?|thu duoc|nhan lai) "+AMT+" tien no (?:tu |cua )?"+NAME),
            new Rule(Kind.PAY,ME+DONE+RETURN+" (?:cho )?"+NAME+" "+AMT+"(?: tien no| tien vay| tien muon)?"),
            new Rule(Kind.PAY,ME+DONE+RETURN+" "+AMT+"(?: tien no)? cho "+NAME),
            new Rule(Kind.PAY,ME+DONE+"(?:ck|chuyen khoan|chuyen|gui) (?:cho )?"+NAME+" "+AMT+" tien no"),
            new Rule(Kind.DUE,NAME+" (?:van |dang |con )*(?:no|thieu) "+SELF+" "+AMT),
            new Rule(Kind.OWE,ME+"(?:van |dang |con )*(?:no|thieu) "+NAME+" "+AMT),
            new Rule(Kind.BORROW,NAME+" "+DONE+"cho "+SELF+" "+LOAN+" "+AMT),
            new Rule(Kind.LEND,NAME+" "+DONE+LOAN+" (?:cua |tu )?"+SELF+" "+AMT),
            new Rule(Kind.LEND,NAME+" "+DONE+LOAN+" "+AMT+" (?:cua |tu )"+SELF),
            new Rule(Kind.LEND,ME+DONE+"cho "+NAME+" "+LOAN+" "+AMT),
            new Rule(Kind.LEND,ME+DONE+"cho "+LOAN+" "+NAME+" "+AMT),
            new Rule(Kind.LEND,ME+DONE+"cho "+NAME+" "+AMT+" (?:vay|muon)"),
            new Rule(Kind.BORROW,ME+DONE+"(?:di )?"+LOAN+" (?:cua |tu )?"+NAME+" "+AMT),
            new Rule(Kind.BORROW,ME+DONE+LOAN+" "+AMT+" (?:cua |tu )"+NAME)
    );

    public static boolean validName(String name) {
        // Keep accented proper names distinct from time words and transaction verbs.
        String f=ChatLanguage.fold(name.replaceAll("(?iuU)\\b(?:Tuấn|Tâm|Thắng|Tiến|Đăng|Nhân|Hồ|Định|Tú|Tư|Thêm|Trà)\\b","ten"));
        return !BLOCKED_NAME.matcher(f).find() && !f.matches("toi|tui|t|to|em|di|con|da|vua|moi|(?:toi|minh|tui|t|em) (?:da|vua|moi)")
                && !name.matches("(?iuU)mình|tớ|nó|người ta|bạn ấy|anh ấy|chị ấy");
    }

    public static boolean uncertain(String f) {
        return DEBT_WORDS.matcher(f).find() && UNCERTAIN.matcher(f).find();
    }

    public static boolean isLoan(String text) {
        return text.matches("(?iuU).*\\b(?:vay|mượn|nợ|no|muon|thiếu|thieu)\\b.*");
    }

    public static String queryAlias(String f) {
        if (f.matches("(?:xem |tong |so |danh sach )?(?:no phai tra|khoan phai tra|phai tra|tien di vay|tien da vay|cac khoan vay|tien vay)(?: la)?(?: "+HOW+")?")
                || f.matches(ME+"(?:dang |con )?(?:vay|muon|thieu)(?: tien)? (?:cua )?(?:nhung )?ai(?: "+HOW+")?"))
            return "tôi nợ ai";
        if (f.matches("(?:xem |tong |so |danh sach )?(?:no phai thu|khoan phai thu|phai thu|tien cho vay|tien cho muon|cac khoan cho vay)(?: la)?(?: "+HOW+")?")
                || f.matches("(?:nhung )?ai (?:dang |con )?(?:vay|muon|thieu)(?: tien)? (?:cua )?"+SELF+"(?: "+HOW+")?")
                || f.matches(ME+"(?:dang |da )?cho (?:nhung )?ai (?:vay|muon)(?: tien)?"))
            return "ai nợ tôi";
        if (f.matches("(?:xem |bao cao |tong ket |tong hop |thong ke )?(?:cong no|so no hai chieu|no hai chieu|no va phai thu|phai thu va phai tra)"))
            return "công nợ";
        return null;
    }

    public static Turn parse(String text) {
        // “Minh” is a name. Mask it with the same length before matching “mình”.
        String f=ChatLanguage.fold(text.replaceAll("\\bMinh\\b","xxxx"));
        if (!DEBT_WORDS.matcher(f).find() || uncertain(f) || text.matches("(?iuU).*\\b(?:muốn|váy|trà|lãi|vậy mà)\\b.*")) return null;
        boolean done=DONE_WORDS.matcher(f).find();
        f=f.replaceFirst(" (?:roi do|xong roi|roi|rui|xong|nhe|nha)$","");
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

    private static final Pattern PARTIAL = Pattern.compile("^"+NAME+" "+DONE+"tra(?: bot| them| truoc)? "+AMT+"(?: roi)?$");
    private static final Pattern MISSING_AMOUNT = Pattern.compile("^"+NAME+" "+DONE+RETURN+" (?:cho )?"+SELF+"$");
    public static String collectorName(String text) {
        String f=ChatLanguage.fold(text.replaceAll("\\bMinh\\b","xxxx"));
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
