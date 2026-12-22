package vn.botnhacviec.wallet.repository.impl;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import vn.botnhacviec.common.service.CryptoService;
import vn.botnhacviec.wallet.dto.WalletView;
import vn.botnhacviec.wallet.repository.WalletRepository;

import java.time.*;
import java.time.LocalDate;
import java.util.*;

@Repository
public class WalletRepositoryImpl implements WalletRepository {

    private static final String FIND_FINANCE_WALLET_BY_USER_ID =
            """
                select w.id,w.name_enc,w.opening,w.is_default,w.archived,coalesce(f.delta,0)
                from finance_wallet w left join
                 (select wallet_id,sum(delta) delta from wallet_flow where user_id=? group by wallet_id) f
                on w.id=f.wallet_id where w.user_id=? order by w.is_default desc,w.id
                """;
    private static final String FIND_FINANCE_WALLET_BY_USER_ID_AND_IS_DEFAULT_AND_ARCHIVED =
            "select id from finance_wallet where user_id=? and is_default=true and archived=false";
    private static final String INSERT_FINANCE_WALLET =
            "insert into finance_wallet(user_id,name_enc,opening,is_default) values(?,?,?,?)";
    private static final String UPDATE_FINANCE_WALLET_IS_DEFAULT_BY_USER_ID =
            "update finance_wallet set is_default=(id=?) where user_id=?";
    private static final String UPDATE_FINANCE_WALLET_NAME_ENC_BY_ID_AND_USER_ID =
            "update finance_wallet set name_enc=? where id=? and user_id=?";
    private static final String UPDATE_FINANCE_WALLET_ARCHIVED_BY_USER_ID_AND_ID =
            "update finance_wallet set archived=true where user_id=? and id=?";
    private static final String INSERT_WALLET_TRANSFER =
            "insert into wallet_transfer(user_id,source_id,destination_id,amount,booked_on) values(?,?,?,?,?)";
    private static final String FIND_WALLET_TRANSFER_BY_USER_ID =
            "select max(id) from wallet_transfer where user_id=?";
    private static final String INSERT_SPENDING_ENTRY =
            "insert into spending_entry(user_id,wallet_id,transfer_id,amount,spent_on,is_income,label_enc) values(?,?,?,?,?,false,?)";

    private final JdbcTemplate db;
    private final CryptoService crypto;

    public WalletRepositoryImpl(JdbcTemplate db, CryptoService crypto) {
        this.db = db;
        this.crypto = crypto;
    }

    @Override
    public List<WalletView> findFinanceWalletByUserId(long uid) {
        return db.query(FIND_FINANCE_WALLET_BY_USER_ID, (rs,i)->new WalletView(rs.getLong(1),crypto.decryptText(rs.getString(2)),rs.getLong(3),
                Math.addExact(rs.getLong(3),rs.getLong(6)),rs.getBoolean(4),rs.getBoolean(5)), uid, uid);
    }

    @Override
    public List<Long> findFinanceWalletByUserIdAndIsDefaultAndArchived(long uid) {
        return db.queryForList(FIND_FINANCE_WALLET_BY_USER_ID_AND_IS_DEFAULT_AND_ARCHIVED, Long.class, uid);
    }

    @Override
    public int insertFinanceWallet(long uid, String nameEnc, long opening, boolean isDefault) {
        return db.update(INSERT_FINANCE_WALLET, uid, nameEnc, opening, isDefault);
    }

    @Override
    public int updateFinanceWalletIsDefaultByUserId(long id, long uid) {
        return db.update(UPDATE_FINANCE_WALLET_IS_DEFAULT_BY_USER_ID, id, uid);
    }

    @Override
    public int updateFinanceWalletNameEncByIdAndUserId(String nameEnc, long id, long uid) {
        return db.update(UPDATE_FINANCE_WALLET_NAME_ENC_BY_ID_AND_USER_ID, nameEnc, id, uid);
    }

    @Override
    public int updateFinanceWalletArchivedByUserIdAndId(long uid, long id) {
        return db.update(UPDATE_FINANCE_WALLET_ARCHIVED_BY_USER_ID_AND_ID, uid, id);
    }

    @Override
    public int insertWalletTransfer(long uid, long from, long to, long amount, LocalDate day) {
        return db.update(INSERT_WALLET_TRANSFER, uid, from, to, amount, day);
    }

    @Override
    public Long findWalletTransferByUserId(long uid) {
        return db.queryForObject(FIND_WALLET_TRANSFER_BY_USER_ID, Long.class, uid);
    }

    @Override
    public int insertSpendingEntry(long uid, long from, long id, long fee, LocalDate day, String labelEnc) {
        return db.update(INSERT_SPENDING_ENTRY, uid, from, id, fee, day, labelEnc);
    }

    @Override
    public long sumAdvancedForOthers(long uid, Long trip, LocalDate from, LocalDate until) {
        var sql = new StringBuilder("select coalesce(sum(total-own_share),0) from shared_bill where user_id=? and reversed_at is null");
        var args = new ArrayList<Object>(List.of(uid));
        if (trip != null && trip == 0) sql.append(" and trip_id is null");
        else if (trip != null) {
            sql.append(" and trip_id=?");
            args.add(trip);
        }
        if (from != null) {
            sql.append(" and booked_on>=? and booked_on<?");
            args.add(from);
            args.add(until);
        }
        return db.queryForObject(sql.toString(), Long.class, args.toArray());
    }
}
