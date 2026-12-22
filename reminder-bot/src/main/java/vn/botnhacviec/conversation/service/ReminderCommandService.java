package vn.botnhacviec.conversation.service;

import vn.botnhacviec.channel.IncomingMessage;
import vn.botnhacviec.conversation.dto.ChatReply;
import vn.botnhacviec.language.dto.ParseResult;
import vn.botnhacviec.note.service.AssistantService;
import vn.botnhacviec.user.domain.AppUser;
import vn.botnhacviec.user.dto.UserContext;

import java.time.LocalDate;

public interface ReminderCommandService {

    void listReminders(AppUser user, AssistantService.Out out, int offset);

    boolean answerSchedule(UserContext ctx, String text, ChatReply reply);

    void createReminder(UserContext ctx,String text,ChatReply reply,Long debtId);

    void saveReminder(UserContext ctx,ParseResult parsed,String text,ChatReply reply,Long debtId);

    void delete(UserContext ctx, String arg, ChatReply reply);

    void edit(AppUser user, String arg, ChatReply reply);

    void completeTask(UserContext ctx, String arg, ChatReply reply, IncomingMessage msg);

    LocalDate today(AppUser user);
}
