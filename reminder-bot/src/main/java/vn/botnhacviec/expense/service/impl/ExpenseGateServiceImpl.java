package vn.botnhacviec.expense.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.common.dto.Decision;
import vn.botnhacviec.expense.constants.ExpenseConversationPatterns;
import vn.botnhacviec.expense.dto.ExpenseSentence;
import vn.botnhacviec.expense.repository.ExpenseConversationRepository;
import vn.botnhacviec.expense.service.ExpenseGateService;
import vn.botnhacviec.expense.service.ExpenseReportService;
import vn.botnhacviec.expense.service.ExpenseSessionService;
import vn.botnhacviec.expense.service.FinanceContextService;
import vn.botnhacviec.feedback.service.ConversationFeedbackService;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.ledger.constants.FinancePolicyConstants;
import vn.botnhacviec.ledger.service.FinancePolicyService;
import vn.botnhacviec.ledger.utils.MoneyIntent;
import java.util.Optional;
import static vn.botnhacviec.language.utils.SpendingText.*;

@Service
public class ExpenseGateServiceImpl implements ExpenseGateService {

    private final ExpenseConversationRepository repository;
    private final TimeProvider time;
    private final FinanceContextService memory;
    private final FinancePolicyService policy;
    private final ConversationFeedbackService feedback;
    private final ExpenseReportService expenseReportService;
    private final ExpenseSessionService sessions;

    public ExpenseGateServiceImpl(ExpenseConversationRepository repository, TimeProvider time, FinanceContextService memory,
            FinancePolicyService policy, ConversationFeedbackService feedback, ExpenseReportService expenseReportService,
            ExpenseSessionService sessions) {
        this.repository = repository;
        this.time = time;
        this.memory = memory;
        this.policy = policy;
        this.feedback = feedback;
        this.expenseReportService = expenseReportService;
        this.sessions = sessions;
    }

    @Override
    public Decision<Optional<OutgoingMessage>> beforeTurn(ExpenseSentence turn) {
        turn.started=System.nanoTime();
        if(ExpenseConversationPatterns.HIEUSAI_BOT_CHUA_HIEU.matcher(ChatLanguage.fold(turn.raw)).matches()) {
            sessions.clear(turn.account);
            return Decision.of(ExpenseConversationServiceImpl.reply(feedback.describe(turn.user.getId(),time.nowIn(turn.user.zone()).toLocalDate())));
        }
        if(!policy.writable(turn.user.getId())) {
            sessions.clear(turn.account);
            String input=ChatLanguage.fold(turn.raw);
            if(ExpenseConversationPatterns.NHAC_GHI_LUU_TIM.matcher(input).matches()) return Decision.of(Optional.empty());
            var read=expenseReportService.ask(turn.user,turn.raw);
            if(read.isPresent() && !MoneyIntent.money(input)) return Decision.of(ExpenseConversationServiceImpl.reply(read.get()));
            if(read.isPresent() || MoneyIntent.money(input) || ExpenseConversationPatterns.NO_TRA_CHI_THU.matcher(input).matches())
                return Decision.of(ExpenseConversationServiceImpl.reply(FinancePolicyConstants.PAUSED));
            return Decision.of(Optional.empty());
        }
        turn.sourceId=turn.msg.messageId();
        turn.uid=turn.user.getId();
        repository.lockAppUserById(turn.uid);
        var replay=memory.replay(turn.uid,turn.account,turn.sourceId);
        if(replay!=null) {
            policy.measure("replay",turn.started);
            return Decision.of(Optional.of(replay));
        }
        return Decision.next();
    }
}
