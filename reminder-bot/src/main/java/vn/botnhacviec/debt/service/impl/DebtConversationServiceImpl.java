package vn.botnhacviec.debt.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.debt.service.DebtConversationService;
import vn.botnhacviec.debt.service.DebtLedgerService;
import vn.botnhacviec.debt.service.DebtLedgerService.Debt;
import vn.botnhacviec.debt.utils.DebtLanguage;
import vn.botnhacviec.expense.service.FinanceContextService;
import vn.botnhacviec.expense.service.FinanceContextService.State;
import vn.botnhacviec.expense.utils.MoneyIntent;
import vn.botnhacviec.language.utils.ChatLanguage;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.List;
import java.util.regex.Pattern;

import static vn.botnhacviec.expense.utils.SpendingText.*;

@Service
public class DebtConversationServiceImpl implements DebtConversationService {
    private static final String GUIDE="Chưa thay đổi sổ nợ. Ví dụ “Tôi nợ Nam 2tr”, “Đã trả Nam 500k” hoặc “Tôi nợ ai?”.";
    private static final String SUBJECT="(?:(?:toi|minh|tui|to|em|t) )?";
    private static final Pattern ACTION=Pattern.compile("^"+SUBJECT+
            "(?:(?:dang |con )?(no)|(?:da |vua )?(vay them)|((?:da |vua |moi )?tra(?: het| not| them)?)(?: no)?)(?: +|$)");
    private static final Pattern QUERY=Pattern.compile(" (?:bao nhieu(?: tien)?|bn|may tien)$");
    private final DebtLedgerService ledger;

    public DebtConversationServiceImpl(DebtLedgerService ledger) { this.ledger=ledger; }

    private static final String WHO="([\\p{L}][\\p{L} '-]{0,99}?)";
    private static final Pattern OWES=Pattern.compile("^"+WHO+" (?:dang |con )?no (?:toi|minh|tui)(?: (.+))?$");
    private static final Pattern LEND=Pattern.compile("^"+SUBJECT+"(?:da |vua )?cho "+WHO+" (?:muon|vay)( them)? (.+)$");
    private static final Pattern RETURNED=Pattern.compile("^"+WHO+" (?:da |vua |moi )?tra(?: lai| no| them)? (?:toi|minh|tui) (.+)$");

    private String incoming(long uid,String text,String f,boolean question,LocalDate today,State s,long now) {
        boolean list=f.matches("(?:nhung )?ai (?:dang |con )?no (?:toi|minh|tui)(?: bao nhieu(?: tien)?)?|so phai thu|tong phai thu");
        if(list) {
            var rows=ledger.side(uid,true).stream().filter(d->d.amount()>0).toList();
            s.debt(rows.size()==1?rows.getFirst().id():0);
            return report(rows,true);
        }
        var owes=OWES.matcher(f);
        var returned=RETURNED.matcher(f);
        var loan=LEND.matcher(f);
        boolean pay=returned.matches(), lend=loan.matches();
        if(!pay && !lend && !owes.matches()) return null;
        var m=pay?returned:lend?loan:owes;
        String name=text.substring(m.start(1),m.end(1)).strip();
        if(ChatLanguage.fold(name).matches("(?:toi|minh|tui|em|t) (?:da|vua|moi)|da|vua|moi|ai|toi|tui|t|.*\\b(?:neu|chua|khong|nhac|se|sap|hay|hoac|va|dinh|cho|vay|tra|no)\\b.*")) return GUIDE;
        String price=m.group(m.groupCount());
        var matches=ledger.side(uid,true).stream().filter(d->d.name().equalsIgnoreCase(name)).toList();
        if(matches.size()>1) return "Trùng tên trong sổ phải thu. Hãy chọn đúng mã trên web.";
        Debt d=matches.isEmpty()?null:matches.getFirst();
        if(!pay && !lend && (price==null || price.matches("bao nhieu(?: tien)?|bn|may tien"))) {
            s.debt(d==null?0:d.id());
            return d==null?"Chưa có khoản phải thu từ "+name+".":balance(d,d.amount());
        }
        if(question || price==null || f.contains(" chua ") || text.contains("\n")) return "Chưa ghi. Dùng “ai nợ tôi?” để xem các khoản phải thu.";
        boolean full=pay && price.matches("het|het no|not");
        long amount=full && d!=null?d.amount():amount(price);
        if(amount<=0) return "Chưa ghi. Ví dụ “Nam nợ tôi 500k” hoặc “Nam trả tôi 100k”.";
        if(d==null) {
            if(pay) return "Chưa thấy "+name+" trong sổ phải thu. Mình chưa cộng vào thu nhập hoặc thay đổi số nợ.";
            if(ledger.side(uid,true).stream().anyMatch(other->ChatLanguage.fold(other.name()).equals(ChatLanguage.fold(name))))
                return "Tên gần giống người trong sổ. Hãy dùng đúng tên đã lưu.";
            s.debt(ledger.open(uid,name,amount,today,true));
            return "Đã ghi khoản phải thu. "+name+" còn nợ bạn "+money(amount)+".";
        }
        if(pay && amount>d.amount()) return "Vượt khoản phải thu "+money(amount-d.amount())+". Chưa ghi.";
        boolean extra=lend && loan.group(2)!=null;
        if(extra && d.amount()>999999999999L-amount) return GUIDE;
        if(!pay && !extra && d.amount()==amount) { s.debt(d.id());return balance(d,d.amount()); }
        var last=ledger.history(uid,d.id()).getFirst();
        if(!pay || full || amount==d.amount() || last.paid()==amount && now-last.createdAt()<120)
            return preview(s,d,pay?"PAY":extra?"BORROW":"SET",amount,now);
        return apply(uid,s,d,"PAY",amount,today);
    }

