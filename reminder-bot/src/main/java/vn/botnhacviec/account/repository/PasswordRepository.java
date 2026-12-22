package vn.botnhacviec.account.repository;

import java.security.*;
import java.time.*;
import java.util.*;

/** Truy vấn cơ sở dữ liệu của PasswordService. */
public interface PasswordRepository {

    int updateWebPasswordLoginNamePasswordHashByUserId(String name, String passwordHash, long uid);

    int insertWebPassword(String name, String passwordHash, long uid);

    List<Map<String,Object>> findWebPasswordByLoginName(String name);

    Long countWebPasswordByUserIdAndPasswordHash(long uid, String stored);

    List<String> findLoginNameOfWebPasswordByUserId(long uid);

    List<String> findPasswordHashOfWebPasswordByUserId(long uid);

    int deleteWebSessionByUserIdAndTokenHash(long uid, String session);

    int deleteWebLoginByUserId(long uid);

    int updateWebSessionRememberDeviceByUserIdAndTokenHash(boolean rememberDevice, long uid, String session);
}
