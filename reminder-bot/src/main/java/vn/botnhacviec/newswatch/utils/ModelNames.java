package vn.botnhacviec.newswatch.utils;

import vn.botnhacviec.language.utils.TextNormalizer;
import vn.botnhacviec.newswatch.constants.NewsEvent;
import vn.botnhacviec.newswatch.constants.NewsWordPatterns;

import java.util.HashSet;
import java.util.Set;
import java.util.regex.Pattern;

/** So tên model AI trong hai tiêu đề: GPT-6 với GPT-6 là một, Opus 5.5 với Opus 5.6 là hai. */
public final class ModelNames {

    private ModelNames() {
    }

    /** True là cùng một lần ra mắt, false là chắc chắn khác, null là tên model không nói lên điều gì. */
    public static Boolean same(String one, String two) {
        String a = TextNormalizer.lower(one), b = TextNormalizer.lower(two);
        Set<String> modelsA = models(a), modelsB = models(b);
        if (modelsA.isEmpty() || modelsB.isEmpty()) return null;
        if (modelsA.stream().noneMatch(modelsB::contains) || !sameVariant(variants(a), variants(b))) return false;
        return announces(a) && announces(b) ? true : null;
    }

    /** Tin ra mắt, hoặc tên model vừa hiện trong danh sách. */
    private static boolean announces(String title) {
        return NewsEvent.RELEASE.in(title) || NewsWordPatterns.LISTED_MODEL.matcher(title).lookingAt()
                || NewsWordPatterns.STARTS_WITH_MODEL.matcher(title).find();
    }

    private static boolean sameVariant(Set<String> one, Set<String> two) {
        return one.isEmpty() && two.isEmpty() || one.stream().anyMatch(two::contains);
    }

    private static Set<String> variants(String title) {
        return all(NewsWordPatterns.VARIANT, title);
    }

    private static Set<String> all(Pattern pattern, String title) {
        Set<String> out = new HashSet<>();
        var match = pattern.matcher(title);
        while (match.find()) out.add(match.group());
        return out;
    }

    private static Set<String> models(String title) {
        Set<String> out = new HashSet<>();
        var match = NewsWordPatterns.MODEL_NAME.matcher(title);
        while (match.find()) out.add(match.group(1) + match.group(2));
        return out;
    }
}
