package vn.botnhacviec.common.repository;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import org.springframework.stereotype.Component;
import vn.botnhacviec.common.service.CryptoService;

/** Cột chữ được mã hóa khi ghi và giải mã khi đọc. Dùng bằng {@code @Convert(converter = EncryptedTextConverter.class)}. */
@Component
@Converter
public class EncryptedTextConverter implements AttributeConverter<String, String> {

    private final CryptoService crypto;

    public EncryptedTextConverter(CryptoService crypto) {
        this.crypto = crypto;
    }

    @Override
    public String convertToDatabaseColumn(String text) {
        return text == null ? null : crypto.encryptText(text);
    }

    @Override
    public String convertToEntityAttribute(String stored) {
        return stored == null ? null : crypto.decryptText(stored);
    }
}
