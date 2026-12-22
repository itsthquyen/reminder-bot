package vn.botnhacviec.expense.service.impl;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;
import vn.botnhacviec.budget.service.BudgetService;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.common.service.CryptoService;
import vn.botnhacviec.debt.service.DebtLedgerService;
import vn.botnhacviec.expense.constants.MoneyPlanMessages;
import vn.botnhacviec.expense.constants.MoneyPlanPatterns;
import vn.botnhacviec.expense.service.MoneyPlanService;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.language.utils.TextNormalizer;
import vn.botnhacviec.wallet.service.WalletService;

import java.time.LocalDate;
import java.util.*;

import static vn.botnhacviec.expense.constants.SpendingTextPatterns.*;
import static vn.botnhacviec.expense.service.TransactionInterpreterService.*;
import static vn.botnhacviec.expense.utils.SpendingText.*;

@Service
public class MoneyPlanServiceImpl implements MoneyPlanService {
    private final TimeProvider clock;
    private final JdbcTemplate db;
    private final WalletService wallets;
    private final DebtLedgerService debts;
    private final CryptoService crypto;
    private final BudgetService budgets;
    private final ObjectMapper json;

    public MoneyPlanServiceImpl(JdbcTemplate db,WalletService wallets,DebtLedgerService debts,CryptoService crypto,BudgetService budgets,ObjectMapper json,TimeProvider clock) {
        this.clock=clock;
        this.db=db; this.wallets=wallets; this.debts=debts; this.crypto=crypto; this.budgets=budgets; this.json=json;
    }

    @Override
    public String encode(Plan p) {return json.writeValueAsString(p);}
    @Override
    public Plan decode(String s) {return json.readValue(s,Plan.class);}

    private Long trip(long uid) {
        return db.queryForList("select id from spending_trip where user_id=? and active=true",Long.class,uid).stream().findFirst().orElse(null);
    }

    private long price(String input) {
        var match=MONEY.matcher(ChatLanguage.fold(input));
        if(!match.matches() || match.group(2)==null && !MoneyPlanPatterns.PRICE_PATTERN_0.matcher(match.group(1)).matches())
            throw new IllegalArgumentException(MoneyPlanMessages.CAN_SO_TIEN_KEM_DON);
        long n=parseAmount(match.group(1),match.group(2));
        if(n<0 || n>999999999999L) throw new IllegalArgumentException(MoneyPlanMessages.VUOT_GIOI_HAN_SO_TIEN);
        return n;
    }

    private Decision say(String s) {return new Decision(null,s);}
    private String walletName(long uid,Long id) {return id==null?MoneyPlanMessages.CHUA_GAN_VI:wallets.require(uid,id).name();}
    private static String piece(String text,java.util.regex.Matcher m,int i) { return text.substring(m.start(i),m.end(i)).strip(); }

    private record Undo(long event,long debt,long before,long after,long version,String name) {}

    private List<Undo> reversible(long uid,long id,long expected) {
        var rows=db.query("""
            select e.id,e.debt_id,e.before_vnd,e.after_vnd,d.revision,d.creditor_enc
            from debt_event e join personal_debt d on d.id=e.debt_id and d.user_id=e.user_id
            where e.user_id=? and e.bill_id=? and e.kind='ADVANCE' and d.receivable=true
            and d.closed=false and d.amount=e.after_vnd
            and not exists(select 1 from debt_event n where n.debt_id=e.debt_id and n.id>e.id)
            """,(r,i)->new Undo(r.getLong(1),r.getLong(2),r.getLong(3),r.getLong(4),r.getLong(5),
                crypto.decryptText(r.getString(6))),uid,id);
        if(rows.isEmpty() || rows.stream().mapToLong(r->r.after()-r.before()).sum()!=expected)
            throw new IllegalArgumentException(MoneyPlanMessages.DA_CO_THAY_DOI_CONG);
        return rows;
    }

