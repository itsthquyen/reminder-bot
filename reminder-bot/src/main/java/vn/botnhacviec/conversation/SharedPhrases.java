package vn.botnhacviec.conversation;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.botnhacviec.assistant.CryptoService;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.parser.ChatLanguage;
import vn.botnhacviec.parser.TextNormalizer;

import java.time.Instant;
import java.util.List;

/**
 * Câu bot chưa hiểu mà người dùng tự bấm "Gửi câu này để dạy bot". Không tự thu thập: không bấm thì không lưu.
 * Số dài, liên hệ và tên riêng được che trước khi lưu. Người quản trị xem được câu, không thấy ai gửi.
 */
@Service
public class SharedPhrases {
    static final int PER_USER = 200;
    private static final long KEEP_SECONDS = 180L * 86400;
    public record Phrase(long id, String text, String sentOn) {}

    private final JdbcTemplate db;
    private final CryptoService crypto;
    private final TimeProvider time;

    SharedPhrases(JdbcTemplate db, CryptoService crypto, TimeProvider time) {
        this.db = db;
        this.crypto = crypto;
        this.time = time;
    }

    /** Che số điện thoại, tài khoản, email, đường dẫn và tên riêng. Giữ số tiền, ngày, giờ vì cần để dạy bot. */
    static String mask(String raw) {
        String s = TextNormalizer.nfc(raw).strip().replaceAll("\\s+", " ")
                .replaceAll("(?iu)\\bhttps?://\\S+|\\bwww\\.\\S+", "[đường dẫn]")
                .replaceAll("[\\p{L}\\d._%+-]+@[\\p{L}\\d.-]+\\.\\p{L}{2,}", "[email]")
                .replaceAll("(?U)@\\w+", "[tên]")
                // Số từ 8 chữ số trở lên, trừ số tiền viết kiểu 15.000.000
                .replaceAll("(?<![\\d/.,-])(?![1-9]\\d{0,2}(?:[.,]\\d{3})+(?![\\d.]))\\+?\\d(?:[ .-]?\\d){7,}(?![\\d/])", "[số]");
        // Từ viết hoa không đứng đầu câu gần như luôn là tên riêng
        s = s.replaceAll("(?U)(?<=[\\p{L}\\d,;:)\\]”\"] )\\p{Lu}\\p{L}*(?: \\p{Lu}\\p{L}*)*", "[tên]");
        // Đầu câu: "Nam nợ tôi", "Chị Hoa trả" là tên, còn "Mai họp" là ngày mai
        return s.replaceFirst("(?U)^\\p{Lu}\\p{L}+(?= (?:nợ|trả|mượn|vay|thiếu|ứng|đưa|gửi) )", "[tên]");
    }

    @Transactional
    public String send(long uid, String raw) {
        if (ChatLanguage.password(raw)) return "Câu này có mật khẩu nên mình không gửi đi.";
        String text = mask(raw);
        if (text.length() < 2 || text.length() > 300) return "Câu này quá dài hoặc quá ngắn nên chưa gửi được.";
        db.queryForObject("select id from app_user where id=? for update", Long.class, uid);
        var old = db.queryForList("select phrase_enc from shared_phrase where user_id=?", String.class, uid);
        if (old.size() >= PER_USER) return "Bạn đã gửi đủ " + PER_USER + " câu. Nhắn “xóa câu đã gửi” để gửi thêm.";
        if (old.stream().noneMatch(x -> crypto.decryptText(x).equals(text)))
            db.update("insert into shared_phrase(user_id,phrase_enc,created_at) values(?,?,?)", uid, crypto.encryptText(text), time.now().getEpochSecond());
        return "📨 Đã gửi: “" + text + "”\nCảm ơn bạn, người quản lý bot sẽ dùng câu này để dạy bot. Số dài và tên riêng đã được che. Muốn rút lại, nhắn “xóa câu đã gửi”.";
    }

    @Transactional
    public String withdraw(long uid) {
        int n = db.update("delete from shared_phrase where user_id=?", uid);
        return n == 0 ? "Bạn chưa gửi câu nào." : "Đã xóa " + n + " câu bạn từng gửi.";
    }

    /** Danh sách cho người quản trị, không kèm người gửi. */
    public List<Phrase> all(int limit) {
        return db.query("select id,phrase_enc,created_at from shared_phrase order by id desc limit " + Math.clamp(limit, 1, 500),
                (rs, i) -> new Phrase(rs.getLong(1), crypto.decryptText(rs.getString(2)), Instant.ofEpochSecond(rs.getLong(3)).toString()));
    }

    public void remove(long id) { db.update("delete from shared_phrase where id=?", id); }

    @Scheduled(fixedDelay = 86_400_000, initialDelay = 600_000)
    public void expire() {
        db.update("delete from shared_phrase where created_at<?", time.now().getEpochSecond() - KEEP_SECONDS);
    }
}
