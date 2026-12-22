package vn.botnhacviec.expense.service;

import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.expense.dto.EntryReference;
import vn.botnhacviec.expense.dto.FinanceContext;

public interface FinanceContextService {





    long now();

    FinanceContext load(long uid,long account);

    void clear(long account);

    void save(long uid,long account,FinanceContext state);

    OutgoingMessage replay(long uid,long account,String id);

    EntryReference target(long uid,long account,long nativeId);

    void record(long uid,long account,String id,OutgoingMessage response,Long nativeId,FinanceContext state);

    void delivered(long account,String source);

    void expire();
}
