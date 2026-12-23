package vn.botnhacviec.feature.service;

import vn.botnhacviec.feature.constants.FeatureKind;
import vn.botnhacviec.feature.dto.FeatureContext;

import java.util.Optional;

/** Nhớ tính năng đang nói dở, tự quên sau 15 phút. */
public interface FeatureContextService {

    Optional<FeatureContext> current(long accountId);

    void open(long accountId, FeatureKind kind, String step, String value);

    default void open(long accountId, FeatureKind kind) {
        open(accountId, kind, "", "");
    }

    void close(long accountId);
}
