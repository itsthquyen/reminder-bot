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
    /** Câu do AI đoán và người dùng đã bấm Đúng, không phải câu tự dạy. */
    @Column(name = "by_ai", nullable = false)
    private boolean byAi;

    protected ChatLesson() {}

    public ChatLesson(Long userId, String triggerEnc, String meaningEnc) {
        this(userId, triggerEnc, meaningEnc, false);
    }

    public ChatLesson(Long userId, String triggerEnc, String meaningEnc, boolean byAi) {
        this.userId = userId;
        this.triggerEnc = triggerEnc;
        this.meaningEnc = meaningEnc;
        this.byAi = byAi;
    }

    public Long id() { return id; }
    public String triggerEnc() { return triggerEnc; }
    public String meaningEnc() { return meaningEnc; }
    public boolean byAi() { return byAi; }
}
