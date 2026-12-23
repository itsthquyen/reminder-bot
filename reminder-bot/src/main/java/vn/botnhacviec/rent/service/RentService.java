package vn.botnhacviec.rent.service;

import vn.botnhacviec.rent.domain.RentMonth;
import vn.botnhacviec.rent.domain.RentPerson;
import vn.botnhacviec.rent.domain.RentRoom;
import vn.botnhacviec.rent.domain.RentShare;
import vn.botnhacviec.rent.dto.RentBill;
import vn.botnhacviec.rent.dto.RentPart;
import vn.botnhacviec.rent.dto.RentTerm;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

/** Phòng đang thuê, số công tơ, người ở và cách chia. month luôn là ngày 1 của tháng. */
public interface RentService {

    /** Phòng dùng gần nhất. */
    Optional<RentRoom> current(long userId);

    /** Lưu phòng theo tên; đã có thì đổi giá. */
    RentRoom save(long userId, String name, long rent);

    void change(RentRoom room, Consumer<RentRoom> change);

    void remove(RentRoom room);

    /** Ghi một điều khoản hoặc số công tơ. month là tháng đang tính. */
    void set(RentRoom room, RentTerm term, LocalDate month);

    List<RentPerson> people(RentRoom room);

    /** Tìm người theo tên, chưa có thì thêm vào phòng. */
    RentPerson person(RentRoom room, String name);

    List<RentMonth> months(RentRoom room);

    RentMonth changeMonth(RentRoom room, LocalDate month, Consumer<RentMonth> change);

    void changeShare(RentRoom room, LocalDate month, RentPerson person, Consumer<RentShare> change);

    RentBill bill(RentRoom room, LocalDate month);

    List<RentPart> parts(RentRoom room, LocalDate month);

    /** Số công tơ điện gần nhất trước tháng này. */
    Integer electricBefore(RentRoom room, LocalDate month);

    /** Ghi phần của từng người chưa đưa vào sổ nợ. Trả về những phần vừa ghi. */
    List<RentPart> recordDebts(RentRoom room, LocalDate month, LocalDate today);

    /** Người này đã đưa tiền; nếu đã ghi nợ thì trừ luôn trong sổ. */
    void paid(RentRoom room, LocalDate month, RentPerson person, LocalDate today);

    /** Nhắc các phòng sắp tới hạn đóng. */
    int remindDue();
}
