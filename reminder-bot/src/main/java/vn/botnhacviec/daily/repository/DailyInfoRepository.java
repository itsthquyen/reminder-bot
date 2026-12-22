package vn.botnhacviec.daily.repository;

import vn.botnhacviec.daily.dto.UserPlace;

import java.time.*;
import java.util.*;

/** Truy vấn cơ sở dữ liệu của DailyInfoService. */
public interface DailyInfoRepository {

    List<UserPlace> findAppUserByIdAndPlaceName(long userId);

    int updateAppUserPlaceNamePlaceLatById(String placeName, double placeLat, double placeLon, long userId);
}
