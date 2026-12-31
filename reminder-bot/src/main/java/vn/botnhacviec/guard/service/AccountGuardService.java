package vn.botnhacviec.guard.service;

import vn.botnhacviec.channel.IncomingMessage;

import java.security.*;
import java.util.*;

public interface AccountGuardService {

    long now();

    long quota();

    int messageLimit();

    // Giới hạn trượt trong một tiến trình. Chỉ cảnh báo ở lần vượt đầu tiên.
    int take(String key, int max);

    int inbound(IncomingMessage msg);

    boolean suspended(long id);

    boolean admin(long id);

    /** Các tài khoản quản lý bot, để gửi góp ý và cảnh báo. */
    List<Long> admins();

    boolean hasPassword(long id);

    boolean protectedByPin(long id);

    boolean unlocked(long id, String hash);

    boolean chatLocked(long id);

    long usage(long uid);

    void queueDeletion(String path);

    void cleanupIfRollback(String path);

    void lockRow(long id);

    void lock(long uid);

    // Lỗi xác thực vẫn phải ghi số lần thử vào DB.
    void verify(long uid, String pin, boolean required);

    void setPin(long uid,String current,String next,String session);

    void unlock(long uid,String hash);

    void unlockChat(long uid,String channel);

    void suspend(long actor,long id, boolean value);

    /** Chỉ chủ bot đã đặt PIN mới dùng được phần quản trị. */
    void requireAdmin(long userId);
}
