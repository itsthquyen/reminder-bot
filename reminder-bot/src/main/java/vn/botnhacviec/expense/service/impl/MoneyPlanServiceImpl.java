package vn.botnhacviec.expense.service.impl;

import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;
import vn.botnhacviec.budget.service.BudgetService;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.common.constants.MoneyLimits;
import vn.botnhacviec.common.service.CryptoService;
import vn.botnhacviec.debt.service.DebtLedgerService;
import vn.botnhacviec.expense.constants.ExpenseCodes;
import vn.botnhacviec.expense.constants.ExpenseLimits;
import vn.botnhacviec.expense.constants.ExpenseWords;
import vn.botnhacviec.expense.constants.MoneyPlanMessages;
import vn.botnhacviec.expense.constants.MoneyPlanPatterns;
import vn.botnhacviec.expense.dto.DebtEventUndo;
import vn.botnhacviec.expense.dto.InterpretedLine;
import vn.botnhacviec.expense.dto.InterpretedTransactions;
import vn.botnhacviec.expense.dto.MoneyPlan;
import vn.botnhacviec.expense.dto.MoneyPlanDecision;
import vn.botnhacviec.expense.dto.MoneyPlanShare;
import vn.botnhacviec.expense.repository.MoneyPlanRepository;
import vn.botnhacviec.expense.service.MoneyPlanService;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.language.utils.TextNormalizer;
import vn.botnhacviec.wallet.service.WalletService;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Matcher;

import static vn.botnhacviec.language.constants.SpendingTextPatterns.*;
import static vn.botnhacviec.language.utils.SpendingText.*;

@Service
public class MoneyPlanServiceImpl implements MoneyPlanService {
    private final TimeProvider clock;
    private final MoneyPlanRepository repository;
    private final WalletService wallets;
    private final DebtLedgerService debts;
    private final CryptoService crypto;
    private final BudgetService budgets;
    private final ObjectMapper json;

    public MoneyPlanServiceImpl(MoneyPlanRepository repository,WalletService wallets,DebtLedgerService debts,CryptoService crypto,BudgetService budgets,ObjectMapper json,TimeProvider clock) {
        this.clock=clock;
        this.repository = repository; this.wallets=wallets; this.debts=debts; this.crypto=crypto; this.budgets=budgets; this.json=json;
    }

    @Override
    public String encode(MoneyPlan p) {return json.writeValueAsString(p);}
    @Override
    public MoneyPlan decode(String s) {return json.readValue(s,MoneyPlan.class);}

    private Long trip(long uid) {
        return repository.findSpendingTripByUserIdAndActive(uid).stream().findFirst().orElse(null);
    }

    private long price(String input) {
        var match=MONEY.matcher(ChatLanguage.fold(input));
        if(!match.matches() || match.group(2)==null && !MoneyPlanPatterns.PRICE_PATTERN_0.matcher(match.group(1)).matches())
            throw new IllegalArgumentException(MoneyPlanMessages.CAN_SO_TIEN_KEM_DON);
        long n=parseAmount(match.group(1),match.group(2));
        if(n<0 || n>MoneyLimits.MAX_AMOUNT) throw new IllegalArgumentException(MoneyPlanMessages.VUOT_GIOI_HAN_SO_TIEN);
        return n;
    }

    private MoneyPlanDecision say(String s) {return new MoneyPlanDecision(null,s);}
    private String walletName(long uid,Long id) {return id==null?MoneyPlanMessages.CHUA_GAN_VI:wallets.require(uid,id).name();}
    private static String piece(String text,Matcher m,int i) { return text.substring(m.start(i),m.end(i)).strip(); }

    private List<DebtEventUndo> reversible(long uid,long id,long expected) {
        var rows=repository.findDebtEventByDebtIdAndId(uid, id);
        if(rows.isEmpty() || rows.stream().mapToLong(r->r.after()-r.before()).sum()!=expected)
            throw new IllegalArgumentException(MoneyPlanMessages.DA_CO_THAY_DOI_CONG);
        return rows;
    }

    private MoneyPlanDecision reversal(long uid,String ref,LocalDate day) {
        var bills=repository.findLatestSharedBill(uid, ref==null?null:Long.parseLong(ref)).stream().map(bill->{
            long id=bill.id(),total=bill.total(),own=bill.ownShare();
            Long wid=bill.wallet();
            var out=new StringBuilder(MoneyPlanMessages.HOAN_TAC_HOA_DON_BO.formatted(id, bill.label(), money(own), money(total), walletName(uid,wid)));
            for(var u:reversible(uid,id,total-own)) out.append("\n").append(u.name()).append(MoneyPlanMessages.PHAI_THU)
                    .append(money(u.after())).append(" → ").append(money(u.before()));
            return new MoneyPlan(ExpenseCodes.REVERSE,"",day,wid,id,null,total,own,List.of(),List.of(),out.toString());
        }).toList();
        if(bills.isEmpty()) return say(MoneyPlanMessages.KHONG_TIM_THAY_HOA_DON);
        return new MoneyPlanDecision(bills.getFirst(),null);
    }

