package com.library.muras.catalog.search;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class TransliterationTest {

    @Test
    void latinToCyrillic() {
        assertThat(Transliteration.convert("aidar")).isEqualTo("айдар");
        assertThat(Transliteration.convert("manas")).isEqualTo("манас");
        assertThat(Transliteration.convert("kyrgyz")).isEqualTo("кыргыз");
        assertThat(Transliteration.convert("shamshy")).isEqualTo("шамшы");
        assertThat(Transliteration.convert("zhaiyk")).isEqualTo("жайык");
    }

    @Test
    void cyrillicToLatin() {
        assertThat(Transliteration.convert("айдар")).isEqualTo("aydar");
        assertThat(Transliteration.convert("өзбек")).isEqualTo("ozbek");
        assertThat(Transliteration.convert("түңкү")).isEqualTo("tungku");
        assertThat(Transliteration.convert("чыңгыз")).isEqualTo("chynggyz");
    }

    @Test
    void skipsDigitsAndMixedWords() {
        assertThat(Transliteration.convert("1995")).isNull();
        assertThat(Transliteration.convert("pdfдокумент")).isNull();
    }
}
