package vn.botnhacviec.linkdigest.service;

import vn.botnhacviec.linkdigest.dto.PageResult;

/** Mở một đường link công khai và lấy phần chữ. */
public interface PageFetcher {

    PageResult read(String url);
}
