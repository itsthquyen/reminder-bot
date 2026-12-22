package vn.botnhacviec.expense.dto;

import vn.botnhacviec.common.constants.TalkTimeouts;

import java.util.List;

public final class FinanceContext {
    public long debt, entry, revision;
    public String budget;
    public Long wallet;
    public String recentInput;
    public long recentUntil;
    public PendingFinanceAction pending;
    public ReportContext report;
    public List<EntryReference> shown = List.of();
    public void debt(long id) {
        budget=null;
        debt = id;
        entry = 0;
        report = null;
        shown = List.of();
    }
    public void entry(long id, long version) {
        debt(0);
        entry = id;
        revision = version;
    }
    public void ask(String action,long target,long version,long amount,String text,long now) {
        pending = new PendingFinanceAction(action,target,version,amount,text,now+TalkTimeouts.CONFIRMATION_SECONDS);
    }
}
