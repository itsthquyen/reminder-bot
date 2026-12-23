package vn.botnhacviec.transferqr.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import vn.botnhacviec.common.repository.EncryptedTextConverter;

/** Tài khoản nhận tiền của một người, chỉ để tạo mã QR. */
@Entity
@Table(name = "bank_profile")
public class BankProfile {

    @Id
    @Column(name = "user_id")
    private Long userId;

    @Column(name = "bank_bin", nullable = false, length = 6)
    private String bankBin;

    @Convert(converter = EncryptedTextConverter.class)
    @Column(name = "account_enc", nullable = false, length = 400)
    private String account;

    @Convert(converter = EncryptedTextConverter.class)
    @Column(name = "account_name_enc", length = 600)
    private String holder;

    protected BankProfile() {
    }

    public BankProfile(Long userId, String bankBin, String account, String holder) {
        this.userId = userId;
        this.bankBin = bankBin;
        this.account = account;
        this.holder = holder;
    }

    public Long getUserId() { return userId; }

    public String getBankBin() { return bankBin; }

    public String getAccount() { return account; }

    public String getHolder() { return holder; }
}
