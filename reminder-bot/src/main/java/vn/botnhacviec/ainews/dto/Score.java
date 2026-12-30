package vn.botnhacviec.ainews.dto;

import vn.botnhacviec.ainews.constants.NewsTag;

/** Điểm của một bài, kiểu tin và lý do để trả lời “sao tin này báo ngay”. */
public record Score(int points, NewsTag tag, String reasons) {
}