    private String balance(Debt d,long amount) {
        if(!d.receivable()) return balance(d.name(),amount);
        return amount==0?d.name()+" đã trả hết nợ bạn.":d.name()+" còn nợ bạn "+money(amount)+".";
    }

    private static final Pattern PAYMENT_QUERY = Pattern.compile(
            "^(?:(?:xem|tong|thong ke|bao cao|chi tiet|toi|minh|tui|da|tien|so tien|goc) )*"
            +"(tra no|tra no goc|tra goc|thu hoi no|thu hoi duoc|thu no|doi duoc no|nhan lai tien no)"
            +"(?: (?:duoc|het|la|bao nhieu|bao nhiu|may tien|bn|tien|roi|tu ai|cho ai|theo nguoi))*$");

    @Override
    public String paymentReport(long uid,String f,LocalDate today) {
        if(!f.matches(".*\\b(?:tra no|tra goc|thu hoi|thu no|doi duoc no|nhan lai tien no)\\b.*")
                || MoneyIntent.money(f)) return null;
        String key=f.replaceAll("\\b(?:thang (?:nay|truoc|\\d{1,2}(?:/\\d{4})?)|tuan (?:nay|truoc)|hom (?:nay|qua|kia)|\\d{1,2}/\\d{1,2}(?:/\\d{4})?)\\b"," ")
                .replaceAll("\\s+"," ").strip();
        var m=PAYMENT_QUERY.matcher(key);
        if(!m.matches() || key.equals(f) && !key.matches(".*\\b(?:tong|xem|bao nhieu|bn|bao cao|thong ke|chi tiet|cho ai|tu ai)\\b.*")) return null;
        boolean incoming=!m.group(1).startsWith("tra ");
        LocalDate start=null,until=null;
        try {
            var range=reportRange(f,today);
            var month=month(f,today);
            var day=day(f,today);
            var periods=PERIOD.matcher(f);
            if((range!=null?1:0)+(month!=null?1:0)+(day!=null?1:0)>1 || periods.find() && periods.find())
                return "Hãy chọn một kỳ báo cáo công nợ.";
            if(range!=null) {start=range.start();until=range.end().plusDays(1);}
            else if(month!=null) {start=month.atDay(1);until=month.plusMonths(1).atDay(1);}
            else if(day!=null) {start=day;until=day.plusDays(1);}
        } catch (DateTimeException | IllegalArgumentException e) {return "Kiểm tra lại kỳ báo cáo công nợ.";}
        var totals=ledger.payments(uid,incoming,start,until);
        long total=totals.stream().mapToLong(DebtLedgerService.PaymentTotal::amount).reduce(0,Math::addExact);
        StringBuilder out=new StringBuilder(incoming?"Đã thu hồi nợ ":"Đã trả nợ gốc ").append(money(total))
                .append(" · ").append(start==null?"toàn kỳ":DAY.format(start)+" – "+DAY.format(until.minusDays(1)));
        for(var row:totals) {
            if(out.length()>3200) {out.append("\n… Tổng đã tính đủ.");break;}
            out.append("\n• ").append(row.name()).append(" · ").append(money(row.amount()));
        }
        return out.toString();
    }

