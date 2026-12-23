package vn.botnhacviec.marketprice.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import vn.botnhacviec.marketprice.constants.PriceItem;

import java.math.BigDecimal;

/** Một giá đang theo dõi: gửi mỗi sáng, hoặc báo khi vượt mức. */
@Entity
@Table(name = "price_watch")
public class PriceWatch {

    public static final String ABOVE = "ABOVE";
    public static final String BELOW = "BELOW";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "code", nullable = false, length = 20)
    private PriceItem item;

    @Column(nullable = false)
    private boolean daily;

    @Column(precision = 18, scale = 2)
    private BigDecimal above;

    @Column(precision = 18, scale = 2)
    private BigDecimal below;

    @Column(name = "once_only", nullable = false)
    private boolean onceOnly;

    /** Phía đã báo, để không báo đi báo lại khi giá đứng yên. */
    @Column(name = "last_side", length = 8)
    private String lastSide;

    @Column(name = "created_at", nullable = false)
    private long createdAt;

    protected PriceWatch() {
    }

    public PriceWatch(Long userId, PriceItem item, long now) {
        this.userId = userId;
        this.item = item;
        this.createdAt = now;
    }

    /** Phía mà giá này vượt mức, null nếu đang ở giữa. */
    public String side(BigDecimal price) {
        if (below != null && price.compareTo(below) < 0) return BELOW;
        return above != null && price.compareTo(above) > 0 ? ABOVE : null;
    }

    public Long getId() { return id; }

    public Long getUserId() { return userId; }

    public PriceItem getItem() { return item; }

    public boolean isDaily() { return daily; }

    public void setDaily(boolean daily) { this.daily = daily; }

    public BigDecimal getAbove() { return above; }

    public void setAbove(BigDecimal above) { this.above = above; }

    public BigDecimal getBelow() { return below; }

    public void setBelow(BigDecimal below) { this.below = below; }

    public boolean isOnceOnly() { return onceOnly; }

    public void setOnceOnly(boolean onceOnly) { this.onceOnly = onceOnly; }

    public String getLastSide() { return lastSide; }

    public void setLastSide(String lastSide) { this.lastSide = lastSide; }
}
