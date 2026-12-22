package vn.botnhacviec.conversation.service;

import vn.botnhacviec.conversation.dto.PhraseStep;
import vn.botnhacviec.conversation.dto.RecentItem;
import vn.botnhacviec.conversation.service.EverydayPhraseService.*;
import vn.botnhacviec.user.domain.AppUser;

import java.time.*;
import java.util.*;

public interface NoteFollowUpResolver {

    // ------------------------------------------------------------------ ghi chú
    PhraseStep note(AppUser user, long account, RecentItem recent, String s, String g, String f);
}
