package vn.botnhacviec.account.repository;

import java.io.*;
import java.time.*;
import java.util.*;
import java.util.zip.*;

/** Truy vấn cơ sở dữ liệu của PersonalDataService. */
public interface PersonalDataRepository {

    List<Map<String,Object>> findPersonalDocumentByUserId(long uid);

    List<String> findMediaPathOfNoteByUserIdAndMediaPath(long uid);

    int deleteDeliveryLogByUserId(long uid);

    int deletePendingChoiceByUserId(long uid);

    int deleteShareLinkByCreatedBy(long uid);

    int deleteWhereByUserId(String table, long uid);

    int updateTaskAssigneeIdByAssigneeId(long uid);

    List<Long> findWorkspaceByOwnerId(long uid);

    List<Long> findUserIdOfWorkspaceMemberByWorkspaceId(long ws);

    int updateWorkspaceOwnerIdById(long owner, long ws);

    int updateWorkspaceMemberRoleByWorkspaceIdAndUserId(long ws, long owner);

    int deleteShareLinkByWorkspaceId(long ws);

    int deleteWorkspaceChatByWorkspaceId(long ws);

    int deleteTaskByWorkspaceId(long ws);

    int deleteWorkspaceById(long ws);

    Long countTaskByCreatedBy(long uid);

    String findDisplayName(long uid);

    int deleteAppUserById(long uid);

    /** Mọi bảng có dữ liệu của người dùng, theo tên mục trong file xuất. */
    Map<String,List<Map<String,Object>>> exportRows(long uid);

    /** Giữ hàng tài khoản khi còn việc nhóm trỏ tới, nhưng xóa mọi thông tin riêng. */
    void anonymizeUser(long uid, String replacementName);
}
