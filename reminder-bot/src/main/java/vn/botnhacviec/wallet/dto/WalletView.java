package vn.botnhacviec.wallet.dto;

import java.util.*;

import static vn.botnhacviec.expense.constants.SpendingTextPatterns.*;
import static vn.botnhacviec.expense.utils.SpendingText.*;

public record WalletView(long id,String name,long opening,long balance,boolean primary,boolean archived) {}
