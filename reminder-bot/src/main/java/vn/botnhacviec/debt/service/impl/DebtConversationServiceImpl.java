package vn.botnhacviec.debt.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.common.dto.Decision;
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
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.ledger.dto.FinanceContext;
import vn.botnhacviec.ledger.dto.PendingFinanceAction;
import vn.botnhacviec.ledger.utils.MoneyIntent;

import java.time.DateTimeException;
import java.time.LocalDate;

import static vn.botnhacviec.debt.utils.DebtText.folded;
import static vn.botnhacviec.language.constants.SpendingTextPatterns.*;
import static vn.botnhacviec.language.utils.SpendingText.*;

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
        return Decision.firstOf(new DebtSentence(uid, raw, today, state, pending, now), null,
                this::reportOrConfirm, this::unclear, this::readDate, this::readDebt, this::applyDebt, this::followDebt);
    }

    /** Câu đang đọc và những gì các bước trước đã biết. */
    private static final class DebtSentence {
        private final long uid;
        private final String raw;
        private final LocalDate today;
        private final FinanceContext state;
        private final PendingFinanceAction pending;
        private final long now;
        private String text;
        private String f;
        private boolean loan;
        private boolean repayment;
        private LocalDate date;
        private DebtLanguage.Turn turn;

        private DebtSentence(long uid, String raw, LocalDate today, FinanceContext state, PendingFinanceAction pending, long now) {
            this.uid = uid;
            this.raw = raw;
            this.today = today;
            this.state = state;
            this.pending = pending;
            this.now = now;
        }
    }

    /** Báo cáo trả nợ, xác nhận việc đang chờ. */
    private Decision<String> reportOrConfirm(DebtSentence said) {
        said.text=DebtConversationPatterns.ENDING_PUNCTUATION.matcher(said.raw.strip().replaceAll("\\s+"," ")).replaceFirst("").strip();
        said.f=folded(said.text);
        String payments=paymentReport(said.uid,said.f,said.today);
        if(payments!=null) {said.state.debt(0);return Decision.of(payments);}
        String alias=DebtLanguage.queryAlias(said.f);
        if(alias!=null) return Decision.of(turns.handleTurn(said.uid,alias+"?",said.today,said.state,said.pending,said.now));
        if (said.pending!=null && said.pending.action().startsWith("DEBT_") && !said.pending.text().isBlank()
                && DebtConversationPatterns.DONG_XAC_NHAN_CO.matcher(said.f).matches())
            return Decision.of(turns.handleTurn(said.uid,said.raw,LocalDate.parse(said.pending.text()),said.state,said.pending,said.now));
        return Decision.next();
    }

    /** Câu chưa chắc chắn, hoặc nhiều dòng: hỏi lại. */
    private Decision<String> unclear(DebtSentence said) {
        said.loan=DebtLanguage.isLoan(said.text);
        if(DebtConversationPatterns.TRA_LAI.matcher(said.text).matches() && MoneyIntent.money(said.f))
            return Decision.of(DebtConversationMessages.CHUA_GHI_TACH_TIEN_GOC);
        said.repayment=DebtConversationPatterns.TRA_LAI_BOT_THEM.matcher(said.f).matches();
        if ((said.loan || said.repayment) && (DebtLanguage.uncertain(said.f) || said.raw.contains("\n") ||
                DebtConversationPatterns.LAI_SUAT_TIEN_CA.matcher(said.f).matches()))
            return Decision.of(DebtConversationMessages.CHUA_GHI_CHI_GUI_TIEN);
        return Decision.next();
    }

    /** Ngày vay, ngày trả. */
    private Decision<String> readDate(DebtSentence said) {
        said.date=said.today;
        var dateMatch=DATE.matcher(said.f);
        if ((said.loan || said.repayment || DebtConversationPatterns.DA_VUA_MOI_TRA.matcher(said.f).matches()) && dateMatch.find()
                && (dateMatch.start()==0 || dateMatch.end()==said.f.length())) {
            try { said.date=day(said.f,said.today); } catch (DateTimeException e) {return Decision.of(DebtConversationPatterns.GUIDE);}
            if(said.date.isAfter(said.today)) return Decision.of(DebtConversationPatterns.GUIDE);
            said.text=(said.text.substring(0,dateMatch.start())+" "+said.text.substring(dateMatch.end())).strip();
        }
        return Decision.next();
    }

    /** Hỏi nợ, hoặc trả mà chưa nói tên, số tiền. */
    private Decision<String> readDebt(DebtSentence said) {
        said.turn=DebtLanguage.parse(said.text);
        // “vậy” (so) folds to “vay” (borrow): mask it before looking for debt words.
        String debtWords=ChatLanguage.fold(DebtConversationPatterns.VAY.matcher(said.text).replaceAll("xx"));
        if(said.turn==null && said.raw.contains("?") && !MoneyIntent.money(said.f) && DebtConversationPatterns.NO_THIEU_VAY_MUON.matcher(debtWords).matches()) {
            var balance=DebtLanguage.parse(said.text+" bao nhieu");
            if(balance!=null && (balance.kind()==DebtLanguage.Kind.ASK_OWE || balance.kind()==DebtLanguage.Kind.ASK_DUE))
                return Decision.of(turns.handleTurn(said.uid,balance.canonical()+"?",said.today,said.state,said.pending,said.now));
        }
        if(said.turn==null && !said.raw.contains("?") && !said.raw.contains("\n") && said.date.equals(said.today)) {
            var shortPayment=DebtLanguage.unnamedRecipient(said.text);
            if(shortPayment!=null) {
                var due=ledger.side(said.uid,true).stream().filter(d->d.name().equalsIgnoreCase(shortPayment.name()) && d.amount()>0).toList();
                if(due.size()==1) {
                    long n=replies.amount(shortPayment.amount());
                    if(n<=0 || n>due.getFirst().amount()) return Decision.of(DebtConversationPatterns.GUIDE);
                    return Decision.of(replies.preview(said.state,due.getFirst(),DebtCodes.PAY,n,said.now));
                }
            }
            if(!MoneyIntent.money(said.f)) {
                var who=DebtLanguage.collectorName(said.text);
                if(who!=null) {
                    var due=ledger.side(said.uid,true).stream().filter(d->d.name().equalsIgnoreCase(who) && d.amount()>0).toList();
                    if(due.size()!=1) return Decision.of(DebtConversationMessages.CHUA_XAC_DINH_DUOC_KHOAN);
                    var d=due.getFirst();
                    said.state.debt(d.id());
                    said.state.ask(DebtCodes.PAY_AMOUNT,d.id(),d.revision(),0,"",said.now);
                    return Decision.of(DebtConversationMessages.VUA_TRA_BAN_BAO_NHIEU.formatted(d.name(), money(d.amount())));
                }
            }
        }
        return Decision.next();
    }

    /** Câu nợ đủ ý. */
    private Decision<String> applyDebt(DebtSentence said) {
        if(said.turn!=null) {
            boolean query=said.turn.kind()==DebtLanguage.Kind.ASK_DUE || said.turn.kind()==DebtLanguage.Kind.ASK_OWE;
            if(!query && (said.raw.contains("?") || said.raw.contains("\n"))) return Decision.of(DebtConversationPatterns.GUIDE);
            if(!query && !said.turn.amount().isEmpty() && !MoneyIntent.money(said.turn.amount()))
                return Decision.of(DebtConversationMessages.CHUA_GHI_GUI_SO_TIEN);
            if(!query && said.date.isBefore(said.today) && (said.turn.kind()==DebtLanguage.Kind.OWE || said.turn.kind()==DebtLanguage.Kind.DUE))
                return Decision.of(DebtConversationMessages.CHUA_GHI_GUI_SO_DU);
            String result=turns.handleTurn(said.uid,said.turn.canonical()+(query?"?":""),said.date,said.state,said.pending,said.now);
            if(result!=null && !query && said.date.isBefore(said.today)) {
                var p=said.state.pending;
                if(p!=null && p.action().startsWith("DEBT_"))
                    said.state.pending=new PendingFinanceAction(p.action(),p.target(),p.revision(),p.amount(),said.date.toString(),p.expires());
                return Decision.of(DebtConversationMessages.NGAY_GIAO_DICH.formatted(result, DAY.format(said.date)));
            }
            return Decision.of(result);
        }
        return Decision.next();
    }

    /** Nói tiếp về khoản nợ đang xem. */
    private Decision<String> followDebt(DebtSentence said) {
        if(said.state.debt!=0 && !said.raw.contains("?") && !said.raw.contains("\n")) {
            var follow=DebtConversationPatterns.TOI_MINH_TUI_DA.matcher(said.f);
            if(follow.matches() && MoneyIntent.money(follow.group(2))) {
                var current=replies.find(said.uid,said.state.debt);
                boolean due=DebtConversationPatterns.CHO_NHAN_LAI_THU.matcher(follow.group(1)).matches();
                boolean increase=DebtConversationPatterns.VAY_MUON_THEM.matcher(follow.group(1)).matches();
                long n=replies.amount(follow.group(2));
                if(current==null || due!=current.receivable() || n<=0 || increase
                        && n>MoneyLimits.MAX_AMOUNT-current.amount()) return Decision.of(DebtConversationPatterns.GUIDE);
                if(!due && !increase && DebtConversationPatterns.DA_VUA_MOI_TRA_2.matcher(said.f).matches())
                    return Decision.of(turns.handleTurn(said.uid,DebtConversationMessages.DA_TRA_THEM.formatted(follow.group(2)),said.today,
                            said.state,said.pending,said.now));
                return Decision.of(replies.preview(said.state,current,increase?DebtCodes.BORROW:DebtCodes.PAY,n,said.now));
            }
        }
        if(said.loan && MoneyIntent.money(said.f) && !DebtConversationPatterns.VAY_THEM_TRA_DA.matcher(said.f).matches()
                && !DebtConversationPatterns.NHAM.matcher(said.f).matches()) return Decision.of(DebtConversationPatterns.GUIDE);
        return Decision.of(turns.handleTurn(said.uid,said.raw,said.today,said.state,said.pending,said.now));
    }
}