    @Override
    public String handle(long uid,String raw,LocalDate today,State state,FinanceContextService.Pending pending,long now) {
        String text=raw.strip().replaceAll("\\s+"," ").replaceFirst("[.!?]+$","").strip();
        String f=ChatLanguage.fold(text);
        String payments=paymentReport(uid,f,today);
        if(payments!=null) {state.debt(0);return payments;}
        String alias=DebtLanguage.queryAlias(f);
        if(alias!=null) return handleTurn(uid,alias+"?",today,state,pending,now);
        if (pending!=null && pending.action().startsWith("DEBT_") && !pending.text().isBlank()
                && f.matches("dong y|xac nhan|co|ok|(?:u |uh |vang )?da tra roi"))
            return handleTurn(uid,raw,LocalDate.parse(pending.text()),state,pending,now);

        boolean loan=DebtLanguage.isLoan(text);
        if(text.matches("(?iuU).*\\b(?:trả|tra)\\b.*\\blãi\\b.*") && MoneyIntent.money(f))
            return "Chưa ghi. Tách tiền gốc và tiền lãi, ví dụ “đã trả Nam 500k” và “chi tiền lãi 50k”.";
        boolean repayment=f.matches(".*\\b(?:tra (?:lai |bot |them |cho )?(?:toi|minh|tui|to)|thu hoi no|nhan lai tien no|tat toan)\\b.*");
        if ((loan || repayment) && (DebtLanguage.uncertain(f) || raw.contains("\n") ||
                f.matches(".*\\b(?:lai suat|tien lai|ca goc|goc va lai|goc lan lai|tra gop|moi thang)\\b.*")))
            return "Chưa ghi. Chỉ gửi tiền gốc đã giao hoặc nhận, ví dụ “đã trả Nam 500k” hoặc “Nam trả tôi 500k”.";
        LocalDate date=today;
        var dateMatch=DATE.matcher(f);
        if ((loan || repayment || f.matches(".*\\b(?:da|vua|moi) tra .*")) && dateMatch.find()
                && (dateMatch.start()==0 || dateMatch.end()==f.length())) {
            try { date=day(f,today); } catch (DateTimeException e) {return GUIDE;}
            if(date.isAfter(today)) return GUIDE;
            text=(text.substring(0,dateMatch.start())+" "+text.substring(dateMatch.end())).strip();
        }
        var turn=DebtLanguage.parse(text);
        // “vậy” (so) folds to “vay” (borrow): mask it before looking for debt words.
        String debtWords=ChatLanguage.fold(text.replaceAll("(?iu)\\bvậy\\b","xx"));
        if(turn==null && raw.contains("?") && !MoneyIntent.money(f) && debtWords.matches(".*\\b(?:no|thieu|vay|muon)\\b.*")) {
            var balance=DebtLanguage.parse(text+" bao nhieu");
            if(balance!=null && (balance.kind()==DebtLanguage.Kind.ASK_OWE || balance.kind()==DebtLanguage.Kind.ASK_DUE))
                return handleTurn(uid,balance.canonical()+"?",today,state,pending,now);
        }
        if(turn==null && !raw.contains("?") && !raw.contains("\n") && date.equals(today)) {
            var shortPayment=DebtLanguage.unnamedRecipient(text);
            if(shortPayment!=null) {
                var due=ledger.side(uid,true).stream().filter(d->d.name().equalsIgnoreCase(shortPayment.name()) && d.amount()>0).toList();
                if(due.size()==1) {
                    long n=amount(shortPayment.amount());
                    if(n<=0 || n>due.getFirst().amount()) return GUIDE;
                    return preview(state,due.getFirst(),"PAY",n,now);
                }
            }
            if(!MoneyIntent.money(f)) {
                var who=DebtLanguage.collectorName(text);
                if(who!=null) {
                    var due=ledger.side(uid,true).stream().filter(d->d.name().equalsIgnoreCase(who) && d.amount()>0).toList();
                    if(due.size()!=1) return "Chưa xác định được khoản phải thu. Hỏi “ai nợ tôi?” để kiểm tra.";
                    var d=due.getFirst();
                    state.debt(d.id());
                    state.ask("PAY_AMOUNT",d.id(),d.revision(),0,"",now);
                    return d.name()+" vừa trả bạn bao nhiêu? Hiện còn "+money(d.amount())+". Chưa ghi.";
                }
            }
        }
        if(turn!=null) {
            boolean query=turn.kind()==DebtLanguage.Kind.ASK_DUE || turn.kind()==DebtLanguage.Kind.ASK_OWE;
            if(!query && (raw.contains("?") || raw.contains("\n"))) return GUIDE;
            if(!query && !turn.amount().isEmpty() && !MoneyIntent.money(turn.amount()))
                return "Chưa ghi. Gửi số tiền kèm đơn vị như 500k hoặc 2tr.";
            if(!query && date.isBefore(today) && (turn.kind()==DebtLanguage.Kind.OWE || turn.kind()==DebtLanguage.Kind.DUE))
                return "Chưa ghi. Gửi số dư hiện tại hoặc ghi rõ ngày vay, ngày trả.";
            String result=handleTurn(uid,turn.canonical()+(query?"?":""),date,state,pending,now);
            if(result!=null && !query && date.isBefore(today)) {
                var p=state.pending;
                if(p!=null && p.action().startsWith("DEBT_"))
                    state.pending=new FinanceContextService.Pending(p.action(),p.target(),p.revision(),p.amount(),date.toString(),p.expires());
                return result+"\nNgày giao dịch "+DAY.format(date);
            }
            return result;
        }
        if(state.debt!=0 && !raw.contains("?") && !raw.contains("\n")) {
            var follow=Pattern.compile("^(?:(?:toi|minh|tui) )?(?:(?:da|vua|moi) )?(cho vay them|cho muon them|nhan lai|thu hoi them|thu them no|vay them|muon them|tra bot|tra them) (.+)$").matcher(f);
            if(follow.matches() && MoneyIntent.money(follow.group(2))) {
                var current=find(uid,state.debt);
                boolean due=follow.group(1).matches("cho .*|nhan lai|thu .*");
                boolean increase=follow.group(1).matches(".*(?:vay|muon) them");
                long n=amount(follow.group(2));
                if(current==null || due!=current.receivable() || n<=0 || increase && n>999999999999L-current.amount()) return GUIDE;
                if(!due && !increase && f.matches(".*\\b(?:da|vua|moi) tra (?:bot|them) .*"))
                    return handleTurn(uid,"đã trả thêm "+follow.group(2),today,state,pending,now);
                return preview(state,current,increase?"BORROW":"PAY",n,now);
            }
        }
        if(loan && MoneyIntent.money(f) && !f.matches("^(?:vay them|tra them|da tra them) \\d.*")
                && !f.matches("^(?:a )?nham.*")) return GUIDE;
        return handleTurn(uid,raw,today,state,pending,now);
    }

