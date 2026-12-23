package vn.botnhacviec.sharedlist.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Người muốn được báo khi danh sách của ví chung đổi. */
@Entity
@Table(name = "shared_list_watch")
public class SharedListWatch {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "household_id", nullable = false)
    private Long householdId;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    protected SharedListWatch() {
    }

    public SharedListWatch(Long householdId, Long userId) {
        this.householdId = householdId;
        this.userId = userId;
    }

    public Long getId() { return id; }

    public Long getHouseholdId() { return householdId; }

    public Long getUserId() { return userId; }
}
