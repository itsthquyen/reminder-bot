package vn.botnhacviec.debt.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.common.constants.MoneyLimits;
import vn.botnhacviec.debt.constants.DebtConversationMessages;
import vn.botnhacviec.debt.constants.DebtConversationPatterns;
import vn.botnhacviec.debt.dto.DebtPaymentTotal;
import vn.botnhacviec.debt.dto.DebtView;
import vn.botnhacviec.debt.service.DebtConversationService;
import vn.botnhacviec.debt.service.DebtLedgerService;
import vn.botnhacviec.debt.utils.DebtLanguage;
import vn.botnhacviec.expense.dto.FinanceContext;
import vn.botnhacviec.expense.dto.PendingFinanceAction;
import vn.botnhacviec.expense.utils.MoneyIntent;
import vn.botnhacviec.language.utils.ChatLanguage;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.List;

import static vn.botnhacviec.debt.utils.DebtText.folded;
import static vn.botnhacviec.expense.constants.SpendingTextPatterns.*;
import static vn.botnhacviec.expense.utils.SpendingText.*;

@Service
public class DebtConversationServiceImpl implements DebtConversationService {
    private final DebtLedgerService ledger;

    public DebtConversationServiceImpl(DebtLedgerService ledger) { this.ledger=ledger; }

    private String incoming(long uid,String text,String f,boolean question,LocalDate today,FinanceContext s,long now) {
        boolean list=DebtConversationPatterns.NHUNG_AI_DANG_CON.matcher(f).matches();
        if(list) {
            var rows=ledger.side(uid,true).stream().filter(d->d.amount()>0).toList();
            s.debt(rows.size()==1?rows.getFirst().id():0);
            return report(rows,true);
        }
        var owes=DebtConversationPatterns.OWES.matcher(f);
        var returned=DebtConversationPatterns.RETURNED.matcher(f);
        var loan=DebtConversationPatterns.LEND.matcher(f);
        boolean pay=returned.matches(), lend=loan.matches();
        if(!pay && !lend && !owes.matches()) return null;
        var m=pay?returned:lend?loan:owes;
        String name=text.substring(m.start(1),m.end(1)).strip();
        if(!name.equals(DebtConversationPatterns.NAME_LIKE_ME) && DebtConversationPatterns.TOI_MINH_TUI_EM.matcher(ChatLanguage.fold(name)).matches()) return DebtConversationPatterns.GUIDE;
        String price=m.group(m.groupCount());
        var matches=ledger.side(uid,true).stream().filter(d->d.name().equalsIgnoreCase(name)).toList();
        if(matches.size()>1) return DebtConversationMessages.TRUNG_TEN_TRONG_SO_PHAI;
        DebtView d=matches.isEmpty()?null:matches.getFirst();
        if(!pay && !lend && (price==null || DebtConversationPatterns.BAO_NHIEU_TIEN_BN.matcher(price).matches())) {
            s.debt(d==null?0:d.id());
            return d==null?DebtConversationMessages.CHUA_CO_KHOAN_PHAI_THU.formatted(name):balance(d,d.amount());
        }
        if(question || price==null || f.contains(" chua ") || text.contains("\n")) return DebtConversationMessages.CHUA_GHI_DUNG_AI_NO;
        boolean full=pay && DebtConversationPatterns.HET_NO_NOT.matcher(price).matches();
        long amount=full && d!=null?d.amount():amount(price);
        if(amount<=0) return DebtConversationMessages.CHUA_GHI_VI_DU_NAM;
        if(d==null) {
            if(pay) return DebtConversationMessages.CHUA_THAY_TRONG_SO_PHAI.formatted(name);
            if(ledger.side(uid,true).stream().anyMatch(other->ChatLanguage.fold(other.name()).equals(ChatLanguage.fold(name))))
                return DebtConversationMessages.TEN_GAN_GIONG_NGUOI_TRONG;
            s.debt(ledger.open(uid,name,amount,today,true));
            return DebtConversationMessages.DA_GHI_KHOAN_PHAI_THU.formatted(name, money(amount));
        }
        if(pay && amount>d.amount()) return DebtConversationMessages.VUOT_KHOAN_PHAI_THU_CHUA.formatted(money(amount-d.amount()));
        boolean extra=lend && loan.group(2)!=null;
        if(extra && d.amount()>MoneyLimits.MAX_AMOUNT-amount) return DebtConversationPatterns.GUIDE;
        if(!pay && !extra && d.amount()==amount) { s.debt(d.id());return balance(d,d.amount()); }
        var last=ledger.history(uid,d.id()).getFirst();
        if(!pay || full || amount==d.amount() || last.paid()==amount && now-last.createdAt()<120)
            return preview(s,d,pay?"PAY":extra?"BORROW":"SET",amount,now);
        return apply(uid,s,d,"PAY",amount,today);
    }

