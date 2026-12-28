package vn.botnhacviec.household.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.feature.constants.FeatureKind;
import vn.botnhacviec.feature.constants.ItemWordPatterns;
import vn.botnhacviec.feature.constants.ResultFields;
import vn.botnhacviec.feature.dto.FeatureContext;
import vn.botnhacviec.feature.dto.FeatureMessage;
import vn.botnhacviec.feature.dto.FeatureResult;
import vn.botnhacviec.feature.service.FeatureContextService;
import vn.botnhacviec.feature.service.UserNotificationService;
import vn.botnhacviec.feature.utils.PersonNames;
import vn.botnhacviec.household.constants.HouseholdCodes;
import vn.botnhacviec.household.constants.HouseholdConstants;
import vn.botnhacviec.household.constants.HouseholdMessages;
import vn.botnhacviec.household.constants.HouseholdRole;
import vn.botnhacviec.household.constants.HouseholdWords;
import vn.botnhacviec.household.domain.HouseholdMember;
import vn.botnhacviec.household.dto.HouseholdBook;
import vn.botnhacviec.household.service.HouseholdPeopleDialogue;
import vn.botnhacviec.household.service.HouseholdService;
import vn.botnhacviec.household.utils.HouseholdView;
import vn.botnhacviec.language.utils.ChatLanguage;

import java.util.Locale;
import java.util.Optional;
import java.util.regex.Matcher;

import static vn.botnhacviec.household.constants.HouseholdPatterns.*;

@Service
public class HouseholdPeopleDialogueImpl implements HouseholdPeopleDialogue {

    private final HouseholdService households;
    private final FeatureContextService contexts;
    private final UserNotificationService notifications;

    public HouseholdPeopleDialogueImpl(HouseholdService households, FeatureContextService contexts, UserNotificationService notifications) {
        this.households = households;
        this.contexts = contexts;
        this.notifications = notifications;
    }

    private void open(FeatureMessage message, String step, String value) {
        contexts.open(message.accountId(), FeatureKind.HOUSEHOLD, step, value);
    }

    private static String id(HouseholdBook book) {
        return book.wallet().getId().toString();
    }

    private FeatureResult ownerOnly(HouseholdBook book) {
        String owner = book.members().stream().filter(m -> m.getRole() == HouseholdRole.OWNER).map(HouseholdMember::getName).findFirst().orElse("");
        return FeatureResult.ask(HouseholdMessages.OWNER_ONLY.formatted(owner));
    }

    private static Optional<HouseholdMember> member(HouseholdBook book, String name) {
        return book.members().stream().filter(m -> ChatLanguage.fold(m.getName()).equals(ChatLanguage.fold(name))).findFirst();
    }

    @Override
    public Optional<FeatureResult> join(FeatureMessage message) {
        Matcher join = JOIN.matcher(message.folded());
        if (!join.matches()) return Optional.empty();
        var before = households.current(message.userId());
        var book = households.join(message.userId(), message.context().user().getDisplayName(), message.original(join, 1));
        if (book.isEmpty()) return Optional.of(FeatureResult.ask(HouseholdMessages.BAD_CODE));
        var wallet = book.get().wallet();
        open(message, HouseholdConstants.IN_STEP, id(book.get()));
        if (before.isPresent() && before.get().wallet().getId()
                .equals(wallet.getId())) return Optional.of(FeatureResult.of(HouseholdCodes.HOUSEHOLD_JOIN)
                .say(HouseholdMessages.ALREADY_IN.formatted(wallet.getName())));
        var others = households.others(book.get());
        others.forEach(m -> notifications.send(m.getUserId(),
                OutgoingMessage.of(HouseholdMessages.JOINED_NOTICE.formatted(book.get().me().getName(), wallet.getName()))));
        return Optional.of(FeatureResult.of(HouseholdCodes.HOUSEHOLD_JOIN)
                .say(HouseholdMessages.JOINED.formatted(wallet.getName(), HouseholdView.names(others))));
    }

    @Override
    public Optional<FeatureResult> answer(FeatureMessage message, HouseholdBook book, FeatureContext context) {
        var confirmed = confirm(message, book, context);
        if (confirmed.isPresent()) return confirmed;
        if(message.folded().startsWith(HouseholdWords.MOI_) && message.folded().endsWith(HouseholdWords.SAU_VAO)) {
            var invitation=invites(message,book);
            if(invitation.isPresent()) return invitation;
        }
        return help(message, book).or(() -> invites(message, book)).or(() -> roles(message, book)).or(() -> leaving(message, book));
    }

    // ------------------------------------------------------------------ hỏi đáp

