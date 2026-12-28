package vn.botnhacviec.expense.service;

import vn.botnhacviec.expense.dto.EditableEntry;
import vn.botnhacviec.ledger.dto.EntryPart;
import java.util.List;

/** Các khoản còn sửa được và phần đã tách của chúng. */
public interface EditableEntryService {

    /** Khoản đã tách, đã hoàn tiền hoặc sinh từ hóa đơn thì không sửa trực tiếp. */
    boolean linked(long uid,long id);

    /** Khoản có mã này, hoặc các khoản gần đây khi id là 0. */
    List<EditableEntry> candidates(long uid,long id);

    /** Thay toàn bộ các phần đã tách. */
    void saveParts(long uid,long id,List<EntryPart> items);
}
