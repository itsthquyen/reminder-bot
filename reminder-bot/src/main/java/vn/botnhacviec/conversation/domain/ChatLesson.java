package vn.botnhacviec.conversation.domain;

import jakarta.persistence.*;

@Entity
@Table(name = "chat_lesson")
public class ChatLesson {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "user_id", nullable = false)
    private Long userId;
    @Column(name = "trigger_enc", nullable = false, length = 1000)
    private String triggerEnc;
    @Column(name = "meaning_enc", nullable = false, length = 4000)
    private String meaningEnc;

    protected ChatLesson() {}

    public ChatLesson(Long userId, String triggerEnc, String meaningEnc) {
        this.userId = userId;
        this.triggerEnc = triggerEnc;
        this.meaningEnc = meaningEnc;
    }

    public Long id() { return id; }
    public String triggerEnc() { return triggerEnc; }
    public String meaningEnc() { return meaningEnc; }
}