    private String reverse(long uid,MoneyPlan plan) {
        long id=plan.destination();
        var rows=reversible(uid,id,plan.total()-plan.fee());
        long now=clock.now().getEpochSecond();
        if(repository.updateSharedBillReversedAtByIdAndUserIdAndReversedAt(now, id, uid)!=1)
            return MoneyPlanMessages.HOA_DON_DA_DUOC_HOAN;
        int removed=repository.deleteSpendingEntryByUserIdAndBillIdAndAmount(uid, id, plan.fee());
        if(removed!=(plan.fee()==0?0:1)) throw new IllegalStateException(MoneyPlanMessages.INCONSISTENT_SHARED_BILL);
        for(var u:rows) {
            if(repository.updatePersonalDebtAmountClosedByUserIdAndIdAndRevision(u.before()==0?u.after():u.before(), u.before()==0, uid, u.debt(), u.version())!=1)
                throw new IllegalStateException(MoneyPlanMessages.DEBT_CHANGED_DURING_REVERSAL);
            repository.insertDebtEvent(uid, u.debt(), id, u.after(), u.before(), plan.day(), now, u.event());
        }
        return MoneyPlanMessages.DA_HOAN_TAC_HOA_DON.formatted(id);
    }

    @Override
    public MoneyPlanDecision parse(long uid,String raw,LocalDate day,InterpretedTransactions ai,Long chosen) {
        String text=MoneyPlanPatterns.PARSE_PATTERN.matcher(normalizeMoney(TextNormalizer.nfc(raw.strip())).replaceAll("\\s+"," ")).replaceFirst("").strip();
        String f=ChatLanguage.fold(text);
        var undo=MoneyPlanPatterns.HOAN_TAC_HUY_HOA.matcher(f);
        if(ai==null && undo.matches() && !raw.contains("?")) return reversal(uid,undo.group(1),day);
        if(ai!=null && ai.error()!=null) return say(ai.error());
        if(ai==null && MoneyPlanPatterns.DANH_SACH_VI_CAC.matcher(f).matches()) return say(wallets.show(uid));
        if(ai==null && MoneyPlanPatterns.SO_DU_VI_XEM.matcher(f).matches()) {
            String key=MoneyPlanPatterns.CON_CO_BAO_NHIEU.matcher(MoneyPlanPatterns.SO_DU_VI_XEM_2.matcher(f).replaceFirst("")).replaceFirst("");
            var w=wallets.named(uid,key);
            return say(MoneyPlanMessages.VI.formatted(w.name(), money(w.balance()), (w.primary()?MoneyPlanMessages.MAC_DINH:"")));
        }
        if(ai==null && (raw.startsWith("/")  || MoneyPlanPatterns.GHI_CHU_LUU_TIM.matcher(f).matches())) return null;
        if(ai==null && MoneyPlanPatterns.TAO_VI_MO_THEM.matcher(f).matches() &&
                MoneyPlanPatterns.NGAY_MAI_DU_DINH.matcher(f).matches()) return say(MoneyPlanMessages.CHUA_GHI_CHI_XAC_NHAN);
        String kind=null,label="";
        Long wallet=chosen==null?wallets.primary(uid):chosen,to=null,trip=null;
        if(chosen!=null && ai!=null) wallets.require(uid,chosen);
        long total=0,fee=0;
        List<MoneyPlanShare> shares=List.of();
        List<InterpretedLine> lines=List.of();
        StringBuilder out=new StringBuilder();
        var creation=MoneyPlanPatterns.CREATE.matcher(f);
        var transfer=MoneyPlanPatterns.TRANSFER.matcher(f);
        var change=MoneyPlanPatterns.DUNG_VI_CHON_MAC.matcher(f);
        if(ai!=null) {
            kind=ExpenseCodes.BATCH;
            label=ai.source();
            lines=ai.lines();
            trip=trip(uid);
            long income=0,expense=0;
            out.append(label);
            for(var line:lines) {
                if(line.income()) income+=line.amount(); else expense+=line.amount();
                out.append("\n").append(line.income()?"+":"−").append(money(line.amount())).append(" · ").append(line.label());
            }
            out.append("\nThu ").append(money(income)).append(" · Chi ").append(money(expense));
        } else if(creation.matches()) {
            kind=ExpenseCodes.CREATE;
            String body=piece(text,creation,1);
            var price=MONEY.matcher(ChatLanguage.fold(body));
            if(price.find() && price.end()==body.length() && price.start()>0 && body.charAt(price.start()-1)==' ') {
                total=price(price.group());
                body=MoneyPlanPatterns.SO_DU_BAN_DAU.matcher(body.substring(0,price.start()).strip()).replaceFirst("");
            }
            label=wallets.cleanName(uid,body,null);
            out.append(MoneyPlanMessages.TAO_VI).append(label).append(MoneyPlanMessages.SO_DU_DAU).append(money(total));
            if(wallets.primary(uid)==null) out.append(MoneyPlanMessages.VI_DAU_TIEN_SE_LA);
        } else if(change.matches()) {
            var w=wallets.named(uid,piece(text,change,1));
            wallet=w.id();
            kind=f.startsWith(ExpenseWords.LUU_TRU)?ExpenseCodes.ARCHIVE:f.startsWith(ExpenseWords.DOI_TEN)?ExpenseCodes.RENAME:ExpenseCodes.DEFAULT;
            if(kind.equals(ExpenseCodes.RENAME)) {
                if(change.group(2)==null) return say(MoneyPlanMessages.VI_DU_DOI_TEN_TIEN);
                label=wallets.cleanName(uid,piece(text,change,2),wallet);
                out.append(MoneyPlanMessages.DOI_TEN_VI).append(w.name()).append(" → ").append(label);
            } else out.append(kind.equals(ExpenseCodes.DEFAULT)?MoneyPlanMessages.DAT_VI_MAC_DINH:MoneyPlanMessages.LUU_TRU_VI).append(w.name());
        } else if(transfer.matches()) {
            kind=ExpenseCodes.MOVE;
            wallet=wallets.named(uid,piece(text,transfer,2)).id();
            to=wallets.named(uid,piece(text,transfer,3)).id();
            total=price(transfer.group(1));
            fee=transfer.group(4)==null?0:price(transfer.group(4));
            if(wallet.equals(to) || total==0) return say(MoneyPlanMessages.CHON_HAI_VI_KHAC_NHAU);
            var src=wallets.require(uid,wallet);
            var dst=wallets.require(uid,to);
            if(src.balance()<total+fee) return say(MoneyPlanMessages.VI_KHONG_DU_TIEN_CHUYEN.formatted(src.name()));
            out.append(MoneyPlanMessages.CHUYEN_NOI_BO).append(money(total)).append(MoneyPlanMessages.PHI).append(money(fee))
                    .append("\n").append(src.name()).append(MoneyPlanMessages.CON).append(money(src.balance()-total-fee))
                    .append("\n").append(dst.name()).append(MoneyPlanMessages.CO).append(money(dst.balance()+total));
        } else {
            if(!MoneyPlanPatterns.CHIA_DEU_CHO_UNG.matcher(f).matches())
                return f.startsWith(ExpenseWords.CHUYEN_) && f.contains(ExpenseWords.SAU_VI_)?say(MoneyPlanMessages.VI_DU_CHUYEN_TU_SANG):null;
            var selection=wallets.select(uid,text,wallet);
            wallet=selection.wallet();
            String body=selection.text();
            String folded=ChatLanguage.fold(body);
            var split=MoneyPlanPatterns.SPLIT.matcher(folded);
            var front=MoneyPlanPatterns.FRONT.matcher(folded);
            boolean equal=split.matches();
            if(!equal && !front.matches()) return say(MoneyPlanMessages.VI_DU_TOI_TRA_TIEN);
            if(MoneyPlanPatterns.CHIA_DEU_NGUOI.matcher(folded).matches()) return null;
            if(equal && !folded.contains(ExpenseWords.CHIA_DEU) && !folded.contains(ExpenseWords.CHIA_CHO)
                    && !folded.contains(ExpenseWords.CHIA_TOI) && !folded.contains(ExpenseWords.CHIA_MINH)) return say(MoneyPlanMessages.GHI_RO_CHIA_DEU_VA);
            String names;
            if(equal) {
                var portion=piece(body,split,1);
                var m=MONEY.matcher(ChatLanguage.fold(portion));
                if(!m.find()) return say(MoneyPlanMessages.BAN_DA_THANH_TOAN_TONG);
                total=price(m.group());
                label=(portion.substring(0,m.start())+" "+portion.substring(m.end())).strip();
                if(m.find()) return say(MoneyPlanMessages.CHI_GHI_MOT_TONG_TIEN);
                names=piece(body,split,2);
            } else {
                names=piece(body,front,1);
                label=MoneyPlanMessages.UNG_HO;
            }
            if(label.isBlank()) label=MoneyPlanMessages.HOA_DON_CHUNG;
            if(label.length()>ExpenseLimits.MAX_SHARED_LABEL || total<0) return say(MoneyPlanMessages.HAY_RUT_NGAN_MO_TA);
            String[] people=MoneyPlanPatterns.VA_VOI.split(names, -1);
            if(people.length>ExpenseLimits.MAX_SHARED_PEOPLE || people.length<1) return say(MoneyPlanMessages.MOI_LAN_TOI_DA_15);
            Set<String> seen=new HashSet<>();
            var items=new ArrayList<MoneyPlanShare>();
            long each=total/people.length;
            boolean self=false;
            var existing=debts.side(uid,true);
            for(String part:people) {
                String name=part.strip();
                long n=each;
                if(!equal) {
                    var m=MONEY.matcher(ChatLanguage.fold(name));
                    if(!m.find()) return say(MoneyPlanMessages.MOI_NGUOI_CAN_CO_SO);
                    n=price(m.group());
                    name=(name.substring(0,m.start())+" "+name.substring(m.end())).strip();
                    total+=n;
                }
                if(n<=0 || total>MoneyLimits.MAX_AMOUNT) return say(MoneyPlanMessages.SO_TIEN_MOI_PHAN_PHAI);
                String key=ChatLanguage.fold(name);
                if(MoneyPlanPatterns.TOI_MINH_TUI_TO.matcher(name).matches()) {
                    if(self || !equal) return say(MoneyPlanMessages.CHI_GHI_BAN_MOT_LAN);
                    self=true;
                    continue;
                }
                if(!MoneyPlanPatterns.PARSE_PATTERN_2.matcher(name).matches() || name.length()>ExpenseLimits.MAX_PERSON_NAME || !seen.add(key)
                        || MoneyPlanPatterns.NGUOI_CA_TOI_TINH.matcher(key).matches())
                    return say(MoneyPlanMessages.TEN_BI_TRUNG_HOAC_CHUA);
                String who=name;
                var matches=existing.stream().filter(d->ChatLanguage.fold(d.name()).equals(key)).toList();
                if(matches.size()>1 || !matches.isEmpty() && !matches.getFirst().name().equalsIgnoreCase(who))
                    return say(MoneyPlanMessages.TEN_DE_NHAM_VOI_KHOAN.formatted(name));
                var d=matches.isEmpty()?null:matches.getFirst();
                if(d!=null && d.amount()+n>MoneyLimits.MAX_AMOUNT) return say(MoneyPlanMessages.SO_DU_CUA_SE_VUOT.formatted(name));
                items.add(new MoneyPlanShare(name,n,d==null?0:d.id(),d==null?0:d.revision()));
            }
            if(items.isEmpty()) return say(MoneyPlanMessages.CAN_IT_NHAT_MOT_NGUOI);
            if(equal && !self && total%people.length!=0) return say(MoneyPlanMessages.CHIA_KHONG_TRON_DONG_GUI);
            kind="SHARE"; trip=trip(uid); shares=List.copyOf(items);
            long fronted=items.stream().mapToLong(MoneyPlanShare::amount).sum();
            out.append(label).append(MoneyPlanMessages.TIEN_RA).append(money(total))
                    .append(MoneyPlanMessages.CHI_CUA_BAN).append(money(total-fronted)).append(MoneyPlanMessages.UNG_HO_2).append(money(fronted));
            if(equal && self && total%people.length!=0) out.append(MoneyPlanMessages.BAN_NHAN_PHAN_LE);
            for(var item:items) out.append("\n").append(item.name()).append(MoneyPlanMessages.NO_THEM).append(money(item.amount()));
        }
        if(ai==null && (ChatLanguage.negative(text) || raw.contains("?") || ChatLanguage.sensitive(text)
                || MoneyPlanPatterns.NHAC_DU_KIEN_TINH.matcher(f).matches()))
            return say(MoneyPlanMessages.CAU_NAY_CHUA_XAC_DINH);
        if(kind.equals("SHARE") || kind.equals(ExpenseCodes.BATCH)) {
            out.append("\n").append(walletName(uid,wallet)).append(" · ").append(trip==null?MoneyPlanMessages.CA_NHAN:MoneyPlanMessages.CHUYEN.formatted(trip));
        }
        out.append("\n").append(DAY.format(day)).append(MoneyPlanMessages.CHI_GHI_SO_KHONG_CHUYEN);
        return new MoneyPlanDecision(new MoneyPlan(kind,label,day,wallet,to,trip,total,fee,shares,lines,out.toString()),null);
    }

