package vn.botnhacviec.account.service;

import java.util.List;
import java.util.Map;

/** Dữ liệu riêng và phần đóng góp trong dữ liệu dùng chung của các tính năng mới. */
public interface PersonalTableService {

    Map<String, List<Map<String, Object>>> export(long uid);

    /**
     * Xóa mọi dữ liệu riêng. Trong ví chung, quỹ nhóm, danh sách chung thì giữ số liệu cho người khác nhưng bỏ tên.
     */
    void erase(long uid, String name, String replacement);

    /** Vẫn còn dòng dùng chung trỏ tới người này, khi đó phải giữ một hàng tài khoản ẩn danh. */
    boolean stillShared(long uid);
}
