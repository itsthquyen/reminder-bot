package vn.botnhacviec.messagedraft.service;

import vn.botnhacviec.messagedraft.dto.Draft;

/** Viết tin từ mẫu có sẵn. */
public interface DraftWriter {

    String write(Draft draft);

    /** Số mẫu có cho loại tin và giọng này. */
    int variants(Draft draft);
}
