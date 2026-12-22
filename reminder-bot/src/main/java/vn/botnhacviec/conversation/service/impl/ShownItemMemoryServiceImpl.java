package vn.botnhacviec.conversation.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.common.constants.TalkTimeouts;
import vn.botnhacviec.conversation.constants.FocusSlot;
import vn.botnhacviec.conversation.constants.ShownItemMemoryMessages;
import vn.botnhacviec.conversation.constants.ShownItemMemoryPatterns;
import vn.botnhacviec.conversation.dto.ItemEditStep;
import vn.botnhacviec.conversation.dto.ShownItems;
import vn.botnhacviec.conversation.service.ConversationFocusService;
import vn.botnhacviec.conversation.service.ShownItemMemoryService;
import vn.botnhacviec.conversation.utils.ItemEditText;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.language.utils.NoteLanguage;
import vn.botnhacviec.language.utils.TextNormalizer;
import vn.botnhacviec.note.dto.NoteView;
import vn.botnhacviec.note.service.NoteService;
import vn.botnhacviec.user.domain.AppUser;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;

@Service
public class ShownItemMemoryServiceImpl implements ShownItemMemoryService {

    private final TimeProvider time;
    private final ConversationFocusService focus;
    private final NoteService notes;

    public ShownItemMemoryServiceImpl(TimeProvider time, ConversationFocusService focus, NoteService notes) {
        this.time = time;
        this.focus = focus;
        this.notes = notes;
    }

    @Override
    public void notes(Long account, List<Long> ids) {
        if (ids.isEmpty()) clear(account);
        else remember(account, new ShownItems(false, List.copyOf(ids), ItemEditStep.VIEW, time.now().plusSeconds(TalkTimeouts.RECENT_ITEM_SECONDS), null));
    }

    @Override
    public void reminder(Long account, long id) {
        remember(account, new ShownItems(true, List.of(id), ItemEditStep.VIEW, time.now().plusSeconds(TalkTimeouts.RECENT_ITEM_SECONDS), null));
    }

    @Override
    public boolean waiting(long account) {
        ShownItems value=focus.get(account, FocusSlot.SHOWN_ITEMS,ShownItems.class);
        return value!=null && value.step()!=ItemEditStep.VIEW && time.now().isBefore(value.until());
    }

    @Override
    public boolean confirming(long account) {
        ShownItems value=focus.get(account, FocusSlot.SHOWN_ITEMS,ShownItems.class);
        return value!=null && value.step()==ItemEditStep.CONFIRM_DELETE && time.now().isBefore(value.until());
    }

    @Override
    public java.util.Optional<String> noteText(long uid,long id) {
        return notes.find(uid,id).filter(n->!n.isPhoto()).map(NoteView::content);
    }

    @Override
    public java.util.Optional<Map.Entry<Long,String>> noteNamed(long uid,String name) {
        var hits=notes.all(uid).stream().filter(n->!n.isPhoto() && n.content()!=null && ChatLanguage.fold(n.content()).matches("^"+Pattern.quote(name)+"(?: cua (?:minh|toi))? ?(?:la|:|=)? ?\\S+$")).toList();
        return hits.size()==1?Optional.of(Map.entry(hits.getFirst().id(),hits.getFirst().content())):Optional.empty();
    }

    @Override
    public void clear(Long account) {
        focus.clear(account, FocusSlot.SHOWN_ITEMS);
    }

    @Override
    public void remember(long account,ShownItems value) {
        if(value.versions()==null && value.step()!=ItemEditStep.CONFIRM_DELETE)
            value=new ShownItems(value.reminder(),value.ids(),value.step(),value.until(),value.deletion(),
                    focus.versions(account,value.reminder(),value.ids()));
        focus.put(account, FocusSlot.SHOWN_ITEMS,value,value.until().getEpochSecond());
    }

    @Override
    public Optional<Long> photo(long account,int index) {
        ShownItems value=focus.get(account, FocusSlot.SHOWN_ITEMS,ShownItems.class);
        if(value==null || value.reminder() || index<1 || index>value.ids().size()) return Optional.empty();
        return Optional.of(value.ids().get(index-1));
    }

    @Override
    public Optional<String> noteReference(AppUser user, long account, String raw) {
        String input=ShownItemMemoryPatterns.NOTE_REFERENCE_PATTERN.matcher(TextNormalizer.nfc(raw.strip())).replaceFirst("").strip();
        String f=ChatLanguage.fold(input);
        var item=ShownItemMemoryPatterns.DOC_XEM_MO_GUI.matcher(f);
        if(!item.matches() && !NoteLanguage.followUp(input)) return Optional.empty();
        ShownItems shown=focus.get(account, FocusSlot.SHOWN_ITEMS,ShownItems.class);
        if(shown==null || shown.reminder() || shown.step()!=ItemEditStep.VIEW || !time.now().isBefore(shown.until())) return Optional.empty();
        if(item.matches()) {
            int index=ItemEditText.position(item.group(1),shown.ids().size());
            if(index<1 || index>shown.ids().size()) return Optional.of("");
            return Optional.of(ShownItemMemoryMessages.GHI_CHU.formatted(shown.ids().get(index-1)));
        }
        if(shown.ids().size()!=1) return Optional.empty();
        return notes.find(user.getId(),shown.ids().getFirst()).filter(n->!n.isPhoto())
                .flatMap(n->NoteLanguage.continueFrom(input,n.content()));
    }
}
