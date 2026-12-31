package vn.botnhacviec.note.service.impl;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import vn.botnhacviec.channel.ItemActions;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.common.constants.DateFormats;
import vn.botnhacviec.common.utils.VnFormat;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.language.utils.NoteLanguage;
import vn.botnhacviec.note.client.ClaudeClient;
import vn.botnhacviec.note.config.AiProperties;
import vn.botnhacviec.note.constants.AssistantMessages;
import vn.botnhacviec.note.constants.AssistantPatterns;
import vn.botnhacviec.note.constants.NoteLimits;
import vn.botnhacviec.note.dto.NoteView;
import vn.botnhacviec.note.service.AssistantService;
import vn.botnhacviec.note.service.NoteService;
import vn.botnhacviec.note.utils.ImageTypeDetector;
import vn.botnhacviec.note.utils.NoteSearchRanker;
import vn.botnhacviec.reminder.domain.Reminder;
import vn.botnhacviec.reminder.service.ReminderService;
import vn.botnhacviec.team.dto.MyTask;
import vn.botnhacviec.team.service.TeamService;
import vn.botnhacviec.user.domain.AppUser;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.regex.Matcher;

@Service
public class AssistantServiceImpl implements AssistantService {

    private static final Logger log = LoggerFactory.getLogger(AssistantServiceImpl.class);
    private static final DateTimeFormatter DMY = DateTimeFormatter.ofPattern(DateFormats.DAY);
    private static final int MAX_PHOTOS_PER_ANSWER = 5;
    private static final Duration MEMORY_TTL = Duration.ofMinutes(30);
    private static final int MEMORY_TURNS = 3;

    private final NoteService notes;
    private final ObjectProvider<ClaudeClient> claude;
    private final ReminderService reminders;
    private final TeamService team;
    private final TimeProvider time;
    private final ExecutorService executor;
    private final AiProperties aiSettings;
    private record Session(Long uid,String scope) {}
    private final Map<Session, Memory> memory = new ConcurrentHashMap<>();

    private record Memory(Deque<String[]> turns, Instant updated) {
    }

    public AssistantServiceImpl(NoteService notes, ObjectProvider<ClaudeClient> claude, ReminderService reminders,
                            TeamService team, TimeProvider time,
                            @Qualifier("messageExecutor") ExecutorService executor, AiProperties aiSettings) {
        this.notes = notes;
        this.claude = claude;
        this.reminders = reminders;
        this.team = team;
        this.time = time;
        this.executor = executor;
        this.aiSettings = aiSettings;
    }

    @Override
    public boolean aiEnabled() {
        return ai() != null;
    }

    /** AI đang dùng được cho ghi chú, hoặc null. Phải bật riêng vì phần này gửi cả sổ ghi chú đi. */
    private ClaudeClient ai() {
        ClaudeClient c = aiSettings.notes() ? claude.getIfAvailable() : null;
        return c != null && c.available() ? c : null;
    }

    @Override
    public OutgoingMessage saveText(AppUser user, String text, Out out) {
        if (text == null || text.isBlank()) {
            return OutgoingMessage.of(AssistantMessages.BAN_MUON_LUU_GI_VI);
        }
        NoteView n = notes.saveText(user.getId(), text.strip());
        out.focusNotes(List.of(n.id()));
        if (ChatLanguage.password(text)) {
            return ItemActions.note(AssistantMessages.DA_LUU_GHI_CHU_BAN.formatted(n.id()), n.id());
        }
        return ItemActions.note(AssistantMessages.DA_LUU_GHI_CHU_SAU.formatted(n.id(),
                (aiEnabled() ? ", vd: \"" + sampleQuestion(text) + "\"" : AssistantMessages.TIM_BANG_TU_KHOA)), n.id());
    }

