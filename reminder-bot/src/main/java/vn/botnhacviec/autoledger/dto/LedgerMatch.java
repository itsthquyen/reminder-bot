package vn.botnhacviec.autoledger.dto;

import java.time.LocalDate;

/** Một khoản đã có trong sổ, có thể chính là khoản bot đang định ghi. */
public record LedgerMatch(long id, LocalDate day, String label) {
}
