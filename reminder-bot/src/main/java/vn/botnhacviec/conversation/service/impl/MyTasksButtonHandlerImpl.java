package vn.botnhacviec.conversation.service.impl;

import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Service;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.conversation.dto.ButtonOutcome;
import vn.botnhacviec.conversation.dto.ButtonPress;
import vn.botnhacviec.conversation.service.ButtonHandler;
import vn.botnhacviec.team.service.TeamService;
import vn.botnhacviec.team.utils.TeamReplyBuilder;

/** Nút Việc của tôi dưới bảng tiến độ nhóm: chỉ người bấm thấy câu trả lời. */
@Service
@Order(1)
public class MyTasksButtonHandlerImpl implements ButtonHandler {

    private final TeamService team;
    private final TimeProvider time;

    public MyTasksButtonHandlerImpl(TeamService team, TimeProvider time) {
        this.team = team;
        this.time = time;
    }

    @Override
    public ButtonOutcome press(ButtonPress press) {
        if (!press.data().equals(TeamService.MINE_BUTTON)) return ButtonOutcome.NOT_MINE;
        var user = press.ctx().user();
        var mine = TeamReplyBuilder.myTasks(team.openTasksOf(user.getId()), user.zone(), time.nowIn(user.zone()).toLocalDate(), time.now());
        press.adapter().whisper(press.msg(), mine.text());
        return ButtonOutcome.DONE;
    }
}
