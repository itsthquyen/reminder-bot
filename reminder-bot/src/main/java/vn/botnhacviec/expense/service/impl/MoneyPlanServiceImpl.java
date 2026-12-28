package vn.botnhacviec.expense.service.impl;

import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;
import vn.botnhacviec.common.constants.MoneyLimits;
import vn.botnhacviec.common.dto.Decision;
import vn.botnhacviec.debt.dto.DebtView;
import vn.botnhacviec.debt.service.DebtLedgerService;
import vn.botnhacviec.expense.constants.ExpenseCodes;
import vn.botnhacviec.expense.constants.ExpenseLimits;
import vn.botnhacviec.expense.constants.ExpenseWords;
import vn.botnhacviec.expense.constants.MoneyPlanMessages;
import vn.botnhacviec.expense.constants.MoneyPlanPatterns;
import vn.botnhacviec.expense.dto.InterpretedLine;
import vn.botnhacviec.expense.dto.InterpretedTransactions;
import vn.botnhacviec.expense.dto.MoneyPlan;
import vn.botnhacviec.expense.dto.MoneyPlanDecision;
import vn.botnhacviec.expense.dto.MoneyPlanShare;
import vn.botnhacviec.expense.repository.MoneyPlanRepository;
import vn.botnhacviec.expense.service.MoneyPlanCommitService;
import vn.botnhacviec.expense.service.MoneyPlanService;
import vn.botnhacviec.expense.service.MoneyPlanUndoService;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.language.utils.TextNormalizer;
import vn.botnhacviec.wallet.service.WalletService;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;

import static vn.botnhacviec.language.constants.SpendingTextPatterns.*;
import static vn.botnhacviec.language.utils.SpendingText.*;

@Service
public class MoneyPlanServiceImpl implements MoneyPlanService {
    private final MoneyPlanRepository repository;
    private final WalletService wallets;
    private final DebtLedgerService debts;
    private final ObjectMapper json;
    private final MoneyPlanUndoService undos;
    private final MoneyPlanCommitService commits;

    public MoneyPlanServiceImpl(MoneyPlanRepository repository,WalletService wallets,DebtLedgerService debts,ObjectMapper json,
            MoneyPlanUndoService undos, MoneyPlanCommitService commits) {
        this.commits = commits;
        this.undos = undos;
        this.repository = repository; this.wallets=wallets; this.debts=debts; this.json=json;
    }

    @Override
    public String encode(MoneyPlan p) {return json.writeValueAsString(p);}
    @Override
    public MoneyPlan decode(String s) {return json.readValue(s,MoneyPlan.class);}

    private long price(String input) {
        var match=MONEY.matcher(ChatLanguage.fold(input));
        if(!match.matches() || match.group(2)==null && !MoneyPlanPatterns.PLAIN_PRICE.matcher(match.group(1)).matches())
            throw new IllegalArgumentException(MoneyPlanMessages.CAN_SO_TIEN_KEM_DON);
        long n=parseAmount(match.group(1),match.group(2));
        if(n<0 || n>MoneyLimits.MAX_AMOUNT) throw new IllegalArgumentException(MoneyPlanMessages.VUOT_GIOI_HAN_SO_TIEN);
        return n;
    }

    private static String piece(String text,Matcher m,int i) { return text.substring(m.start(i),m.end(i)).strip(); }

    @Override
    public MoneyPlanDecision parse(long uid,String raw,LocalDate day,InterpretedTransactions ai,Long chosen) {
        return Decision.firstOf(new PlanDraft(uid, raw, day, ai, chosen), null,
                this::showWallets, this::startPlan, this::byKind, this::finishPlan);
    }

    /** Câu đang đọc và những gì các bước trước đã biết. */
    private static final class PlanDraft {
        private final long uid;
        private final String raw;
        private final LocalDate day;
        private final InterpretedTransactions ai;
        private final Long chosen;
        private String text;
        private String f;
        private String kind;
        private String label;
        private Long wallet;
        private Long to;
        private Long trip;
        private long total;
        private long fee;
        private List<MoneyPlanShare> shares;
        private List<InterpretedLine> lines;
        private StringBuilder out;
        private Matcher creation;
        private Matcher transfer;
        private Matcher change;
        private boolean equal;
        private String names;
        private String[] people;
        private List<MoneyPlanShare> items;
        private boolean self;

        private PlanDraft(long uid, String raw, LocalDate day, InterpretedTransactions ai, Long chosen) {
            this.uid = uid;
            this.raw = raw;
            this.day = day;
            this.ai = ai;
            this.chosen = chosen;
        }
    }