    private Optional<FeatureResult> help(FeatureMessage message, HouseholdBook book) {
        String said = message.folded();
        var help = FeatureResult.of(HouseholdCodes.HOUSEHOLD_HELP);
        Matcher privacy = PRIVACY.matcher(said);
        if (privacy.matches()) return Optional.of(help.with(ResultFields.TOPIC, "privacy")
                .say(HouseholdMessages.HELP_PRIVACY.formatted(message.original(privacy, 1))));
        if (LIMIT.matcher(said).matches()) return Optional.of(help.with(ResultFields.TOPIC, "limit")
                .say(HouseholdMessages.HELP_LIMIT.formatted(HouseholdConstants.MAX_MEMBERS)));
        if (OTHER_CHANNEL.matcher(said).matches()) return Optional.of(help.with(ResultFields.TOPIC, "zalo").say(HouseholdMessages.HELP_ZALO));
        if (LEAVE_HELP.matcher(said).matches()) return Optional.of(help.with(ResultFields.TOPIC, "leave").say(HouseholdMessages.HELP_LEAVE));
        Matcher joined = JOINED.matcher(said);
        if (!joined.matches() || !PersonNames.person(message.original(joined, 1))) return Optional.empty();
        String name = message.original(joined, 1);
        String all = HouseholdView.names(book.members());
        return Optional.of(FeatureResult.of(HouseholdCodes.HOUSEHOLD_MEMBERS)
                .say(member(book, name).isPresent() ? HouseholdMessages.MEMBERS.formatted(book.wallet().getName(), all)
                : HouseholdMessages.NOT_YET.formatted(name, all)));
    }

    // ------------------------------------------------------------------ mời, quyền

    private Optional<FeatureResult> invites(FeatureMessage message, HouseholdBook book) {
        String said = message.folded();
        if (REVOKE.matcher(said).matches()) {
            if (!book.owner()) return Optional.of(ownerOnly(book));
            households.revokeInvites(book);
            return Optional.of(FeatureResult.of(HouseholdCodes.HOUSEHOLD_INVITE_REVOKE).say(HouseholdMessages.REVOKED));
        }
        if (RENEW.matcher(said).matches()) {
            if (book.owner()) households.revokeInvites(book);
            return Optional.of(invite(message, book, null, HouseholdRole.MEMBER).with(ResultFields.RENEW, true));
        }
        if (INVITE_CODE.matcher(said).matches()) return Optional.of(invite(message, book, null, HouseholdRole.MEMBER));
        Matcher invite = INVITE.matcher(said);
        return invite.matches() && PersonNames.person(message.original(invite, 1))
                ? Optional.of(invite(message, book, message.original(invite, 1), HouseholdRole.MEMBER)) : Optional.empty();
    }

    private FeatureResult invite(FeatureMessage message, HouseholdBook book, String person, HouseholdRole role) {
        if (!book.owner()) return ownerOnly(book);
        if (book.members().size() >= HouseholdConstants.MAX_MEMBERS) return FeatureResult.ask(HouseholdMessages.FULL.formatted(HouseholdConstants.MAX_MEMBERS));
        String code = households.invite(book, role);
        open(message, HouseholdConstants.IN_STEP, id(book));
        return FeatureResult.of(HouseholdCodes.HOUSEHOLD_INVITE).with(ResultFields.PERSON, person)
                .say(HouseholdMessages.INVITE.formatted(book.wallet().getName(), code, person == null ? HouseholdMessages.INVITE_ANYONE
                : person, code) + (role == HouseholdRole.VIEWER ? HouseholdMessages.INVITE_VIEWER : ""));
    }

    private Optional<FeatureResult> roles(FeatureMessage message, HouseholdBook book) {
        String said = message.folded();
        Matcher view = VIEW_ONLY.matcher(said);
        Matcher write = CAN_WRITE.matcher(said);
        if (!view.matches() && !write.matches()) return Optional.empty();
        String name = message.original(view.matches() ? view : write, 1);
        var role = view.matches() ? HouseholdRole.VIEWER : HouseholdRole.MEMBER;
        var result = FeatureResult.of(HouseholdCodes.HOUSEHOLD_ROLE).with(ResultFields.PERSON, name)
                .with(ResultFields.ROLE, role.name().toLowerCase(Locale.ROOT));
        if (!book.owner()) return Optional.of(ownerOnly(book));
        var member = member(book, name).filter(m -> m.getRole() != HouseholdRole.OWNER);
        if (member.isEmpty()) {
            households.revokeInvites(book);
            return Optional.of(result.say(HouseholdMessages.ROLE_LATER.formatted(name, invite(message, book, name, role).reply().text())));
        }
        households.changeMember(book, member.get(), m -> m.setRole(role));
        return Optional.of(result.say((role == HouseholdRole.VIEWER ? HouseholdMessages.ROLE_VIEWER : HouseholdMessages.ROLE_MEMBER).formatted(name)));
    }

    // ------------------------------------------------------------------ rời, cho ra, giải tán

