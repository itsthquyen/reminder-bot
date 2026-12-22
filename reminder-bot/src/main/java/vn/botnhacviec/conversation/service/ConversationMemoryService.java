package vn.botnhacviec.conversation.service;

import vn.botnhacviec.conversation.dto.PhraseStep;
import vn.botnhacviec.conversation.dto.RecentItem;
import vn.botnhacviec.conversation.dto.TalkTopic;
import vn.botnhacviec.expense.service.ExpenseConversationService;

import java.time.*;
import java.util.*;

public interface ConversationMemoryService {

    // ------------------------------------------------------------------ mục vừa làm
    void touchedReminder(long account, long id);

    void remember(long account, RecentItem recent, long seconds);

    /** Các lời nhắc vừa gửi mà người dùng chưa trả lời. */
    List<Long> fired(long account);

    void answered(long account, long id);

    void touchedNotes(long account, List<Long> ids);

    void topic(long account, String kind, String detail);

    TalkTopic topic(long account);

    /** Các khoản vừa lưu cùng lúc mà vẫn còn trong sổ. */
    List<ExpenseConversationService.EntryView> batch(long account, List<ExpenseConversationService.EntryView> latest);

    void touchedMoney(long account, String reply, String text, LocalDate today);

    void touchedBatch(long uid, long account, String reply);

    void waitForTime(long account, String content);

    void touchedDaily(long account, String text, String reply);

    void forget(long account);

    RecentItem recent(long account);

    // ------------------------------------------------------------------ bước sớm
    PhraseStep awaitAmount(long account, String question, long entry);
}
