package vn.botnhacviec.expense.dto;

import java.time.LocalDate;

import static vn.botnhacviec.expense.constants.SpendingTextPatterns.*;
import static vn.botnhacviec.expense.utils.SpendingText.*;

// ------------------------------------------------------------------ cho lớp hiểu câu đời thường (chỉ đọc, trừ ba hàm sửa cuối)

public record EntryView(long id,String label,long amount,boolean income,LocalDate day) {}
