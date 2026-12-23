package vn.botnhacviec.keeping.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import vn.botnhacviec.common.repository.EncryptedTextConverter;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Một món đồ và chỗ để. */
@Entity
@Table(name = "kept_item")
public class KeptItem {

    private static final String SEPARATOR = "\n";
    private static final int MAX_OLD_PLACES = 5;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "note_id")
    private Long noteId;

    @Convert(converter = EncryptedTextConverter.class)
    @Column(name = "item_enc", nullable = false, length = 1000)
    private String item;

    @Convert(converter = EncryptedTextConverter.class)
    @Column(name = "place_enc", nullable = false, length = 1000)
    private String place;

    @Convert(converter = EncryptedTextConverter.class)
    @Column(name = "old_places_enc", length = 2000)
    private String oldPlaces;

    @Convert(converter = EncryptedTextConverter.class)
    @Column(name = "holder_enc", length = 400)
    private String holder;

    @Convert(converter = EncryptedTextConverter.class)
    @Column(name = "detail_enc", length = 1000)
    private String detail;

    @Column(name = "updated_at", nullable = false)
    private long updatedAt;

    protected KeptItem() {
    }

    public KeptItem(Long userId, String item, String place, long now) {
        this.userId = userId;
        this.item = item;
        this.place = place;
        this.updatedAt = now;
    }

    public void move(String to, long now) {
        var old = new ArrayList<>(List.of(place));
        old.addAll(getOldPlaces());
        oldPlaces = String.join(SEPARATOR, old.subList(0, Math.min(old.size(), MAX_OLD_PLACES)));
        place = to;
        detail = null;
        updatedAt = now;
    }

    /** Mới nhất trước. */
    public List<String> getOldPlaces() {
        return oldPlaces == null || oldPlaces.isBlank() ? List.of() : Arrays.asList(oldPlaces.split(SEPARATOR));
    }

    public Long getId() { return id; }

    public Long getUserId() { return userId; }

    public Long getNoteId() { return noteId; }

    public void setNoteId(Long noteId) { this.noteId = noteId; }

    public String getItem() { return item; }

    public String getPlace() { return place; }

    public String getHolder() { return holder; }

    public void setHolder(String holder) { this.holder = holder; }

    public String getDetail() { return detail; }

    public void setDetail(String detail) { this.detail = detail; }

    public long getUpdatedAt() { return updatedAt; }
}
