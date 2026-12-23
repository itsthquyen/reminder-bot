package vn.botnhacviec.note.dto;

import java.time.Instant;

public record NoteDeletionTarget(boolean photo, Instant updatedAt) {}
