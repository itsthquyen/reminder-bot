package vn.botnhacviec.ledger.repository;

import vn.botnhacviec.ledger.dto.EntryPart;

import java.util.List;
import java.util.Map;

public interface EntryPartRepository {

    /** Mã khoản → các phần đã tách, theo thứ tự lúc tách. */
    Map<Long, List<EntryPart>> partsOf(long uid);
}
