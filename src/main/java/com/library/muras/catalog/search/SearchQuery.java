package com.library.muras.catalog.search;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Строка поиска, разобранная на слова. В tsquery попадают только буквы и цифры,
 * поэтому пользовательский ввод не может сломать синтаксис запроса.
 */
public record SearchQuery(List<String> words) {

    private static final Pattern WORD = Pattern.compile("[\\p{L}\\p{N}]+");
    private static final int MAX_WORDS = 8;
    private static final int MAX_WORD_LENGTH = 50;

    public static SearchQuery parse(String input) {
        List<String> words = new ArrayList<>();
        if (input != null) {
            Matcher matcher = WORD.matcher(input.toLowerCase(Locale.ROOT));
            while (matcher.find() && words.size() < MAX_WORDS) {
                String word = matcher.group();
                words.add(word.length() > MAX_WORD_LENGTH ? word.substring(0, MAX_WORD_LENGTH) : word);
            }
        }
        return new SearchQuery(List.copyOf(words));
    }

    public boolean isEmpty() {
        return words.isEmpty();
    }

    // каждое слово ищется по началу: "истор:* & кыргыз:*"
    public String prefixQuery() {
        return String.join(" & ", words.stream().map(w -> w + ":*").toList());
    }

    public String text() {
        return String.join(" ", words);
    }
}
