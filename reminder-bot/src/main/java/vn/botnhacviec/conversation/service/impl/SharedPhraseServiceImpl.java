package vn.botnhacviec.conversation.service.impl;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.common.service.CryptoService;
import vn.botnhacviec.conversation.constants.SharedPhraseMessages;
import vn.botnhacviec.conversation.dto.SharedPhrase;
import vn.botnhacviec.conversation.repository.SharedPhraseRepository;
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
    private final SharedPhraseRepository repository;
    private final CryptoService crypto;
    private final TimeProvider time;

    public SharedPhraseServiceImpl(JdbcTemplate db, SharedPhraseRepository repository, CryptoService crypto, TimeProvider time) {
        this.db = db;
        this.repository = repository;
        this.crypto = crypto;
        this.time = time;
    }


    @Override
    @Transactional
    public String send(long uid, String raw) {
        if (ChatLanguage.password(raw)) return SharedPhraseMessages.CAU_NAY_CO_MAT_KHAU;
        String text = PhraseMasker.mask(raw);
        if (text.length() < 2 || text.length() > 300) return SharedPhraseMessages.CAU_NAY_QUA_DAI_HOAC;
        repository.lockAppUserById(uid);
        var old = repository.findPhraseEncOfSharedPhraseByUserId(uid);
        if (old.size() >= PER_USER) return SharedPhraseMessages.BAN_DA_GUI_DU_CAU.formatted(PER_USER);
        if (old.stream().noneMatch(x -> crypto.decryptText(x).equals(text)))
            repository.insertSharedPhrase(uid, crypto.encryptText(text), time.now().getEpochSecond());
        return SharedPhraseMessages.DA_GUI_CAM_ON_BAN.formatted(text);
    }

    @Override
    @Transactional
    public String withdraw(long uid) {
        int n = repository.deleteSharedPhraseByUserId(uid);
        return n == 0 ? SharedPhraseMessages.BAN_CHUA_GUI_CAU_NAO : SharedPhraseMessages.DA_XOA_CAU_BAN_TUNG.formatted(n);
    }

    @Override
    public List<SharedPhrase> all(int limit) {
        return db.query("select id,phrase_enc,created_at from shared_phrase order by id desc limit " + Math.clamp(limit, 1, 500),
                (rs, i) -> new SharedPhrase(rs.getLong(1), crypto.decryptText(rs.getString(2)), Instant.ofEpochSecond(rs.getLong(3)).toString()));
    }

    @Override
    public void remove(long id) { repository.deleteSharedPhraseById(id); }

    @Override
    @Scheduled(fixedDelay = 86_400_000, initialDelay = 600_000)
    public void expire() {
        repository.deleteSharedPhraseByCreatedAt(time.now().getEpochSecond() - KEEP_SECONDS);
    }
}
