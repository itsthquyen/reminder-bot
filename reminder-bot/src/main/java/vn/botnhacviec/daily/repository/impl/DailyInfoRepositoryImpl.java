package vn.botnhacviec.daily.repository.impl;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import vn.botnhacviec.daily.dto.UserPlace;
import vn.botnhacviec.daily.repository.DailyInfoRepository;

import java.time.*;
import java.util.*;

@Repository
public class DailyInfoRepositoryImpl implements DailyInfoRepository {

    private static final String FIND_APP_USER_BY_ID_AND_PLACE_NAME =
            "select place_name,place_lat,place_lon from app_user where id=? and place_name is not null";
    private static final String UPDATE_APP_USER_PLACE_NAME_PLACE_LAT_BY_ID =
            "update app_user set place_name=?,place_lat=?,place_lon=? where id=?";

    private final JdbcTemplate db;

    public DailyInfoRepositoryImpl(JdbcTemplate db) {
        this.db = db;
    }

    @Override
    public List<UserPlace> findAppUserByIdAndPlaceName(long userId) {
        return db.query(FIND_APP_USER_BY_ID_AND_PLACE_NAME, (rs, i) -> new UserPlace(rs.getString(1), rs.getDouble(2), rs.getDouble(3)), userId);
    }

    @Override
    public int updateAppUserPlaceNamePlaceLatById(String placeName, double placeLat, double placeLon, long userId) {
        return db.update(UPDATE_APP_USER_PLACE_NAME_PLACE_LAT_BY_ID, placeName, placeLat, placeLon, userId);
    }
}
