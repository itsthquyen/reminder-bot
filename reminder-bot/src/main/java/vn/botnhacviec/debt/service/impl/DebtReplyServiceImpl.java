package vn.botnhacviec.debt.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.common.constants.MoneyLimits;
import vn.botnhacviec.debt.constants.DebtCodes;
import vn.botnhacviec.debt.constants.DebtConversationMessages;
import vn.botnhacviec.debt.constants.DebtConversationPatterns;
import vn.botnhacviec.debt.constants.DebtLimits;
import vn.botnhacviec.debt.dto.DebtView;
import vn.botnhacviec.debt.service.DebtLedgerService;
import vn.botnhacviec.debt.service.DebtReplyService;
import vn.botnhacviec.ledger.dto.FinanceContext;

import java.time.LocalDate;
import java.util.List;

import static vn.botnhacviec.language.constants.SpendingTextPatterns.*;
import static vn.botnhacviec.language.utils.SpendingText.*;

@Service
public class DebtReplyServiceImpl implements DebtReplyService {

    private final DebtLedgerService ledger;

    public DebtReplyServiceImpl(DebtLedgerService ledger) {
        this.ledger = ledger;
    }

    @Override
    public String balance(DebtView d,long amount) {
        if(!d.receivable()) return owed(d.name(),amount);
        return amount==0?DebtConversationMessages.DA_TRA_HET_NO_BAN.formatted(d.name()):DebtConversationMessages.CON_NO_BAN.formatted(d.name(), money(amount));
    }

    @Override
    public long amount(String f) {
        var m=MONEY.matcher(f);
        if(!m.matches()) return -1;
        try {
            long n=parseAmount(m.group(1),m.group(2));
            return n>0 && n<=MoneyLimits.MAX_AMOUNT?n:-1;
        } catch(IllegalArgumentException | ArithmeticException e) { return -1; }
    }

    @Override
    public DebtView find(long uid,long id) {
        return ledger.all(uid).stream().filter(d->d.id()==id).findFirst().orElse(null);
    }

    @Override
    public String preview(FinanceContext state,DebtView d,String kind,long amount,long now) {
        if(kind.equals(DebtCodes.PAY) && amount>d.amount()) return DebtConversationPatterns.GUIDE;
        state.debt(d.id());
        state.ask("DEBT_"+kind,d.id(),d.revision(),amount,"",now);
        String operation=switch(kind) {
            case DebtCodes.PAY -> amount==d.amount()?DebtConversationMessages.TRA_HET_NO.formatted(d.name(),
                    money(amount)):DebtConversationMessages.TRA.formatted(d.name(), money(amount));
            case DebtCodes.BORROW -> DebtConversationMessages.VAY_THEM_2.formatted(d.name(), money(amount));
            case DebtCodes.UNDO -> DebtConversationMessages.HOAN_TAC_LAN_TRA.formatted(d.name());
            case DebtCodes.CORRECT -> DebtConversationMessages.SUA_LAN_TRA_THANH.formatted(d.name(), money(amount));
            default -> DebtConversationMessages.DOI_SO_DU_NO_THANH.formatted(d.name(), money(amount));
        };
        if(d.receivable()) operation=switch(kind) {
            case DebtCodes.PAY->DebtConversationMessages.NHAN_LAI_TU.formatted(money(amount), d.name());
            case DebtCodes.BORROW->DebtConversationMessages.CHO_VAY_THEM_2.formatted(d.name(), money(amount));
            case DebtCodes.UNDO->DebtConversationMessages.HOAN_TAC_LAN_THU_HOI.formatted(d.name());
            case DebtCodes.CORRECT->DebtConversationMessages.SUA_KHOAN_THU_HOI_TU.formatted(d.name(), money(amount));
            default->DebtConversationMessages.DAT_KHOAN_PHAI_THU_TU.formatted(d.name(), money(amount));
        };
        long after=switch(kind) {
            case DebtCodes.PAY->d.amount()-amount;
            case DebtCodes.SET->amount;
            case DebtCodes.BORROW->d.amount()+amount;
            default->-1;
        };
        return DebtConversationMessages.XAC_NHAN_HIEN_CON_CHUA.formatted(operation, money(d.amount()), (after>=0?" → "+money(after):""));
    }

    @Override
    public String apply(long uid,FinanceContext s,DebtView d,String kind,long value,LocalDate today) {
        var event=ledger.change(uid,d.id(),d.revision(),kind,value,today,null,kind.equals(DebtCodes.PAY)?s.wallet:null);
        s.debt(d.id());
        if(d.receivable()) return DebtConversationMessages.DA_CAP_NHAT_KHOAN_PHAI.formatted(balance(d,event.afterVnd()), d.name());
        return (kind.equals(DebtCodes.PAY)?DebtConversationMessages.DA_TRA.formatted(d.name(), money(value)):DebtConversationMessages.DA_CAP_NHAT_SO_NO_2)
                +owed(d.name(),event.afterVnd())+(kind.equals(DebtCodes.PAY)?DebtConversationMessages.NHAN_HOAN_TAC_HOAC_LICH.formatted(d.name()):"");
    }

    @Override
    public String owed(String name,long value) {
        return value==0?DebtConversationMessages.DA_TRA_HET_NO.formatted(name):DebtConversationMessages.BAN_CON_NO.formatted(name, money(value));
    }

    @Override
    public String report(List<DebtView> rows,boolean receivable) {
        if(rows.isEmpty()) return receivable?DebtConversationMessages.BAN_CHUA_GHI_KHOAN_PHAI:DebtConversationMessages.BAN_CHUA_GHI_KHOAN_NO;
        long total=0;
        StringBuilder out=new StringBuilder(receivable?DebtConversationMessages.NGUOI_DANG_NO_BAN:DebtConversationMessages.SO_NO);
        for(var d:rows) {
            if(out.length()<DebtLimits.MAX_REPLY) out.append("\n• ").append(d.name()).append(" · ").append(money(d.amount()));
            total=Math.addExact(total,d.amount());
        }
        return out+(receivable?DebtConversationMessages.TONG_PHAI_THU:DebtConversationMessages.TONG_NO)+money(total);
    }
}
