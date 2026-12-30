package vn.botnhacviec.autoledger.service;

import vn.botnhacviec.channel.OutgoingMessage;

import java.time.LocalDate;
import java.util.Optional;

/** Bảng các khoản bot tự ghi, gửi một lần vào buổi tối. */
public interface EveningTableService {

    /** Gửi cho những người đã tới giờ. Trả về số người nhận. */
    int sendDue();

    /** Bảng của một ngày. Rỗng khi ngày đó không có khoản nào. */
    Optional<OutgoingMessage> of(long userId, LocalDate day, LocalDate today);

    /** Bảng đang có ngay lúc này: các khoản chưa gửi, không có thì bảng gần nhất. */
    Optional<OutgoingMessage> latest(long userId, LocalDate today);
}
