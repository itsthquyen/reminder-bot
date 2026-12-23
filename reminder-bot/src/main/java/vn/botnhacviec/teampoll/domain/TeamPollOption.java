package vn.botnhacviec.teampoll.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import vn.botnhacviec.common.repository.EncryptedTextConverter;

/** Một lựa chọn. */
@Entity
@Table(name = "team_poll_option")
public class TeamPollOption {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "poll_id", nullable = false)
    private Long pollId;

    @Convert(converter = EncryptedTextConverter.class)
    @Column(name = "title_enc", nullable = false, length = 800)
    private String title;

    protected TeamPollOption() {
    }

    public TeamPollOption(Long pollId, String title) {
        this.pollId = pollId;
        this.title = title;
    }

    public Long getId() { return id; }

    public Long getPollId() { return pollId; }

    public String getTitle() { return title; }
}