    /** Hoàn tác, xem ví, xem số dư; câu của bộ khác thì nhường. */
    private Decision<MoneyPlanDecision> showWallets(PlanDraft plan) {
        plan.text=MoneyPlanPatterns.ENDING_PUNCTUATION.matcher(normalizeMoney(TextNormalizer.nfc(plan.raw.strip())).replaceAll("\\s+"," "))
                .replaceFirst("").strip();
        plan.f=ChatLanguage.fold(plan.text);
        var undo=MoneyPlanPatterns.HOAN_TAC_HUY_HOA.matcher(plan.f);
        if(plan.ai==null && undo.matches() && !plan.raw.contains("?")) return Decision.of(undos.reversal(plan.uid,undo.group(1),plan.day));
        if(plan.ai!=null && plan.ai.error()!=null) return Decision.of(MoneyPlanDecision.say(plan.ai.error()));
        if(plan.ai==null && MoneyPlanPatterns.DANH_SACH_VI_CAC.matcher(plan.f).matches()) return Decision.of(MoneyPlanDecision.say(wallets.show(plan.uid)));
        if(plan.ai==null && MoneyPlanPatterns.SO_DU_VI_XEM.matcher(plan.f).matches()) {
            String key=MoneyPlanPatterns.CON_CO_BAO_NHIEU.matcher(MoneyPlanPatterns.SO_DU_VI_XEM_2.matcher(plan.f).replaceFirst("")).replaceFirst("");
            var w=wallets.named(plan.uid,key);
            return Decision.of(MoneyPlanDecision.say(MoneyPlanMessages.VI.formatted(w.name(), money(w.balance()),
                    (w.primary()?MoneyPlanMessages.MAC_DINH:""))));
        }
        if(plan.ai==null && (plan.raw.startsWith("/")  || MoneyPlanPatterns.GHI_CHU_LUU_TIM.matcher(plan.f).matches())) return Decision.of(null);
        if(plan.ai==null && MoneyPlanPatterns.TAO_VI_MO_THEM.matcher(plan.f).matches() &&
                MoneyPlanPatterns.NGAY_MAI_DU_DINH.matcher(plan.f)
                        .matches()) return Decision.of(MoneyPlanDecision.say(MoneyPlanMessages.CHUA_GHI_CHI_XAC_NHAN));
        return Decision.next();
    }

    /** Bắt đầu một bản nháp trống. */
    private Decision<MoneyPlanDecision> startPlan(PlanDraft plan) {
        plan.kind=null;
        plan.label="";
        plan.wallet=plan.chosen==null?wallets.primary(plan.uid):plan.chosen;
        plan.to=null;
        plan.trip=null;
        if(plan.chosen!=null && plan.ai!=null) wallets.require(plan.uid,plan.chosen);
        plan.total=0;
        plan.fee=0;
        plan.shares=List.of();
        plan.lines=List.of();
        plan.out=new StringBuilder();
        plan.creation=MoneyPlanPatterns.CREATE.matcher(plan.f);
        plan.transfer=MoneyPlanPatterns.TRANSFER.matcher(plan.f);
        plan.change=MoneyPlanPatterns.DUNG_VI_CHON_MAC.matcher(plan.f);
        return Decision.next();
    }

    /** Mỗi loại thao tác đọc câu theo cách riêng. */
    private Decision<MoneyPlanDecision> byKind(PlanDraft plan) {
        if(plan.ai!=null) {
            var fromAiDone = fromAi(plan);
            if (fromAiDone.decided()) return fromAiDone;
        } else if(plan.creation.matches()) {
            var createWalletDone = createWallet(plan);
            if (createWalletDone.decided()) return createWalletDone;
        } else if(plan.change.matches()) {
            var changeWalletDone = changeWallet(plan);
            if (changeWalletDone.decided()) return changeWalletDone;
        } else if(plan.transfer.matches()) {
            var moveMoneyDone = moveMoney(plan);
            if (moveMoneyDone.decided()) return moveMoneyDone;
        } else {
            var shareBillDone = shareBill(plan);
            if (shareBillDone.decided()) return shareBillDone;
        }
        return Decision.next();
    }

    /** Chia hóa đơn hoặc ứng tiền hộ. */
    private Decision<MoneyPlanDecision> shareBill(PlanDraft plan) {
        return Decision.tryEach(plan, this::readBill, this::readPeople, this::writeBill);
    }

