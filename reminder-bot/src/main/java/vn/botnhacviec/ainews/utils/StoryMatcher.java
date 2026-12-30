package vn.botnhacviec.ainews.utils;

import vn.botnhacviec.ainews.constants.AiNewsConstants;
import vn.botnhacviec.ainews.constants.NewsWordPatterns;
import vn.botnhacviec.language.utils.ChatLanguage;

import java.util.HashSet;
import java.util.Set;

/** Hai tiêu đề có kể cùng một chuyện không. Thà để hai tin riêng còn hơn gộp nhầm rồi mất tin. */
public final class StoryMatcher {

    private StoryMatcher() {
    }

    public static boolean same(String one, String two) {
        String a = ChatLanguage.fold(one), b = ChatLanguage.fold(two);
        Set<String> modelsA = models(a), modelsB = models(b);
        // Cùng nói về model có số khác nhau thì là hai chuyện
        if (!modelsA.isEmpty() && !modelsB.isEmpty() && modelsA.stream().noneMatch(modelsB::contains)) return false;
        Set<String> wordsA = words(a), wordsB = words(b), shared = new HashSet<>(wordsA);
        shared.retainAll(wordsB);
        int smaller = Math.min(wordsA.size(), wordsB.size());
        if (smaller == 0) return false;
        if (modelsA.stream().anyMatch(modelsB::contains)) {
            if (!sameVariant(variants(a), variants(b))) return false;
            if (announces(a) && announces(b)) return true;
        }
        return shared.size() >= AiNewsConstants.MIN_SAME_WORDS && (double) shared.size() / smaller >= AiNewsConstants.SAME_WORDS;
    }

    /** Tin ra mắt, hoặc tên model vừa hiện trong danh sách. */
    private static boolean announces(String title) {
        return NewsWordPatterns.RELEASE.matcher(title).find() || NewsWordPatterns.LISTED_MODEL.matcher(title).lookingAt();
    }

    private static boolean sameVariant(Set<String> one, Set<String> two) {
        return one.isEmpty() && two.isEmpty() || one.stream().anyMatch(two::contains);
    }

    private static Set<String> variants(String title) {
        Set<String> out = new HashSet<>();
        var match = NewsWordPatterns.VARIANT.matcher(title);
        while (match.find()) out.add(match.group());
        return out;
    }

    private static Set<String> models(String title) {
        Set<String> out = new HashSet<>();
        var match = NewsWordPatterns.MODEL_NAME.matcher(title);
        while (match.find()) out.add(match.group(1) + match.group(2));
        return out;
    }

    private static Set<String> words(String title) {
        Set<String> out = new HashSet<>();
        for (String word : NewsWordPatterns.NOT_WORD.split(title)) {
            String plain = word.replaceAll("^\\.+|\\.+$", "");
            if (plain.length() > 2 && !NewsWordPatterns.COMMON_WORDS.contains(plain)) out.add(plain);
        }
        return out;
    }
}