    private String handleTurn(long uid,String raw,LocalDate today,State state,FinanceContextService.Pending pending,long now) {
        String text=raw.strip().replaceAll("\\s+"," ").replaceFirst("[.!?]+$","").strip();
        String f=ChatLanguage.fold(text);
        if(f.matches("so no|danh sach no|tong no(?: la)?(?: bao nhieu)?|/no|"+SUBJECT+"(?:dang |con )?no(?: (?:nhung )?ai)?(?: bao nhieu(?: tien)?| bn| may tien)?")) {
            state.debt(0);
            return report(ledger.side(uid,false).stream().filter(d->d.amount()>0).toList(),false);
        }
        boolean opposite=text.matches("(?iuU)^.+ (?:nợ|trả|trả lại|trả nợ) (?:tôi|mình|tui)(?: .*)?$");
        if((!ACTION.matcher(f).find() || opposite && !f.startsWith("toi ") && !f.startsWith("da tra ")) && !f.startsWith("lich su ")) {
            String incoming=incoming(uid,text,f,raw.contains("?") || raw.contains("\n"),today,state,now);
            if(incoming!=null) return incoming;
        }
        boolean follow=state.debt!=0;
        if(pending!=null && pending.action().equals("PAY_AMOUNT") && MONEY.matcher(f).matches() && !raw.contains("?")) {
            Debt d=find(uid,pending.target());
            if(d==null || d.revision()!=pending.revision()) return "Số dư đã đổi. Hãy kiểm tra lại.";
            long n=amount(f);
            if(n<=0 || n>d.amount()) return "Số tiền trả không phù hợp. "+balance(d,d.amount());
            return preview(state,d,"PAY",n,now);
        }
        if(!raw.contains("?") && f.matches("^(?:toi |minh |tui |t )?(?:da |vua |moi )tra(?: no)? [a-z ]+$")
                && !f.matches(".*\\b(?:not|het|roi|chua|khong|tien|phi|them|luong|hoa don)\\b.*")) {
            var prefix=Pattern.compile("^(?:toi |minh |tui |t )?(?:da |vua |moi )tra(?: no)? ").matcher(f);
            if(prefix.find()){
                String who=text.substring(prefix.end());
                var matched=ledger.side(uid,false).stream().filter(d->d.amount()>0 && d.name().equalsIgnoreCase(who)).toList();
                if(matched.size()==1) {
                    Debt d=matched.getFirst();
                    state.debt(d.id());
                    state.ask("PAY_AMOUNT",d.id(),d.revision(),0,"",now);
                    return "Bạn vừa trả "+d.name()+" bao nhiêu? Hiện còn nợ "+money(d.amount())+". Chưa ghi.";
                }
            }
        }
        if(follow && f.matches("(?:(?:the |vay )?con |the ).{1,60}(?: thi sao)?") && !MoneyIntent.money(f)) {
            Debt current=find(uid,state.debt);
            String who=f.replaceFirst("^(?:(?:the |vay )?con (?:ben )?|the )","").replaceFirst(" (?:thi sao|nhieu vay|bao nhieu vay)$","");
            if(current!=null && !who.matches("bao nhieu|ai|lai|no|hom qua|hom nay|thang nay|thang truoc")) {
                var matches=ledger.side(uid,current.receivable()).stream().filter(d->ChatLanguage.fold(d.name()).equals(who)).toList();
                if(matches.size()==1) {
                    Debt d=matches.getFirst();
                    state.debt(d.id());
                    return balance(d,d.amount());
                }
                if(matches.size()>1) return "Có nhiều tên gần giống nhau. Hãy kiểm tra đúng người trên web.";
            }
        }
        if(f.matches("(?:tong hop |xem )?(?:cong no|no hai chieu|no va phai thu)")) {
            var all=ledger.all(uid);
            long owed=all.stream().filter(d->!d.receivable()).mapToLong(Debt::amount).reduce(0,Math::addExact);
            long due=all.stream().filter(Debt::receivable).mapToLong(Debt::amount).reduce(0,Math::addExact);
            state.debt(0);
            var out=new StringBuilder("Công nợ · Phải trả ").append(money(owed)).append(" · Phải thu ").append(money(due));
            for(boolean receivable : List.of(false,true)) {
                if((receivable?due:owed)==0) continue;
                out.append(receivable?"\nNgười nợ bạn":"\nBạn đang nợ");
                for(var d:all) {
                    if(d.receivable()!=receivable || d.amount()==0) continue;
                    if(out.length()>3200) return out+"\n… Tổng đã tính đủ. Mở sổ nợ trên web để xem thêm.";
                    out.append("\n• ").append(d.name()).append(" · ").append(money(d.amount()));
                }
            }
            return out+"\nHai chiều được theo dõi riêng.";
        }
        if(follow && f.matches("(?:the )?con ai(?: nua)?|(?:toi )?con no ai nua|con ai no toi nua")) {
            var current=find(uid,state.debt);
            if(current==null) return GUIDE;
            boolean incoming=f.contains("no toi") || !f.contains("no ai") && current.receivable();
            var other=ledger.side(uid,incoming).stream().filter(d->d.amount()>0 && d.id()!=current.id()).toList();
            if(other.isEmpty()) return "Không còn khoản nào khác ở chiều này.";
            return "Các khoản khác\n"+report(other,incoming);
        }
        if(pending!=null && pending.action().equals("MORE_DEBT") && !raw.contains("?")
                && f.matches("tra them|da tra|vay them|nhan lai|cho vay them")) {
            var d=find(uid,pending.target());
            if(d==null || d.revision()!=pending.revision()) return "Số dư đã thay đổi. Hãy xem lại.";
            boolean decrease=f.matches("tra them|da tra|nhan lai");
            if(d.receivable()!=f.matches("nhan lai|cho vay them")) return GUIDE;
            if(decrease && pending.amount()>d.amount() || !decrease && pending.amount()>999999999999L-d.amount()) return GUIDE;
            return preview(state,d,decrease?"PAY":"BORROW",pending.amount(),now);
        }
        if(follow && f.matches("(?:cong |them |them nua )\\d+.*") && !raw.contains("?")) {
            var d=find(uid,state.debt);
            long value=amount(f.substring(f.lastIndexOf(' ')+1));
            if(d!=null && value>0) {
                state.ask("MORE_DEBT",d.id(),d.revision(),value,"",now);
                return "Với "+d.name()+", "+money(value)+" là "+(d.receivable()?"“nhận lại” hay “cho vay thêm”":"“trả thêm” hay “vay thêm”")+"? Chưa ghi.";
            }
        }
        if(follow && f.matches("(?:a )?nham,? [0-9].*")) f=f.replaceFirst("nham,? ","nham tra ");
        if(follow && f.matches("con bao nhieu(?: tien)?|con no bao nhieu|con lai bao nhieu")) {
            Debt d=find(uid,state.debt);
            return d==null?GUIDE:balance(d,d.amount());
        }
        if(f.matches("lich su (?:(?:tra )?no|phai thu)(?: .*)?")) {
            String name=f.replaceFirst("^lich su (?:(?:tra )?no|phai thu) *","");
            var rows=ledger.side(uid,f.startsWith("lich su phai thu")).stream().filter(d->name.isBlank()?d.id()==state.debt:ChatLanguage.fold(d.name()).equals(name)).toList();
            if(rows.size()!=1) return "Gửi tên cụ thể, ví dụ “lịch sử nợ Séc”.";
            Debt d=rows.getFirst();
            state.debt(d.id());
            StringBuilder out=new StringBuilder(balance(d,d.amount()));
            for(var e:ledger.history(uid,d.id())) {
                if(out.length()>3200) break;
                out.append("\n").append(e.day()==null?"Số dư đầu":DAY.format(e.day())).append(" · ")
                        .append(switch(e.kind()) {
                            case "ADVANCE"->"Ứng hộ";
                            case "VOID_ADVANCE"->"Hoàn tác ứng hộ";
                            case "PAY"->d.receivable()?"Thu hồi":"Trả nợ";
                            case "BORROW"->d.receivable()?"Cho vay thêm":"Vay thêm";
                            case "UNDO"->"Hoàn tác";
                            case "CORRECT"->"Sửa lần trả";
                            default->"Ghi số dư";
                        }).append(" · ").append(money(e.beforeVnd())).append(" → ").append(money(e.afterVnd()));
            }
            return out.toString();
        }
        if(pending!=null && pending.action().equals("WHO")) {
            var choices=ledger.side(uid,false).stream().filter(d->d.amount()>0 && d.name().equalsIgnoreCase(text)).toList();
            if(choices.size()==1) return preview(state, choices.getFirst(),"PAY",pending.amount(),now);
        }
        if(pending!=null && pending.action().startsWith("DEBT_") && (f.matches("dong y|xac nhan|co|ok") || pending.action().equals("DEBT_PAY") && f.matches("(?:u |uh |vang )?da tra roi")) && !raw.contains("?")) {
            Debt d=find(uid,pending.target());
            if(d==null || d.revision()!=pending.revision()) return "Số dư đã thay đổi. Hãy kiểm tra lại.";
            return apply(uid,state,d,pending.action().substring(5),pending.amount(),today);
        }
        if(follow && !raw.contains("?") && (f.matches("(?:thoi )?(?:hoan tac|huy lan tra vua roi)(?: lan tra vua roi)?")
                || f.matches("(?:a )?nham,? (?:luc nay )?(?:da )?tra .*"))) {
            Debt d=find(uid,state.debt);
            if(d==null) return GUIDE;
            var last=ledger.history(uid,d.id()).getFirst();
            if(!last.kind().equals("PAY")) return "Không có lần trả gần nhất để hoàn tác.";
            boolean undo=!f.contains("nham");
            long amount=undo?0:amount(f.replaceFirst("^.*?tra ","").replaceFirst(" (co|thoi)$",""));
            if(amount<0 || amount>last.beforeVnd()) return GUIDE;
            return preview(state,d,undo?"UNDO":"CORRECT",amount,now)+" Sau xác nhận còn "+money(last.beforeVnd()-amount)+".";
        }
        if(f.matches(".+ tra (?:lai )?(?:toi|minh|tui) .*") && MoneyIntent.money(f)
                && (!ACTION.matcher(f).find() || text.matches("(?iuU).*\\btrả (?:lại )?(?:tôi|mình|tui) .*")))
            return "Đây là tiền người khác trả bạn. Mình chưa ghi vào sổ nợ hoặc thu nhập.";
        if(text.matches("(?iuU)^(?:(?:tôi|mình) )?trà .*") || f.startsWith("tra sua ")) return null;
        var a=ACTION.matcher(f);
        if(!a.find()) return null;
        String rest=text.substring(a.end()).strip();
        String folded=ChatLanguage.fold(rest);
        boolean set=a.group(1)!=null, borrow=a.group(2)!=null, paying=a.group(3)!=null;
        if(paying && (folded.matches("^(?:tien |phi |luong |hoa don |xe |taxi |khach san |nha |dien |nuoc ).*") && !a.group().contains("tra no")
                || !MoneyIntent.money(f) && !f.contains("tra het") && !f.contains("tra not") && !f.contains("tra no"))) return null;
        var query=QUERY.matcher(folded);
        if(set && query.find()) {
            String name=rest.substring(0,query.start());
            var rows=ledger.side(uid,false).stream().filter(d->d.name().equalsIgnoreCase(name)).toList();
            state.debt(rows.size()==1?rows.getFirst().id():0);
            return report(rows,false);
        }
        if(raw.contains("?") || raw.contains("\n") || f.matches(".*\\b(chua|khong|se|du kien|neu|nhac|bao nhieu|gan|khoang|hon)\\b.*")) return GUIDE;
        boolean full=paying && a.group(3).matches(".* (het|not)");
        long amount=0;
        String name=rest;
        if(!full) {
            var m=MONEY.matcher(folded);
            if(!m.find() || m.end()!=folded.length() || m.start()>0 && rest.charAt(m.start()-1)!=' ') return GUIDE;
            amount=amount(m.group());
            if(amount<0) return GUIDE;
            name=rest.substring(0,m.start()).strip();
        }
        boolean uncertain=paying && !a.group(3).matches("^(da|vua|moi) .*");
        if(name.isBlank() && paying && !follow && !full) {
            state.ask("WHO",0,0,amount,"",now);
            return "Bạn đã trả "+money(amount)+" cho ai? Gửi đúng tên trong sổ nợ.";
        }
        if(!name.isBlank() && (name.length()>100 || !name.matches("[\\p{L}]+(?:[ '-][\\p{L}]+)*")
                || ChatLanguage.fold(name).matches(".*\\b(ai|va|them|hay|la|phai|tra|duoc)\\b.*"))) return GUIDE;
        String exact=name;
        var matches=ledger.side(uid,false).stream().filter(d->exact.isBlank()?d.id()==state.debt:d.name().equalsIgnoreCase(exact)).toList();
        if(matches.size()>1) return "Có nhiều người trùng tên. Chưa ghi, hãy chọn đúng khoản trong sổ nợ trên web.";
        if(matches.isEmpty()) {
            if(paying) return "Không tìm thấy khoản nợ phù hợp. Nếu là chi thông thường, gửi “chi …” kèm số tiền. Chưa ghi.";
            if(name.isBlank()) return GUIDE;
            if(ledger.side(uid,false).stream().anyMatch(d->ChatLanguage.fold(d.name()).equals(ChatLanguage.fold(exact))))
                return "Tên gần giống người trong sổ. Gửi đúng tên có dấu để tránh nhầm.";
            state.debt(ledger.open(uid,name,amount,today,false));
            return "Đã cập nhật sổ nợ. "+balance(name,amount);
        }
        Debt d=matches.getFirst();
        if(full) amount=d.amount();
        if(uncertain) {
            if(amount<=0 || amount>d.amount()) return GUIDE;
            state.ask("DEBT_PAY",d.id(),d.revision(),amount,"",now);
            return "Bạn đã trả "+d.name()+" "+money(amount)+" hay muốn đặt lịch? Nếu đã trả, nhắn “đã trả rồi”. Chưa ghi.";
        }
        if(paying && (amount==0 || amount>d.amount()))
            return "Chưa ghi. "+balance(d,d.amount())+" Số tiền vượt "+money(amount-d.amount())+".";
        if(set && d.amount()==amount) { state.debt(d.id()); return balance(d.name(),amount); }
        if(borrow && amount>999999999999L-d.amount()) return GUIDE;
        String kind=set?"SET":borrow?"BORROW":"PAY";
        var last=ledger.history(uid,d.id()).getFirst();
        if(set || full || paying && amount==d.amount() || (last.kind().equals(kind) || borrow && last.kind().equals("OPENING")) &&
                Math.abs(last.afterVnd()-last.beforeVnd())==amount && now-last.createdAt()<120)
            return preview(state,d,kind,amount,now);
        return apply(uid,state,d,kind,amount,today);
    }

