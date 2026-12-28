package vn.botnhacviec.expense.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.expense.service.MoneyPlanCommitService;
import vn.botnhacviec.expense.service.MoneyPlanUndoService;
import vn.botnhacviec.common.dto.Decision;
import vn.botnhacviec.budget.service.BudgetService;
import vn.botnhacviec.common.service.CryptoService;
import vn.botnhacviec.debt.service.DebtLedgerService;
import vn.botnhacviec.expense.constants.ExpenseCodes;
import vn.botnhacviec.expense.constants.MoneyPlanMessages;
import vn.botnhacviec.expense.dto.InterpretedLine;
import vn.botnhacviec.expense.dto.MoneyPlan;
import vn.botnhacviec.expense.dto.MoneyPlanShare;
import vn.botnhacviec.expense.repository.MoneyPlanRepository;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.wallet.service.WalletService;
import java.time.LocalDate;
import java.util.Objects;
import static vn.botnhacviec.language.utils.SpendingText.*;

@Service
public class MoneyPlanCommitServiceImpl implements MoneyPlanCommitService {

    private final MoneyPlanRepository repository;
    private final WalletService wallets;
    private final DebtLedgerService debts;
    private final CryptoService crypto;
    private final BudgetService budgets;
    private final MoneyPlanUndoService undos;

    public MoneyPlanCommitServiceImpl(MoneyPlanRepository repository, WalletService wallets, DebtLedgerService debts,
            CryptoService crypto, BudgetService budgets, MoneyPlanUndoService undos) {
        this.repository = repository;
        this.wallets = wallets;
        this.debts = debts;
        this.crypto = crypto;
        this.budgets = budgets;
        this.undos = undos;
    }

    @Override
    public String commit(long uid,MoneyPlan p,LocalDate today) {
        return Decision.firstOf(new PlanCommit(uid, p, today), null,
                this::stillValid, this::apply);
    }

    /** Câu đang đọc và những gì các bước trước đã biết. */
    private static final class PlanCommit {
        private final long uid;
        private final MoneyPlan p;
        private final LocalDate today;

        private PlanCommit(long uid, MoneyPlan p, LocalDate today) {
            this.uid = uid;
            this.p = p;
            this.today = today;
        }
    }

    /** Bản nháp còn đúng ngày, đúng ví và đúng chuyến không. */
    private Decision<String> stillValid(PlanCommit turn) {
        if(!turn.p.day().equals(turn.today)) return Decision.of(MoneyPlanMessages.DA_SANG_NGAY_KHAC_HAY);
        if(turn.p.wallet()!=null) wallets.require(turn.uid,turn.p.wallet());
        if((turn.p.kind().equals("SHARE") || turn.p.kind().equals(ExpenseCodes.BATCH)) && !Objects.equals(repository.activeTrip(turn.uid),turn.p.trip()))
            return Decision.of(MoneyPlanMessages.CHUYEN_DANG_MO_DA_THAY);
        return Decision.next();
    }

    /** Ghi xuống sổ. */
    private Decision<String> apply(PlanCommit turn) {
        switch(turn.p.kind()) {
            case ExpenseCodes.REVERSE -> {return Decision.of(undos.reverse(turn.uid,turn.p));}
            case ExpenseCodes.CREATE -> wallets.create(turn.uid,turn.p.label(),turn.p.total());
            case ExpenseCodes.DEFAULT -> wallets.choose(turn.uid,turn.p.wallet());
            case ExpenseCodes.RENAME -> wallets.rename(turn.uid,turn.p.wallet(),turn.p.label());
            case ExpenseCodes.ARCHIVE -> wallets.archive(turn.uid,turn.p.wallet());
            case ExpenseCodes.MOVE -> {
                var src=wallets.require(turn.uid,turn.p.wallet());
                var dst=wallets.require(turn.uid,turn.p.destination());
                if(src.balance()<turn.p.total()+turn.p.fee()) return Decision.of(MoneyPlanMessages.SO_DU_KHONG_CHUA_GHI);
                long id=wallets.transfer(turn.uid,turn.p.wallet(),turn.p.destination(),turn.p.total(),turn.p.fee(),turn.today);
                return Decision.of(MoneyPlanMessages.DA_GHI_CHUYEN_VI_PHI.formatted(id, src.name(), dst.name(), money(turn.p.total()),
                        money(turn.p.fee()), money(src.balance()-turn.p.total()-turn.p.fee())));
            }
            case "SHARE" -> {
                var current=debts.side(turn.uid,true);
                for(var share:turn.p.shares()) {
                    var matches=current.stream().filter(d->ChatLanguage.fold(d.name()).equals(ChatLanguage.fold(share.name()))).toList();
                    if(share.debtId()==0?!matches.isEmpty():matches.size()!=1 || matches.getFirst().id()!=share.debtId()
                            || matches.getFirst().revision()!=share.revision()) return Decision.of(MoneyPlanMessages.KHOAN_PHAI_THU_DA_THAY);
                }
                long own=turn.p.total()-turn.p.shares().stream().mapToLong(MoneyPlanShare::amount).sum();
                repository.insertSharedBill(turn.uid, turn.p.wallet(), turn.p.trip(), crypto.encryptText(turn.p.label()), turn.today, turn.p.total(), own);
                long bill=repository.findSharedBillByUserId(turn.uid);
                if(own>0) addEntry(turn.uid,turn.p,new InterpretedLine(turn.p.label(),own,false),bill);
                for(var share:turn.p.shares()) {
                    long id=share.debtId();
                    if(id==0) id=debts.open(turn.uid,share.name(),share.amount(),turn.today,true);
                    else debts.change(turn.uid,id,share.revision(),ExpenseCodes.BORROW,share.amount(),turn.today,null);
                    repository.updateDebtEventBillIdKindByUserIdAndDebtId(bill, turn.uid, id);
                }
                return Decision.of(MoneyPlanMessages.DA_GHI_HOA_DON_CHUNG.formatted(bill, turn.p.preview()));
            }
            case ExpenseCodes.BATCH -> {
                for(var line:turn.p.lines()) addEntry(turn.uid,turn.p,line,null);
                return Decision.of(MoneyPlanMessages.DA_GHI_KHOAN.formatted(turn.p.lines().size(), turn.p.preview()));
            }
            default -> throw new IllegalStateException(MoneyPlanMessages.INVALID_PLAN);
        }
        return Decision.of(MoneyPlanMessages.DA_CAP_NHAT_VI.formatted(wallets.show(turn.uid)));
    }

    private void addEntry(long uid,MoneyPlan p,InterpretedLine line,Long bill) {
        repository.insertSpendingEntry(uid, p.trip(), p.wallet(), bill, p.day(), crypto.encryptText(line.label()), line.income(),
                line.amount(), line.income()?null:budgets.category(uid,line.label()));
    }
}