    private Decision reversal(long uid,String ref,LocalDate day) {
        var bills=db.query("select id,total,own_share,wallet_id,label_enc from shared_bill where user_id=? and reversed_at is null "+
                (ref==null?"":"and id=? ")+"order by id desc limit 1",(r,i)->{
            long id=r.getLong(1),total=r.getLong(2),own=r.getLong(3);
            Long wid=r.getObject(4,Long.class);
            var out=new StringBuilder(MoneyPlanMessages.HOAN_TAC_HOA_DON_BO.formatted(id, crypto.decryptText(r.getString(5)), money(own), money(total), walletName(uid,wid)));
            for(var u:reversible(uid,id,total-own)) out.append("\n").append(u.name()).append(MoneyPlanMessages.PHAI_THU)
                    .append(money(u.after())).append(" → ").append(money(u.before()));
            return new Plan("REVERSE","",day,wid,id,null,total,own,List.of(),List.of(),out.toString());
        },ref==null?new Object[]{uid}:new Object[]{uid,Long.parseLong(ref)});
        if(bills.isEmpty()) return say(MoneyPlanMessages.KHONG_TIM_THAY_HOA_DON);
        return new Decision(bills.getFirst(),null);
    }

    private String reverse(long uid,Plan plan) {
        long id=plan.destination();
        var rows=reversible(uid,id,plan.total()-plan.fee());
        long now=clock.now().getEpochSecond();
        if(db.update("update shared_bill set reversed_at=? where id=? and user_id=? and reversed_at is null",now,id,uid)!=1)
            return MoneyPlanMessages.HOA_DON_DA_DUOC_HOAN;
        int removed=db.update("delete from spending_entry where user_id=? and bill_id=? and amount=?",uid,id,plan.fee());
        if(removed!=(plan.fee()==0?0:1)) throw new IllegalStateException(MoneyPlanMessages.INCONSISTENT_SHARED_BILL);
        for(var u:rows) {
            if(db.update("update personal_debt set amount=?,closed=?,revision=revision+1 where user_id=? and id=? and revision=?",
                    u.before()==0?u.after():u.before(),u.before()==0,uid,u.debt(),u.version())!=1)
                throw new IllegalStateException(MoneyPlanMessages.DEBT_CHANGED_DURING_REVERSAL);
            db.update("insert into debt_event(user_id,debt_id,bill_id,kind,before_vnd,after_vnd,paid,occurred_on,created_at,reversal_of) values(?,?,?,'VOID_ADVANCE',?,?,0,?,?,?)",
                    uid,u.debt(),id,u.after(),u.before(),plan.day(),now,u.event());
        }
        return MoneyPlanMessages.DA_HOAN_TAC_HOA_DON.formatted(id);
    }

