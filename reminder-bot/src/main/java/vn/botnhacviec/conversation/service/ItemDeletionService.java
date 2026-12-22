package vn.botnhacviec.conversation.service;

import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.conversation.dto.ShownItems;
import vn.botnhacviec.user.domain.AppUser;

import java.util.List;
import java.util.Optional;

public interface ItemDeletionService {

    Optional<OutgoingMessage> askDelete(AppUser user, Long account, ShownItems current, String number, boolean photoOnly);

    OutgoingMessage askNote(AppUser user, Long account, String arg);

    OutgoingMessage askReminders(AppUser user, Long account, List<Integer> numbers);

    String pressDelete(AppUser user, Long account, String data);

    Optional<OutgoingMessage> confirmDelete(AppUser user, Long account, ShownItems current);
}
