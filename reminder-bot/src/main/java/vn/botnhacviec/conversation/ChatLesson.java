package vn.botnhacviec.conversation;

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

    ChatLesson(Long userId, String triggerEnc, String meaningEnc) {
        this.userId = userId;
        this.triggerEnc = triggerEnc;
        this.meaningEnc = meaningEnc;
    }

    Long id() { return id; }
    String triggerEnc() { return triggerEnc; }
    String meaningEnc() { return meaningEnc; }
}
