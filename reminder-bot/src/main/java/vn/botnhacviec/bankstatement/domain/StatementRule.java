package vn.botnhacviec.bankstatement.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import vn.botnhacviec.common.repository.EncryptedTextConverter;

/** Người dùng dặn người bán này luôn thuộc nhóm nào. */
@Entity
@Table(name = "statement_rule")
public class StatementRule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Convert(converter = EncryptedTextConverter.class)
    @Column(name = "merchant_enc", nullable = false, length = 600)
    private String merchant;

    @Column(nullable = false, length = 40)
    private String category;

    protected StatementRule() {
    }

    public StatementRule(Long userId, String merchant, String category) {
        this.userId = userId;
        this.merchant = merchant;
        this.category = category;
    }

    public Long getId() { return id; }

    public Long getUserId() { return userId; }

    public String getMerchant() { return merchant; }

    public String getCategory() { return category; }

    public void setCategory(String category) { this.category = category; }
}
