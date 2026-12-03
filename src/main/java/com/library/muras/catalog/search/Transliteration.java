package com.library.muras.catalog.search;

import java.util.List;
import java.util.Map;

/**
 * Перевод слова запроса между латиницей и кириллицей, чтобы "aidar" находил "Айдар", а "манас" находил "Manas".
 * Правила простые: точность не нужна, неточности сглаживает поиск с опечатками.
 */
final class Transliteration {

    private static final Map<Character, String> TO_LATIN = Map.ofEntries(
            Map.entry('а', "a"), Map.entry('б', "b"), Map.entry('в', "v"), Map.entry('г', "g"),
            Map.entry('д', "d"), Map.entry('е', "e"), Map.entry('ё', "yo"), Map.entry('ж', "zh"),
            Map.entry('з', "z"), Map.entry('и', "i"), Map.entry('й', "y"), Map.entry('к', "k"),
            Map.entry('л', "l"), Map.entry('м', "m"), Map.entry('н', "n"), Map.entry('ң', "ng"),
            Map.entry('о', "o"), Map.entry('ө', "o"), Map.entry('п', "p"), Map.entry('р', "r"),
            Map.entry('с', "s"), Map.entry('т', "t"), Map.entry('у', "u"), Map.entry('ү', "u"),
            Map.entry('ф', "f"), Map.entry('х', "kh"), Map.entry('ц', "ts"), Map.entry('ч', "ch"),
            Map.entry('ш', "sh"), Map.entry('щ', "shch"), Map.entry('ъ', ""), Map.entry('ы', "y"),
            Map.entry('ь', ""), Map.entry('э', "e"), Map.entry('ю', "yu"), Map.entry('я', "ya"),
            Map.entry('ә', "a"), Map.entry('ғ', "g"), Map.entry('қ', "k"), Map.entry('ұ', "u"),
            Map.entry('һ', "h"), Map.entry('і', "i"));

    // сначала длинные сочетания
    private static final List<Map.Entry<String, String>> TO_CYRILLIC_PAIRS = List.of(
            Map.entry("shch", "щ"), Map.entry("sh", "ш"), Map.entry("ch", "ч"), Map.entry("zh", "ж"),
            Map.entry("kh", "х"), Map.entry("ts", "ц"), Map.entry("yo", "ё"), Map.entry("yu", "ю"),
            Map.entry("ya", "я"));

    private static final Map<Character, String> TO_CYRILLIC = Map.ofEntries(
            Map.entry('a', "а"), Map.entry('b', "б"), Map.entry('c', "к"), Map.entry('d', "д"),
            Map.entry('e', "е"), Map.entry('f', "ф"), Map.entry('g', "г"), Map.entry('h', "х"),
            Map.entry('i', "и"), Map.entry('j', "ж"), Map.entry('k', "к"), Map.entry('l', "л"),
            Map.entry('m', "м"), Map.entry('n', "н"), Map.entry('o', "о"), Map.entry('p', "п"),
            Map.entry('q', "к"), Map.entry('r', "р"), Map.entry('s', "с"), Map.entry('t', "т"),
            Map.entry('u', "у"), Map.entry('v', "в"), Map.entry('w', "в"), Map.entry('x', "кс"),
            Map.entry('z', "з"));

    private static final String LATIN_VOWELS = "aeiouy";

    private Transliteration() {
    }

    // null, если слово не нужно или нельзя перевести: цифры или смесь алфавитов
    static String convert(String word) {
        boolean latin = word.chars().anyMatch(c -> c >= 'a' && c <= 'z');
        boolean cyrillic = word.chars().anyMatch(c -> Character.UnicodeBlock.of(c) == Character.UnicodeBlock.CYRILLIC);
        if (latin == cyrillic) {
            return null;
        }
        return latin ? toCyrillic(word) : toLatin(word);
    }

    static String toLatin(String word) {
        StringBuilder result = new StringBuilder();
        for (char c : word.toCharArray()) {
            result.append(TO_LATIN.getOrDefault(c, String.valueOf(c)));
        }
        return result.toString();
    }

    static String toCyrillic(String word) {
        StringBuilder result = new StringBuilder();
        int i = 0;
        while (i < word.length()) {
            Map.Entry<String, String> pair = pairAt(word, i);
            if (pair != null) {
                result.append(pair.getValue());
                i += pair.getKey().length();
                continue;
            }
            char c = word.charAt(i);
            boolean afterVowel = i > 0 && LATIN_VOWELS.indexOf(word.charAt(i - 1)) >= 0
                    && result.charAt(result.length() - 1) != 'й';
            if (c == 'y') {
                result.append(afterVowel ? "й" : "ы");
            } else if (c == 'i' && afterVowel) {
                result.append("й");
            } else {
                result.append(TO_CYRILLIC.getOrDefault(c, String.valueOf(c)));
            }
            i++;
        }
        return result.toString();
    }

    private static Map.Entry<String, String> pairAt(String word, int index) {
        return TO_CYRILLIC_PAIRS.stream()
                .filter(pair -> word.startsWith(pair.getKey(), index))
                .findFirst()
                .orElse(null);
    }
}
