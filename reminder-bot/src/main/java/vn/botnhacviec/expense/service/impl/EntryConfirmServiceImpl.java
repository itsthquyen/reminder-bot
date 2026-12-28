package vn.botnhacviec.expense.service.impl;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.botnhacviec.expense.service.EntryConfirmService;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.common.service.CryptoService;
import vn.botnhacviec.expense.constants.ExpenseConversationMessages;
import vn.botnhacviec.expense.dto.PendingEntryChange;
import vn.botnhacviec.expense.repository.ExpenseConversationRepository;
import vn.botnhacviec.expense.service.ExpenseBatchService;
import vn.botnhacviec.expense.service.ExpenseEntryEditService;
import vn.botnhacviec.focus.constants.FocusSlot;
import vn.botnhacviec.focus.service.ConversationFocusService;
import vn.botnhacviec.ledger.constants.FinancePolicyConstants;
import vn.botnhacviec.ledger.dto.FinanceContext;
import vn.botnhacviec.ledger.service.FinancePolicyService;
import java.util.Optional;
import static vn.botnhacviec.language.utils.SpendingText.*;

@Service
public class EntryConfirmServiceImpl implements EntryConfirmService {

    private final ExpenseConversationRepository repository;
    private final ExpenseBatchService batch;
    private final CryptoService crypto;
    private final TimeProvider time;
    private final ExpenseEntryEditService actions;
    private final FinancePolicyService policy;
    private final ConversationFocusService pending;

    public EntryConfirmServiceImpl(ExpenseConversationRepository repository, ExpenseBatchService batch,
            CryptoService crypto, TimeProvider time, ExpenseEntryEditService actions, FinancePolicyService policy,
            ConversationFocusService pending) {
        this.repository = repository;
        this.batch = batch;
        this.crypto = crypto;
        this.time = time;
        this.actions = actions;
        this.policy = policy;
        this.pending = pending;
    }

    @Override
    @Transactional
    public String confirm(Long uid, Long account, String data) {
        repository.lockAppUserById2(uid);
        if(!policy.writable(uid)) return FinancePolicyConstants.PAUSED;
        if (data.startsWith("batch:")) return batch.confirm(uid, account, data);
        var p = pending.get(account, FocusSlot.EXPENSE_CONFIRMATION,PendingEntryChange.class);
        if (p == null || p.user() != uid.longValue() || !time.now().isBefore(p.until())
                || !(data.equals("spend:y:" + p.token()) || data.equals("spend:n:" + p.token()))
                || !pending.consume(account, FocusSlot.EXPENSE_CONFIRMATION,p)) return ExpenseConversationMessages.YEU_CAU_KHONG_CON_HIEU;
        if (data.startsWith("spend:n:")) return ExpenseConversationMessages.DA_GIU_GIAO_DICH;
        if(actions.linked(uid,p.id())) return ExpenseConversationMessages.KHONG_THE_XOA_TRUC_TIEP;
        int removed = repository.deleteSpendingEntryByIdAndUserIdAndAmount(p.id(), uid, p.amount(), p.revision());
        return removed == 1 ? ExpenseConversationMessages.DA_XOA_KHOAN.formatted(p.id()) : ExpenseConversationMessages.KHOAN_NAY_DA_THAY_DOI_2;
    }

    @Override
    public Optional<OutgoingMessage> showEntry(long uid, FinanceContext state) {
        if(state.entry==0) return ExpenseTurnServiceImpl.reply(ExpenseConversationMessages.BAN_MUON_XEM_KHOAN_NAO);
        var labels=repository.findSpendingEntryByUserIdAndId(uid, state.entry);
        if(labels.isEmpty()) return ExpenseTurnServiceImpl.reply(ExpenseConversationMessages.KHOAN_VUA_XEM_DA_BI);
        var row=labels.getFirst();
        return ExpenseTurnServiceImpl.reply(ExpenseConversationMessages.CO_THE_NHAN_SUA_THANH.formatted(state.entry,
                crypto.decryptText((String)row.get("label_enc")), ((boolean)row.get("is_income")?"+":"−"),
                money(((Number)row.get("amount")).longValue())));
    }
}
