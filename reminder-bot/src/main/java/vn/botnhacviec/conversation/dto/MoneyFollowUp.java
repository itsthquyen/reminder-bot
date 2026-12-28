package vn.botnhacviec.conversation.dto;

import vn.botnhacviec.expense.dto.EntryView;
import vn.botnhacviec.focus.dto.RecentItem;
import java.util.regex.Matcher;
import java.time.LocalDate;
import java.util.List;

/** Câu nói tiếp về khoản vừa ghi, và những gì các bước trước đã biết. */
public final class MoneyFollowUp {
    public final long uid;
    public final long account;
    public final RecentItem recent;
    public final String s;
    public final String g;
    public final String raw;
    public final LocalDate today;
    public final boolean talking;
    public boolean live;
    public boolean plain;
    public List<EntryView> latest;
    public EntryView current;
    public List<EntryView> batch;
    public String spoken;
    public String m;
    public String rf;
    public boolean fixing;
    public Matcher amount;
    public String value;
    public String rest;
    public String restF;
    public List<String> words;
    public boolean restated;
    public EntryView hit;

    public MoneyFollowUp(long uid, long account, RecentItem recent, String s, String g, String raw, LocalDate today, boolean talking) {
        this.uid = uid;
        this.account = account;
        this.recent = recent;
        this.s = s;
        this.g = g;
        this.raw = raw;
        this.today = today;
        this.talking = talking;
    }
}
