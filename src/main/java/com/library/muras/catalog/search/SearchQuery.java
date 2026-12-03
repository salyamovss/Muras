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
            while (matcher.find() && words.size() < MAX_WORDS * 2) {
                String word = matcher.group();
                words.add(word.length() > MAX_WORD_LENGTH ? word.substring(0, MAX_WORD_LENGTH) : word);
            }
        }
        // одиночная буква рядом с нормальными словами обычно опечатка ("сымбат?ю"), её не ищем
        if (words.stream().anyMatch(w -> w.length() > 1)) {
            words.removeIf(w -> w.length() == 1 && Character.isLetter(w.charAt(0)));
        }
        return new SearchQuery(List.copyOf(words.subList(0, Math.min(words.size(), MAX_WORDS))));
    }

    // тот же запрос в другом алфавите: "aidar" -> "айдар", "манас" -> "manas". Пустой, если переводить нечего
    public SearchQuery transliterated() {
        List<String> converted = new ArrayList<>();
        for (String word : words) {
            String other = Transliteration.convert(word);
            converted.add(other == null || other.isEmpty() ? word : other);
        }
        return converted.equals(words) ? new SearchQuery(List.of()) : new SearchQuery(List.copyOf(converted));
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
