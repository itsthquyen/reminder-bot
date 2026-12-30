package vn.botnhacviec.personalitem.service.impl;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.botnhacviec.budget.service.BudgetService;
import vn.botnhacviec.common.service.CryptoService;
import vn.botnhacviec.ledger.repository.LedgerEntryRepository;
import vn.botnhacviec.personalitem.dto.PersonalItemView;
import vn.botnhacviec.personalitem.repository.PersonalItemRepository;
import vn.botnhacviec.personalitem.service.BillRecordService;
import vn.botnhacviec.wallet.service.WalletService;

import java.time.LocalDate;

@Service
@Transactional
public class BillRecordServiceImpl implements BillRecordService {

    private final PersonalItemRepository repository;
    private final LedgerEntryRepository ledger;
    private final BudgetService budgets;
    private final WalletService wallets;
    private final CryptoService crypto;

    public BillRecordServiceImpl(PersonalItemRepository repository, LedgerEntryRepository ledger, BudgetService budgets, WalletService wallets,
            CryptoService crypto) {
        this.repository = repository;
        this.ledger = ledger;
        this.budgets = budgets;
        this.wallets = wallets;
        this.crypto = crypto;
    }

    @Override
    public long record(long uid, PersonalItemView bill, LocalDate day, long amount) {
        LocalDate period = day.withDayOfMonth(1);
        long entry = ledger.insertRecurring(uid, day, amount, crypto.encryptText(bill.title()), budgets.category(uid, bill.title()),
                wallets.primary(uid), bill.id(), period);
        repository.insertPersonalEvent(bill.id(), day, amount, period.toString());
        return entry;
    }

    @Override
    public boolean attach(long uid, PersonalItemView bill, LocalDate day, long amount, long entryId, boolean named) {
        LocalDate period = day.withDayOfMonth(1);
        String label = named ? crypto.encryptText(bill.title()) : null;
        String category = named ? budgets.category(uid, bill.title()) : null;
        if (ledger.attachRecurring(uid, entryId, label, category, bill.id(), period) == 0) return false;
        repository.insertPersonalEvent(bill.id(), day, amount, period.toString());
        return true;
    }

    @Override
    public boolean erase(long uid, long id, LocalDate period) {
        if (ledger.deleteRecurring(uid, id, period) == 0) return false;
        repository.deletePersonalEventByItemIdAndPeriodKey(id, period.toString());
        return true;
    }
}
