package vn.botnhacviec.wallet.service;

import vn.botnhacviec.wallet.dto.WalletSelection;
import vn.botnhacviec.wallet.dto.WalletView;

import java.time.LocalDate;
import java.util.*;

import static vn.botnhacviec.language.utils.SpendingText.*;

public interface WalletService {

    List<WalletView> list(long uid);

    Long primary(long uid);

    WalletView require(long uid,long id);

    WalletView named(long uid,String input);

    String cleanName(long uid,String name,Long except);

    String show(long uid);

    WalletSelection select(long uid,String text,Long fallback);

    void create(long uid,String name,long opening);

    void choose(long uid,long id);

    void rename(long uid,long id,String name);

    void archive(long uid,long id);

    long transfer(long uid,long from,long to,long amount,long fee,LocalDate day);

    long advanced(long uid,Long trip,LocalDate from,LocalDate until);

    /** Tên ví, hoặc câu báo chưa gắn ví. */
    String nameOf(long uid, Long id);
}
