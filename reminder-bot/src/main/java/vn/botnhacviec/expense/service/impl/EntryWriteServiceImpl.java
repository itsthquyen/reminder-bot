package vn.botnhacviec.expense.service.impl;

import org.springframework.web.bind.annotation.*;
import org.springframework.stereotype.Service;
import vn.botnhacviec.expense.service.EntryWriteService;
import vn.botnhacviec.budget.service.BudgetService;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.common.constants.HttpCodes;
import vn.botnhacviec.common.constants.MoneyLimits;
import vn.botnhacviec.common.exception.ApiException;
import vn.botnhacviec.common.service.CryptoService;
import vn.botnhacviec.expense.constants.FinanceApiMessages;
import vn.botnhacviec.expense.dto.EntryInputDto;
import vn.botnhacviec.expense.repository.FinanceApiRepository;
import vn.botnhacviec.expense.service.ExpenseEntryEditService;
import vn.botnhacviec.guard.service.AccountGuardService;
import vn.botnhacviec.language.constants.SpendingTextWords;
import vn.botnhacviec.ledger.service.FinancePolicyService;
import vn.botnhacviec.user.service.UserService;
import vn.botnhacviec.wallet.service.WalletService;
import java.math.BigDecimal;
import java.sql.Date;
import java.time.LocalDate;

@Service
public class EntryWriteServiceImpl implements EntryWriteService {

    private final FinanceApiRepository repository;
    private final CryptoService crypto;
    private final AccountGuardService guard;
    private final TimeProvider time;
    private final UserService users;
    private final ExpenseEntryEditService actions;
    private final FinancePolicyService policy;
    private final BudgetService budgets;
    private final WalletService wallets;

    public EntryWriteServiceImpl(FinanceApiRepository repository, CryptoService crypto, AccountGuardService guard,
            TimeProvider time, UserService users, ExpenseEntryEditService actions, FinancePolicyService policy,
            BudgetService budgets, WalletService wallets) {
        this.repository = repository;
        this.crypto = crypto;
        this.guard = guard;
        this.time = time;
        this.users = users;
        this.actions = actions;
        this.policy = policy;
        this.budgets = budgets;
        this.wallets = wallets;
    }

    @Override
    public LocalDate today(long uid) {
        return time.nowIn(users.find(uid).orElseThrow(() -> ApiException.notFound(FinanceApiMessages.KHONG_CO_TAI_KHOAN)).zone()).toLocalDate();
    }

    @Override
    public void save(long uid, Long id, EntryInputDto body) {
        if (body.amount()==null || body.amount().stripTrailingZeros().scale()>0 || body.amount().signum()<=0
                || body.amount().compareTo(BigDecimal.valueOf(MoneyLimits.MAX_AMOUNT))>0)
            throw ApiException.badRequest(FinanceApiMessages.NHAP_SO_DONG_NGUYEN_DUONG);
        if (body.label()==null || body.label().isBlank() || body.label().length()>SpendingTextWords.MAX_LABEL || body.income()==null
                || body.day()==null || body.day().getYear()<1 || body.day().isAfter(today(uid)))
            throw ApiException.badRequest(FinanceApiMessages.KIEM_TRA_MO_TA_LOAI);
        policy.check(uid);
        guard.lockRow(uid);
        if(id!=null) checkMutable(uid,id,body.revision());
        if (body.tripId()!=null && repository.countSpendingTripByIdAndUserId(body.tripId(), uid)!=1)
            throw ApiException.notFound(FinanceApiMessages.KHONG_CO_CHUYEN_NAY);
        String label=crypto.encryptText(body.label().strip());
        var day=Date.valueOf(body.day());
        Long wallet=body.walletId();
        if(wallet==null) wallet=id==null?wallets.primary(uid):repository.findWalletIdOfSpendingEntryByUserIdAndId(uid, id);
        if(wallet!=null && wallet==0) wallet=null;
        if(wallet!=null) {
            try { wallets.require(uid,wallet); } catch(IllegalArgumentException ex) {throw ApiException.notFound(FinanceApiMessages.KHONG_CO_VI_NAY);}
        }
        if(id==null) repository.insertSpendingEntry(uid, body.tripId(), day, body.amount().longValueExact(), label, body.income(),
                body.income()?null:budgets.category(uid,body.label()), wallet);
        else if(repository.updateSpendingEntryRevisionTripIdByIdAndUserId(body.tripId(), day, body.amount().longValueExact(), label,
                body.income(), body.income(), wallet, id, uid)!=1)
            throw ApiException.notFound(FinanceApiMessages.KHONG_CO_GIAO_DICH_NAY);
    }

    @Override
    public void checkMutable(long uid,long id,Long revision) {
        if(actions.linked(uid,id)) throw new ApiException(HttpCodes.CONFLICT,FinanceApiMessages.KHONG_THE_SUA_TRUC_TIEP);
        var versions=repository.findRevisionOfSpendingEntryByUserIdAndId(uid, id);
        if(versions.isEmpty()) throw ApiException.notFound(FinanceApiMessages.KHONG_CO_GIAO_DICH_NAY);
        if(revision!=null && !revision.equals(versions.getFirst())) throw new ApiException(HttpCodes.CONFLICT,FinanceApiMessages.DU_LIEU_DA_DOI_HAY);
    }
}
