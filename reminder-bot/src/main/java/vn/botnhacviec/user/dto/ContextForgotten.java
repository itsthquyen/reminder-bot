package vn.botnhacviec.user.dto;

import java.util.List;

/**
 * Người dùng muốn bot quên những gì đang nói dở. Gói nào giữ ngữ cảnh trong bộ nhớ thì tự nghe và xóa phần mình.
 *
 * @param accountIds các tài khoản chat của người đó
 */
public record ContextForgotten(long userId, List<Long> accountIds) {
}
