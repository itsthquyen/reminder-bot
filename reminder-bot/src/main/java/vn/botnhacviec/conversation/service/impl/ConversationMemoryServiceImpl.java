package vn.botnhacviec.conversation.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.conversation.constants.FocusSlot;
import vn.botnhacviec.conversation.dto.FiredReminders;
import vn.botnhacviec.conversation.dto.PhraseStep;
import vn.botnhacviec.conversation.dto.RecentItem;
import vn.botnhacviec.conversation.dto.RecordedBatch;
import vn.botnhacviec.conversation.dto.TalkTopic;
import vn.botnhacviec.conversation.dto.WaitingReminder;
import vn.botnhacviec.conversation.service.ConversationFocusService;
import vn.botnhacviec.conversation.service.ConversationMemoryService;
import vn.botnhacviec.conversation.utils.EverydayText;
import vn.botnhacviec.expense.dto.EntryView;
import vn.botnhacviec.expense.service.ExpenseConversationService;
import vn.botnhacviec.expense.service.ExpenseEntryService;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.reminder.dto.ReminderSent;

import java.time.*;
import java.util.*;
import java.util.regex.Pattern;

@Service
public class ConversationMemoryServiceImpl implements ConversationMemoryService {

    private static final Pattern ENTRY = Pattern.compile("(?s)^(?:💸 |💰 )?Đã (?:ghi|sửa|cập nhật)[^#]*khoản[^#]*#(\\d{1,18}).*");
    private static final Pattern LIMIT = Pattern.compile("(?s)^(?:Đã lưu hạn mức tháng \\d+/\\d+ · |Ngân sách \\d+/\\d+ · [^\n]*\n)(.+?) (?:· Đã chi|[\\d.]+ đ).*");

    private final TimeProvider time;
    private final ConversationFocusService focus;
    private final ExpenseConversationService spending;
    private final ExpenseEntryService expenseEntryService;

    public ConversationMemoryServiceImpl(TimeProvider time, ConversationFocusService focus, ExpenseConversationService spending, ExpenseEntryService expenseEntryService) {
        this.time = time;
        this.focus = focus;
        this.spending = spending;
        this.expenseEntryService = expenseEntryService;
    }

    @Override
    public void touchedReminder(long account, long id) {
        var old = recent(account);
        remember(account, new RecentItem(id, old.entry(), old.note(), "R", time.now().getEpochSecond()), 1800);
    }

    @Override
    public void remember(long account, RecentItem recent, long seconds) {
        focus.clear(account, FocusSlot.TALK_TOPIC);
        focus.put(account, FocusSlot.RECENT_ITEM, recent, time.now().getEpochSecond() + seconds);
    }

    /** Bot vừa nhắc: "xong rồi", "15 phút nữa nhắc lại" sẽ nói về việc này. */
    @org.springframework.context.event.EventListener
    public void reminded(ReminderSent sent) {
        long now = time.now().getEpochSecond();
        var before = focus.get(sent.accountId(), FocusSlot.FIRED_REMINDER, FiredReminders.class);
        var ids = new ArrayList<Long>(before == null || now - before.at() > 600 ? List.of() : before.ids());
        ids.remove(sent.reminderId());
        ids.add(sent.reminderId());
        focus.put(sent.accountId(), FocusSlot.FIRED_REMINDER, new FiredReminders(List.copyOf(ids), now), now + 6 * 3600);
        var old = recent(sent.accountId());
        remember(sent.accountId(), new RecentItem(sent.reminderId(), old.entry(), old.note(), "F", time.now().getEpochSecond()), 6 * 3600);
    }

    @Override
    public List<Long> fired(long account) {
        var f = focus.get(account, FocusSlot.FIRED_REMINDER, FiredReminders.class);
        return f == null ? List.of() : f.ids();
    }

    @Override
    public void answered(long account, long id) {
        var f = focus.get(account, FocusSlot.FIRED_REMINDER, FiredReminders.class);
        if (f == null) return;
        var left = f.ids().stream().filter(x -> x != id).toList();
        if (left.isEmpty()) focus.clear(account, FocusSlot.FIRED_REMINDER);
        else focus.put(account, FocusSlot.FIRED_REMINDER, new FiredReminders(left, f.at()), time.now().getEpochSecond() + 6 * 3600);
    }

    @Override
    public void touchedNotes(long account, List<Long> ids) {
        var old = recent(account);
        remember(account, new RecentItem(old.reminder(), old.entry(), ids.size() == 1 ? ids.getFirst() : null, "N", time.now().getEpochSecond()), 1800);
    }

