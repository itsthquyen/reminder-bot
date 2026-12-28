package vn.botnhacviec.expense.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.channel.Channel;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.common.dto.Decision;
import vn.botnhacviec.common.service.CryptoService;
import vn.botnhacviec.debt.service.DebtLedgerService;
import vn.botnhacviec.expense.constants.ExpenseCodes;
import vn.botnhacviec.expense.constants.ExpenseConversationMessages;
import vn.botnhacviec.expense.constants.ExpenseConversationPatterns;
import vn.botnhacviec.expense.constants.ExpenseWords;
import vn.botnhacviec.expense.dto.ExpenseSentence;
import vn.botnhacviec.expense.repository.ExpenseConversationRepository;
import vn.botnhacviec.expense.service.ExpenseEntryDialogueService;
import vn.botnhacviec.expense.service.ExpenseSessionService;
import vn.botnhacviec.expense.service.ExpenseTopicService;
import vn.botnhacviec.expense.service.FinanceContextService;
import vn.botnhacviec.focus.constants.FocusSlot;
import vn.botnhacviec.focus.service.ConversationFocusService;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.ledger.dto.FinanceContext;
import vn.botnhacviec.ledger.utils.MoneyIntent;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;
import static vn.botnhacviec.language.utils.SpendingText.*;

@Service
public class ExpenseTopicServiceImpl implements ExpenseTopicService {

    private final ExpenseEntryDialogueService entryDialogue;
    private final ExpenseConversationRepository repository;
    private final CryptoService crypto;
    private final FinanceContextService memory;
    private final DebtLedgerService ledger;
    private final ConversationFocusService pending;
    private final ExpenseSessionService sessions;

    public ExpenseTopicServiceImpl(ExpenseEntryDialogueService entryDialogue, ExpenseConversationRepository repository,
            CryptoService crypto, FinanceContextService memory, DebtLedgerService ledger, ConversationFocusService pending,
            ExpenseSessionService sessions) {
        this.entryDialogue = entryDialogue;
        this.repository = repository;
        this.crypto = crypto;
        this.memory = memory;
        this.ledger = ledger;
        this.pending = pending;
        this.sessions = sessions;
    }

    @Override
    public Decision<Optional<OutgoingMessage>> backToTopic(ExpenseSentence turn) {
        turn.state=memory.load(turn.uid,turn.account);
        String topic=ExpenseConversationPatterns.ENDING_PUNCTUATION.matcher(ChatLanguage.fold(turn.raw)).replaceFirst("").strip();
        if(turn.state.pending!=null && turn.state.pending.action().equals(ExpenseCodes.NO_SOURCE)
                && ExpenseConversationPatterns.XAC_NHAN_6.matcher(topic).matches()) {
            var draft=turn.state.pending;
            turn.state.pending=null;
            if(memory.now()>=draft.expires() || !turn.raw.strip().endsWith(" "+draft.amount())) {
                memory.clear(turn.account);
                return Decision.of(ExpenseConversationServiceImpl.reply(ExpenseConversationMessages.MA_KHONG_KHOP_HOAC_DA));
            }
            turn.raw=draft.text();
        } else if(turn.msg.channel()==Channel.ZALO && (turn.sourceId==null || turn.sourceId.isBlank()) &&
                MoneyIntent.money(ChatLanguage.fold(normalizeMoney(turn.raw))) && !turn.raw.contains("?") && !ChatLanguage.password(turn.raw) &&
                !ExpenseConversationPatterns.NHAC_GHI_CHU_LUU.matcher(topic).matches()) {
            long code=ThreadLocalRandom.current().nextLong(100000,1000000);
            turn.state.ask(ExpenseCodes.NO_SOURCE,0,0,code,turn.raw,memory.now());
            memory.save(turn.uid,turn.account,turn.state);
            return Decision.of(ExpenseConversationServiceImpl.reply(ExpenseConversationMessages.TIN_ZALO_THIEU_MA_GIAO.formatted(code)));
        }
        if(ExpenseConversationPatterns.QUAY_LAI_TIEP_TUC.matcher(topic).matches()) {
            return reopenTopic(turn, topic);
        }
        return Decision.next();
    }

    /** Mở lại đúng chuyện trước đó. */
    private Decision<Optional<OutgoingMessage>> reopenTopic(ExpenseSentence turn, String topic) {
        boolean finance=ExpenseConversationPatterns.THU_CHI_BAO_CAO.matcher(topic).matches();
        var previous=pending.get(turn.account,
                finance?FocusSlot.FINANCE_CONTEXT:topic.endsWith(ExpenseWords.PHAI_THU)?FocusSlot.RECEIVABLE_CONTEXT:FocusSlot.DEBT_CONTEXT,
                FinanceContext.class);
        sessions.clear(turn.account);
        if(previous==null) return Decision.of(ExpenseConversationServiceImpl.reply(ExpenseConversationMessages.CHU_DE_DA_HET_HAN));
        previous.pending=null;
        if(!finance) {
            var debt=ledger.all(turn.uid).stream().filter(d->d.id()==previous.debt).findFirst();
            if(debt.isEmpty() || (topic.endsWith(ExpenseWords.PHAI_THU) && !debt.get().receivable()))
                return Decision.of(ExpenseConversationServiceImpl.reply(ExpenseConversationMessages.CHUA_XAC_DINH_DUOC_NGUOI));
            memory.save(turn.uid,turn.account,previous);
            var d=debt.get();
            return Decision.of(ExpenseConversationServiceImpl.reply(
                    (d.receivable()?ExpenseConversationMessages.CON_NO_BAN.formatted(
                    d.name()):ExpenseConversationMessages.BAN_CON_NO.formatted(d.name()))+" "+money(d.amount())+"."));
        }
        if(previous.entry!=0) {
            var labels=repository.findLabelEncOfSpendingEntryByUserIdAndIdAndRevision(turn.uid, previous.entry, previous.revision);
            if(labels.isEmpty()) return Decision.of(ExpenseConversationServiceImpl.reply(ExpenseConversationMessages.KHOAN_NAY_DA_THAY_DOI));
            memory.save(turn.uid,turn.account,previous);
            return Decision.of(ExpenseConversationServiceImpl.reply(
                    ExpenseConversationMessages.DANG_XEM_KHOAN_BAN_CO.formatted(previous.entry, crypto.decryptText(labels.getFirst()))));
        }
        if(previous.report==null) return Decision.of(ExpenseConversationServiceImpl.reply(ExpenseConversationMessages.KHONG_CON_BAO_CAO_DE));
        var report=previous.report;
        String filter=(report.trip()==null?"tat ca":"chuyen #"+report.trip())+" "+report.category()+" "+report.period();
        String query=switch(report.scope()) {case ExpenseCodes.BOTH->"thu chi ";case ExpenseCodes.INCOME->"tong thu ";default->"tong chi ";};
        var answer=entryDialogue.respond(turn.user,turn.account,(query+filter).strip(),previous);
        memory.save(turn.uid,turn.account,previous);
        return Decision.of(answer.map(OutgoingMessage::of));
    }
}