    /** Các khoản AI đọc được từ một đoạn dài. */
    private Decision<MoneyPlanDecision> fromAi(PlanDraft plan) {
        plan.kind=ExpenseCodes.BATCH;
        plan.label=plan.ai.source();
        plan.lines=plan.ai.lines();
        plan.trip=repository.activeTrip(plan.uid);
        long income=0;
        long expense=0;
        plan.out.append(plan.label);
        for(var line:plan.lines) {
            if(line.income()) income+=line.amount(); else expense+=line.amount();
            plan.out.append("\n").append(line.income()?"+":"−").append(money(line.amount())).append(" · ").append(line.label());
        }
        plan.out.append("\nThu ").append(money(income)).append(" · Chi ").append(money(expense));
        return Decision.next();
    }

    /** "tạo ví Momo 500k". */
    private Decision<MoneyPlanDecision> createWallet(PlanDraft plan) {
        plan.kind=ExpenseCodes.CREATE;
        String body=piece(plan.text,plan.creation,1);
        var price=MONEY.matcher(ChatLanguage.fold(body));
        if(price.find() && price.end()==body.length() && price.start()>0 && body.charAt(price.start()-1)==' ') {
            plan.total=price(price.group());
            body=MoneyPlanPatterns.SO_DU_BAN_DAU.matcher(body.substring(0,price.start()).strip()).replaceFirst("");
        }
        plan.label=wallets.cleanName(plan.uid,body,null);
        plan.out.append(MoneyPlanMessages.TAO_VI).append(plan.label).append(MoneyPlanMessages.SO_DU_DAU).append(money(plan.total));
        if(wallets.primary(plan.uid)==null) plan.out.append(MoneyPlanMessages.VI_DAU_TIEN_SE_LA);
        return Decision.next();
    }

    /** Đặt ví mặc định, đổi tên, lưu trữ. */
    private Decision<MoneyPlanDecision> changeWallet(PlanDraft plan) {
        var w=wallets.named(plan.uid,piece(plan.text,plan.change,1));
        plan.wallet=w.id();
        plan.kind=plan.f.startsWith(ExpenseWords.LUU_TRU)?ExpenseCodes.ARCHIVE:plan.f.startsWith(ExpenseWords.DOI_TEN)?ExpenseCodes.RENAME:ExpenseCodes.DEFAULT;
        if(plan.kind.equals(ExpenseCodes.RENAME)) {
            if(plan.change.group(2)==null) return Decision.of(MoneyPlanDecision.say(MoneyPlanMessages.VI_DU_DOI_TEN_TIEN));
            plan.label=wallets.cleanName(plan.uid,piece(plan.text,plan.change,2),plan.wallet);
            plan.out.append(MoneyPlanMessages.DOI_TEN_VI).append(w.name()).append(" → ").append(plan.label);
        } else plan.out.append(plan.kind.equals(ExpenseCodes.DEFAULT)?MoneyPlanMessages.DAT_VI_MAC_DINH:MoneyPlanMessages.LUU_TRU_VI).append(w.name());
        return Decision.next();
    }

    /** Chuyển tiền giữa hai ví. */
    private Decision<MoneyPlanDecision> moveMoney(PlanDraft plan) {
        plan.kind=ExpenseCodes.MOVE;
        plan.wallet=wallets.named(plan.uid,piece(plan.text,plan.transfer,2)).id();
        plan.to=wallets.named(plan.uid,piece(plan.text,plan.transfer,3)).id();
        plan.total=price(plan.transfer.group(1));
        plan.fee=plan.transfer.group(4)==null?0:price(plan.transfer.group(4));
        if(plan.wallet.equals(plan.to) || plan.total==0) return Decision.of(MoneyPlanDecision.say(MoneyPlanMessages.CHON_HAI_VI_KHAC_NHAU));
        var src=wallets.require(plan.uid,plan.wallet);
        var dst=wallets.require(plan.uid,plan.to);
        if(src.balance()<plan.total+plan.fee) return Decision.of(MoneyPlanDecision.say(MoneyPlanMessages.VI_KHONG_DU_TIEN_CHUYEN.formatted(src.name())));
        plan.out.append(MoneyPlanMessages.CHUYEN_NOI_BO).append(money(plan.total)).append(MoneyPlanMessages.PHI).append(money(plan.fee))
                .append("\n").append(src.name()).append(MoneyPlanMessages.CON).append(money(src.balance()-plan.total-plan.fee))
                .append("\n").append(dst.name()).append(MoneyPlanMessages.CO).append(money(dst.balance()+plan.total));
        return Decision.next();
    }