    @Override
    public String commit(long uid,MoneyPlan p,LocalDate today) {
        if(!p.day().equals(today)) return MoneyPlanMessages.DA_SANG_NGAY_KHAC_HAY;
        if(p.wallet()!=null) wallets.require(uid,p.wallet());
        if((p.kind().equals("SHARE") || p.kind().equals(ExpenseCodes.BATCH)) && !Objects.equals(trip(uid),p.trip()))
            return MoneyPlanMessages.CHUYEN_DANG_MO_DA_THAY;
        switch(p.kind()) {
            case ExpenseCodes.REVERSE -> {return reverse(uid,p);}
            case ExpenseCodes.CREATE -> wallets.create(uid,p.label(),p.total());
            case ExpenseCodes.DEFAULT -> wallets.choose(uid,p.wallet());
            case ExpenseCodes.RENAME -> wallets.rename(uid,p.wallet(),p.label());
            case ExpenseCodes.ARCHIVE -> wallets.archive(uid,p.wallet());
            case ExpenseCodes.MOVE -> {
                var src=wallets.require(uid,p.wallet());
                var dst=wallets.require(uid,p.destination());
                if(src.balance()<p.total()+p.fee()) return MoneyPlanMessages.SO_DU_KHONG_CHUA_GHI;
                long id=wallets.transfer(uid,p.wallet(),p.destination(),p.total(),p.fee(),today);
                return MoneyPlanMessages.DA_GHI_CHUYEN_VI_PHI.formatted(id, src.name(), dst.name(), money(p.total()), money(p.fee()), money(src.balance()-p.total()-p.fee()));
            }
            case "SHARE" -> {
                var current=debts.side(uid,true);
                for(var share:p.shares()) {
                    var matches=current.stream().filter(d->ChatLanguage.fold(d.name()).equals(ChatLanguage.fold(share.name()))).toList();
                    if(share.debtId()==0?!matches.isEmpty():matches.size()!=1 || matches.getFirst().id()!=share.debtId()
                            || matches.getFirst().revision()!=share.revision()) return MoneyPlanMessages.KHOAN_PHAI_THU_DA_THAY;
                }
                long own=p.total()-p.shares().stream().mapToLong(MoneyPlanShare::amount).sum();
                repository.insertSharedBill(uid, p.wallet(), p.trip(), crypto.encryptText(p.label()), today, p.total(), own);
                long bill=repository.findSharedBillByUserId(uid);
                if(own>0) addEntry(uid,p,new InterpretedLine(p.label(),own,false),bill);
                for(var share:p.shares()) {
                    long id=share.debtId();
                    if(id==0) id=debts.open(uid,share.name(),share.amount(),today,true);
                    else debts.change(uid,id,share.revision(),ExpenseCodes.BORROW,share.amount(),today,null);
                    repository.updateDebtEventBillIdKindByUserIdAndDebtId(bill, uid, id);
                }
                return MoneyPlanMessages.DA_GHI_HOA_DON_CHUNG.formatted(bill, p.preview());
            }
            case ExpenseCodes.BATCH -> {
                for(var line:p.lines()) addEntry(uid,p,line,null);
                return MoneyPlanMessages.DA_GHI_KHOAN.formatted(p.lines().size(), p.preview());
            }
            default -> throw new IllegalStateException(MoneyPlanMessages.INVALID_PLAN);
        }
        return MoneyPlanMessages.DA_CAP_NHAT_VI.formatted(wallets.show(uid));
    }

    private void addEntry(long uid,MoneyPlan p,InterpretedLine line,Long bill) {
        repository.insertSpendingEntry(uid, p.trip(), p.wallet(), bill, p.day(), crypto.encryptText(line.label()), line.income(), line.amount(), line.income()?null:budgets.category(uid,line.label()));
    }

    @Override
    public String history(long uid,boolean transfers) {
        var results=transfers?repository.findWalletTransferByUserId(uid)
                :repository.findSharedBillByUserId2(uid);
        return (transfers?MoneyPlanMessages.CHUYEN_GIUA_CAC_VI:MoneyPlanMessages.HOA_DON_UNG_HO)+(results.isEmpty()?MoneyPlanMessages.CHUA_CO_DU_LIEU:"\n"+String.join("\n",results));
    }
}
