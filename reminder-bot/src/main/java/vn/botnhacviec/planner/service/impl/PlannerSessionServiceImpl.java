package vn.botnhacviec.planner.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.planner.domain.PlannerForm;
import vn.botnhacviec.planner.domain.Turn;
import vn.botnhacviec.planner.dto.PlannerOption;
import vn.botnhacviec.planner.dto.SpokenSession;
import vn.botnhacviec.planner.repository.PlannerBoardRepository;
import vn.botnhacviec.planner.service.PlannerSessionService;
import vn.botnhacviec.user.domain.Workspace;
import vn.botnhacviec.user.dto.UserContext;
import vn.botnhacviec.user.repository.WorkspaceMemberRepository;
import vn.botnhacviec.user.repository.WorkspaceRepository;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import static vn.botnhacviec.planner.constants.PlannerServiceImplText.KHONG_CO_QUYEN_NHOM;
import static vn.botnhacviec.planner.constants.PlannerTalkText.*;
import static vn.botnhacviec.planner.utils.PlannerInput.check;

@Service
public class PlannerSessionServiceImpl implements PlannerSessionService {

    private static final String KIND = "form";
    private static final int MAX_GROUPS = 8;

    private final PlannerBoardRepository store;
    private final WorkspaceRepository workspaces;
    private final WorkspaceMemberRepository members;
    private final TimeProvider clock;

    public PlannerSessionServiceImpl(PlannerBoardRepository store, WorkspaceRepository workspaces, WorkspaceMemberRepository members, TimeProvider clock) {
        this.store = store;
        this.workspaces = workspaces;
        this.members = members;
        this.clock = clock;
    }

    @Override
    public void leave(UserContext user, Workspace group) {
        store.forget(user.account().getId(), new SpokenSession(user, group, "").here(), KIND);
    }

    @Override
    public List<PlannerOption> groups(SpokenSession place) {
        return members.findByUserId(place.user().user().getId()).stream().map(m -> m.getWorkspaceId())
                .filter(id -> !store.role(id, place.user().user().getId()).isEmpty()).sorted(Comparator.reverseOrder()).limit(MAX_GROUPS)
                .map(id -> new PlannerOption(workspaces.findById(id).map(Workspace::getName).orElse(GROUP), String.valueOf(id))).toList();
    }

    @Override
    public Optional<PlannerForm> form(SpokenSession place) {
        return store.kept(place.account(), place.here(), KIND, clock.now(), PlannerForm.class)
                .filter(f -> f.user() == place.user().user().getId() && f.chat().equals(place.chat()));
    }

    @Override
    public Turn turn(SpokenSession place, long scope) {
        Workspace ws = scope == 0 ? place.group() == null ? place.user().personal() : place.group() : workspaces.findById(scope).orElseThrow();
        var t = new Turn(place.user(), ws, store.lock(ws.getId()).board(), clock.now(), "");
        t.privateChannel = place.group() == null;
        if (t.group) {
            String role = store.role(t.ws, t.uid);
            check(!role.isEmpty(), KHONG_CO_QUYEN_NHOM);
            t.join(role);
        }
        return t;
    }
}
