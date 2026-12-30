package vn.botnhacviec.newswatch.dto;

/** Lần đọc gần nhất của một nguồn, các mốc là giây UTC. */
public record SourceState(String source, String etag, String lastModified, long nextAt, int failures, long okAt, long freshAt, boolean warned) {
}