    /** Đọc cách chia, tổng tiền và mô tả. */
    private Decision<MoneyPlanDecision> readBill(PlanDraft plan) {
        if(!MoneyPlanPatterns.CHIA_DEU_CHO_UNG.matcher(plan.f).matches())
            return Decision.of(plan.f.startsWith(ExpenseWords.CHUYEN_)
                    && plan.f.contains(ExpenseWords.SAU_VI_)?MoneyPlanDecision.say(MoneyPlanMessages.VI_DU_CHUYEN_TU_SANG):null);
        var selection=wallets.select(plan.uid,plan.text,plan.wallet);
        plan.wallet=selection.wallet();
        String body=selection.text();
        String folded=ChatLanguage.fold(body);
        var split=MoneyPlanPatterns.SPLIT.matcher(folded);
        var front=MoneyPlanPatterns.FRONT.matcher(folded);
        plan.equal=split.matches();
        if(!plan.equal && !front.matches()) return Decision.of(MoneyPlanDecision.say(MoneyPlanMessages.VI_DU_TOI_TRA_TIEN));
        if(MoneyPlanPatterns.CHIA_DEU_NGUOI.matcher(folded).matches()) return Decision.of(null);
        if(plan.equal && !folded.contains(ExpenseWords.CHIA_DEU) && !folded.contains(ExpenseWords.CHIA_CHO)
                && !folded.contains(ExpenseWords.CHIA_TOI)
                        && !folded.contains(ExpenseWords.CHIA_MINH)) return Decision.of(MoneyPlanDecision.say(MoneyPlanMessages.GHI_RO_CHIA_DEU_VA));
        if(plan.equal) {
            var portion=piece(body,split,1);
            var m=MONEY.matcher(ChatLanguage.fold(portion));
            if(!m.find()) return Decision.of(MoneyPlanDecision.say(MoneyPlanMessages.BAN_DA_THANH_TOAN_TONG));
            plan.total=price(m.group());
            plan.label=(portion.substring(0,m.start())+" "+portion.substring(m.end())).strip();
            if(m.find()) return Decision.of(MoneyPlanDecision.say(MoneyPlanMessages.CHI_GHI_MOT_TONG_TIEN));
            plan.names=piece(body,split,2);
        } else {
            plan.names=piece(body,front,1);
            plan.label=MoneyPlanMessages.UNG_HO;
        }
        if(plan.label.isBlank()) plan.label=MoneyPlanMessages.HOA_DON_CHUNG;
        if(plan.label.length()>ExpenseLimits.MAX_SHARED_LABEL || plan.total<0) return Decision.of(MoneyPlanDecision.say(MoneyPlanMessages.HAY_RUT_NGAN_MO_TA));
        return Decision.next();
    }

    /** Đọc từng người và phần của họ. */
    private Decision<MoneyPlanDecision> readPeople(PlanDraft plan) {
        plan.people=MoneyPlanPatterns.VA_VOI.split(plan.names, -1);
        if(plan.people.length>ExpenseLimits.MAX_SHARED_PEOPLE
                || plan.people.length<1) return Decision.of(MoneyPlanDecision.say(MoneyPlanMessages.MOI_LAN_TOI_DA_15));
        Set<String> seen=new HashSet<>();
        plan.items=new ArrayList<MoneyPlanShare>();
        long each=plan.total/plan.people.length;
        plan.self=false;
        var existing=debts.side(plan.uid,true);
        for(String part:plan.people) {
            var readPersonDone = readPerson(plan, part, each, seen, existing);
            if (readPersonDone.decided()) return readPersonDone;
        }
        return Decision.next();
    }

    /** Một người trong hóa đơn chung. */
    private Decision<MoneyPlanDecision> readPerson(PlanDraft plan, String part, long each, Set<String> seen, List<DebtView> existing) {
        String name=part.strip();
        long n=each;
        if(!plan.equal) {
            var m=MONEY.matcher(ChatLanguage.fold(name));
            if(!m.find()) return Decision.of(MoneyPlanDecision.say(MoneyPlanMessages.MOI_NGUOI_CAN_CO_SO));
            n=price(m.group());
            name=(name.substring(0,m.start())+" "+name.substring(m.end())).strip();
            plan.total+=n;
        }
        if(n<=0 || plan.total>MoneyLimits.MAX_AMOUNT) return Decision.of(MoneyPlanDecision.say(MoneyPlanMessages.SO_TIEN_MOI_PHAN_PHAI));
        String key=ChatLanguage.fold(name);
        if(MoneyPlanPatterns.TOI_MINH_TUI_TO.matcher(name).matches()) {
            if(plan.self || !plan.equal) return Decision.of(MoneyPlanDecision.say(MoneyPlanMessages.CHI_GHI_BAN_MOT_LAN));
            plan.self=true;
            return Decision.next();
        }
        if(!MoneyPlanPatterns.PERSON_NAME.matcher(name).matches() || name.length()>ExpenseLimits.MAX_PERSON_NAME || !seen.add(key)
                || MoneyPlanPatterns.NGUOI_CA_TOI_TINH.matcher(key).matches())
            return Decision.of(MoneyPlanDecision.say(MoneyPlanMessages.TEN_BI_TRUNG_HOAC_CHUA));
        String who=name;
        var matches=existing.stream().filter(d->ChatLanguage.fold(d.name()).equals(key)).toList();
        if(matches.size()>1 || !matches.isEmpty() && !matches.getFirst().name().equalsIgnoreCase(who))
            return Decision.of(MoneyPlanDecision.say(MoneyPlanMessages.TEN_DE_NHAM_VOI_KHOAN.formatted(name)));
        var d=matches.isEmpty()?null:matches.getFirst();
        if(d!=null && d.amount()+n>MoneyLimits.MAX_AMOUNT) return Decision.of(MoneyPlanDecision.say(MoneyPlanMessages.SO_DU_CUA_SE_VUOT.formatted(name)));
        plan.items.add(new MoneyPlanShare(name,n,d==null?0:d.id(),d==null?0:d.revision()));
        return Decision.next();
    }

