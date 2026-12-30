package vn.botnhacviec.feature.dto;

import vn.botnhacviec.feature.constants.NoticeTopic;

import java.time.LocalDate;

/** Bot vừa tự gửi một tin loại này. day là ngày theo giờ của người nhận. */
public record NoticeSent(long userId, NoticeTopic topic, LocalDate day) {
}
