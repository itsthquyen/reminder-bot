package vn.botnhacviec.planner.service;

import vn.botnhacviec.user.dto.UserContext;
import vn.botnhacviec.user.domain.Workspace;

public interface PlannerService {
    String answer(UserContext user, Workspace group, String chat, String input);
}