    private long amount(String f) {
        var m=MONEY.matcher(f);
        if(!m.matches()) return -1;
        try {
            long n=parseAmount(m.group(1),m.group(2));
            return n>0 && n<=999999999999L?n:-1;
        } catch(IllegalArgumentException | ArithmeticException e) { return -1; }
    }

    private Debt find(long uid,long id) {
        return ledger.all(uid).stream().filter(d->d.id()==id).findFirst().orElse(null);
    }

    private String preview(State state,Debt d,String kind,long amount,long now) {
        if(kind.equals("PAY") && amount>d.amount()) return GUIDE;
        state.debt(d.id());
        state.ask("DEBT_"+kind,d.id(),d.revision(),amount,"",now);
        String operation=switch(kind) {
            case "PAY" -> amount==d.amount()?"trả hết nợ "+d.name()+" "+money(amount):"trả "+d.name()+" "+money(amount);
            case "BORROW" -> "vay thêm "+d.name()+" "+money(amount);
            case "UNDO" -> "hoàn tác lần trả "+d.name();
            case "CORRECT" -> "sửa lần trả "+d.name()+" thành "+money(amount);
            default -> "đổi số dư nợ "+d.name()+" thành "+money(amount);
        };
        if(d.receivable()) operation=switch(kind) {
            case "PAY"->"nhận lại "+money(amount)+" từ "+d.name();
            case "BORROW"->"cho "+d.name()+" vay thêm "+money(amount);
            case "UNDO"->"hoàn tác lần thu hồi từ "+d.name();
            case "CORRECT"->"sửa khoản thu hồi từ "+d.name()+" thành "+money(amount);
            default->"đặt khoản phải thu từ "+d.name()+" thành "+money(amount);
        };
        long after=switch(kind) {
            case "PAY"->d.amount()-amount;
            case "SET"->amount;
            case "BORROW"->d.amount()+amount;
            default->-1;
        };
        return "Xác nhận "+operation+"? Hiện còn "+money(d.amount())+(after>=0?" → "+money(after):"")+". Chưa ghi. Nhắn “đồng ý” hoặc “hủy” trong 5 phút.";
    }

