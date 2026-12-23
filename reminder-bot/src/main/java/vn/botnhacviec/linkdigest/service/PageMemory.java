package vn.botnhacviec.linkdigest.service;

import vn.botnhacviec.linkdigest.dto.PageContent;

import java.util.Optional;

/** Nhớ tạm trang vừa đọc của từng người để trả lời câu hỏi tiếp. Chỉ nằm trong bộ nhớ, không ghi xuống đĩa. */
public interface PageMemory {

    void remember(long accountId, PageContent page);

    Optional<PageContent> recall(long accountId, String url);
}
