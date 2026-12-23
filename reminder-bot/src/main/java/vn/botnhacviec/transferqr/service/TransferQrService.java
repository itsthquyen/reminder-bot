package vn.botnhacviec.transferqr.service;

import vn.botnhacviec.transferqr.constants.Bank;
import vn.botnhacviec.transferqr.domain.BankProfile;
import vn.botnhacviec.transferqr.dto.QrRequest;

import java.util.Optional;

/** Tài khoản nhận tiền và mã QR. Bot không đăng nhập ngân hàng và không chuyển tiền. */
public interface TransferQrService {

    Optional<BankProfile> profile(long userId);

    void saveProfile(long userId, Bank bank, String account, String holder);

    void removeProfile(long userId);

    byte[] image(BankProfile profile, QrRequest request);
}
