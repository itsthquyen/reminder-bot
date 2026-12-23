package vn.botnhacviec.debt.dto;

import java.time.LocalDate;

public record DebtEventView(long id, long debtId, String kind, long beforeVnd, long afterVnd,
                    long paid, LocalDate day, long createdAt, Long reversalOf, Long walletId,Long billId) {}
