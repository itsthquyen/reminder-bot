package vn.botnhacviec.newswatch.dto;

/** Kết quả tải một địa chỉ. unchanged là trang báo không có gì mới từ lần trước. */
public record FetchedPage(boolean ok, boolean unchanged, byte[] body, String etag, String lastModified) {

    public static final FetchedPage FAILED = new FetchedPage(false, false, new byte[0], null, null);
}
