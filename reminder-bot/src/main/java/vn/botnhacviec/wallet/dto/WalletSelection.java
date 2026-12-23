package vn.botnhacviec.wallet.dto;

import java.util.*;

import static vn.botnhacviec.expense.constants.SpendingTextPatterns.*;
import static vn.botnhacviec.expense.utils.SpendingText.*;

public record WalletSelection(String text,Long wallet) {}
