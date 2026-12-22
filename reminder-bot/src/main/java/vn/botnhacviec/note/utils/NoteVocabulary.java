package vn.botnhacviec.note.utils;

import vn.botnhacviec.note.constants.NoteVocabularyMessages;
import vn.botnhacviec.note.constants.NoteVocabularyPatterns;

import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/** Search-only aliases, matched once with the longest whole phrase first. */
public final class NoteVocabulary {
    private NoteVocabulary() {}
    private static final Map<String,String> TERMS=new HashMap<>();
    private static final Pattern PHRASE;
    static {
        NoteVocabularyPatterns.ALIASES.lines().forEach(line->{
            var parts=line.split("\\|");
            for(int i=1;i<parts.length;i++) {
                if(TERMS.putIfAbsent(parts[i],parts[0])!=null)
                    throw new IllegalArgumentException(NoteVocabularyMessages.TRUNG_CUM_TU_GHI_CHU.formatted(parts[i]));
            }
        });
        PHRASE=Pattern.compile("\\b(?:"+TERMS.keySet().stream()
                .sorted(Comparator.comparingInt(String::length).reversed())
                .map(Pattern::quote).collect(Collectors.joining("|"))+")\\b");
    }
    public static String normalize(String text) {
        return PHRASE.matcher(text).replaceAll(m->TERMS.get(m.group()));
    }
}
