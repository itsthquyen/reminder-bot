package vn.botnhacviec.conversation.service.impl;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.common.service.CryptoService;
import vn.botnhacviec.conversation.service.SharedPhraseService;
import vn.botnhacviec.conversation.utils.PhraseMasker;
import vn.botnhacviec.language.utils.ChatLanguage;

import java.time.Instant;
import java.util.List;

@Service
public class SharedPhraseServiceImpl implements SharedPhraseService {
    public static final int PER_USER = 200;
    private static final long KEEP_SECONDS = 180L * 86400;

    private final JdbcTemplate db;
    private final CryptoService crypto;
    private final TimeProvider time;

    public SharedPhraseServiceImpl(JdbcTemplate db, CryptoService crypto, TimeProvider time) {
        this.db = db;
        this.crypto = crypto;
        this.time = time;
    }


    @Override
    @Transactional
    public String send(long uid, String raw) {
        if (ChatLanguage.password(raw)) return "Câu này có mật khẩu nên mình không gửi đi.";
        String text = PhraseMasker.mask(raw);
        if (text.length() < 2 || text.length() > 300) return "Câu này quá dài hoặc quá ngắn nên chưa gửi được.";
        db.queryForObject("select id from app_user where id=? for update", Long.class, uid);
        var old = db.queryForList("select phrase_enc from shared_phrase where user_id=?", String.class, uid);
        if (old.size() >= PER_USER) return "Bạn đã gửi đủ " + PER_USER + " câu. Nhắn “xóa câu đã gửi” để gửi thêm.";
        if (old.stream().noneMatch(x -> crypto.decryptText(x).equals(text)))
            db.update("insert into shared_phrase(user_id,phrase_enc,created_at) values(?,?,?)", uid, crypto.encryptText(text), time.now().getEpochSecond());
        return "📨 Đã gửi: “" + text + "”\nCảm ơn bạn, người quản lý bot sẽ dùng câu này để dạy bot. Số dài và tên riêng đã được che. Muốn rút lại, nhắn “xóa câu đã gửi”.";
    }

    @Override
    @Transactional
    public String withdraw(long uid) {
        int n = db.update("delete from shared_phrase where user_id=?", uid);
        return n == 0 ? "Bạn chưa gửi câu nào." : "Đã xóa " + n + " câu bạn từng gửi.";
    }

    @Override
    public List<Phrase> all(int limit) {
        return db.query("select id,phrase_enc,created_at from shared_phrase order by id desc limit " + Math.clamp(limit, 1, 500),
                (rs, i) -> new Phrase(rs.getLong(1), crypto.decryptText(rs.getString(2)), Instant.ofEpochSecond(rs.getLong(3)).toString()));
    }

    @Override
    public void remove(long id) { db.update("delete from shared_phrase where id=?", id); }

    @Override
    @Scheduled(fixedDelay = 86_400_000, initialDelay = 600_000)
    public void expire() {
        db.update("delete from shared_phrase where created_at<?", time.now().getEpochSecond() - KEEP_SECONDS);
    }
}
