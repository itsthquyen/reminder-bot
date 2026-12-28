package vn.botnhacviec.debt.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.common.constants.MoneyLimits;
import vn.botnhacviec.debt.constants.DebtCodes;
import vn.botnhacviec.debt.constants.DebtConversationMessages;
import vn.botnhacviec.debt.constants.DebtConversationPatterns;
import vn.botnhacviec.debt.constants.DebtLimits;
import vn.botnhacviec.debt.constants.DebtWords;
import vn.botnhacviec.debt.dto.DebtPaymentTotal;
import vn.botnhacviec.debt.service.DebtConversationService;
import vn.botnhacviec.debt.service.DebtLedgerService;
import vn.botnhacviec.debt.service.DebtReplyService;
import vn.botnhacviec.debt.service.DebtTurnService;
import vn.botnhacviec.debt.utils.DebtLanguage;
import vn.botnhacviec.expense.dto.FinanceContext;
import vn.botnhacviec.expense.dto.PendingFinanceAction;
import vn.botnhacviec.expense.utils.MoneyIntent;
import vn.botnhacviec.language.utils.ChatLanguage;

import java.time.DateTimeException;
import java.time.LocalDate;

import static vn.botnhacviec.debt.utils.DebtText.folded;
import static vn.botnhacviec.expense.constants.SpendingTextPatterns.*;
import static vn.botnhacviec.expense.utils.SpendingText.*;

@Service
public class DebtConversationServiceImpl implements DebtConversationService {
    private final DebtTurnService turns;
    private final DebtReplyService replies;
    private final DebtLedgerService ledger;

    public DebtConversationServiceImpl(DebtLedgerService ledger, DebtReplyService replies, DebtTurnService turns) {
        this.turns = turns;
        this.replies = replies;
        this.ledger=ledger;
    }

    @Override
    public String paymentReport(long uid,String f,LocalDate today) {
        if(!DebtConversationPatterns.TRA_NO_GOC_THU.matcher(f).matches()
                || MoneyIntent.money(f)) return null;
        String key=DebtConversationPatterns.THANG_NAY_TRUOC_TUAN.matcher(f).replaceAll(" ")
                .replaceAll("\\s+"," ").strip();
        var m=DebtConversationPatterns.PAYMENT_QUERY.matcher(key);
        if(!m.matches() || key.equals(f) && !DebtConversationPatterns.TONG_XEM_BAO_NHIEU.matcher(key).matches()) return null;
        boolean incoming=!m.group(1).startsWith(DebtWords.TRA_);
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
            if(out.length()>DebtLimits.MAX_REPLY) {out.append(DebtConversationMessages.TONG_DA_TINH_DU);break;}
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
        if(alias!=null) return turns.handleTurn(uid,alias+"?",today,state,pending,now);
        if (pending!=null && pending.action().startsWith("DEBT_") && !pending.text().isBlank()
                && DebtConversationPatterns.DONG_XAC_NHAN_CO.matcher(f).matches())
            return turns.handleTurn(uid,raw,LocalDate.parse(pending.text()),state,pending,now);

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
                return turns.handleTurn(uid,balance.canonical()+"?",today,state,pending,now);
        }
        if(turn==null && !raw.contains("?") && !raw.contains("\n") && date.equals(today)) {
            var shortPayment=DebtLanguage.unnamedRecipient(text);
            if(shortPayment!=null) {
                var due=ledger.side(uid,true).stream().filter(d->d.name().equalsIgnoreCase(shortPayment.name()) && d.amount()>0).toList();
                if(due.size()==1) {
                    long n=replies.amount(shortPayment.amount());
                    if(n<=0 || n>due.getFirst().amount()) return DebtConversationPatterns.GUIDE;
                    return replies.preview(state,due.getFirst(),DebtCodes.PAY,n,now);
                }
            }
            if(!MoneyIntent.money(f)) {
                var who=DebtLanguage.collectorName(text);
                if(who!=null) {
                    var due=ledger.side(uid,true).stream().filter(d->d.name().equalsIgnoreCase(who) && d.amount()>0).toList();
                    if(due.size()!=1) return DebtConversationMessages.CHUA_XAC_DINH_DUOC_KHOAN;
                    var d=due.getFirst();
                    state.debt(d.id());
                    state.ask(DebtCodes.PAY_AMOUNT,d.id(),d.revision(),0,"",now);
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
            String result=turns.handleTurn(uid,turn.canonical()+(query?"?":""),date,state,pending,now);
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
                var current=replies.find(uid,state.debt);
                boolean due=DebtConversationPatterns.CHO_NHAN_LAI_THU.matcher(follow.group(1)).matches();
                boolean increase=DebtConversationPatterns.VAY_MUON_THEM.matcher(follow.group(1)).matches();
                long n=replies.amount(follow.group(2));
                if(current==null || due!=current.receivable() || n<=0 || increase && n>MoneyLimits.MAX_AMOUNT-current.amount()) return DebtConversationPatterns.GUIDE;
                if(!due && !increase && DebtConversationPatterns.DA_VUA_MOI_TRA_2.matcher(f).matches())
                    return turns.handleTurn(uid,DebtConversationMessages.DA_TRA_THEM.formatted(follow.group(2)),today,state,pending,now);
                return replies.preview(state,current,increase?DebtCodes.BORROW:DebtCodes.PAY,n,now);
            }
        }
        if(loan && MoneyIntent.money(f) && !DebtConversationPatterns.VAY_THEM_TRA_DA.matcher(f).matches()
                && !DebtConversationPatterns.NHAM.matcher(f).matches()) return DebtConversationPatterns.GUIDE;
        return turns.handleTurn(uid,raw,today,state,pending,now);
    }
}
