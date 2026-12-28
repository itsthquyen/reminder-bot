package vn.botnhacviec.expense.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.expense.service.EditableEntryService;
import vn.botnhacviec.common.service.CryptoService;
import vn.botnhacviec.expense.dto.EditableEntry;
import vn.botnhacviec.expense.repository.ExpenseEntryEditRepository;
import vn.botnhacviec.ledger.dto.EntryPart;
import java.util.List;

@Service
public class EditableEntryServiceImpl implements EditableEntryService {

    private final ExpenseEntryEditRepository repository;
    private final CryptoService crypto;

    public EditableEntryServiceImpl(ExpenseEntryEditRepository repository, CryptoService crypto) {
        this.repository = repository;
        this.crypto = crypto;
    }

    @Override
    public boolean linked(long uid,long id) {
        return repository.countSpendingEntryByEntryId(uid, id)>0;
    }

    @Override
    public List<EditableEntry> candidates(long uid,long id) {
        return repository.findSpendingEntryByUserIdAndRefundOfAndTransferId(id, id==0?new Object[]{uid}:new Object[]{uid,id});
    }

    @Override
    public void saveParts(long uid,long id,List<EntryPart> items) {
        repository.deleteSpendingPartByUserIdAndEntryId(uid, id);
        for(EntryPart part:items) repository.insertSpendingPart(uid, id, crypto.encryptText(part.label()), part.amount(), part.remainder());
    }
}
