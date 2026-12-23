package vn.botnhacviec.transferqr.service.impl;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.botnhacviec.transferqr.constants.Bank;
import vn.botnhacviec.transferqr.constants.TransferQrConstants;
import vn.botnhacviec.transferqr.domain.BankProfile;
import vn.botnhacviec.transferqr.dto.QrRequest;
import vn.botnhacviec.transferqr.repository.BankProfileRepository;
import vn.botnhacviec.transferqr.service.TransferQrService;
import vn.botnhacviec.transferqr.utils.QrImage;
import vn.botnhacviec.transferqr.utils.VietQr;

import java.util.Optional;

@Service
@Transactional
public class TransferQrServiceImpl implements TransferQrService {

    private final BankProfileRepository profiles;

    public TransferQrServiceImpl(BankProfileRepository profiles) {
        this.profiles = profiles;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<BankProfile> profile(long userId) {
        return profiles.findById(userId);
    }

    @Override
    public void saveProfile(long userId, Bank bank, String account, String holder) {
        profiles.save(new BankProfile(userId, bank.bin(), account, holder));
    }

    @Override
    public void removeProfile(long userId) {
        profiles.deleteById(userId);
    }

    @Override
    @Transactional(readOnly = true)
    public byte[] image(BankProfile profile, QrRequest request) {
        return QrImage.png(VietQr.payload(profile.getBankBin(), profile.getAccount(), request.amount(), request.note()), TransferQrConstants.IMAGE_SIZE);
    }
}