    @Override
    public Decision parse(long uid,String raw,LocalDate day,Result ai,Long chosen) {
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
        List<Share> shares=List.of();
        List<Line> lines=List.of();
        StringBuilder out=new StringBuilder();
        var creation=MoneyPlanPatterns.CREATE.matcher(f);
        var transfer=MoneyPlanPatterns.TRANSFER.matcher(f);
        var change=MoneyPlanPatterns.DUNG_VI_CHON_MAC.matcher(f);
        if(ai!=null) {
            kind="BATCH";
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
            kind="CREATE";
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
            kind=f.startsWith("luu tru")?"ARCHIVE":f.startsWith("doi ten")?"RENAME":"DEFAULT";
            if(kind.equals("RENAME")) {
                if(change.group(2)==null) return say(MoneyPlanMessages.VI_DU_DOI_TEN_TIEN);
                label=wallets.cleanName(uid,piece(text,change,2),wallet);
                out.append(MoneyPlanMessages.DOI_TEN_VI).append(w.name()).append(" → ").append(label);
            } else out.append(kind.equals("DEFAULT")?MoneyPlanMessages.DAT_VI_MAC_DINH:MoneyPlanMessages.LUU_TRU_VI).append(w.name());
        } else if(transfer.matches()) {
            kind="MOVE";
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
                return f.startsWith("chuyen ") && f.contains(" vi ")?say(MoneyPlanMessages.VI_DU_CHUYEN_TU_SANG):null;
            var selection=wallets.select(uid,text,wallet);
            wallet=selection.wallet();
            String body=selection.text();
            String folded=ChatLanguage.fold(body);
            var split=MoneyPlanPatterns.SPLIT.matcher(folded);
            var front=MoneyPlanPatterns.FRONT.matcher(folded);
            boolean equal=split.matches();
            if(!equal && !front.matches()) return say(MoneyPlanMessages.VI_DU_TOI_TRA_TIEN);
            if(MoneyPlanPatterns.CHIA_DEU_NGUOI.matcher(folded).matches()) return null;
            if(equal && !folded.contains("chia deu") && !folded.contains("chia cho")
                    && !folded.contains("chia toi") && !folded.contains("chia minh")) return say(MoneyPlanMessages.GHI_RO_CHIA_DEU_VA);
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
            if(label.length()>150 || total<0) return say(MoneyPlanMessages.HAY_RUT_NGAN_MO_TA);
            String[] people=MoneyPlanPatterns.VA_VOI.split(names, -1);
            if(people.length>15 || people.length<1) return say(MoneyPlanMessages.MOI_LAN_TOI_DA_15);
            Set<String> seen=new HashSet<>();
            var items=new ArrayList<Share>();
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
                if(n<=0 || total>999999999999L) return say(MoneyPlanMessages.SO_TIEN_MOI_PHAN_PHAI);
                String key=ChatLanguage.fold(name);
                if(MoneyPlanPatterns.TOI_MINH_TUI_TO.matcher(name).matches()) {
                    if(self || !equal) return say(MoneyPlanMessages.CHI_GHI_BAN_MOT_LAN);
                    self=true;
                    continue;
                }
                if(!MoneyPlanPatterns.PARSE_PATTERN_2.matcher(name).matches() || name.length()>60 || !seen.add(key)
                        || MoneyPlanPatterns.NGUOI_CA_TOI_TINH.matcher(key).matches())
                    return say(MoneyPlanMessages.TEN_BI_TRUNG_HOAC_CHUA);
                String who=name;
                var matches=existing.stream().filter(d->ChatLanguage.fold(d.name()).equals(key)).toList();
                if(matches.size()>1 || !matches.isEmpty() && !matches.getFirst().name().equalsIgnoreCase(who))
                    return say(MoneyPlanMessages.TEN_DE_NHAM_VOI_KHOAN.formatted(name));
                var d=matches.isEmpty()?null:matches.getFirst();
                if(d!=null && d.amount()+n>999999999999L) return say(MoneyPlanMessages.SO_DU_CUA_SE_VUOT.formatted(name));
                items.add(new Share(name,n,d==null?0:d.id(),d==null?0:d.revision()));
            }
            if(items.isEmpty()) return say(MoneyPlanMessages.CAN_IT_NHAT_MOT_NGUOI);
            if(equal && !self && total%people.length!=0) return say(MoneyPlanMessages.CHIA_KHONG_TRON_DONG_GUI);
            kind="SHARE"; trip=trip(uid); shares=List.copyOf(items);
            long fronted=items.stream().mapToLong(Share::amount).sum();
            out.append(label).append(MoneyPlanMessages.TIEN_RA).append(money(total))
                    .append(MoneyPlanMessages.CHI_CUA_BAN).append(money(total-fronted)).append(MoneyPlanMessages.UNG_HO_2).append(money(fronted));
            if(equal && self && total%people.length!=0) out.append(MoneyPlanMessages.BAN_NHAN_PHAN_LE);
            for(var item:items) out.append("\n").append(item.name()).append(MoneyPlanMessages.NO_THEM).append(money(item.amount()));
        }
        if(ai==null && (ChatLanguage.negative(text) || raw.contains("?") || ChatLanguage.sensitive(text)
                || MoneyPlanPatterns.NHAC_DU_KIEN_TINH.matcher(f).matches()))
            return say(MoneyPlanMessages.CAU_NAY_CHUA_XAC_DINH);
        if(kind.equals("SHARE") || kind.equals("BATCH")) {
            out.append("\n").append(walletName(uid,wallet)).append(" · ").append(trip==null?MoneyPlanMessages.CA_NHAN:MoneyPlanMessages.CHUYEN.formatted(trip));
        }
        out.append("\n").append(DAY.format(day)).append(MoneyPlanMessages.CHI_GHI_SO_KHONG_CHUYEN);
        return new Decision(new Plan(kind,label,day,wallet,to,trip,total,fee,shares,lines,out.toString()),null);
    }

    @Override
    public String commit(long uid,Plan p,LocalDate today) {
        if(!p.day().equals(today)) return MoneyPlanMessages.DA_SANG_NGAY_KHAC_HAY;
        if(p.wallet()!=null) wallets.require(uid,p.wallet());
        if((p.kind().equals("SHARE") || p.kind().equals("BATCH")) && !Objects.equals(trip(uid),p.trip()))
            return MoneyPlanMessages.CHUYEN_DANG_MO_DA_THAY;
        switch(p.kind()) {
            case "REVERSE" -> {return reverse(uid,p);}
            case "CREATE" -> wallets.create(uid,p.label(),p.total());
            case "DEFAULT" -> wallets.choose(uid,p.wallet());
            case "RENAME" -> wallets.rename(uid,p.wallet(),p.label());
            case "ARCHIVE" -> wallets.archive(uid,p.wallet());
            case "MOVE" -> {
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
                long own=p.total()-p.shares().stream().mapToLong(Share::amount).sum();
                db.update("insert into shared_bill(user_id,wallet_id,trip_id,label_enc,booked_on,total,own_share) values(?,?,?,?,?,?,?)",
                        uid,p.wallet(),p.trip(),crypto.encryptText(p.label()),today,p.total(),own);
                long bill=db.queryForObject("select max(id) from shared_bill where user_id=?",Long.class,uid);
                if(own>0) addEntry(uid,p,new Line(p.label(),own,false),bill);
                for(var share:p.shares()) {
                    long id=share.debtId();
                    if(id==0) id=debts.open(uid,share.name(),share.amount(),today,true);
                    else debts.change(uid,id,share.revision(),"BORROW",share.amount(),today,null);
                    db.update("update debt_event set bill_id=?,kind='ADVANCE' where id=(select max(id) from debt_event where user_id=? and debt_id=?)",
                            bill,uid,id);
                }
                return MoneyPlanMessages.DA_GHI_HOA_DON_CHUNG.formatted(bill, p.preview());
            }
            case "BATCH" -> {
                for(var line:p.lines()) addEntry(uid,p,line,null);
                return MoneyPlanMessages.DA_GHI_KHOAN.formatted(p.lines().size(), p.preview());
            }
            default -> throw new IllegalStateException(MoneyPlanMessages.INVALID_PLAN);
        }
        return MoneyPlanMessages.DA_CAP_NHAT_VI.formatted(wallets.show(uid));
    }

    private void addEntry(long uid,Plan p,Line line,Long bill) {
        db.update("insert into spending_entry(user_id,trip_id,wallet_id,bill_id,spent_on,label_enc,is_income,amount,category_override) values(?,?,?,?,?,?,?,?,?)",
                uid,p.trip(),p.wallet(),bill,p.day(),crypto.encryptText(line.label()),line.income(),line.amount(),
                line.income()?null:budgets.category(uid,line.label()));
    }

    @Override
    public String history(long uid,boolean transfers) {
        var results=transfers?db.query("""
                select t.booked_on,a.name_enc,b.name_enc,t.amount,coalesce(e.amount,0) from wallet_transfer t
                join finance_wallet a on a.id=t.source_id join finance_wallet b on b.id=t.destination_id
                left join spending_entry e on e.transfer_id=t.id
                where t.user_id=? order by t.id desc limit 15
                """,(r,i)->MoneyPlanMessages.PHI_2.formatted(DAY.format(r.getObject(1,LocalDate.class)), crypto.decryptText(r.getString(2)), crypto.decryptText(r.getString(3)), money(r.getLong(4)), money(r.getLong(5))),uid)
                :db.query("""
                select b.id,b.booked_on,b.label_enc,b.total,b.own_share,b.reversed_at from shared_bill b where user_id=? order by id desc limit 10
                """,(r,i)->MoneyPlanMessages.TONG_UNG.formatted((r.getObject(6)==null?"":MoneyPlanMessages.HISTORY_TEXT), r.getLong(1), DAY.format(r.getObject(2,LocalDate.class)), crypto.decryptText(r.getString(3)), money(r.getLong(4)), money(r.getLong(4)-r.getLong(5))),uid);
        return (transfers?MoneyPlanMessages.CHUYEN_GIUA_CAC_VI:MoneyPlanMessages.HOA_DON_UNG_HO)+(results.isEmpty()?MoneyPlanMessages.CHUA_CO_DU_LIEU:"\n"+String.join("\n",results));
    }
}
