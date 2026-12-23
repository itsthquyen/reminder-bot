package vn.botnhacviec.sharedlist.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import vn.botnhacviec.common.repository.EncryptedTextConverter;

/** Một món; giữ cả tên người thêm, người nhận mua, người đã mua. */
@Entity
@Table(name = "shared_item")
public class SharedItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "list_id", nullable = false)
    private Long listId;

    @Convert(converter = EncryptedTextConverter.class)
    @Column(name = "title_enc", nullable = false, length = 800)
    private String title;

    @Convert(converter = EncryptedTextConverter.class)
    @Column(name = "added_by_enc", nullable = false, length = 400)
    private String addedBy;

    @Convert(converter = EncryptedTextConverter.class)
    @Column(name = "assignee_enc", length = 400)
    private String assignee;

    @Convert(converter = EncryptedTextConverter.class)
    @Column(name = "checked_enc", length = 400)
    private String checkedBy;

    private Long cost;

    @Convert(converter = EncryptedTextConverter.class)
    @Column(name = "removed_enc", length = 400)
    private String removedBy;

    @Column(name = "changed_at", nullable = false)
    private long changedAt;

    protected SharedItem() {
    }

    public SharedItem(Long listId, String title, String addedBy, long changedAt) {
        this.listId = listId;
        this.title = title;
        this.addedBy = addedBy;
        this.changedAt = changedAt;
    }

    /** Còn phải mua. */
    public boolean open() {
        return checkedBy == null && removedBy == null;
    }

    public Long getId() { return id; }

    public Long getListId() { return listId; }

    public String getTitle() { return title; }

    public String getAddedBy() { return addedBy; }

    public String getAssignee() { return assignee; }

    public void setAssignee(String assignee) { this.assignee = assignee; }

    public String getCheckedBy() { return checkedBy; }

    public void setCheckedBy(String checkedBy) { this.checkedBy = checkedBy; }

    public Long getCost() { return cost; }

    public void setCost(Long cost) { this.cost = cost; }

    public String getRemovedBy() { return removedBy; }

    public void setRemovedBy(String removedBy) { this.removedBy = removedBy; }

    public long getChangedAt() { return changedAt; }

    public void setChangedAt(long changedAt) { this.changedAt = changedAt; }
}
