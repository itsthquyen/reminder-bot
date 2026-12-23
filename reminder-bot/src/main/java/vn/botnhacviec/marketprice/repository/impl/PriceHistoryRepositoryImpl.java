package vn.botnhacviec.marketprice.repository.impl;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import vn.botnhacviec.marketprice.dto.DayPrice;
import vn.botnhacviec.marketprice.repository.PriceHistoryRepository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Repository
public class PriceHistoryRepositoryImpl implements PriceHistoryRepository {

    private static final String UPDATE = "update price_history set buy=?,sell=? where code=? and on_day=?";
    private static final String INSERT = "insert into price_history(buy,sell,code,on_day) values(?,?,?,?)";
    private static final String FIND = "select on_day,buy,sell from price_history where code=? and on_day>=? and on_day<=? order by on_day";

    private final JdbcTemplate db;

    public PriceHistoryRepositoryImpl(JdbcTemplate db) {
        this.db = db;
    }

    @Override
    public void save(String code, LocalDate day, BigDecimal buy, BigDecimal sell) {
        if (db.update(UPDATE, buy, sell, code, day) == 0) db.update(INSERT, buy, sell, code, day);
    }

    @Override
    public List<DayPrice> find(String code, LocalDate from, LocalDate until) {
        return db.query(FIND, (rs, i) -> new DayPrice(rs.getObject(1, LocalDate.class), rs.getBigDecimal(2), rs.getBigDecimal(3)), code, from, until);
    }
}