    private Optional<FeatureResult> leaving(FeatureMessage message, HouseholdBook book) {
        String said = message.folded();
        String wallet = book.wallet().getName();
        if (LEAVE.matcher(said).matches()) {
            if (book.owner() && book.members().size() > 1) return Optional.of(FeatureResult.ask(HouseholdMessages.OWNER_MUST_HAND_OVER.formatted(wallet)));
            open(message, HouseholdConstants.LEAVE_STEP, id(book));
            return Optional.of(FeatureResult.ask(HouseholdMessages.ASK_LEAVE.formatted(wallet)));
        }
        Matcher remove = REMOVE.matcher(said);
        Matcher owner = OWNER.matcher(said);
        boolean disband = DISBAND.matcher(said).matches();
        boolean lock = LOCK.matcher(said).matches();
        boolean unlock = UNLOCK.matcher(said).matches();
        if (!remove.matches() && !owner.matches() && !disband && !lock && !unlock) return Optional.empty();
        if (!book.owner()) return Optional.of(ownerOnly(book));
        if (lock || unlock) {
            households.change(book, w -> w.setLocked(lock));
            return Optional.of(FeatureResult.of(lock ? HouseholdCodes.HOUSEHOLD_LOCK : HouseholdCodes.HOUSEHOLD_UNLOCK)
                    .say((lock ? HouseholdMessages.LOCKED : HouseholdMessages.UNLOCKED).formatted(wallet)));
        }
        if (disband) {
            open(message, HouseholdConstants.DELETE_STEP, id(book));
            return Optional.of(FeatureResult.ask(HouseholdMessages.ASK_DELETE.formatted(wallet, book.entries().size())));
        }
        String name = message.original(remove.matches() ? remove : owner, 1);
        open(message, remove.matches() ? HouseholdConstants.REMOVE_STEP : HouseholdConstants.OWNER_STEP, id(book) + HouseholdConstants.SEPARATOR + name);
        return Optional.of(FeatureResult.ask(remove.matches() ? HouseholdMessages.ASK_REMOVE.formatted(name, wallet)
                : HouseholdMessages.ASK_OWNER.formatted(wallet, name)));
    }

    private Optional<FeatureResult> confirm(FeatureMessage message, HouseholdBook book, FeatureContext context) {
        if (context.at(HouseholdConstants.IN_STEP) || context.at(HouseholdConstants.TALK_STEP)) return Optional.empty();
        boolean yes = ItemWordPatterns.YES.matcher(message.folded()).matches();
        if (!yes && !ItemWordPatterns.NO.matcher(message.folded()).matches()) return Optional.empty();
        open(message, HouseholdConstants.IN_STEP, id(book));
        if (!yes) return Optional.of(FeatureResult.of(HouseholdCodes.NONE).say(HouseholdMessages.KEPT));
        String wallet = book.wallet().getName();
        if (context.at(HouseholdConstants.LEAVE_STEP)) {
            contexts.close(message.accountId());
            if (book.members().size() == 1) households.disband(book);
            else households.remove(book, book.me());
            return Optional.of(FeatureResult.of(HouseholdCodes.HOUSEHOLD_LEAVE).say(HouseholdMessages.LEFT.formatted(wallet)));
        }
        if (!book.owner()) return Optional.of(ownerOnly(book));
        if (context.at(HouseholdConstants.DELETE_STEP)) {
            contexts.close(message.accountId());
            var others = households.others(book);
            households.disband(book);
            others.forEach(m -> notifications.send(m.getUserId(), OutgoingMessage.of(HouseholdMessages.DISBANDED_NOTICE.formatted(wallet))));
            return Optional.of(FeatureResult.of(HouseholdCodes.HOUSEHOLD_DELETE).say(HouseholdMessages.DISBANDED.formatted(wallet)));
        }
        String name = context.value().substring(context.value().indexOf(HouseholdConstants.SEPARATOR) + 1);
        var member = member(book, name).filter(m -> !m.getUserId().equals(book.me().getUserId()));
        return Optional.of(context.at(HouseholdConstants.REMOVE_STEP) ? remove(book, name, member) : handOver(book, name, member));
    }

    private FeatureResult remove(HouseholdBook book, String name, Optional<HouseholdMember> member) {
        var result = FeatureResult.of(HouseholdCodes.HOUSEHOLD_REMOVE_MEMBER).with(ResultFields.PERSON, name);
        String wallet = book.wallet().getName();
        if (member.isEmpty()) {
            households.revokeInvites(book);
            return result.say(HouseholdMessages.NOT_A_MEMBER.formatted(name, wallet));
        }
        households.remove(book, member.get());
        notifications.send(member.get().getUserId(), OutgoingMessage.of(HouseholdMessages.REMOVED_NOTICE.formatted(wallet)));
        return result.say(HouseholdMessages.REMOVED.formatted(name, wallet));
    }

    private FeatureResult handOver(HouseholdBook book, String name, Optional<HouseholdMember> member) {
        var result = FeatureResult.of(HouseholdCodes.HOUSEHOLD_OWNER).with(ResultFields.PERSON, name);
        if (member.isEmpty()) return result.say(HouseholdMessages.OWNER_UNKNOWN.formatted(name));
        households.handOver(book, member.get());
        return result.say(HouseholdMessages.OWNER_CHANGED.formatted(name, book.wallet().getName()));
    }
}
