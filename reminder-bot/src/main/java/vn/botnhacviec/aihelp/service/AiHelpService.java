package vn.botnhacviec.aihelp.service;

import vn.botnhacviec.aihelp.domain.AiRequest;
import vn.botnhacviec.aihelp.domain.AiSetting;

import java.time.LocalDate;
import java.util.List;
import java.util.function.Consumer;

/** Lựa chọn dùng AI của từng người và số câu đã gửi. */
public interface AiHelpService {

    /** Chủ bot đã bật AI chưa. */
    boolean available();

    AiSetting setting(long userId);

    void change(long userId, Consumer<AiSetting> change);

    /** Người này chưa từng nói có hay không, nên được mời một lần. */
    boolean undecided(long userId);

    long usedToday(long userId, LocalDate today);

    /** Còn lượt hôm nay của người này và còn trần tháng của cả bot. */
    boolean allowed(long userId, LocalDate today);

    void record(long userId, LocalDate today, String masked, boolean understood);

    List<AiRequest> history(long userId);

    void clearHistory(long userId);
}
