package vn.botnhacviec.expense.service;

import vn.botnhacviec.channel.OutgoingMessage;

import java.util.List;

public interface FinanceContextService {

    record Pending(String action, long target, long revision, long amount, String text, long expires) {}

    record Report(Long trip, String scope, String category, String period) {}

    record Ref(long id, long revision) {}

    final class State {
        public long debt, entry, revision;
        public String budget;
        public Long wallet;
        public String recentInput;
        public long recentUntil;
        public Pending pending;
        public Report report;
        public List<Ref> shown = List.of();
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
            pending = new Pending(action,target,version,amount,text,now+300);
        }
    }

    long now();

    State load(long uid,long account);

    void clear(long account);

    void save(long uid,long account,State state);

    OutgoingMessage replay(long uid,long account,String id);

    Ref target(long uid,long account,long nativeId);

    void record(long uid,long account,String id,OutgoingMessage response,Long nativeId,State state);

    void delivered(long account,String source);

    void expire();
}
