package vn.botnhacviec.newswatch.dto;

import vn.botnhacviec.newswatch.constants.NewsTag;

/**
 * Điểm của một chuyện.
 *
 * @param reasons  lý do, để trả lời “sao tin này báo ngay”
 * @param breaking việc đáng kể vừa xảy ra, không phải diễn biến tiếp của việc đã nói nhiều
 */
public record Score(int points, NewsTag tag, String reasons, boolean breaking) {
}
