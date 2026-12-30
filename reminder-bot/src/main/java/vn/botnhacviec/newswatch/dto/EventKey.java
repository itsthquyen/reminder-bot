package vn.botnhacviec.newswatch.dto;

import vn.botnhacviec.newswatch.constants.NewsEvent;

import java.util.Set;

/**
 * Dấu vân tay của một tiêu đề: chuyện gì xảy ra, ở đâu, với ai.
 *
 * @param places     mã nước, tổ chức, hãng; giống nhau cho bài tiếng Việt và tiếng Anh
 * @param names      tên riêng nước ngoài viết như nhau ở hai tiếng
 * @param pairs      cặp tiếng viết hoa liền nhau như “Đà Nẵng”, chỉ lấy tên Việt không có trong bảng, để phân biệt nơi này với nơi khác
 * @param vietnamese tiêu đề tiếng Việt
 */
public record EventKey(Set<String> places, Set<String> names, Set<String> pairs, Set<NewsEvent> events, boolean vietnamese) {
}