    @Override
    public void savePhoto(AppUser user, String channel, String photoRef, byte[] bytes, String caption, Out out) {
        String type = bytes == null ? null : ImageTypeDetector.mediaType(bytes);
        if (bytes != null && type == null) {
            out.send(OutgoingMessage.of(AssistantMessages.MINH_KHONG_NHAN_RA_DINH));
            return;
        }
        NoteView n = notes.savePhoto(user.getId(), caption, channel, photoRef, bytes, type);
        out.focusNotes(List.of(n.id()));
        ClaudeClient ai = ai();
        if (ai == null || bytes == null || ChatLanguage.sensitive(caption)) {
            out.send(ItemActions.note(AssistantMessages.DA_LUU_ANH.formatted(n.id(),
                    (caption == null || caption.isBlank() ? AssistantMessages.MEO_GUI_ANH_KEM_CHU
                    : " (" + caption.strip() + ").")), n.id()));
            return;
        }
        out.send(ItemActions.note(AssistantMessages.DA_LUU_ANH_MINH_DANG.formatted(n.id()), n.id()));
        executor.submit(() -> {
            try {
                Optional<String> text = ai.describeImage(bytes, type, caption);
                if (text.isPresent()) {
                    notes.setAiText(n.id(), text.get());
                    out.send(OutgoingMessage.of(AssistantMessages.ANH_MINH_DOC_DUOC.formatted(n.id(), text.get())));
                } else {
                    out.send(OutgoingMessage.of(AssistantMessages.ANH_DA_LUU_NHUNG_MINH.formatted(n.id())));
                }
            } catch (RuntimeException e) {
                log.warn("Đọc ảnh #{} lỗi: {}", n.id(), e.getMessage());
                out.send(OutgoingMessage.of(AssistantMessages.ANH_DA_LUU_LUC_NAY.formatted(n.id())));
            }
        });
    }

    @Override
    public void list(AppUser user, Out out, int offset) {
        List<NoteView> all = notes.all(user.getId());
        if (all.isEmpty() || offset >= all.size()) {
            out.send(OutgoingMessage.of(all.isEmpty() ? AssistantMessages.BAN_CHUA_LUU_GHI_CHU : AssistantMessages.KHONG_CON_GHI_CHU_GO));
            return;
        }
        // Gộp cả danh sách vào một tin; mỗi ghi chú có một hàng nút riêng.
        StringBuilder text = new StringBuilder(AssistantMessages.GHI_CHU_CUA_BAN.formatted(all.size()));
        List<List<OutgoingMessage.Button>> buttons = new ArrayList<>();
        List<Long> shown = new ArrayList<>();
        int end = offset;
        for (; end < all.size() && shown.size() < NoteLimits.NOTES_PER_PAGE; end++) {
            NoteView n = all.get(end);
            String body = ChatLanguage.password(n.fullText()) ? AssistantMessages.MAT_KHAU_DA_AN : preview(n, NoteLimits.LIST_PREVIEW);
            String entry = "\n\n" + (n.isPhoto() ? AssistantMessages.PHOTO_MARK : AssistantMessages.NOTE_MARK) + n.id()
                    + " (" + date(n.createdAt(), user.zone()) + ")\n" + body;
            if (!shown.isEmpty() && text.length() + entry.length() > NoteLimits.MAX_LIST_REPLY) break;
            text.append(entry);
            shown.add(n.id());
            buttons.add(ItemActions.note("", n.id()).buttons().getFirst().stream()
                    .map(b -> new OutgoingMessage.Button(b.label() + " #" + n.id(), b.data())).toList());
        }
        if (end < all.size()) buttons.add(List.of(new OutgoingMessage.Button(AssistantMessages.XEM_THEM, "more:note:" + end)));
        out.focusNotes(shown);
        out.send(new OutgoingMessage(text.toString(), buttons));
    }

    @Override
    public boolean search(AppUser user, String query, Out out) {
        List<NoteView> hits = notes.lookup(user.getId(),user.zone(),query,NoteLimits.SEARCH_RESULTS);
        out.focusNotes(hits.stream().map(NoteView::id).toList());
        if (hits.isEmpty()) {
            return false;
        }
        int shown = 0;
        boolean broad=NoteLanguage.recall(query) && NoteLanguage.topic(query).isBlank();
        for (NoteView n : hits) {
            String header = shown++ == 0 ? AssistantMessages.TIM_THAY_GHI_CHU.formatted(hits.size()) : "";
            String body = hits.size()==1 && n.content()!=null ? n.content() : preview(n,NoteLimits.SEARCH_PREVIEW);
            if(body.length()>NoteLimits.MAX_REPLY) body=body.substring(0,NoteLimits.MAX_REPLY)+"…";
            if ((ChatLanguage.sensitive(n.fullText()) && broad) || (ChatLanguage.password(n.fullText())
                    && !ChatLanguage.password(query) && !AssistantPatterns.WIFI_MANG.matcher(ChatLanguage.terms(query)).matches())) {
                out.send(ItemActions.note(AssistantMessages.DA_AN_NOI_DUNG_NHAY.formatted(header, n.id()),n.id()));
                continue;
            }
            out.send(ItemActions.note(header + (n.isPhoto() ? AssistantMessages.PHOTO_MARK : AssistantMessages.NOTE_MARK) + n.id()
                    + " (" + date(n.createdAt(), user.zone()) + ")\n" + body, n.id()));
            if (n.isPhoto()) out.sendPhoto(n, AssistantMessages.ANH.formatted(n.id(), caption(n)));
        }
        return true;
    }

