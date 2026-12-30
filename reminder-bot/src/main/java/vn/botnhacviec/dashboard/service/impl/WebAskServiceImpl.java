package vn.botnhacviec.dashboard.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.common.exception.ApiException;
import vn.botnhacviec.dashboard.constants.DashboardMessages;
import vn.botnhacviec.dashboard.dto.AskResultDto;
import vn.botnhacviec.dashboard.service.WebAskService;
import vn.botnhacviec.dashboard.service.WebUserService;
import vn.botnhacviec.expense.service.ExpenseReportService;
import vn.botnhacviec.language.utils.NoteLanguage;
import vn.botnhacviec.note.dto.NoteView;
import vn.botnhacviec.note.service.AssistantService;
import java.util.ArrayList;
import java.util.List;

@Service
public class WebAskServiceImpl implements WebAskService {

    private final AssistantService assistant;
    private final ExpenseReportService expenseReportService;
    private final WebUserService webUsers;

    public WebAskServiceImpl(AssistantService assistant, ExpenseReportService expenseReportService, WebUserService webUsers) {
        this.assistant = assistant;
        this.expenseReportService = expenseReportService;
        this.webUsers = webUsers;
    }

    @Override
    public AskResultDto ask(long uid, String question,String session) {
        if (question == null || question.isBlank()) {
            throw ApiException.badRequest(DashboardMessages.BAN_MUON_HOI_GI);
        }
        List<String> texts = new ArrayList<>();
        List<Long> photos = new ArrayList<>();
        if(!NoteLanguage.recall(question) && !NoteLanguage.fieldQuestion(question)) {
            var finance=expenseReportService.webAsk(webUsers.user(uid),session,question.strip());
            if(finance.isPresent()) return new AskResultDto(List.of(finance.get()),List.of());
        }
        boolean answered = assistant.answer(webUsers.user(uid), question.strip(), new AssistantService.Out() {
            @Override
            public String scope() { return "web-"+session; }
            @Override
            public void send(OutgoingMessage m) {
                texts.add(m.plainText());
            }

            @Override
            public void sendPhoto(NoteView note, String caption) {
                photos.add(note.id());
            }
        });
        if (!answered) {
            texts.add(assistant.aiEnabled() ? DashboardMessages.MINH_KHONG_TRA_LOI_DUOC
                    : DashboardMessages.MINH_KHONG_THAY_GHI_CHU);
        }
        return new AskResultDto(texts, photos);
    }
}
