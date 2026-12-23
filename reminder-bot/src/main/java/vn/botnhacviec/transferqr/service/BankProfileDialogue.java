package vn.botnhacviec.transferqr.service;

import vn.botnhacviec.feature.dto.FeatureContext;
import vn.botnhacviec.feature.dto.FeatureMessage;
import vn.botnhacviec.feature.dto.FeatureResult;

import java.util.Optional;

/** Hỏi và lưu tài khoản nhận tiền. */
public interface BankProfileDialogue {

    /** Câu mở đầu: “lưu số tài khoản của mình để tạo mã QR”. */
    Optional<FeatureResult> start(FeatureMessage message);

    /** Câu trả lời khi đang hỏi tài khoản. */
    Optional<FeatureResult> answer(FeatureMessage message, FeatureContext context);
}
