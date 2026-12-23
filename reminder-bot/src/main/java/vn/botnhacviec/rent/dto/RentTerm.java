package vn.botnhacviec.rent.dto;

import vn.botnhacviec.rent.constants.RentField;

/** Một điều khoản đọc được trong câu. first là số công tơ đầu kỳ. */
public record RentTerm(RentField field, long value, boolean first) {
}