    @Override
    public boolean answer(AppUser user, String question, Out out) {
        if (ChatLanguage.sensitive(question) || NoteSearchRanker.hasField(question) || NoteLanguage.recall(question) &&
                (!aiEnabled() || NoteLanguage.newest(question) || !NoteLanguage.period(question).isEmpty()
                        || !NoteLanguage.topic(question).isBlank()))
            return search(user, question, out);
        List<NoteView> all = notes.all(user.getId());
        ClaudeClient ai = ai();
        if (ai != null) {
            try {
                Optional<String> a = ai.answer(systemPrompt(user), knowledge(user, all, question),
                        conversation(new Session(user.getId(),out.scope())), question);
                if (a.isPresent()) {
                    deliver(user, a.get(), all, out);
                    if(!ChatLanguage.sensitive(a.get())) remember(new Session(user.getId(),out.scope()), question, a.get());
                } else {
                    out.send(OutgoingMessage.of(AssistantMessages.XIN_LOI_MINH_KHONG_TRA));
                }
                return true;
            } catch (RuntimeException e) {
                log.warn("Hỏi AI lỗi, chuyển sang tìm từ khóa: {}", e.getMessage());
            }
        }
        return search(user, question, out);
    }

    @Override
    public void deliver(AppUser user, String answer, List<NoteView> all, Out out) {
        Map<Long, NoteView> byId = new LinkedHashMap<>();
        all.forEach(n -> byId.put(n.id(), n));
        Set<Long> photos = new LinkedHashSet<>();
        Matcher m = AssistantPatterns.PHOTO_MARKER.matcher(answer);
        while (m.find()) {
            photos.add(Long.parseLong(m.group(1)));
        }
        String text = AssistantPatterns.EXTRA_BLANK_LINES.matcher(AssistantPatterns.PHOTO_MARKER.matcher(answer).replaceAll("")).replaceAll("\n\n").strip();
        if (!text.isEmpty()) {
            out.send(OutgoingMessage.of(text));
        }
        photos.stream().map(byId::get).filter(n -> n != null && n.isPhoto()).limit(MAX_PHOTOS_PER_ANSWER)
                .forEach(n -> out.sendPhoto(n, AssistantMessages.ANH_2.formatted(n.id(), date(n.createdAt(), user.zone()))));
    }

    private String systemPrompt(AppUser user) {
        LocalDateTime now = time.nowIn(user.zone());
        String name = user.getDisplayName() == null ? AssistantMessages.NGUOI_DUNG : user.getDisplayName();
        return AssistantMessages.BAN_LA_TRO_LY_CA
                .formatted(name, VnFormat.dayName(now.getDayOfWeek()), now.format(DMY), VnFormat.time(now.toLocalTime()));
    }

