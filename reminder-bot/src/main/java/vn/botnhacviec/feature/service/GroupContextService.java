package vn.botnhacviec.feature.service;

import vn.botnhacviec.feature.constants.FeatureKind;
import vn.botnhacviec.feature.dto.FeatureContext;

import java.util.Optional;

/** Nhóm đang nói dở về tính năng nào. Cả nhóm dùng chung một ngữ cảnh. */
public interface GroupContextService {

    Optional<FeatureContext> current(long workspaceId);

    void open(long workspaceId, FeatureKind kind, String step, String value);

    void close(long workspaceId);
}
