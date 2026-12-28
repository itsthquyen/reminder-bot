package vn.botnhacviec.sharedlist.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.feature.constants.FeatureKind;
import vn.botnhacviec.feature.constants.ItemWordPatterns;
import vn.botnhacviec.feature.constants.ResultFields;
import vn.botnhacviec.feature.dto.FeatureContext;
import vn.botnhacviec.feature.dto.FeatureMessage;
import vn.botnhacviec.feature.dto.FeatureResult;
import vn.botnhacviec.feature.service.FeatureContextService;
import vn.botnhacviec.feature.service.FeatureHandler;
import vn.botnhacviec.feature.service.FeatureRouterService;
import vn.botnhacviec.feature.service.UserNotificationService;
import vn.botnhacviec.feature.utils.ItemWords;
import vn.botnhacviec.feature.utils.PersonNames;
import vn.botnhacviec.household.constants.HouseholdMessages;
import vn.botnhacviec.household.constants.HouseholdRole;
import vn.botnhacviec.household.domain.HouseholdMember;
import vn.botnhacviec.household.dto.HouseholdBook;
import vn.botnhacviec.household.service.HouseholdService;
import vn.botnhacviec.sharedlist.constants.SharedListCodes;
import vn.botnhacviec.sharedlist.constants.SharedListConstants;
import vn.botnhacviec.sharedlist.constants.SharedListMessages;
import vn.botnhacviec.sharedlist.domain.SharedItem;
import vn.botnhacviec.sharedlist.dto.ListTalk;
import vn.botnhacviec.sharedlist.dto.SharedBoard;
import vn.botnhacviec.sharedlist.service.SharedListDialogue;
import vn.botnhacviec.sharedlist.service.SharedListService;
import vn.botnhacviec.sharedlist.utils.SharedListView;
import vn.botnhacviec.shopping.service.ShoppingListService;

import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;

import static vn.botnhacviec.sharedlist.constants.SharedListPatterns.*;

/** Danh sách chung mở trong chat riêng, dùng cùng người với ví chung. */
@Service
public class PrivateListHandlerImpl implements FeatureHandler {

    private static final String BUTTON = FeatureRouterService.BUTTON_PREFIX + FeatureKind.SHARED_LIST.key() + ":";

    private final SharedListService lists;
    private final SharedListDialogue dialogue;
    private final HouseholdService households;
    private final ShoppingListService shopping;
    private final UserNotificationService notifications;
    private final FeatureContextService contexts;

    public PrivateListHandlerImpl(SharedListService lists, SharedListDialogue dialogue, HouseholdService households,
            ShoppingListService shopping, UserNotificationService notifications, FeatureContextService contexts) {
        this.lists = lists;
        this.dialogue = dialogue;
        this.households = households;
        this.shopping = shopping;
        this.notifications = notifications;
        this.contexts = contexts;
    }

    @Override
    public FeatureKind kind() {
        return FeatureKind.SHARED_LIST;
    }

    @Override
    public Optional<FeatureResult> handle(FeatureMessage message) {
        Matcher open = PRIVATE_OPEN.matcher(message.folded());
        if (!open.matches()) return Optional.empty();
        var home = households.current(message.userId());
        var book = home.orElseGet(() -> households.create(message.userId(), message.context().user().getDisplayName(), HouseholdMessages.DEFAULT_NAME));
        var items = open.group(2) == null ? List.<String>of() : ItemWords.split(message.original(open, 2));
        var known = lists.ofHousehold(book.wallet().getId());
        var board = known.orElseGet(() -> lists.createForHousehold(book.wallet().getId(), SharedListMessages.DEFAULT_NAME, items, book.me().getName()));
        if (known.isPresent()) items.forEach(t -> lists.add(lists.board(board.list()), t, book.me().getName()));
        contexts.open(message.accountId(), kind(), SharedListConstants.TALK_STEP, "");
        var now = lists.board(board.list());
        var shown = SharedListView.board(now, BUTTON, "");
        if (book.members().size() < 2) shown = new OutgoingMessage(SharedListMessages.CREATED_PRIVATE.formatted(shown.text(), book.wallet()
                .getName()), shown.buttons());
        return Optional.of(FeatureResult.of(known.isPresent() ? "SHARED_LIST" : "SHARED_CREATE").say(shown));
    }

    @Override
    public Optional<FeatureResult> followUp(FeatureMessage message, FeatureContext context) {
        var home = households.current(message.userId());
        var board = home.flatMap(h -> lists.ofHousehold(h.wallet().getId()));
        if (board.isEmpty()) return Optional.empty();
        var book = home.get();
        if (context.at(SharedListConstants.REMOVE_MEMBER_STEP)) {
            var answer = confirmRemove(message, book, context);
            if (answer.isPresent()) return answer;
        }
        var own = handle(message).or(() -> people(message, book)).or(() -> move(message, board.get(), context));
        if (own.isPresent()) return own;
        var talk = new ListTalk(message, book.me().getName(), book.members().stream().map(HouseholdMember::getName).toList(), board.get(),
                context, true, (step, value) -> contexts.open(message.accountId(), kind(), step, value));
        var answer = dialogue.answer(talk);
        answer.filter(a -> a.action().equals("SHARED_ADD")).ifPresent(a -> tell(book, a.fields().get("item")));
        return answer;
    }