    private String balance(DebtView d,long amount) {
        if(!d.receivable()) return balance(d.name(),amount);
        return amount==0?DebtConversationMessages.DA_TRA_HET_NO_BAN.formatted(d.name()):DebtConversationMessages.CON_NO_BAN.formatted(d.name(), money(amount));
    }

    @Override
    public String paymentReport(long uid,String f,LocalDate today) {
        if(!DebtConversationPatterns.TRA_NO_GOC_THU.matcher(f).matches()
                || MoneyIntent.money(f)) return null;
        String key=DebtConversationPatterns.THANG_NAY_TRUOC_TUAN.matcher(f).replaceAll(" ")
                .replaceAll("\\s+"," ").strip();
        var m=DebtConversationPatterns.PAYMENT_QUERY.matcher(key);
        if(!m.matches() || key.equals(f) && !DebtConversationPatterns.TONG_XEM_BAO_NHIEU.matcher(key).matches()) return null;
        boolean incoming=!m.group(1).startsWith("tra ");
        LocalDate start=null,until=null;
        try {
            var range=reportRange(f,today);
            var month=month(f,today);
            var day=day(f,today);
            var periods=PERIOD.matcher(f);
            if((range!=null?1:0)+(month!=null?1:0)+(day!=null?1:0)>1 || periods.find() && periods.find())
                return DebtConversationMessages.HAY_CHON_MOT_KY_BAO;
            if(range!=null) {start=range.start();until=range.end().plusDays(1);}
            else if(month!=null) {start=month.atDay(1);until=month.plusMonths(1).atDay(1);}
            else if(day!=null) {start=day;until=day.plusDays(1);}
        } catch (DateTimeException | IllegalArgumentException e) {return DebtConversationMessages.KIEM_TRA_LAI_KY_BAO;}
        var totals=ledger.payments(uid,incoming,start,until);
        long total=totals.stream().mapToLong(DebtPaymentTotal::amount).reduce(0,Math::addExact);
        StringBuilder out=new StringBuilder(incoming?DebtConversationMessages.DA_THU_HOI_NO:DebtConversationMessages.DA_TRA_NO_GOC).append(money(total))
                .append(" · ").append(start==null?DebtConversationMessages.TOAN_KY:DAY.format(start)+" – "+DAY.format(until.minusDays(1)));
        for(var row:totals) {
            if(out.length()>3200) {out.append(DebtConversationMessages.TONG_DA_TINH_DU);break;}
            out.append("\n• ").append(row.name()).append(" · ").append(money(row.amount()));
        }
        return out.toString();
    }

