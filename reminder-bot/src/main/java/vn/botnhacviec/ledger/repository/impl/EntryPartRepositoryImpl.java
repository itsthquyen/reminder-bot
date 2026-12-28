package vn.botnhacviec.ledger.repository.impl;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import vn.botnhacviec.common.service.CryptoService;
import vn.botnhacviec.ledger.dto.EntryPart;
import vn.botnhacviec.ledger.repository.EntryPartRepository;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Repository
public class EntryPartRepositoryImpl implements EntryPartRepository {

    private static final String PARTS_OF =
            "select entry_id,label_enc,amount,remainder from spending_part where user_id=? order by id";

    private final JdbcTemplate db;
    private final CryptoService crypto;

    public EntryPartRepositoryImpl(JdbcTemplate db, CryptoService crypto) {
        this.db = db;
        this.crypto = crypto;
    }

    @Override
    public Map<Long, List<EntryPart>> partsOf(long uid) {
        Map<Long, List<EntryPart>> result = new HashMap<>();
        db.query(PARTS_OF, (org.springframework.jdbc.core.RowCallbackHandler) r -> result.computeIfAbsent(r.getLong(1), k -> new ArrayList<>())
                .add(new EntryPart(crypto.decryptText(r.getString(2)), r.getLong(3), r.getBoolean(4))), uid);
        return result;
    }
}
