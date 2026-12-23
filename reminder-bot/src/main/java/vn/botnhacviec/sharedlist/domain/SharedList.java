package vn.botnhacviec.sharedlist.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import vn.botnhacviec.common.repository.EncryptedTextConverter;

import java.time.LocalDate;

/** Danh sách của một nhóm chat hoặc của một ví chung. */
@Entity
@Table(name = "shared_list")
public class SharedList {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "workspace_id")
    private Long workspaceId;

    @Column(name = "household_id")
    private Long householdId;

    @Convert(converter = EncryptedTextConverter.class)
    @Column(name = "name_enc", nullable = false, length = 400)
    private String name;

    @Column(name = "due_on")
    private LocalDate dueOn;

    @Column(nullable = false)
    private boolean closed;

    @Column(name = "created_at", nullable = false)
    private long createdAt;

    protected SharedList() {
    }

    public SharedList(Long workspaceId, Long householdId, String name, long createdAt) {
        this.workspaceId = workspaceId;
        this.householdId = householdId;
        this.name = name;
        this.createdAt = createdAt;
    }

    public Long getId() { return id; }

    public Long getWorkspaceId() { return workspaceId; }

    public Long getHouseholdId() { return householdId; }

    public String getName() { return name; }

    public LocalDate getDueOn() { return dueOn; }

    public void setDueOn(LocalDate dueOn) { this.dueOn = dueOn; }

    public boolean isClosed() { return closed; }

    public void setClosed(boolean closed) { this.closed = closed; }

    public long getCreatedAt() { return createdAt; }
}
