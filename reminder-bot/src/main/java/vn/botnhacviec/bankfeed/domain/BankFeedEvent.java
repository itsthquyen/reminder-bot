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

    protected BankFeedEvent() {
    }

    public BankFeedEvent(Long connectionId, String providerEventId, long amount, boolean outgoing, String content, LocalDate day) {
        this.connectionId = connectionId;
        this.providerEventId = providerEventId;
        this.amount = amount;
        this.outgoing = outgoing;
        this.content = content;
        this.day = day;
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

    public Long getEntryId() { return entryId; }

    public void setEntryId(Long entryId) { this.entryId = entryId; }
}
