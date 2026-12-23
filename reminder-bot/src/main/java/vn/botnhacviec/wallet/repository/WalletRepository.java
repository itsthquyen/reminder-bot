package vn.botnhacviec.wallet.repository;

import vn.botnhacviec.wallet.dto.WalletView;

import java.time.*;
import java.time.LocalDate;
import java.util.*;

/** Truy vấn cơ sở dữ liệu của WalletService. */
public interface WalletRepository {

    List<WalletView> findFinanceWalletByUserId(long uid);

    List<Long> findFinanceWalletByUserIdAndIsDefaultAndArchived(long uid);

    int insertFinanceWallet(long uid, String nameEnc, long opening, boolean isDefault);

    int updateFinanceWalletIsDefaultByUserId(long id, long uid);

    int updateFinanceWalletNameEncByIdAndUserId(String nameEnc, long id, long uid);

    int updateFinanceWalletArchivedByUserIdAndId(long uid, long id);

    int insertWalletTransfer(long uid, long from, long to, long amount, LocalDate day);

    Long findWalletTransferByUserId(long uid);

    int insertSpendingEntry(long uid, long from, long id, long fee, LocalDate day, String labelEnc);

    /** Tiền đã ứng hộ người khác trong hóa đơn chia. trip = 0 là khoản không thuộc chuyến nào, null là tất cả. */
    long sumAdvancedForOthers(long uid, Long trip, LocalDate from, LocalDate until);
}
