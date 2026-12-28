package vn.botnhacviec.expense.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.expense.constants.ExpenseCodes;
import vn.botnhacviec.expense.constants.MoneyPlanMessages;
import vn.botnhacviec.expense.dto.DebtEventUndo;
import vn.botnhacviec.expense.dto.MoneyPlan;
import vn.botnhacviec.expense.dto.MoneyPlanDecision;
import vn.botnhacviec.expense.repository.MoneyPlanRepository;
import vn.botnhacviec.expense.service.MoneyPlanUndoService;
import vn.botnhacviec.wallet.service.WalletService;
import java.time.LocalDate;
import java.util.List;
import static vn.botnhacviec.language.utils.SpendingText.*;

@Service
public class MoneyPlanUndoServiceImpl implements MoneyPlanUndoService {

    private final TimeProvider clock;
    private final MoneyPlanRepository repository;
    private final WalletService wallets;

    public MoneyPlanUndoServiceImpl(TimeProvider clock, MoneyPlanRepository repository, WalletService wallets) {
        this.clock = clock;
        this.repository = repository;
        this.wallets = wallets;
    }

    private List<DebtEventUndo> reversible(long uid,long id,long expected) {
        var rows=repository.findDebtEventByDebtIdAndId(uid, id);
        if(rows.isEmpty() || rows.stream().mapToLong(r->r.after()-r.before()).sum()!=expected)
            throw new IllegalArgumentException(MoneyPlanMessages.DA_CO_THAY_DOI_CONG);
        return rows;
    }

    @Override
    public MoneyPlanDecision reversal(long uid,String ref,LocalDate day) {
        var bills=repository.findLatestSharedBill(uid, ref==null?null:Long.parseLong(ref)).stream().map(bill->{
            long id=bill.id(),total=bill.total(),own=bill.ownShare();
            Long wid=bill.wallet();
            var out=new StringBuilder(MoneyPlanMessages.HOAN_TAC_HOA_DON_BO.formatted(id, bill.label(), money(own), money(total), wallets.nameOf(uid,wid)));
            for(var u:reversible(uid,id,total-own)) out.append("\n").append(u.name()).append(MoneyPlanMessages.PHAI_THU)
                    .append(money(u.after())).append(" → ").append(money(u.before()));
            return new MoneyPlan(ExpenseCodes.REVERSE,"",day,wid,id,null,total,own,List.of(),List.of(),out.toString());
        }).toList();
        if(bills.isEmpty()) return MoneyPlanDecision.say(MoneyPlanMessages.KHONG_TIM_THAY_HOA_DON);
        return new MoneyPlanDecision(bills.getFirst(),null);
    }

    @Override
    public String reverse(long uid,MoneyPlan plan) {
        long id=plan.destination();
        var rows=reversible(uid,id,plan.total()-plan.fee());
        long now=clock.now().getEpochSecond();
        if(repository.updateSharedBillReversedAtByIdAndUserIdAndReversedAt(now, id, uid)!=1)
            return MoneyPlanMessages.HOA_DON_DA_DUOC_HOAN;
        int removed=repository.deleteSpendingEntryByUserIdAndBillIdAndAmount(uid, id, plan.fee());
        if(removed!=(plan.fee()==0?0:1)) throw new IllegalStateException(MoneyPlanMessages.INCONSISTENT_SHARED_BILL);
        for(var u:rows) {
            if(repository.updatePersonalDebtAmountClosedByUserIdAndIdAndRevision(u.before()==0?u.after():u.before(), u.before()==0, uid,
                    u.debt(), u.version())!=1)
                throw new IllegalStateException(MoneyPlanMessages.DEBT_CHANGED_DURING_REVERSAL);
            repository.insertDebtEvent(uid, u.debt(), id, u.after(), u.before(), plan.day(), now, u.event());
        }
        return MoneyPlanMessages.DA_HOAN_TAC_HOA_DON.formatted(id);
    }
}
