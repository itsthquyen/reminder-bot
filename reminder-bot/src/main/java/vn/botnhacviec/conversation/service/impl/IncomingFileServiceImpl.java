package vn.botnhacviec.conversation.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.channel.ChannelAdapter;
import vn.botnhacviec.channel.IncomingMessage;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.common.constants.TalkTimeouts;
import vn.botnhacviec.common.exception.ApiException;
import vn.botnhacviec.conversation.constants.ConversationMessages;
import vn.botnhacviec.conversation.constants.ConversationPatterns;
import vn.botnhacviec.conversation.dto.PhotoReplyWithReceipt;
import vn.botnhacviec.conversation.dto.ReceivedFile;
import vn.botnhacviec.conversation.service.IncomingFileService;
import vn.botnhacviec.conversation.service.MediaDraftService;
import vn.botnhacviec.feature.dto.FeatureResult;
import vn.botnhacviec.feature.service.FeatureRouterService;
import vn.botnhacviec.focus.constants.FocusSlot;
import vn.botnhacviec.focus.service.ConversationFocusService;
import vn.botnhacviec.guard.service.AccountGuardService;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.messaging.dto.ChatReply;
import vn.botnhacviec.messaging.utils.ReplyBuilder;
import vn.botnhacviec.note.service.AssistantService;
import vn.botnhacviec.personalfile.service.PersonalFileService;
import vn.botnhacviec.user.dto.UserContext;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Optional;

@Service
public class IncomingFileServiceImpl implements IncomingFileService {

    private static final String VOICE = "voice:";
    private static final String FILE = "file:";
    private static final String OCR = "/ocr ";

    private final PersonalFileService files;
    private final MediaDraftService drafts;
    private final AssistantService assistant;
    private final FeatureRouterService features;
    private final AccountGuardService guard;
    private final ConversationFocusService focus;
    private final TimeProvider time;

    public IncomingFileServiceImpl(PersonalFileService files, MediaDraftService drafts, AssistantService assistant,
            FeatureRouterService features, AccountGuardService guard, ConversationFocusService focus, TimeProvider time) {
        this.files = files;
        this.drafts = drafts;
        this.assistant = assistant;
        this.features = features;
        this.guard = guard;
        this.focus = focus;
        this.time = time;
    }

    @Override
    public ReceivedFile receive(UserContext context, IncomingMessage message, ChatReply reply, ChannelAdapter adapter, AssistantService.Out out) {
        String ref = message.photoRef();
        String caption = message.text() == null ? "" : ChatLanguage.fold(message.text());
        try {
            if (ref.startsWith(VOICE)) return voice(context, ref.substring(VOICE.length()).split(":")[0], reply, adapter);
            if (ref.startsWith(FILE)) return document(context, message, reply, adapter);
            return ConversationPatterns.OCR_THU_CHI_DOC.matcher(caption).matches() ? receipt(context, ref, caption, reply, adapter)
                    : photo(context, message, reply, adapter, out);
        } catch (ApiException e) {
            reply.send(ReplyBuilder.text(e.getMessage()));
            return ReceivedFile.DONE;
        }
    }

    /** Tải tệp; không tải được thì báo rồi trả rỗng. */
    private static Optional<byte[]> download(String ref, ChatReply reply, ChannelAdapter adapter, String failed) {
        var data = adapter.downloadPhoto(ref).filter(d -> d.length > 0);
        if (data.isEmpty()) reply.send(ReplyBuilder.text(failed));
        return data;
    }

    private boolean locked(UserContext context) {
        return guard.chatLocked(context.account().getId());
    }

    private Optional<FeatureResult> wanted(UserContext context, IncomingMessage message, String name, byte[] data) {
        return locked(context) ? Optional.empty() : features.receive(context, message.text(), name, data);
    }

    private ReceivedFile voice(UserContext context, String ref, ChatReply reply, ChannelAdapter adapter) {
        var data = download(ref, reply, adapter, ConversationMessages.KHONG_TAI_DUOC_TEP);
        if (data.isEmpty()) return ReceivedFile.DONE;
        String text = files.recognize(true, data.get()).text();
        return locked(context) ? ReceivedFile.DONE : new ReceivedFile(null, text);
    }

    private ReceivedFile receipt(UserContext context, String ref, String caption, ChatReply reply, ChannelAdapter adapter) {
        var data = download(ref, reply, adapter, ConversationMessages.KHONG_TAI_DUOC_TEP);
        if (data.isEmpty()) return ReceivedFile.DONE;
        String text = files.recognize(false, data.get()).text();
        String direction = caption.startsWith(OCR) ? caption.substring(OCR.length()) : "";
        if (!locked(context)) reply.send(drafts.recognized(context.user(), context.account().getId(), false, text, direction));
        return ReceivedFile.DONE;
    }

    /** file:tên mã hóa base64:mã tệp phía nền tảng. */
    private ReceivedFile document(UserContext context, IncomingMessage message, ChatReply reply, ChannelAdapter adapter) {
        String[] parts = message.photoRef().split(":", 3);
        var data = download(parts[2], reply, adapter, ConversationMessages.KHONG_TAI_DUOC_TEP);
        if (data.isEmpty()) return ReceivedFile.DONE;
        String name = new String(Base64.getUrlDecoder().decode(parts[1]), StandardCharsets.UTF_8);
        var feature = wanted(context, message, name, data.get());
        if (feature.isPresent()) return new ReceivedFile(feature.get(), null);
        var saved = files.store(context.user().getId(), name, data.get());
        reply.send(ReplyBuilder.text(ConversationMessages.DA_LUU_TAI_LIEU_NHAN.formatted(saved.id(), saved.title())));
        return ReceivedFile.DONE;
    }

    private ReceivedFile photo(UserContext context, IncomingMessage message, ChatReply reply, ChannelAdapter adapter, AssistantService.Out out) {
        if (guard.usage(context.user().getId()) >= guard.quota()) {
            reply.send(ReplyBuilder.text(ConversationMessages.DA_HET_DUNG_LUONG_ANH));
            return ReceivedFile.DONE;
        }
        var data = download(message.photoRef(), reply, adapter, ConversationMessages.KHONG_TAI_DUOC_ANH_VUI);
        if (data.isEmpty()) return ReceivedFile.DONE;
        var feature = wanted(context, message, ConversationMessages.ANH_GUI, data.get());
        if (feature.isPresent()) return new ReceivedFile(feature.get(), null);
        assistant.savePhoto(context.user(), message.channel().name(), message.photoRef(), data.get(), message.text(),
                files.canRead(false) && adapter.supportsButtons() ? offeringReceipt(context, message.photoRef(), out) : out);
        return ReceivedFile.DONE;
    }

    /** Thêm nút Đọc hóa đơn vào tin báo đã lưu ảnh. */
    private AssistantService.Out offeringReceipt(UserContext context, String ref, AssistantService.Out out) {
        focus.put(context.account().getId(), FocusSlot.LAST_PHOTO, ref, time.now().getEpochSecond() + TalkTimeouts.CONTEXT_SECONDS);
        return new PhotoReplyWithReceipt(out);
    }

    @Override
    public void readLastPhoto(UserContext context, ChatReply reply, ChannelAdapter adapter) {
        String ref = focus.get(context.account().getId(), FocusSlot.LAST_PHOTO, String.class);
        try {
            if (ref == null) reply.send(ReplyBuilder.text(ConversationMessages.PHOTO_GONE));
            else receipt(context, ref, "", reply, adapter);
        } catch (ApiException e) {
            reply.send(ReplyBuilder.text(e.getMessage()));
        }
    }
}
