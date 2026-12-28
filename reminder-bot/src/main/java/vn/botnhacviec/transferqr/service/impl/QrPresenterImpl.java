package vn.botnhacviec.transferqr.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.feature.constants.FeatureKind;
import vn.botnhacviec.feature.constants.ResultFields;
import vn.botnhacviec.feature.dto.FeatureMessage;
import vn.botnhacviec.feature.dto.FeatureResult;
import vn.botnhacviec.feature.service.FeatureContextService;
import vn.botnhacviec.transferqr.constants.Bank;
import vn.botnhacviec.transferqr.constants.TransferQrConstants;
import vn.botnhacviec.transferqr.constants.TransferQrMessages;
import vn.botnhacviec.transferqr.domain.BankProfile;
import vn.botnhacviec.transferqr.dto.QrRequest;
import vn.botnhacviec.transferqr.service.QrPresenter;
import vn.botnhacviec.transferqr.service.TransferQrService;

import static vn.botnhacviec.language.utils.SpendingText.money;

@Service
public class QrPresenterImpl implements QrPresenter {

    private final TransferQrService codes;
    private final FeatureContextService contexts;

    public QrPresenterImpl(TransferQrService codes, FeatureContextService contexts) {
        this.codes = codes;
        this.contexts = contexts;
    }

    @Override
    public FeatureResult show(FeatureMessage message, QrRequest request, String action) {
        contexts.open(message.accountId(), FeatureKind.TRANSFER_QR, TransferQrConstants.QR_STEP, request.encode());
        var result = FeatureResult.of(action).with(ResultFields.AMOUNT, request.amount() == 0 ? "none" : request.amount())
                .with(ResultFields.NOTE, request.note().isEmpty() ? null : request.note())
                .with(ResultFields.PERSON, request.person().isEmpty() ? null : request.person());
        var profile = codes.profile(message.userId()).filter(p -> request.bank() == null || p.getBankBin().equals(request.bank().bin()));
        if (profile.isEmpty()) return result.say(TransferQrMessages.DRAFT.formatted(amount(request), note(request)) + "\n"
                + (request.bank() == null ? TransferQrMessages.ASK_PROFILE : TransferQrMessages.ASK_ACCOUNT.formatted(request.bank().label())));
        return result.say(caption(profile.get(), request)).picture(codes.image(profile.get(), request));
    }

    private static String amount(QrRequest request) {
        return request.amount() == 0 ? "" : TransferQrMessages.CAPTION_AMOUNT.formatted(money(request.amount()));
    }

    private static String note(QrRequest request) {
        return request.note().isEmpty() ? "" : TransferQrMessages.CAPTION_NOTE.formatted(request.note());
    }

    private static String caption(BankProfile profile, QrRequest request) {
        String bank = Bank.ofBin(profile.getBankBin()).map(Bank::label).orElse(profile.getBankBin());
        String text = TransferQrMessages.CAPTION.formatted(amount(request)
                + (request.person().isEmpty() ? "" : TransferQrMessages.CAPTION_FROM.formatted(request.person())), note(request),
                bank, profile.getAccount(), profile.getHolder() == null ? "" : TransferQrMessages.NAME_PART.formatted(profile.getHolder()))
                        + TransferQrMessages.CAPTION_CHECK;
        return !request.polite() ? text : text + TransferQrMessages.POLITE.formatted(request.person().isEmpty()
                ? TransferQrMessages.POLITE_YOU : request.person(), amount(request));
    }
}
