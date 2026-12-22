package vn.botnhacviec.conversation.dto;

import vn.botnhacviec.channel.OutgoingMessage;

import java.time.*;
import java.util.*;

/** text khác null: dùng câu này thay câu gốc. reply khác null: trả lời luôn. Cả hai null: không có gì để làm. */
public record PhraseStep(String text, OutgoingMessage reply) {
    public static final PhraseStep NONE = new PhraseStep(null, null);
    public static PhraseStep say(String reply) { return new PhraseStep(null, OutgoingMessage.of(reply)); }
    public static PhraseStep as(String text) { return new PhraseStep(text, null); }
}