    @Override
    public String handle(long uid,String raw,LocalDate today,FinanceContext state,PendingFinanceAction pending,long now) {
        String text=DebtConversationPatterns.HANDLE_PATTERN.matcher(raw.strip().replaceAll("\\s+"," ")).replaceFirst("").strip();
        String f=folded(text);
        String payments=paymentReport(uid,f,today);
        if(payments!=null) {state.debt(0);return payments;}
        String alias=DebtLanguage.queryAlias(f);
        if(alias!=null) return handleTurn(uid,alias+"?",today,state,pending,now);
        if (pending!=null && pending.action().startsWith("DEBT_") && !pending.text().isBlank()
                && DebtConversationPatterns.DONG_XAC_NHAN_CO.matcher(f).matches())
            return handleTurn(uid,raw,LocalDate.parse(pending.text()),state,pending,now);

        boolean loan=DebtLanguage.isLoan(text);
        if(DebtConversationPatterns.TRA_LAI.matcher(text).matches() && MoneyIntent.money(f))
            return DebtConversationMessages.CHUA_GHI_TACH_TIEN_GOC;
        boolean repayment=DebtConversationPatterns.TRA_LAI_BOT_THEM.matcher(f).matches();
        if ((loan || repayment) && (DebtLanguage.uncertain(f) || raw.contains("\n") ||
                DebtConversationPatterns.LAI_SUAT_TIEN_CA.matcher(f).matches()))
            return DebtConversationMessages.CHUA_GHI_CHI_GUI_TIEN;
        LocalDate date=today;
        var dateMatch=DATE.matcher(f);
        if ((loan || repayment || DebtConversationPatterns.DA_VUA_MOI_TRA.matcher(f).matches()) && dateMatch.find()
                && (dateMatch.start()==0 || dateMatch.end()==f.length())) {
            try { date=day(f,today); } catch (DateTimeException e) {return DebtConversationPatterns.GUIDE;}
            if(date.isAfter(today)) return DebtConversationPatterns.GUIDE;
            text=(text.substring(0,dateMatch.start())+" "+text.substring(dateMatch.end())).strip();
        }
        var turn=DebtLanguage.parse(text);
        // “vậy” (so) folds to “vay” (borrow): mask it before looking for debt words.
        String debtWords=ChatLanguage.fold(DebtConversationPatterns.VAY.matcher(text).replaceAll("xx"));
        if(turn==null && raw.contains("?") && !MoneyIntent.money(f) && DebtConversationPatterns.NO_THIEU_VAY_MUON.matcher(debtWords).matches()) {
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
                    if(n<=0 || n>due.getFirst().amount()) return DebtConversationPatterns.GUIDE;
                    return preview(state,due.getFirst(),"PAY",n,now);
                }
            }
            if(!MoneyIntent.money(f)) {
                var who=DebtLanguage.collectorName(text);
                if(who!=null) {
                    var due=ledger.side(uid,true).stream().filter(d->d.name().equalsIgnoreCase(who) && d.amount()>0).toList();
                    if(due.size()!=1) return DebtConversationMessages.CHUA_XAC_DINH_DUOC_KHOAN;
                    var d=due.getFirst();
                    state.debt(d.id());
                    state.ask("PAY_AMOUNT",d.id(),d.revision(),0,"",now);
                    return DebtConversationMessages.VUA_TRA_BAN_BAO_NHIEU.formatted(d.name(), money(d.amount()));
                }
            }
        }
        if(turn!=null) {
            boolean query=turn.kind()==DebtLanguage.Kind.ASK_DUE || turn.kind()==DebtLanguage.Kind.ASK_OWE;
            if(!query && (raw.contains("?") || raw.contains("\n"))) return DebtConversationPatterns.GUIDE;
            if(!query && !turn.amount().isEmpty() && !MoneyIntent.money(turn.amount()))
                return DebtConversationMessages.CHUA_GHI_GUI_SO_TIEN;
            if(!query && date.isBefore(today) && (turn.kind()==DebtLanguage.Kind.OWE || turn.kind()==DebtLanguage.Kind.DUE))
                return DebtConversationMessages.CHUA_GHI_GUI_SO_DU;
            String result=handleTurn(uid,turn.canonical()+(query?"?":""),date,state,pending,now);
            if(result!=null && !query && date.isBefore(today)) {
                var p=state.pending;
                if(p!=null && p.action().startsWith("DEBT_"))
                    state.pending=new PendingFinanceAction(p.action(),p.target(),p.revision(),p.amount(),date.toString(),p.expires());
                return DebtConversationMessages.NGAY_GIAO_DICH.formatted(result, DAY.format(date));
            }
            return result;
        }
        if(state.debt!=0 && !raw.contains("?") && !raw.contains("\n")) {
            var follow=DebtConversationPatterns.TOI_MINH_TUI_DA.matcher(f);
            if(follow.matches() && MoneyIntent.money(follow.group(2))) {
                var current=find(uid,state.debt);
                boolean due=DebtConversationPatterns.CHO_NHAN_LAI_THU.matcher(follow.group(1)).matches();
                boolean increase=DebtConversationPatterns.VAY_MUON_THEM.matcher(follow.group(1)).matches();
                long n=amount(follow.group(2));
                if(current==null || due!=current.receivable() || n<=0 || increase && n>MoneyLimits.MAX_AMOUNT-current.amount()) return DebtConversationPatterns.GUIDE;
                if(!due && !increase && DebtConversationPatterns.DA_VUA_MOI_TRA_2.matcher(f).matches())
                    return handleTurn(uid,DebtConversationMessages.DA_TRA_THEM.formatted(follow.group(2)),today,state,pending,now);
                return preview(state,current,increase?"BORROW":"PAY",n,now);
            }
        }
        if(loan && MoneyIntent.money(f) && !DebtConversationPatterns.VAY_THEM_TRA_DA.matcher(f).matches()
                && !DebtConversationPatterns.NHAM.matcher(f).matches()) return DebtConversationPatterns.GUIDE;
        return handleTurn(uid,raw,today,state,pending,now);
    }

    private String handleTurn(long uid,String raw,LocalDate today,FinanceContext state,PendingFinanceAction pending,long now) {
        String text=DebtConversationPatterns.HANDLE_PATTERN.matcher(raw.strip().replaceAll("\\s+"," ")).replaceFirst("").strip();
        String f=folded(text);
        if(DebtConversationPatterns.SO_NO_DANH_SACH.matcher(f).matches()) {
            state.debt(0);
            return report(ledger.side(uid,false).stream().filter(d->d.amount()>0).toList(),false);
        }
        boolean opposite=DebtConversationPatterns.NO_TRA_LAI_TOI.matcher(text).matches();
        if((!DebtConversationPatterns.ACTION.matcher(f).find() || opposite && !f.startsWith("toi ") && !f.startsWith("da tra ")) && !f.startsWith("lich su ")) {
            String incoming=incoming(uid,text,f,raw.contains("?") || raw.contains("\n"),today,state,now);
            if(incoming!=null) return incoming;
        }
        boolean follow=state.debt!=0;
        if(pending!=null && pending.action().equals("PAY_AMOUNT") && MONEY.matcher(f).matches() && !raw.contains("?")) {
            DebtView d=find(uid,pending.target());
            if(d==null || d.revision()!=pending.revision()) return DebtConversationMessages.SO_DU_DA_DOI_HAY;
            long n=amount(f);
            if(n<=0 || n>d.amount()) return DebtConversationMessages.SO_TIEN_TRA_KHONG_PHU.formatted(balance(d,d.amount()));
            return preview(state,d,"PAY",n,now);
        }
        if(!raw.contains("?") && DebtConversationPatterns.TOI_MINH_TUI_DA_2.matcher(f).matches()
                && !DebtConversationPatterns.NOT_HET_ROI_CHUA.matcher(f).matches()) {
            var prefix=DebtConversationPatterns.TOI_MINH_TUI_DA_3.matcher(f);
            if(prefix.find()){
                String who=text.substring(prefix.end());
                var matched=ledger.side(uid,false).stream().filter(d->d.amount()>0 && d.name().equalsIgnoreCase(who)).toList();
                if(matched.size()==1) {
                    DebtView d=matched.getFirst();
                    state.debt(d.id());
                    state.ask("PAY_AMOUNT",d.id(),d.revision(),0,"",now);
                    return DebtConversationMessages.BAN_VUA_TRA_BAO_NHIEU.formatted(d.name(), money(d.amount()));
                }
            }
        }
        if(follow && DebtConversationPatterns.THE_VAY_CON_1.matcher(f).matches() && !MoneyIntent.money(f)) {
            DebtView current=find(uid,state.debt);
            String who=DebtConversationPatterns.THI_SAO_NHIEU_VAY.matcher(DebtConversationPatterns.THE_VAY_CON_BEN.matcher(f).replaceFirst("")).replaceFirst("");
            if(current!=null && !DebtConversationPatterns.BAO_NHIEU_AI_LAI.matcher(who).matches()) {
                var matches=ledger.side(uid,current.receivable()).stream().filter(d->folded(d.name()).equals(who)).toList();
                if(matches.size()==1) {
                    DebtView d=matches.getFirst();
                    state.debt(d.id());
                    return balance(d,d.amount());
                }
                if(matches.size()>1) return DebtConversationMessages.CO_NHIEU_TEN_GAN_GIONG;
            }
        }
        if(DebtConversationPatterns.TONG_HOP_XEM_CONG.matcher(f).matches()) {
            var all=ledger.all(uid);
            long owed=all.stream().filter(d->!d.receivable()).mapToLong(DebtView::amount).reduce(0,Math::addExact);
            long due=all.stream().filter(DebtView::receivable).mapToLong(DebtView::amount).reduce(0,Math::addExact);
            state.debt(0);
            var out=new StringBuilder(DebtConversationMessages.CONG_NO_PHAI_TRA).append(money(owed)).append(DebtConversationMessages.PHAI_THU).append(money(due));
            for(boolean receivable : List.of(false,true)) {
                if((receivable?due:owed)==0) continue;
                out.append(receivable?DebtConversationMessages.NGUOI_NO_BAN:DebtConversationMessages.BAN_DANG_NO);
                for(var d:all) {
                    if(d.receivable()!=receivable || d.amount()==0) continue;
                    if(out.length()>3200) return DebtConversationMessages.TONG_DA_TINH_DU_MO.formatted(out);
                    out.append("\n• ").append(d.name()).append(" · ").append(money(d.amount()));
                }
            }
            return DebtConversationMessages.HAI_CHIEU_DUOC_THEO_DOI.formatted(out);
        }
        if(follow && DebtConversationPatterns.THE_CON_AI_NUA.matcher(f).matches()) {
            var current=find(uid,state.debt);
            if(current==null) return DebtConversationPatterns.GUIDE;
            boolean incoming=f.contains("no toi") || !f.contains("no ai") && current.receivable();
            var other=ledger.side(uid,incoming).stream().filter(d->d.amount()>0 && d.id()!=current.id()).toList();
            if(other.isEmpty()) return DebtConversationMessages.KHONG_CON_KHOAN_NAO_KHAC;
            return DebtConversationMessages.CAC_KHOAN_KHAC.formatted(report(other,incoming));
        }
        if(pending!=null && pending.action().equals("MORE_DEBT") && !raw.contains("?")
                && DebtConversationPatterns.TRA_THEM_DA_VAY.matcher(f).matches()) {
            var d=find(uid,pending.target());
            if(d==null || d.revision()!=pending.revision()) return DebtConversationMessages.SO_DU_DA_THAY_DOI;
            boolean decrease=DebtConversationPatterns.TRA_THEM_DA_NHAN.matcher(f).matches();
            if(d.receivable()!=DebtConversationPatterns.NHAN_LAI_CHO_VAY.matcher(f).matches()) return DebtConversationPatterns.GUIDE;
            if(decrease && pending.amount()>d.amount() || !decrease && pending.amount()>MoneyLimits.MAX_AMOUNT-d.amount()) return DebtConversationPatterns.GUIDE;
            return preview(state,d,decrease?"PAY":"BORROW",pending.amount(),now);
        }
        if(follow && DebtConversationPatterns.CONG_THEM_NUA.matcher(f).matches() && !raw.contains("?")) {
            var d=find(uid,state.debt);
            long value=amount(f.substring(f.lastIndexOf(' ')+1));
            if(d!=null && value>0) {
                state.ask("MORE_DEBT",d.id(),d.revision(),value,"",now);
                return DebtConversationMessages.VOI_LA_CHUA_GHI.formatted(d.name(), money(value), (d.receivable()?DebtConversationMessages.NHAN_LAI_HAY_CHO_VAY:DebtConversationMessages.TRA_THEM_HAY_VAY));
            }
        }
        if(follow && DebtConversationPatterns.NHAM_2.matcher(f).matches()) f=DebtConversationPatterns.NHAM_3.matcher(f).replaceFirst("nham tra ");
        if(follow && DebtConversationPatterns.CON_BAO_NHIEU_TIEN.matcher(f).matches()) {
            DebtView d=find(uid,state.debt);
            return d==null?DebtConversationPatterns.GUIDE:balance(d,d.amount());
        }
        if(DebtConversationPatterns.LICH_SU_TRA_NO.matcher(f).matches()) {
            String name=DebtConversationPatterns.LICH_SU_TRA_NO_2.matcher(f).replaceFirst("");
            var rows=ledger.side(uid,f.startsWith("lich su phai thu")).stream().filter(d->name.isBlank()?d.id()==state.debt:folded(d.name()).equals(name)).toList();
            if(rows.size()!=1) return DebtConversationMessages.GUI_TEN_CU_THE_VI;
            DebtView d=rows.getFirst();
            state.debt(d.id());
            StringBuilder out=new StringBuilder(balance(d,d.amount()));
            for(var e:ledger.history(uid,d.id())) {
                if(out.length()>3200) break;
                out.append("\n").append(e.day()==null?DebtConversationMessages.SO_DU_DAU:DAY.format(e.day())).append(" · ")
                        .append(switch(e.kind()) {
                            case "ADVANCE"->DebtConversationMessages.UNG_HO;
                            case "VOID_ADVANCE"->DebtConversationMessages.HOAN_TAC_UNG_HO;
                            case "PAY"->d.receivable()?DebtConversationMessages.THU_HOI:DebtConversationMessages.TRA_NO;
                            case "BORROW"->d.receivable()?DebtConversationMessages.CHO_VAY_THEM:DebtConversationMessages.VAY_THEM;
                            case "UNDO"->DebtConversationMessages.HOAN_TAC;
                            case "CORRECT"->DebtConversationMessages.SUA_LAN_TRA;
                            default->DebtConversationMessages.GHI_SO_DU;
                        }).append(" · ").append(money(e.beforeVnd())).append(" → ").append(money(e.afterVnd()));
            }
            return out.toString();
        }
        if(pending!=null && pending.action().equals("WHO")) {
            var choices=ledger.side(uid,false).stream().filter(d->d.amount()>0 && d.name().equalsIgnoreCase(text)).toList();
            if(choices.size()==1) return preview(state, choices.getFirst(),"PAY",pending.amount(),now);
        }
        if(pending!=null && pending.action().startsWith("DEBT_") && (DebtConversationPatterns.DONG_XAC_NHAN_CO_2.matcher(f).matches() || pending.action().equals("DEBT_PAY") && DebtConversationPatterns.UH_VANG_DA_TRA.matcher(f).matches()) && !raw.contains("?")) {
            DebtView d=find(uid,pending.target());
            if(d==null || d.revision()!=pending.revision()) return DebtConversationMessages.SO_DU_DA_THAY_DOI_2;
            return apply(uid,state,d,pending.action().substring(5),pending.amount(),today);
        }
        if(follow && !raw.contains("?") && (DebtConversationPatterns.THOI_HOAN_TAC_HUY.matcher(f).matches()
                || DebtConversationPatterns.NHAM_LUC_NAY_DA.matcher(f).matches())) {
            DebtView d=find(uid,state.debt);
            if(d==null) return DebtConversationPatterns.GUIDE;
            var last=ledger.history(uid,d.id()).getFirst();
            if(!last.kind().equals("PAY")) return DebtConversationMessages.KHONG_CO_LAN_TRA_GAN;
            boolean undo=!f.contains("nham");
            long amount=undo?0:amount(DebtConversationPatterns.CO_THOI.matcher(DebtConversationPatterns.TRA.matcher(f).replaceFirst("")).replaceFirst(""));
            if(amount<0 || amount>last.beforeVnd()) return DebtConversationPatterns.GUIDE;
            return DebtConversationMessages.SAU_XAC_NHAN_CON.formatted(preview(state,d,undo?"UNDO":"CORRECT",amount,now), money(last.beforeVnd()-amount));
        }
        if(DebtConversationPatterns.TRA_LAI_TOI_MINH.matcher(f).matches() && MoneyIntent.money(f)
                && (!DebtConversationPatterns.ACTION.matcher(f).find() || DebtConversationPatterns.TRA_LAI_TOI_MINH_2.matcher(text).matches()))
            return DebtConversationMessages.DAY_LA_TIEN_NGUOI_KHAC;
        if(DebtConversationPatterns.TOI_MINH_TRA.matcher(text).matches() || f.startsWith("tra sua ")) return null;
        var a=DebtConversationPatterns.ACTION.matcher(f);
        if(!a.find()) return null;
        String rest=text.substring(a.end()).strip();
        String folded=folded(rest);
        boolean set=a.group(1)!=null, borrow=a.group(2)!=null, paying=a.group(3)!=null;
        if(paying && (DebtConversationPatterns.TIEN_PHI_LUONG_HOA.matcher(folded).matches() && !a.group().contains("tra no")
                || !MoneyIntent.money(f) && !f.contains("tra het") && !f.contains("tra not") && !f.contains("tra no"))) return null;
        var query=DebtConversationPatterns.QUERY.matcher(folded);
        if(set && query.find()) {
            String name=rest.substring(0,query.start());
            var rows=ledger.side(uid,false).stream().filter(d->d.name().equalsIgnoreCase(name)).toList();
            state.debt(rows.size()==1?rows.getFirst().id():0);
            return report(rows,false);
        }
        if(raw.contains("?") || raw.contains("\n") || DebtConversationPatterns.CHUA_KHONG_SE_DU.matcher(f).matches()) return DebtConversationPatterns.GUIDE;
        boolean full=paying && DebtConversationPatterns.HET_NOT.matcher(a.group(3)).matches();
        long amount=0;
        String name=rest;
        if(!full) {
            var m=MONEY.matcher(folded);
            if(!m.find() || m.end()!=folded.length() || m.start()>0 && rest.charAt(m.start()-1)!=' ') return DebtConversationPatterns.GUIDE;
            amount=amount(m.group());
            if(amount<0) return DebtConversationPatterns.GUIDE;
            name=rest.substring(0,m.start()).strip();
        }
        boolean uncertain=paying && !DebtConversationPatterns.DA_VUA_MOI.matcher(a.group(3)).matches();
        if(name.isBlank() && paying && !follow && !full) {
            state.ask("WHO",0,0,amount,"",now);
            return DebtConversationMessages.BAN_DA_TRA_CHO_AI.formatted(money(amount));
        }
        if(!name.isBlank() && (name.length()>100 || !DebtConversationPatterns.HANDLE_TURN_PATTERN.matcher(name).matches()
                || DebtConversationPatterns.AI_VA_THEM_HAY.matcher(ChatLanguage.fold(name)).matches())) return DebtConversationPatterns.GUIDE;
        String exact=name;
        var matches=ledger.side(uid,false).stream().filter(d->exact.isBlank()?d.id()==state.debt:d.name().equalsIgnoreCase(exact)).toList();
        if(matches.size()>1) return DebtConversationMessages.CO_NHIEU_NGUOI_TRUNG_TEN;
        if(matches.isEmpty()) {
            if(paying) return DebtConversationMessages.KHONG_TIM_THAY_KHOAN_NO;
            if(name.isBlank()) return DebtConversationPatterns.GUIDE;
            if(ledger.side(uid,false).stream().anyMatch(d->ChatLanguage.fold(d.name()).equals(ChatLanguage.fold(exact))))
                return DebtConversationMessages.TEN_GAN_GIONG_NGUOI_TRONG_2;
            state.debt(ledger.open(uid,name,amount,today,false));
            return DebtConversationMessages.DA_CAP_NHAT_SO_NO.formatted(balance(name,amount));
        }
        DebtView d=matches.getFirst();
        if(full) amount=d.amount();
        if(uncertain) {
            if(amount<=0 || amount>d.amount()) return DebtConversationPatterns.GUIDE;
            state.ask("DEBT_PAY",d.id(),d.revision(),amount,"",now);
            return DebtConversationMessages.BAN_DA_TRA_HAY_MUON.formatted(d.name(), money(amount));
        }
        if(paying && (amount==0 || amount>d.amount()))
            return DebtConversationMessages.CHUA_GHI_SO_TIEN_VUOT.formatted(balance(d,d.amount()), money(amount-d.amount()));
        if(set && d.amount()==amount) { state.debt(d.id()); return balance(d.name(),amount); }
        if(borrow && amount>MoneyLimits.MAX_AMOUNT-d.amount()) return DebtConversationPatterns.GUIDE;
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
            return n>0 && n<=MoneyLimits.MAX_AMOUNT?n:-1;
        } catch(IllegalArgumentException | ArithmeticException e) { return -1; }
    }

    private DebtView find(long uid,long id) {
        return ledger.all(uid).stream().filter(d->d.id()==id).findFirst().orElse(null);
    }

    private String preview(FinanceContext state,DebtView d,String kind,long amount,long now) {
        if(kind.equals("PAY") && amount>d.amount()) return DebtConversationPatterns.GUIDE;
        state.debt(d.id());
        state.ask("DEBT_"+kind,d.id(),d.revision(),amount,"",now);
        String operation=switch(kind) {
            case "PAY" -> amount==d.amount()?DebtConversationMessages.TRA_HET_NO.formatted(d.name(), money(amount)):DebtConversationMessages.TRA.formatted(d.name(), money(amount));
            case "BORROW" -> DebtConversationMessages.VAY_THEM_2.formatted(d.name(), money(amount));
            case "UNDO" -> DebtConversationMessages.HOAN_TAC_LAN_TRA.formatted(d.name());
            case "CORRECT" -> DebtConversationMessages.SUA_LAN_TRA_THANH.formatted(d.name(), money(amount));
            default -> DebtConversationMessages.DOI_SO_DU_NO_THANH.formatted(d.name(), money(amount));
        };
        if(d.receivable()) operation=switch(kind) {
            case "PAY"->DebtConversationMessages.NHAN_LAI_TU.formatted(money(amount), d.name());
            case "BORROW"->DebtConversationMessages.CHO_VAY_THEM_2.formatted(d.name(), money(amount));
            case "UNDO"->DebtConversationMessages.HOAN_TAC_LAN_THU_HOI.formatted(d.name());
            case "CORRECT"->DebtConversationMessages.SUA_KHOAN_THU_HOI_TU.formatted(d.name(), money(amount));
            default->DebtConversationMessages.DAT_KHOAN_PHAI_THU_TU.formatted(d.name(), money(amount));
        };
        long after=switch(kind) {
            case "PAY"->d.amount()-amount;
            case "SET"->amount;
            case "BORROW"->d.amount()+amount;
            default->-1;
        };
        return DebtConversationMessages.XAC_NHAN_HIEN_CON_CHUA.formatted(operation, money(d.amount()), (after>=0?" → "+money(after):""));
    }

    private String apply(long uid,FinanceContext s,DebtView d,String kind,long value,LocalDate today) {
        var event=ledger.change(uid,d.id(),d.revision(),kind,value,today,null,kind.equals("PAY")?s.wallet:null);
        s.debt(d.id());
        if(d.receivable()) return DebtConversationMessages.DA_CAP_NHAT_KHOAN_PHAI.formatted(balance(d,event.afterVnd()), d.name());
        return (kind.equals("PAY")?DebtConversationMessages.DA_TRA.formatted(d.name(), money(value)):DebtConversationMessages.DA_CAP_NHAT_SO_NO_2)
                +balance(d.name(),event.afterVnd())+(kind.equals("PAY")?DebtConversationMessages.NHAN_HOAN_TAC_HOAC_LICH.formatted(d.name()):"");
    }

    private String balance(String name,long value) {
        return value==0?DebtConversationMessages.DA_TRA_HET_NO.formatted(name):DebtConversationMessages.BAN_CON_NO.formatted(name, money(value));
    }

    private String report(List<DebtView> rows,boolean receivable) {
        if(rows.isEmpty()) return receivable?DebtConversationMessages.BAN_CHUA_GHI_KHOAN_PHAI:DebtConversationMessages.BAN_CHUA_GHI_KHOAN_NO;
        long total=0;
        StringBuilder out=new StringBuilder(receivable?DebtConversationMessages.NGUOI_DANG_NO_BAN:DebtConversationMessages.SO_NO);
        for(var d:rows) {
            if(out.length()<3200) out.append("\n• ").append(d.name()).append(" · ").append(money(d.amount()));
            total=Math.addExact(total,d.amount());
        }
        return out+(receivable?DebtConversationMessages.TONG_PHAI_THU:DebtConversationMessages.TONG_NO)+money(total);
    }
}