    @Override
    public void topic(long account, String kind, String detail) {
        focus.put(account, FocusSlot.TALK_TOPIC, new TalkTopic(kind, detail == null ? "" : detail), time.now().getEpochSecond() + 900);
    }

    @Override
    public TalkTopic topic(long account) { return focus.get(account, FocusSlot.TALK_TOPIC, TalkTopic.class); }

    @Override
    public List<EntryView> batch(long account, List<EntryView> latest) {
        var b = focus.get(account, FocusSlot.RECORDED_BATCH, RecordedBatch.class);
        return b == null ? List.of() : latest.stream().filter(e -> b.ids().contains(e.id())).toList();
    }

    @Override
    public void touchedMoney(long account, String reply, String text, LocalDate today) {
        String f = ChatLanguage.fold(text);
        var limit = LIMIT.matcher(reply);
        if (limit.matches()) {
            topic(account, "B", limit.group(1));
            return;
        }
        if (reply.startsWith("📊") || f.matches(".*\\b(?:tong chi|chi bao nhieu|tieu bao nhieu|chi tiet thu chi|thu chi)\\b.*") && !ENTRY.matcher(reply).matches()) {
            topic(account, "Q", EverydayText.period(f, today));
            return;
        }
        var m = ENTRY.matcher(reply);
        var old = recent(account);
        if (m.matches()) remember(account, new RecentItem(old.reminder(), Long.valueOf(m.group(1)), old.note(), "S", time.now().getEpochSecond()), 1800);
        else if (reply.matches("(?s).*(?:nợ|trả nợ).*") && !reply.startsWith("Chưa"))
            remember(account, new RecentItem(old.reminder(), old.entry(), old.note(), "D", time.now().getEpochSecond()), 1800);
    }

    @Override
    public void touchedBatch(long uid, long account, String reply) {
        var m = Pattern.compile("(?s)^Đã ghi (\\d{1,2}) khoản.*").matcher(reply);
        if (!m.matches()) return;
        var ids = expenseEntryService.latest(uid, Integer.parseInt(m.group(1))).stream().map(EntryView::id).toList();
        long now = time.now().getEpochSecond();
        focus.put(account, FocusSlot.RECORDED_BATCH, new RecordedBatch(ids), now + 1800);
        focus.clear(account, FocusSlot.TALK_TOPIC);
        focus.put(account, FocusSlot.RECENT_ITEM, new RecentItem(recent(account).reminder(), ids.size() == 1 ? ids.getFirst() : null, null, "S", now), now + 1800);
    }

    @Override
    public void waitForTime(long account, String content) {
        focus.put(account, FocusSlot.WAITING_FOR_TIME, new WaitingReminder(content), time.now().getEpochSecond() + 300);
    }

    @Override
    public void touchedDaily(long account, String text, String reply) {
        if (reply.startsWith("📰")) topic(account, "T", "");
        if (!reply.startsWith("🌤")) return;
        String f = ChatLanguage.fold(text), place = reply.replaceFirst("(?s)^🌤 Thời tiết ([^:\n]+)[:\n].*$", "$1");
        var when = Pattern.compile("\\b(hom nay|(?:ngay )?mai|ngay kia|mot|cuoi tuan|tuan nay|(?:thu [2-7]|thu (?:hai|ba|tu|nam|sau|bay))|chu nhat)\\b").matcher(f);
        String day = when.find() ? text.length() == f.length() ? text.substring(when.start(), when.end()) : when.group() : "hôm nay";
        topic(account, "W", (f.contains(ChatLanguage.fold(place)) ? place : "") + "|" + day);
    }

    @Override
    public void forget(long account) {
        for (FocusSlot slot : List.of(FocusSlot.RECENT_ITEM, FocusSlot.WAITING_FOR_TIME, FocusSlot.RECORDED_BATCH, FocusSlot.HEARD_PRICES, FocusSlot.BUYING_ITEM, FocusSlot.PROPOSED_REMINDER, FocusSlot.TALK_TOPIC, FocusSlot.CHOICES, FocusSlot.FIRED_REMINDER)) focus.clear(account, slot);
    }

    @Override
    public RecentItem recent(long account) {
        var r = focus.get(account, FocusSlot.RECENT_ITEM, RecentItem.class);
        return r == null ? new RecentItem(null, null, null, "", 0) : r;
    }

    @Override
    public PhraseStep awaitAmount(long account, String question, long entry) {
        topic(account, "X", String.valueOf(entry));
        return PhraseStep.say(question);
    }
}