    private String apply(long uid,State s,Debt d,String kind,long value,LocalDate today) {
        var event=ledger.change(uid,d.id(),d.revision(),kind,value,today,null,kind.equals("PAY")?s.wallet:null);
        s.debt(d.id());
        if(d.receivable()) return "Đã cập nhật khoản phải thu. "+balance(d,event.afterVnd())+"\nXem “lịch sử phải thu "+d.name()+"”.";
        return (kind.equals("PAY")?"Đã trả "+d.name()+" "+money(value)+". ":"Đã cập nhật sổ nợ. ")
                +balance(d.name(),event.afterVnd())+(kind.equals("PAY")?"\nNhắn “hoàn tác” hoặc “lịch sử nợ "+d.name()+"”.":"");
    }

    private String balance(String name,long value) {
        return value==0?"Đã trả hết nợ "+name+".":"Bạn còn nợ "+name+" "+money(value)+".";
    }

    private String report(List<Debt> rows,boolean receivable) {
        if(rows.isEmpty()) return receivable?"Bạn chưa ghi khoản phải thu nào.":"Bạn chưa ghi khoản nợ nào.";
        long total=0;
        StringBuilder out=new StringBuilder(receivable?"Người đang nợ bạn":"Sổ nợ");
        for(var d:rows) {
            if(out.length()<3200) out.append("\n• ").append(d.name()).append(" · ").append(money(d.amount()));
            total=Math.addExact(total,d.amount());
        }
        return out+(receivable?"\nTổng phải thu ":"\nTổng nợ ")+money(total);
    }
}
