package vn.botnhacviec.personalitem.service.impl;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.botnhacviec.common.constants.MoneyLimits;
import vn.botnhacviec.common.exception.ApiException;
import vn.botnhacviec.common.service.CryptoService;
import vn.botnhacviec.guard.service.AccountGuardService;
import vn.botnhacviec.ledger.service.FinancePolicyService;
import vn.botnhacviec.personalitem.constants.PersonalItemKind;
import vn.botnhacviec.personalitem.constants.PersonalItemMessages;
import vn.botnhacviec.personalitem.constants.PersonalItemPatterns;
import vn.botnhacviec.personalitem.dto.PersonalItemView;
import vn.botnhacviec.personalitem.repository.PersonalItemRepository;
import vn.botnhacviec.personalitem.service.BillPaymentService;
import vn.botnhacviec.personalitem.service.BillRecordService;
import vn.botnhacviec.personalitem.service.PersonalItemService;

import java.time.LocalDate;

@Service
@Transactional
public class BillPaymentServiceImpl implements BillPaymentService {

    private final PersonalItemService items;
    private final BillRecordService bills;
    private final PersonalItemRepository repository;
    private final AccountGuardService guard;
    private final FinancePolicyService policy;
    private final CryptoService crypto;

    public BillPaymentServiceImpl(PersonalItemService items, BillRecordService bills, PersonalItemRepository repository, AccountGuardService guard,
            FinancePolicyService policy, CryptoService crypto) {
        this.items = items;
        this.bills = bills;
        this.repository = repository;
        this.guard = guard;
        this.policy = policy;
        this.crypto = crypto;
    }

    private PersonalItemView bill(long uid, long id) {
        guard.lockRow(uid);
        policy.check(uid);
        var item = items.get(uid, id);
        if (!item.kind().equals(PersonalItemKind.BILL)) throw ApiException.badRequest(PersonalItemMessages.HOA_DON_DA_THANH_TOAN);
        return item;
    }

    private PersonalItemView unpaid(long uid, long id) {
        var bill = bill(uid, id);
        if (bill.logged()) throw ApiException.badRequest(PersonalItemMessages.HOA_DON_DA_THANH_TOAN);
        return bill;
    }

    @Override
    public long settle(long uid, long id, LocalDate day, long amount) {
        long entry = bills.record(uid, unpaid(uid, id), day, amount);
        repository.updatePersonalItemRevisionByIdAndUserId(id, uid);
        return entry;
    }

    @Override
    public void settleWith(long uid, long id, LocalDate day, long amount, long entryId, boolean named) {
        if (!bills.attach(uid, unpaid(uid, id), day, amount, entryId, named)) throw ApiException.badRequest(PersonalItemPatterns.STALE);
        repository.updatePersonalItemRevisionByIdAndUserId(id, uid);
    }

    @Override
    public void reprice(long uid, long id, long amount) {
        var bill = bill(uid, id);
        if (amount <= 0 || amount > MoneyLimits.MAX_AMOUNT) throw ApiException.badRequest(PersonalItemMessages.NHAP_SO_TIEN_DUONG_TOI);
        repository.updatePersonalItemTitleEncDetailEncByUserIdAndId(crypto.encryptText(bill.title()), crypto.encryptText(bill.detail()), null, null,
                bill.priority(), amount, bill.cycleDay(), bill.reminder(), uid, id);
    }
}
