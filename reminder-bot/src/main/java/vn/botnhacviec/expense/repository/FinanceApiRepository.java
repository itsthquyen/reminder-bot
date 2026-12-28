package vn.botnhacviec.expense.repository;

import org.springframework.web.bind.annotation.*;
import vn.botnhacviec.expense.dto.EntryDto;
import vn.botnhacviec.expense.dto.TripDto;
import vn.botnhacviec.ledger.dto.EntryPart;

import java.time.*;
import java.util.*;
import java.util.List;

/** Truy vấn cơ sở dữ liệu của FinanceController. */
public interface FinanceApiRepository {

    List<TripDto> findSpendingTripByUserId(Long uid);

    void findSpendingEntryByUserIdAndSpentOn(TreeMap<String,long[]> sums, Long uid, java.sql.Date spentOn);

    Long countSpendingTripByIdAndUserId(Long id, long uid);

    Long findWalletIdOfSpendingEntryByUserIdAndId(long uid, Long id);

    int insertSpendingEntry(long uid, Long tripId, java.sql.Date day, long amount, String label, Boolean isIncome, Object categoryOverride, Long wallet);

    int updateSpendingEntryRevisionTripIdByIdAndUserId(Long tripId, java.sql.Date day, long amount, String label, Boolean isIncome,
            Boolean value, Long wallet, Long id, long uid);

    List<Long> findRevisionOfSpendingEntryByUserIdAndId(long uid, long id);

    int deleteSpendingEntryByIdAndUserId(long id, Long uid);

    /** Giao dịch trong khoảng ngày cho trang web. trip = 0 là không thuộc chuyến nào, null là tất cả. */
    List<EntryDto> findEntries(long uid, LocalDate from, LocalDate until, Long trip, Map<Long,List<EntryPart>> parts);
}
