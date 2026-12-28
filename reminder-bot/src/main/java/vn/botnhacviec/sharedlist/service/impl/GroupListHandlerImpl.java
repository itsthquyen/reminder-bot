package vn.botnhacviec.sharedlist.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.feature.constants.FeatureKind;
import vn.botnhacviec.feature.constants.ResultFields;
import vn.botnhacviec.feature.dto.FeatureContext;
import vn.botnhacviec.feature.dto.FeatureResult;
import vn.botnhacviec.feature.dto.GroupMessage;
import vn.botnhacviec.feature.service.GroupContextService;
import vn.botnhacviec.feature.service.GroupFeatureHandler;
import vn.botnhacviec.feature.service.GroupFeatureRouter;
import vn.botnhacviec.feature.utils.ItemWords;
import vn.botnhacviec.sharedlist.constants.SharedListConstants;
import vn.botnhacviec.sharedlist.constants.SharedListMessages;
import vn.botnhacviec.sharedlist.constants.SharedListWords;
import vn.botnhacviec.sharedlist.domain.SharedItem;
import vn.botnhacviec.sharedlist.dto.ListTalk;
import vn.botnhacviec.sharedlist.dto.SharedBoard;
import vn.botnhacviec.sharedlist.service.SharedListDialogue;
import vn.botnhacviec.sharedlist.service.SharedListService;
import vn.botnhacviec.sharedlist.utils.SharedListView;
import vn.botnhacviec.team.dto.GroupMember;
import vn.botnhacviec.team.service.GroupMemberService;

import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;

import static vn.botnhacviec.sharedlist.constants.SharedListPatterns.*;

/** Danh sách mua đồ trong nhóm chat. */
@Service
public class GroupListHandlerImpl implements GroupFeatureHandler {

    private static final String BUTTON = GroupFeatureRouter.BUTTON_PREFIX + FeatureKind.SHARED_LIST.key() + ":";

    private final SharedListService lists;
    private final SharedListDialogue dialogue;
    private final GroupMemberService members;
    private final GroupContextService contexts;

    public GroupListHandlerImpl(SharedListService lists, SharedListDialogue dialogue, GroupMemberService members, GroupContextService contexts) {
        this.lists = lists;
        this.dialogue = dialogue;
        this.members = members;
        this.contexts = contexts;
    }

    @Override
    public FeatureKind kind() {
        return FeatureKind.SHARED_LIST;
    }

    private Optional<SharedBoard> board(GroupMessage message) {
        return members.group(message.source().channel(), message.source().externalChatId()).flatMap(lists::ofGroup);
    }

    @Override
    public Optional<FeatureResult> handle(GroupMessage message) {
        var created = create(message);
        if (created.isPresent()) return created;
        String said = message.folded();
        // Nhóm đã nói sang chuyện khác: chỉ nhận câu nhắc rõ danh sách, hoặc báo đã mua đúng một món đang chờ
        boolean listed = ADD_TO_LIST.matcher(said).matches() || LEFT.matcher(said).matches() && said.contains(SharedListWords.DANH_SACH);
        Matcher bought = BOUGHT.matcher(said);
        if (!listed && !bought.matches()) return Optional.empty();
        var board = board(message);
        if (board.isEmpty()) return Optional.empty();
        boolean waiting = bought.matches() && board.get().open().stream().anyMatch(i -> SharedListDialogueImpl.key(i.getTitle()).equals(bought.group(1)));
        return listed || waiting ? talk(message, board.get(), new FeatureContext(kind(), SharedListConstants.TALK_STEP, "")) : Optional.empty();
    }

    @Override
    public Optional<FeatureResult> followUp(GroupMessage message, FeatureContext talk) {
        var created = create(message);
        return created.isPresent() ? created : board(message).flatMap(b -> talk(message, b, talk));
    }

    private Optional<FeatureResult> talk(GroupMessage message, SharedBoard board, FeatureContext context) {
        var people = members.members(board.list().getWorkspaceId()).stream().map(GroupMember::name).toList();
        return dialogue.answer(new ListTalk(message.said(), message.name(), people, board, context, false,
                (step, value) -> contexts.open(message.groupId(), kind(), step, value)));
    }

    @Override
    public Optional<FeatureResult> press(GroupMessage message, String data) {
        var board = board(message);
        var item = board.flatMap(b -> b.open().stream().filter(i -> i.getId().toString().equals(data)).findFirst());
        if (item.isEmpty()) return Optional.empty();
        lists.change(item.get(), i -> i.setCheckedBy(message.name()));
        return Optional.of(FeatureResult.of("SHARED_CHECK").with(ResultFields.ITEM, item.get().getTitle())
                .with(ResultFields.BY, message.name()).say(SharedListView.board(lists.board(board.get().list()), BUTTON, "")));
    }

    // ------------------------------------------------------------------ lập danh sách

    private Optional<FeatureResult> create(GroupMessage message) {
        if (message.said().question()) return Optional.empty();
        String said = message.folded();
        Matcher full = CREATE.matcher(said);
        if (full.matches() && (full.group(1) == null
                || !OTHER_LIST.matcher(full.group(1).strip()).matches())) return Optional.of(created(message, full.group(1) == null ? ""
                : message.original(full, 1), ItemWords.split(message.original(full, 2))));
        Matcher need = NEED.matcher(said);
        if (need.matches()) return Optional.of(created(message, "", ItemWords.split(message.original(need, 1))));
        if (OPEN_CALL.matcher(said).matches()) return Optional.of(created(message, "", List.of()));
        if (CREATE_LONG.matcher(said).matches()) return Optional.of(created(message, "", List.of()));
        Matcher empty = CREATE_EMPTY.matcher(said);
        return empty.matches() && !OTHER_LIST.matcher(empty.group(1)).matches()
                ? Optional.of(created(message, message.original(empty, 1), List.of())) : Optional.empty();
    }

    private FeatureResult created(GroupMessage message, String name, List<String> items) {
        String title = name.isBlank() || SharedListDialogueImpl.key(name).equals(SharedListWords.CHUNG) ? SharedListMessages.DEFAULT_NAME
                : Character.toUpperCase(name.strip().charAt(0)) + name.strip().substring(1);
        var board = lists.createForGroup(message.groupId(), title, items, message.name());
        contexts.open(message.groupId(), kind(), SharedListConstants.TALK_STEP, "");
        return FeatureResult.of("SHARED_CREATE").with(ResultFields.ITEM,
                String.join(",", board.items().stream().map(SharedItem::getTitle).toList()))
                .say(SharedListView.board(board, BUTTON, SharedListMessages.HOW));
    }
}