    private String knowledge(AppUser user, List<NoteView> all, String question) {
        all = all.stream().filter(n -> !ChatLanguage.sensitive(n.fullText())).toList();
        ZoneId zone = user.zone();
        int max = aiSettings.maxNotesInContext();
        List<NoteView> chosen = all;
        if (all.size() > max) {
            // Quá nhiều: lấy ghi chú khớp từ khóa + ghi chú mới nhất
            Set<NoteView> pick = new LinkedHashSet<>(notes.search(all, question, max / 2));
            for (NoteView n : all) {
                if (pick.size() >= max) {
                    break;
                }
                pick.add(n);
            }
            chosen = new ArrayList<>(pick);
        }
        StringBuilder sb = new StringBuilder(AssistantMessages.DU_LIEU_CUA_NGUOI_DUNG.formatted(chosen.size()));
        if (chosen.isEmpty()) {
            sb.append(AssistantMessages.CHUA_CO);
        }
        for (NoteView n : chosen) {
            sb.append('#').append(n.id()).append(" | ").append(date(n.createdAt(), zone)).append(" | ")
                    .append(n.isPhoto() ? AssistantMessages.ANH_3 : AssistantMessages.GHI_CHU);
            if (n.content() != null) {
                sb.append(" | ").append(n.isPhoto() ? AssistantMessages.CHU_THICH : "").append(n.content().replace('\n', ' '));
            }
            if (n.aiText() != null) {
                sb.append(AssistantMessages.NOI_DUNG_ANH).append(n.aiText().replace('\n', ' '));
            }
            sb.append('\n');
        }
        LocalDate today = time.nowIn(zone).toLocalDate();
        List<Reminder> upcoming = reminders.upcoming(user.getId());
        sb.append(AssistantMessages.LICH_NHAC_SAP_TOI).append(upcoming.size()).append(") ---\n");
        upcoming.stream().filter(r->!ChatLanguage.sensitive(r.getContent()) && r.getDebtId()==null).limit(NoteLimits.CONTEXT_ITEMS).forEach(r -> sb.append("- ")
                .append(VnFormat.when(LocalDateTime.ofInstant(r.getEventAt(), zone), today)).append(": ")
                .append(r.getContent()).append(r.isRecurring() ? AssistantMessages.LAP_LAI : "").append('\n'));
        List<MyTask> tasks = team.openTasksOf(user.getId());
        sb.append(AssistantMessages.VIEC_NHOM_DANG_CHO).append(tasks.size()).append(") ---\n");
        tasks.stream().filter(t->!ChatLanguage.sensitive(t.task().getTitle())).limit(NoteLimits.CONTEXT_ITEMS)
                .forEach(t -> sb.append("- #").append(t.task().getId()).append(' ')
                .append(t.task().getTitle()).append(AssistantMessages.NHOM).append(t.workspaceName()).append(']')
                .append(t.task().getDeadline() == null ? ""
                        : AssistantMessages.HAN.formatted(VnFormat.when(LocalDateTime.ofInstant(t.task().getDeadline(), zone), today)))
                .append('\n'));
        return sb.toString();
    }

    // ------------------------------------------------------------------ nhớ vài lượt gần nhất

    private void remember(Session session, String q, String a) {
        memory.compute(session, (k, m) -> {
            Deque<String[]> turns = m == null || m.updated().plus(MEMORY_TTL).isBefore(time.now())
                    ? new ArrayDeque<>() : new ArrayDeque<>(m.turns());
            turns.addLast(new String[]{q, a.length() > NoteLimits.MAX_REMEMBERED_ANSWER ? a.substring(0, NoteLimits.MAX_REMEMBERED_ANSWER) : a});
            while (turns.size() > MEMORY_TURNS) {
                turns.removeFirst();
            }
            return new Memory(turns, time.now());
        });
    }

    @Override
    public void clearMemory(Long uid) {
        memory.keySet().removeIf(key->key.uid().equals(uid));
    }

    private String conversation(Session session) {
        Memory m = memory.get(session);
        if (m == null || m.updated().plus(MEMORY_TTL).isBefore(time.now())) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (String[] t : m.turns()) {
            sb.append(AssistantMessages.NGUOI_DUNG_2).append(t[0]).append(AssistantMessages.TRO_LY).append(t[1]).append('\n');
        }
        return sb.toString();
    }

    // ------------------------------------------------------------------ tiện ích

    private static String date(Instant i, ZoneId zone) {
        return LocalDateTime.ofInstant(i, zone).format(DMY);
    }

    private static String preview(NoteView n, int max) {
        String s = n.content() != null ? n.content() : n.aiText() != null ? n.aiText() : AssistantMessages.ANH_KHONG_CHU_THICH;
        s = s.replace('\n', ' ').strip();
        return s.length() > max ? s.substring(0, max) + "…" : s;
    }

    private static String caption(NoteView n) {
        return n.content() == null ? "" : ": " + (n.content().length() > NoteLimits.CONTEXT_PREVIEW
                ? n.content().substring(0, NoteLimits.CONTEXT_PREVIEW) : n.content());
    }

    private static String sampleQuestion(String text) {
        String t = text.strip();
        int is = t.toLowerCase().indexOf(AssistantMessages.LA);
        return is > 0 ? AssistantMessages.LA_GI.formatted(t.substring(0, is)) : t.split("\\s+")[0] + "…?";
    }
}
