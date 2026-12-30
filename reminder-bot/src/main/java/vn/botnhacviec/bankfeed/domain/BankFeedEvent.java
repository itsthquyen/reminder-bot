package vn.botnhacviec.bankfeed.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import vn.botnhacviec.bankfeed.constants.FeedEventState;
import vn.botnhacviec.bankfeed.dto.BankTransaction;
import vn.botnhacviec.bankfeed.dto.EventTrace;
import vn.botnhacviec.common.repository.EncryptedTextConverter;

import java.time.LocalDate;

/** Một giao dịch ngân hàng báo về, chờ người dùng duyệt. */
@Entity
@Table(name = "bank_feed_event")
public class BankFeedEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "connection_id", nullable = false)
    private Long connectionId;

    @Column(name = "provider_event_id", nullable = false, length = 80)
    private String providerEventId;

    @Column(nullable = false)
    private long amount;

    @Column(nullable = false)
    private boolean outgoing;

    @Convert(converter = EncryptedTextConverter.class)
    @Column(name = "content_enc", nullable = false, length = 2800)
    private String content;

    @Column(name = "booked_on", nullable = false)
    private LocalDate day;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 10)
    private FeedEventState state = FeedEventState.PENDING;

    @Column(nullable = false)
    private boolean notified;

    @Column(name = "entry_id")
    private Long entryId;

    /** Ngân hàng đọc được trong tin; null thì lấy tên của nơi nối. */
    @Column(length = 40)
    private String bank;

    /** Đuôi tài khoản, giờ, số dư: chỉ để nhận ra tin trùng. */
    @Convert(converter = EncryptedTextConverter.class)
    @Column(name = "trace_enc", length = 600)
    private String trace;

    @Column(name = "received_at")
    private Long receivedAt;

    protected BankFeedEvent() {
    }

    public BankFeedEvent(Long connectionId, BankTransaction transaction, String content, long receivedAt) {
        this.connectionId = connectionId;
        this.providerEventId = transaction.id();
        this.amount = transaction.amount();
        this.outgoing = transaction.outgoing();
        this.content = content;
        this.day = transaction.day();
        this.bank = transaction.trace().bank();
        this.trace = transaction.trace().pack();
        this.receivedAt = receivedAt;
    }

    public Long getId() { return id; }

    public Long getConnectionId() { return connectionId; }

    public String getProviderEventId() { return providerEventId; }

    public long getAmount() { return amount; }

    public boolean isOutgoing() { return outgoing; }

    public String getContent() { return content; }

    public LocalDate getDay() { return day; }

    public FeedEventState getState() { return state; }

    public void setState(FeedEventState state) { this.state = state; }

    public boolean isNotified() { return notified; }

    public void setNotified(boolean notified) { this.notified = notified; }

    public String getBank() { return bank; }

    public EventTrace getTrace() { return EventTrace.unpack(trace); }

    public Long getReceivedAt() { return receivedAt; }

    public Long getEntryId() { return entryId; }

    public void setEntryId(Long entryId) { this.entryId = entryId; }
}
