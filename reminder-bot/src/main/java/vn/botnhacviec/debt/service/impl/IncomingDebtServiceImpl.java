package vn.botnhacviec.debt.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.common.constants.MoneyLimits;
import vn.botnhacviec.common.dto.Decision;
import vn.botnhacviec.debt.constants.DebtCodes;
import vn.botnhacviec.debt.constants.DebtConversationMessages;
import vn.botnhacviec.debt.constants.DebtConversationPatterns;
import vn.botnhacviec.debt.constants.DebtWords;
import vn.botnhacviec.debt.dto.DebtView;
import vn.botnhacviec.debt.service.DebtLedgerService;
import vn.botnhacviec.debt.service.DebtReplyService;
import vn.botnhacviec.debt.service.IncomingDebtService;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.ledger.dto.FinanceContext;
import java.util.regex.Matcher;
import java.time.LocalDate;
import static vn.botnhacviec.language.utils.SpendingText.*;

@Service
public class IncomingDebtServiceImpl implements IncomingDebtService {

    private final DebtReplyService replies;
    private final DebtLedgerService ledger;

    public IncomingDebtServiceImpl(DebtReplyService replies, DebtLedgerService ledger) {
        this.replies = replies;
        this.ledger = ledger;
    }

    @Override
    public String incoming(long uid,String text,String f,boolean question,LocalDate today,FinanceContext s,long now) {
        return Decision.firstOf(new IncomingDebtTurn(uid, text, f, question, today, s, now), null,
                this::readIncoming, this::askOwed, this::openOwed, this::saveOwed);
    }

    /** Câu đang đọc và những gì các bước trước đã biết. */
    private static final class IncomingDebtTurn {
        private final long uid;
        private final String text;
        private final String f;
        private final boolean question;
        private final LocalDate today;
        private final FinanceContext s;
        private final long now;
        private Matcher loan;
        private boolean pay;
        private boolean lend;
        private String name;
        private String price;
        private DebtView d;
        private boolean full;
        private long amount;

        private IncomingDebtTurn(long uid, String text, String f, boolean question, LocalDate today, FinanceContext s, long now) {
            this.uid = uid;
            this.text = text;
            this.f = f;
            this.question = question;
            this.today = today;
            this.s = s;
            this.now = now;
        }
    }

    /** "ai đang nợ mình", "Nam nợ mình 200k", "Nam trả mình rồi". */
    private Decision<String> readIncoming(IncomingDebtTurn in) {
        boolean list=DebtConversationPatterns.NHUNG_AI_DANG_CON.matcher(in.f).matches();
        if(list) {
            var rows=ledger.side(in.uid,true).stream().filter(d->d.amount()>0).toList();
            in.s.debt(rows.size()==1?rows.getFirst().id():0);
            return Decision.of(replies.report(rows,true));
        }
        var owes=DebtConversationPatterns.OWES.matcher(in.f);
        var returned=DebtConversationPatterns.RETURNED.matcher(in.f);
        in.loan=DebtConversationPatterns.LEND.matcher(in.f);
        in.pay=returned.matches();
        in.lend=in.loan.matches();
        if(!in.pay && !in.lend && !owes.matches()) return Decision.of(null);
        var m=in.pay?returned:in.lend?in.loan:owes;
        in.name=in.text.substring(m.start(1),m.end(1)).strip();
        if(!in.name.equals(DebtConversationPatterns.NAME_LIKE_ME)
                && DebtConversationPatterns.TOI_MINH_TUI_EM.matcher(ChatLanguage.fold(in.name))
                .matches()) return Decision.of(DebtConversationPatterns.GUIDE);
        in.price=m.group(m.groupCount());
        return Decision.next();
    }

    /** Hỏi còn nợ bao nhiêu, hoặc câu chưa đủ ý. */
    private Decision<String> askOwed(IncomingDebtTurn in) {
        var matches=ledger.side(in.uid,true).stream().filter(d->d.name().equalsIgnoreCase(in.name)).toList();
        if(matches.size()>1) return Decision.of(DebtConversationMessages.TRUNG_TEN_TRONG_SO_PHAI);
        in.d=matches.isEmpty()?null:matches.getFirst();
        if(!in.pay && !in.lend && (in.price==null || DebtConversationPatterns.BAO_NHIEU_TIEN_BN.matcher(in.price).matches())) {
            in.s.debt(in.d==null?0:in.d.id());
            return Decision.of(in.d==null?DebtConversationMessages.CHUA_CO_KHOAN_PHAI_THU.formatted(in.name):replies.balance(in.d,in.d.amount()));
        }
        if(in.question || in.price==null || in.f.contains(DebtWords.SAU_CHUA_)
                || in.text.contains("\n")) return Decision.of(DebtConversationMessages.CHUA_GHI_DUNG_AI_NO);
        return Decision.next();
    }

    /** Người chưa có trong sổ thì mở khoản phải thu. */
    private Decision<String> openOwed(IncomingDebtTurn in) {
        in.full=in.pay && DebtConversationPatterns.HET_NO_NOT.matcher(in.price).matches();
        in.amount=in.full && in.d!=null?in.d.amount():replies.amount(in.price);
        if(in.amount<=0) return Decision.of(DebtConversationMessages.CHUA_GHI_VI_DU_NAM);
        if(in.d==null) {
            if(in.pay) return Decision.of(DebtConversationMessages.CHUA_THAY_TRONG_SO_PHAI.formatted(in.name));
            if(ledger.side(in.uid,true).stream().anyMatch(other->ChatLanguage.fold(other.name()).equals(ChatLanguage.fold(in.name))))
                return Decision.of(DebtConversationMessages.TEN_GAN_GIONG_NGUOI_TRONG);
            in.s.debt(ledger.open(in.uid,in.name,in.amount,in.today,true));
            return Decision.of(DebtConversationMessages.DA_GHI_KHOAN_PHAI_THU.formatted(in.name, money(in.amount)));
        }
        return Decision.next();
    }

    /** Ghi ngay, hoặc hỏi lại khi dễ nhầm. */
    private Decision<String> saveOwed(IncomingDebtTurn in) {
        if(in.pay && in.amount>in.d.amount()) return Decision.of(DebtConversationMessages.VUOT_KHOAN_PHAI_THU_CHUA.formatted(money(in.amount-in.d.amount())));
        boolean extra=in.lend && in.loan.group(2)!=null;
        if(extra && in.d.amount()>MoneyLimits.MAX_AMOUNT-in.amount) return Decision.of(DebtConversationPatterns.GUIDE);
        if(!in.pay && !extra && in.d.amount()==in.amount) { in.s.debt(in.d.id());return Decision.of(replies.balance(in.d,in.d.amount())); }
        var last=ledger.history(in.uid,in.d.id()).getFirst();
        if(!in.pay || in.full || in.amount==in.d.amount() || last.paid()==in.amount && in.now-last.createdAt()<120)
            return Decision.of(replies.preview(in.s,in.d,in.pay?DebtCodes.PAY:extra?DebtCodes.BORROW:DebtCodes.SET,in.amount,in.now));
        return Decision.of(replies.apply(in.uid,in.s,in.d,DebtCodes.PAY,in.amount,in.today));
    }
}
