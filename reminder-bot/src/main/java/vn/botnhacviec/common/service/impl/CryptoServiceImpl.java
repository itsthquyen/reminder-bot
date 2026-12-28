package vn.botnhacviec.common.service.impl;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import vn.botnhacviec.common.config.NotesProperties;
import vn.botnhacviec.common.constants.CryptoMessages;
import vn.botnhacviec.common.service.CryptoService;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

@Service
public class CryptoServiceImpl implements CryptoService {

    private static final Logger log = LoggerFactory.getLogger(CryptoServiceImpl.class);
    private static final int IV_LEN = 12;
    private static final int TAG_BITS = 128;
    private static final SecureRandom RANDOM = new SecureRandom();

    private final SecretKey key;

    public CryptoServiceImpl(NotesProperties notesSettings) {
        this.key = new SecretKeySpec(loadKey(notesSettings), "AES");
    }

    private static byte[] loadKey(NotesProperties cfg) {
        if (cfg.encryptionKey() != null && !cfg.encryptionKey().isBlank()) {
            byte[] k = Base64.getDecoder().decode(cfg.encryptionKey().strip());
            if (k.length != 32) {
                throw new IllegalStateException(CryptoMessages.NOTES_ENCRYPTION_KEY_PHAI_LA);
            }
            return k;
        }
        if (cfg.requireKey()) {
            throw new IllegalStateException(CryptoMessages.THIEU_NOTES_ENCRYPTION_KEY_TAO);
        }
        Path file = Path.of(cfg.dataDir(), "notes.key");
        try {
            if (Files.exists(file)) {
                return Base64.getDecoder().decode(Files.readString(file).strip());
            }
            byte[] k = new byte[32];
            RANDOM.nextBytes(k);
            Files.createDirectories(file.getParent());
            Files.writeString(file, Base64.getEncoder().encodeToString(k));
            log.warn("Chưa có NOTES_ENCRYPTION_KEY → đã tạo khóa mã hóa ghi chú tại {}. Giữ file này cẩn thận!", file);
            return k;
        } catch (IOException e) {
            throw new UncheckedIOException(CryptoMessages.KHONG_DOC_TAO_DUOC_FILE.formatted(file), e);
        }
    }

    @Override
    public byte[] encrypt(byte[] plain) {
        try {
            byte[] iv = new byte[IV_LEN];
            RANDOM.nextBytes(iv);
            Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
            c.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(TAG_BITS, iv));
            byte[] ct = c.doFinal(plain);
            return ByteBuffer.allocate(IV_LEN + ct.length).put(iv).put(ct).array();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(CryptoMessages.MA_HOA_THAT_BAI, e);
        }
    }

    @Override
    public byte[] decrypt(byte[] data) {
        try {
            Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
            c.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(TAG_BITS, data, 0, IV_LEN));
            return c.doFinal(data, IV_LEN, data.length - IV_LEN);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(CryptoMessages.GIAI_MA_THAT_BAI_SAI, e);
        }
    }

    @Override
    public String encryptText(String s) {
        return s == null ? null : Base64.getEncoder().encodeToString(encrypt(s.getBytes(StandardCharsets.UTF_8)));
    }

    @Override
    public String decryptText(String s) {
        return s == null ? null : new String(decrypt(Base64.getDecoder().decode(s)), StandardCharsets.UTF_8);
    }
}
