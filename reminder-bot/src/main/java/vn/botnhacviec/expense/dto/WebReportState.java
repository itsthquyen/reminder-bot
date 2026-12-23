package vn.botnhacviec.expense.dto;

import vn.botnhacviec.expense.constants.ReportScope;

import static vn.botnhacviec.expense.constants.SpendingTextPatterns.*;
import static vn.botnhacviec.expense.utils.SpendingText.*;

public record WebReportState(ReportScope scope,String category,String period,long expires) {}
