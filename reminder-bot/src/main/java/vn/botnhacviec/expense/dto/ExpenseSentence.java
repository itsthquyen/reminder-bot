package vn.botnhacviec.expense.dto;

import vn.botnhacviec.channel.IncomingMessage;
import vn.botnhacviec.expense.dto.InterpretedTransactions;
import vn.botnhacviec.ledger.dto.FinanceContext;
import vn.botnhacviec.user.domain.AppUser;

/** Câu thu chi đang đọc và ngữ cảnh của người nói. */
public final class ExpenseSentence {
    public final AppUser user;
    public final Long account;
    public String raw;
    public final IncomingMessage msg;
    public final InterpretedTransactions ai;
    public long started;
    public String sourceId;
    public long uid;
    public FinanceContext state;

    public ExpenseSentence(AppUser user, Long account, String raw, IncomingMessage msg, InterpretedTransactions ai) {
        this.user = user;
        this.account = account;
        this.raw = raw;
        this.msg = msg;
        this.ai = ai;
    }
}
