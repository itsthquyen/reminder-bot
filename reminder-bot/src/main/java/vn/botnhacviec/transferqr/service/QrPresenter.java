package vn.botnhacviec.transferqr.service;

import vn.botnhacviec.feature.dto.FeatureMessage;
import vn.botnhacviec.feature.dto.FeatureResult;
import vn.botnhacviec.transferqr.dto.QrRequest;

/** Gửi mã QR nhận tiền ra chat. Tính năng khác cần mã thì gọi qua đây. */
public interface QrPresenter {

    /** Gửi mã; chưa có tài khoản nhận tiền thì hỏi, mã đang làm vẫn được nhớ. */
    FeatureResult show(FeatureMessage message, QrRequest request, String action);
}
