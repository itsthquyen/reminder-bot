package vn.botnhacviec.rent.dto;

import vn.botnhacviec.rent.domain.RentPerson;
import vn.botnhacviec.rent.domain.RentShare;

/**
 * Phần tiền của một người.
 *
 * @param person null là chính người dùng, hoặc người chưa biết tên
 * @param share  null là chia đều, chưa đưa tiền
 */
public record RentPart(RentPerson person, String name, RentShare share, long amount) {

    public boolean paid() {
        return share != null && share.getPaidOn() != null;
    }
}
