package vn.botnhacviec.teampoll.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Phiếu của một người; optionId null là phiếu trắng. */
@Entity
@Table(name = "team_poll_vote")
public class TeamPollVote {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "poll_id", nullable = false)
    private Long pollId;

    @Column(name = "option_id")
    private Long optionId;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    protected TeamPollVote() {
    }

    public TeamPollVote(Long pollId, Long optionId, Long userId) {
        this.pollId = pollId;
        this.optionId = optionId;
        this.userId = userId;
    }

    public Long getId() { return id; }

    public Long getPollId() { return pollId; }

    public Long getOptionId() { return optionId; }

    public Long getUserId() { return userId; }
}
