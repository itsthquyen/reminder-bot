package vn.botnhacviec.conversation.service;

import vn.botnhacviec.channel.ChannelAdapter;
import vn.botnhacviec.channel.IncomingMessage;
import vn.botnhacviec.team.service.TeamService.ChangeOutcome;
import vn.botnhacviec.user.domain.AppUser;

/** Xử lý bấm nút (hoặc trả lời số trên Zalo), dùng chung cho chat riêng và chat nhóm. */
public interface ReminderButtonService {

    void handle(IncomingMessage msg, ChannelAdapter adapter, AppUser user);

    /** Hoàn thành việc nhóm và báo vào nhóm (trừ khi người dùng bấm ngay trong nhóm đó — tin đã được sửa). */
    ChangeOutcome completeTask(long taskId, AppUser user, IncomingMessage msg);
}
