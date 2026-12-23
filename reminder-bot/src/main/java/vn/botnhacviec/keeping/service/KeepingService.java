package vn.botnhacviec.keeping.service;

import vn.botnhacviec.keeping.domain.KeptItem;

import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

/** Nhớ món đồ nào để ở đâu. Mỗi món có một ghi chú đi kèm để phần tìm chung vẫn thấy. */
public interface KeepingService {

    /** Mới nhất trước. */
    List<KeptItem> all(long userId);

    Optional<KeptItem> find(long userId, long id);

    /** Tìm theo tên, kể cả tên gọi khác như passport và hộ chiếu. Rỗng nếu không chắc. */
    Optional<KeptItem> named(long userId, String mention);

    KeptItem add(long userId, String item, String place);

    KeptItem move(KeptItem item, String place);

    KeptItem change(KeptItem item, Consumer<KeptItem> change);

    void remove(KeptItem item);
}