    @Override
    public Optional<FeatureResult> press(FeatureMessage message, String data) {
        var home = households.current(message.userId());
        var board = home.flatMap(h -> lists.ofHousehold(h.wallet().getId()));
        var item = board.flatMap(b -> b.open().stream().filter(i -> i.getId().toString().equals(data)).findFirst());
        if (item.isEmpty()) return Optional.empty();
        lists.change(item.get(), i -> i.setCheckedBy(home.get().me().getName()));
        return Optional.of(FeatureResult.of("SHARED_CHECK").with(ResultFields.ITEM, item.get().getTitle())
                .say(SharedListView.board(lists.board(board.get().list()), BUTTON, "")));
    }

    /** Báo người đã nhờ báo; người đã rời ví thì thôi. */
    private void tell(HouseholdBook book, String items) {
        var watching = lists.watchers(book.wallet().getId());
        households.others(book).stream().filter(m -> watching.contains(m.getUserId()))
                .forEach(m -> notifications.send(m.getUserId(),
                OutgoingMessage.of(SharedListMessages.NOTICE_ADDED.formatted(book.me().getName(), items))));
    }

    // ------------------------------------------------------------------ người dùng chung, thông báo

    private Optional<FeatureResult> people(FeatureMessage message, HouseholdBook book) {
        String said = message.folded();
        boolean on = NOTIFY_ON.matcher(said).matches();
        if (on || NOTIFY_OFF.matcher(said).matches()) {
            lists.watch(book.wallet().getId(), message.userId(), on);
            return Optional.of(FeatureResult.of("SHARED_SET").with(ResultFields.NOTIFY, on)
                    .say(on ? SharedListMessages.NOTIFY_ON : SharedListMessages.NOTIFY_OFF));
        }
        Matcher invite = INVITE.matcher(said);
        if (invite.matches() && PersonNames.person(message.original(invite, 1))) {
            String name = message.original(invite, 1);
            if (!book.owner()) return Optional.of(FeatureResult.ask(SharedListMessages.OWNER_ONLY));
            String code = households.invite(book, HouseholdRole.MEMBER);
            return Optional.of(FeatureResult.of("SHARED_INVITE").with(ResultFields.PERSON, name)
                    .say(SharedListMessages.INVITE.formatted(code, name, code, book.wallet().getName())));
        }
        Matcher remove = REMOVE_MEMBER.matcher(said);
        if (!remove.matches() || !PersonNames.person(message.original(remove, 1))) return Optional.empty();
        if (!book.owner()) return Optional.of(FeatureResult.ask(SharedListMessages.OWNER_ONLY));
        String name = message.original(remove, 1);
        contexts.open(message.accountId(), kind(), SharedListConstants.REMOVE_MEMBER_STEP, name);
        return Optional.of(FeatureResult.ask(SharedListMessages.ASK_REMOVE_MEMBER.formatted(name, book.wallet().getName())));
    }

    private Optional<FeatureResult> confirmRemove(FeatureMessage message, HouseholdBook book, FeatureContext context) {
        boolean yes = ItemWordPatterns.YES.matcher(message.folded()).matches();
        if (!yes && !ItemWordPatterns.NO.matcher(message.folded()).matches()) return Optional.empty();
        contexts.open(message.accountId(), kind(), SharedListConstants.TALK_STEP, "");
        if (!yes) return Optional.of(FeatureResult.of(SharedListCodes.NONE).say(SharedListMessages.KEPT));
        String name = context.value();
        var result = FeatureResult.of("SHARED_REMOVE_MEMBER").with(ResultFields.PERSON, name);
        var member = households.others(book).stream().filter(m -> SharedListDialogueImpl.key(m.getName()).equals(SharedListDialogueImpl.key(name))).findFirst();
        if (member.isPresent()) households.remove(book, member.get());
        else households.revokeInvites(book);
        return Optional.of(result.say((member.isPresent() ? SharedListMessages.MEMBER_REMOVED : SharedListMessages.MEMBER_UNKNOWN).formatted(name)));
    }

    // ------------------------------------------------------------------ chuyển qua lại với danh sách riêng

    private Optional<FeatureResult> move(FeatureMessage message, SharedBoard board, FeatureContext context) {
        var last = board.items().stream().filter(i -> i.getId().toString().equals(context.value())).findFirst()
                .or(() -> board.open().reversed().stream().findFirst());
        if (TO_PRIVATE.matcher(message.folded()).matches()) {
            var result = FeatureResult.of(SharedListCodes.SHOPPING_MOVE).with(ResultFields.TO, "private");
            if (last.isEmpty()) return Optional.of(result.say(SharedListMessages.NOTHING_REMOVED));
            String title = last.get().getTitle();
            shopping.add(message.userId(), null, List.of(title));
            lists.change(last.get(), i -> i.setRemovedBy(message.context().user().getDisplayName()));
            return Optional.of(result.with(ResultFields.ITEM, title).say(SharedListMessages.MOVED_PRIVATE.formatted(title)));
        }
        if (!TO_SHARED.matcher(message.folded()).matches()) return Optional.empty();
        return Optional.of(FeatureResult.of(SharedListCodes.SHOPPING_MOVE).with(ResultFields.TO, "shared")
                .say(SharedListMessages.MOVED_SHARED.formatted(last.map(SharedItem::getTitle).orElse(SharedListMessages.NOTHING))));
    }
}
