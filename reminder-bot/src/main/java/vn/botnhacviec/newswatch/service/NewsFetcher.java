package vn.botnhacviec.newswatch.service;

import vn.botnhacviec.newswatch.dto.FetchedPage;

/** Tải một địa chỉ của nguồn tin. Không bao giờ ném lỗi. */
public interface NewsFetcher {

    /** etag và lastModified của lần trước, null nếu chưa có; trang không đổi thì khỏi tải lại. */
    FetchedPage fetch(String url, String etag, String lastModified);
}
