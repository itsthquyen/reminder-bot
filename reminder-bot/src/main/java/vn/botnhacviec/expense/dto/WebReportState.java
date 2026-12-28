package vn.botnhacviec.expense.dto;

import vn.botnhacviec.ledger.constants.ReportScope;

public record WebReportState(ReportScope scope,String category,String period,long expires) {}
