package vn.botnhacviec.expense.service.impl;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;
import vn.botnhacviec.budget.service.BudgetService;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.common.service.CryptoService;
import vn.botnhacviec.debt.service.DebtLedgerService;
import vn.botnhacviec.expense.service.MoneyPlanService;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.language.utils.TextNormalizer;
import vn.botnhacviec.wallet.service.WalletService;

import java.time.LocalDate;
import java.util.*;
import java.util.regex.Pattern;

import static vn.botnhacviec.expense.service.TransactionInterpreterService.*;
import static vn.botnhacviec.expense.utils.SpendingText.*;

@Service
public class MoneyPlanServiceImpl implements MoneyPlanService {
    private static final Pattern CREATE=Pattern.compile("^(?:tao|mo|them) vi (.+)$");
    private static final Pattern TRANSFER=Pattern.compile("^chuyen (.+?) tu (?:vi )?(.+?) (?:sang|den|vao) (?:vi )?(.+?)(?:,? phi (.+))?$");
    private static final Pattern SPLIT=Pattern.compile("^(?:(?:toi|minh|tui) )?(?:da |vua )?(?:tra|chi|ung|thanh toan) (.+?)[, ]+chia(?: deu)? (?:cho )?(.+)$");
    private static final Pattern FRONT=Pattern.compile("^(?:(?:toi|minh|tui) )?(?:da |vua )?(?:ung (?:ho|cho)|tra (?:ho|giup)) (.+)$");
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
        if(!match.matches() || match.group(2)==null && !match.group(1).matches("[1-9]\\d{3,7}|0"))
            throw new IllegalArgumentException("Cần số tiền kèm đơn vị như 300k hoặc 2tr.");
        long n=parseAmount(match.group(1),match.group(2));
        if(n<0 || n>999999999999L) throw new IllegalArgumentException("Vượt giới hạn số tiền.");
        return n;
    }

    private Decision say(String s) {return new Decision(null,s);}
    private String walletName(long uid,Long id) {return id==null?"Chưa gắn ví":wallets.require(uid,id).name();}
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
            throw new IllegalArgumentException("Đã có thay đổi công nợ sau hóa đơn. Không thể hoàn tác tự động.");
        return rows;
    }

    private Decision reversal(long uid,String ref,LocalDate day) {
        var bills=db.query("select id,total,own_share,wallet_id,label_enc from shared_bill where user_id=? and reversed_at is null "+
                (ref==null?"":"and id=? ")+"order by id desc limit 1",(r,i)->{
            long id=r.getLong(1),total=r.getLong(2),own=r.getLong(3);
            Long wid=r.getObject(4,Long.class);
            var out=new StringBuilder("Hoàn tác hóa đơn #"+id+" · "+crypto.decryptText(r.getString(5))+
                    "\nBỏ chi cá nhân "+money(own)+" · Hoàn sổ "+money(total)+" · "+walletName(uid,wid));
            for(var u:reversible(uid,id,total-own)) out.append("\n").append(u.name()).append(" · Phải thu ")
                    .append(money(u.after())).append(" → ").append(money(u.before()));
            return new Plan("REVERSE","",day,wid,id,null,total,own,List.of(),List.of(),out.toString());
        },ref==null?new Object[]{uid}:new Object[]{uid,Long.parseLong(ref)});
        if(bills.isEmpty()) return say("Không tìm thấy hóa đơn ứng hộ còn hiệu lực.");
        return new Decision(bills.getFirst(),null);
    }

    private String reverse(long uid,Plan plan) {
        long id=plan.destination();
        var rows=reversible(uid,id,plan.total()-plan.fee());
        long now=clock.now().getEpochSecond();
        if(db.update("update shared_bill set reversed_at=? where id=? and user_id=? and reversed_at is null",now,id,uid)!=1)
            return "Hóa đơn đã được hoàn tác.";
        int removed=db.update("delete from spending_entry where user_id=? and bill_id=? and amount=?",uid,id,plan.fee());
        if(removed!=(plan.fee()==0?0:1)) throw new IllegalStateException("Inconsistent shared bill");
        for(var u:rows) {
            if(db.update("update personal_debt set amount=?,closed=?,revision=revision+1 where user_id=? and id=? and revision=?",
                    u.before()==0?u.after():u.before(),u.before()==0,uid,u.debt(),u.version())!=1)
                throw new IllegalStateException("Debt changed during reversal");
            db.update("insert into debt_event(user_id,debt_id,bill_id,kind,before_vnd,after_vnd,paid,occurred_on,created_at,reversal_of) values(?,?,?,'VOID_ADVANCE',?,?,0,?,?,?)",
                    uid,u.debt(),id,u.after(),u.before(),plan.day(),now,u.event());
        }
        return "Đã hoàn tác hóa đơn #"+id+". Đã khôi phục số dư ví và các khoản phải thu. Lịch sử vẫn được giữ.";
    }

    @Override
    public Decision parse(long uid,String raw,LocalDate day,Result ai,Long chosen) {
        String text=normalizeMoney(TextNormalizer.nfc(raw.strip())).replaceAll("\\s+"," ").replaceFirst("[.!?]+$","").strip();
        String f=ChatLanguage.fold(text);
        var undo=Pattern.compile("^(?:hoan tac|huy) (?:hoa don chung|hoa don ung ho|ung ho)(?: #?([0-9]{1,18})| vua roi| gan nhat)?$").matcher(f);
        if(ai==null && undo.matches() && !raw.contains("?")) return reversal(uid,undo.group(1),day);
        if(ai!=null && ai.error()!=null) return say(ai.error());
        if(ai==null && f.matches("danh sach vi|cac vi|so du vi|tong tien cac vi|toi co nhung vi nao|/vi")) return say(wallets.show(uid));
        if(ai==null && f.matches("(?:so du vi|xem vi) .+|vi .+ (?:con|co) bao nhieu(?: tien)?")) {
            String key=f.replaceFirst("^(?:so du vi|xem vi|vi) ","").replaceFirst(" (?:con|co) bao nhieu(?: tien)?$","");
            var w=wallets.named(uid,key);
            return say("Ví "+w.name()+" · "+money(w.balance())+(w.primary()?" · Mặc định":""));
        }
        if(ai==null && (raw.startsWith("/")  || f.matches("(?s)^(?:ghi:|ghi chu |luu |tim |nhac |note:|dat lich ).*"))) return null;
        if(ai==null && f.matches("^(?:tao vi|mo vi|them vi|chuyen |ung ho |tra ho |tra giup |tôi tra |toi tra |chi ).*") &&
                f.matches(".*\\b(?:ngay mai|du dinh|du kien|tuan sau|se|dinh|sap|cho hoi|neu|gia su|huy|khong|ko|chua)\\b.*")) return say("Chưa ghi. Chỉ xác nhận khoản đã thực hiện.");
        String kind=null,label="";
        Long wallet=chosen==null?wallets.primary(uid):chosen,to=null,trip=null;
        if(chosen!=null && ai!=null) wallets.require(uid,chosen);
        long total=0,fee=0;
        List<Share> shares=List.of();
        List<Line> lines=List.of();
        StringBuilder out=new StringBuilder();
        var creation=CREATE.matcher(f);
        var transfer=TRANSFER.matcher(f);
        var change=Pattern.compile("^(?:dung vi|chon vi|vi mac dinh|dat vi mac dinh|luu tru vi|doi ten vi) (.+?)(?: thanh (.+))?$").matcher(f);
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
                body=body.substring(0,price.start()).strip().replaceFirst("(?iuU) (?:số dư|so du|ban đầu|ban dau|có|co)$","");
            }
            label=wallets.cleanName(uid,body,null);
            out.append("Tạo ví ").append(label).append(" · Số dư đầu ").append(money(total));
            if(wallets.primary(uid)==null) out.append("\nVí đầu tiên sẽ là mặc định.");
        } else if(change.matches()) {
            var w=wallets.named(uid,piece(text,change,1));
            wallet=w.id();
            kind=f.startsWith("luu tru")?"ARCHIVE":f.startsWith("doi ten")?"RENAME":"DEFAULT";
            if(kind.equals("RENAME")) {
                if(change.group(2)==null) return say("Ví dụ “đổi tên ví Tiền mặt thành Tiền túi”.");
                label=wallets.cleanName(uid,piece(text,change,2),wallet);
                out.append("Đổi tên ví ").append(w.name()).append(" → ").append(label);
            } else out.append(kind.equals("DEFAULT")?"Đặt ví mặc định · ":"Lưu trữ ví · ").append(w.name());
        } else if(transfer.matches()) {
            kind="MOVE";
            wallet=wallets.named(uid,piece(text,transfer,2)).id();
            to=wallets.named(uid,piece(text,transfer,3)).id();
            total=price(transfer.group(1));
            fee=transfer.group(4)==null?0:price(transfer.group(4));
            if(wallet.equals(to) || total==0) return say("Chọn hai ví khác nhau và số tiền dương. Chưa ghi.");
            var src=wallets.require(uid,wallet);
            var dst=wallets.require(uid,to);
            if(src.balance()<total+fee) return say("Ví "+src.name()+" không đủ tiền chuyển và phí. Chưa ghi.");
            out.append("Chuyển nội bộ ").append(money(total)).append(" · Phí ").append(money(fee))
                    .append("\n").append(src.name()).append(" → còn ").append(money(src.balance()-total-fee))
                    .append("\n").append(dst.name()).append(" → có ").append(money(dst.balance()+total));
        } else {
            if(!f.matches(".*\\b(?:chia deu|chia cho|ung ho|ung cho|tra ho|tra giup|chia toi|chia minh)\\b.*"))
                return f.startsWith("chuyen ") && f.contains(" vi ")?say("Ví dụ “chuyển 500k từ ví A sang ví B phí 3k”. Chưa ghi."):null;
            var selection=wallets.select(uid,text,wallet);
            wallet=selection.wallet();
            String body=selection.text();
            String folded=ChatLanguage.fold(body);
            var split=SPLIT.matcher(folded);
            var front=FRONT.matcher(folded);
            boolean equal=split.matches();
            if(!equal && !front.matches()) return say("Ví dụ “tôi trả 900k tiền ăn chia đều tôi, Nam và Lan” hoặc “ứng hộ Nam 200k, Lan 100k”.");
            if(folded.matches(".*chia deu [0-9]+ nguoi.*")) return null;
            if(equal && !folded.contains("chia deu") && !folded.contains("chia cho")
                    && !folded.contains("chia toi") && !folded.contains("chia minh")) return say("Ghi rõ “chia đều” và các tên.");
            String names;
            if(equal) {
                var portion=piece(body,split,1);
                var m=MONEY.matcher(ChatLanguage.fold(portion));
                if(!m.find()) return say("Bạn đã thanh toán tổng bao nhiêu?");
                total=price(m.group());
                label=(portion.substring(0,m.start())+" "+portion.substring(m.end())).strip();
                if(m.find()) return say("Chỉ ghi một tổng tiền trước danh sách.");
                names=piece(body,split,2);
            } else {
                names=piece(body,front,1);
                label="Ứng hộ";
            }
            if(label.isBlank()) label="Hóa đơn chung";
            if(label.length()>150 || total<0) return say("Hãy rút ngắn mô tả.");
            String[] people=names.split("(?iuU)\\s*[,;]\\s*|\\s+(?:và|va|với|voi|&)\\s+",-1);
            if(people.length>15 || people.length<1) return say("Mỗi lần tối đa 15 người.");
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
                    if(!m.find()) return say("Mỗi người cần có số tiền, ví dụ “ứng hộ Nam 200k, Lan 100k”.");
                    n=price(m.group());
                    name=(name.substring(0,m.start())+" "+name.substring(m.end())).strip();
                    total+=n;
                }
                if(n<=0 || total>999999999999L) return say("Số tiền mỗi phần phải dương và tổng tối đa 12 chữ số.");
                String key=ChatLanguage.fold(name);
                if(name.matches("(?iuU)^(tôi|toi|mình|tui|tớ|t)$")) {
                    if(self || !equal) return say("Chỉ ghi bạn một lần trong danh sách chia đều.");
                    self=true;
                    continue;
                }
                if(!name.matches("[\\p{L}]+(?:[ '-][\\p{L}]+)*") || name.length()>60 || !seen.add(key)
                        || key.matches(".*\\b(?:nguoi|ca toi|tinh|khong|roi|het|them|cho|tra|vi|chua|ngay|nhac|mai nay|hom qua)\\b.*"))
                    return say("Tên bị trùng hoặc chưa rõ. Hãy viết mỗi tên một lần, phân tách bằng dấu phẩy.");
                String who=name;
                var matches=existing.stream().filter(d->ChatLanguage.fold(d.name()).equals(key)).toList();
                if(matches.size()>1 || !matches.isEmpty() && !matches.getFirst().name().equalsIgnoreCase(who))
                    return say("Tên "+name+" dễ nhầm với khoản phải thu có sẵn. Hãy kiểm tra tên và dấu.");
                var d=matches.isEmpty()?null:matches.getFirst();
                if(d!=null && d.amount()+n>999999999999L) return say("Số dư của "+name+" sẽ vượt giới hạn.");
                items.add(new Share(name,n,d==null?0:d.id(),d==null?0:d.revision()));
            }
            if(items.isEmpty()) return say("Cần ít nhất một người khác để ứng hộ.");
            if(equal && !self && total%people.length!=0) return say("Chia không tròn đồng. Gửi số cụ thể, ví dụ “ứng hộ Nam 100k, Lan 101k”.");
            kind="SHARE"; trip=trip(uid); shares=List.copyOf(items);
            long fronted=items.stream().mapToLong(Share::amount).sum();
            out.append(label).append(" · Tiền ra ").append(money(total))
                    .append("\nChi của bạn ").append(money(total-fronted)).append(" · Ứng hộ ").append(money(fronted));
            if(equal && self && total%people.length!=0) out.append(" (bạn nhận phần lẻ)");
            for(var item:items) out.append("\n").append(item.name()).append(" nợ thêm ").append(money(item.amount()));
        }
        if(ai==null && (ChatLanguage.negative(text) || raw.contains("?") || ChatLanguage.sensitive(text)
                || f.matches(".*\\b(?:nhac|du kien|du tinh|neu|chua|mai se|sap|hom qua|hom kia)\\b.*")))
            return say("Câu này chưa xác định giao dịch đã thực hiện hôm nay. Chưa ghi.");
        if(kind.equals("SHARE") || kind.equals("BATCH")) {
            out.append("\n").append(walletName(uid,wallet)).append(" · ").append(trip==null?"Cá nhân":"Chuyến #"+trip);
        }
        out.append("\n").append(DAY.format(day)).append(" · Chỉ ghi sổ, không chuyển tiền thật.");
        return new Decision(new Plan(kind,label,day,wallet,to,trip,total,fee,shares,lines,out.toString()),null);
    }

    @Override
    public String commit(long uid,Plan p,LocalDate today) {
        if(!p.day().equals(today)) return "Đã sang ngày khác. Hãy xem lại. Chưa ghi.";
        if(p.wallet()!=null) wallets.require(uid,p.wallet());
        if((p.kind().equals("SHARE") || p.kind().equals("BATCH")) && !Objects.equals(trip(uid),p.trip()))
            return "Chuyến đang mở đã thay đổi. Chưa ghi.";
        switch(p.kind()) {
            case "REVERSE" -> {return reverse(uid,p);}
            case "CREATE" -> wallets.create(uid,p.label(),p.total());
            case "DEFAULT" -> wallets.choose(uid,p.wallet());
            case "RENAME" -> wallets.rename(uid,p.wallet(),p.label());
            case "ARCHIVE" -> wallets.archive(uid,p.wallet());
            case "MOVE" -> {
                var src=wallets.require(uid,p.wallet());
                var dst=wallets.require(uid,p.destination());
                if(src.balance()<p.total()+p.fee()) return "Số dư không đủ. Chưa ghi.";
                long id=wallets.transfer(uid,p.wallet(),p.destination(),p.total(),p.fee(),today);
                return "Đã ghi chuyển ví #"+id+" · "+src.name()+" → "+dst.name()+" · "+money(p.total())+
                        "\nPhí "+money(p.fee())+" · Số dư nguồn "+money(src.balance()-p.total()-p.fee());
            }
            case "SHARE" -> {
                var current=debts.side(uid,true);
                for(var share:p.shares()) {
                    var matches=current.stream().filter(d->ChatLanguage.fold(d.name()).equals(ChatLanguage.fold(share.name()))).toList();
                    if(share.debtId()==0?!matches.isEmpty():matches.size()!=1 || matches.getFirst().id()!=share.debtId()
                            || matches.getFirst().revision()!=share.revision()) return "Khoản phải thu đã thay đổi. Chưa ghi, hãy gửi lại.";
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
                return "Đã ghi hóa đơn chung #"+bill+"\n"+p.preview()+"\nHỏi “ai nợ tôi?” hoặc “lịch sử ứng hộ”.";
            }
            case "BATCH" -> {
                for(var line:p.lines()) addEntry(uid,p,line,null);
                return "Đã ghi "+p.lines().size()+" khoản.\n"+p.preview();
            }
            default -> throw new IllegalStateException("Invalid plan");
        }
        return "Đã cập nhật ví.\n"+wallets.show(uid);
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
                """,(r,i)->DAY.format(r.getObject(1,LocalDate.class))+" · "+crypto.decryptText(r.getString(2))+
                " → "+crypto.decryptText(r.getString(3))+" · "+money(r.getLong(4))+" · phí "+money(r.getLong(5)),uid)
                :db.query("""
                select b.id,b.booked_on,b.label_enc,b.total,b.own_share,b.reversed_at from shared_bill b where user_id=? order by id desc limit 10
                """,(r,i)->(r.getObject(6)==null?"":"[Đã hoàn tác] ")+"#"+r.getLong(1)+" · "+DAY.format(r.getObject(2,LocalDate.class))+" · "+crypto.decryptText(r.getString(3))+
                " · Tổng "+money(r.getLong(4))+" · Ứng "+money(r.getLong(4)-r.getLong(5)),uid);
        return (transfers?"Chuyển giữa các ví":"Hóa đơn ứng hộ")+(results.isEmpty()?" · Chưa có dữ liệu.":"\n"+String.join("\n",results));
    }
}