    /** Viết phần chia vào bản nháp. */
    private Decision<MoneyPlanDecision> writeBill(PlanDraft plan) {
        if(plan.items.isEmpty()) return Decision.of(MoneyPlanDecision.say(MoneyPlanMessages.CAN_IT_NHAT_MOT_NGUOI));
        if(plan.equal && !plan.self && plan.total%plan.people.length!=0) return Decision.of(MoneyPlanDecision.say(MoneyPlanMessages.CHIA_KHONG_TRON_DONG_GUI));
        plan.kind="SHARE";
        plan.trip=repository.activeTrip(plan.uid);
        plan.shares=List.copyOf(plan.items);
        long fronted=plan.items.stream().mapToLong(MoneyPlanShare::amount).sum();
        plan.out.append(plan.label).append(MoneyPlanMessages.TIEN_RA).append(money(plan.total))
                .append(MoneyPlanMessages.CHI_CUA_BAN).append(money(plan.total-fronted)).append(MoneyPlanMessages.UNG_HO_2).append(money(fronted));
        if(plan.equal && plan.self && plan.total%plan.people.length!=0) plan.out.append(MoneyPlanMessages.BAN_NHAN_PHAN_LE);
        for(var item:plan.items) plan.out.append("\n").append(item.name()).append(MoneyPlanMessages.NO_THEM).append(money(item.amount()));
        return Decision.next();
    }

    /** Bỏ câu phủ định, câu hỏi; ghép thành bản xem trước. */
    private Decision<MoneyPlanDecision> finishPlan(PlanDraft plan) {
        if(plan.ai==null && (ChatLanguage.negative(plan.text) || plan.raw.contains("?") || ChatLanguage.sensitive(plan.text)
                || MoneyPlanPatterns.NHAC_DU_KIEN_TINH.matcher(plan.f).matches()))
            return Decision.of(MoneyPlanDecision.say(MoneyPlanMessages.CAU_NAY_CHUA_XAC_DINH));
        if(plan.kind.equals("SHARE") || plan.kind.equals(ExpenseCodes.BATCH)) {
            plan.out.append("\n").append(wallets.nameOf(plan.uid,plan.wallet)).append(" · ")
                    .append(plan.trip==null?MoneyPlanMessages.CA_NHAN:MoneyPlanMessages.CHUYEN.formatted(plan.trip));
        }
        plan.out.append("\n").append(DAY.format(plan.day)).append(MoneyPlanMessages.CHI_GHI_SO_KHONG_CHUYEN);
        return Decision.of(new MoneyPlanDecision(new MoneyPlan(plan.kind,plan.label,plan.day,plan.wallet,plan.to,plan.trip,plan.total,
                plan.fee,plan.shares,plan.lines,plan.out.toString()),null));
    }

    @Override
    public String commit(long uid,MoneyPlan p,LocalDate today) {
        return commits.commit(uid, p, today);
    }

    @Override
    public String history(long uid,boolean transfers) {
        var results=transfers?repository.findWalletTransferByUserId(uid)
                :repository.findSharedBillByUserId2(uid);
        String title = transfers ? MoneyPlanMessages.CHUYEN_GIUA_CAC_VI : MoneyPlanMessages.HOA_DON_UNG_HO;
        return title + (results.isEmpty()?MoneyPlanMessages.CHUA_CO_DU_LIEU:"\n"+String.join("\n",results));
    }
}
