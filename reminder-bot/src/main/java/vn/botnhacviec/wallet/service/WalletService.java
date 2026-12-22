package vn.botnhacviec.wallet.service;

import java.time.LocalDate;
import java.util.*;

import static vn.botnhacviec.expense.constants.SpendingTextPatterns.*;
import static vn.botnhacviec.expense.utils.SpendingText.*;

public interface WalletService {

    record Wallet(long id,String name,long opening,long balance,boolean primary,boolean archived) {}

    record Selection(String text,Long wallet) {}

    List<Wallet> list(long uid);

    Long primary(long uid);

    Wallet require(long uid,long id);

    Wallet named(long uid,String input);

    String cleanName(long uid,String name,Long except);

    String show(long uid);

    Selection select(long uid,String text,Long fallback);

    void create(long uid,String name,long opening);

    void choose(long uid,long id);

    void rename(long uid,long id,String name);

    void archive(long uid,long id);

    long transfer(long uid,long from,long to,long amount,long fee,LocalDate day);

    long advanced(long uid,Long trip,LocalDate from,LocalDate until);
}
