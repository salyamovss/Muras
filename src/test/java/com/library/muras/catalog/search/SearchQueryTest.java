package com.library.muras.catalog.search;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class SearchQueryTest {

    @Test
    void splitsIntoLowercaseWords() {
        SearchQuery query = SearchQuery.parse("  Манас  ЭПОСУ, 1995 ");

        assertThat(query.words()).containsExactly("манас", "эпосу", "1995");
        assertThat(query.prefixQuery()).isEqualTo("манас:* & эпосу:* & 1995:*");
        assertThat(query.text()).isEqualTo("манас эпосу 1995");
    }

    @Test
    void dropsTsqueryOperators() {
        SearchQuery query = SearchQuery.parse("a' & b | !c :* (d) <-> e%");

        assertThat(query.prefixQuery()).isEqualTo("a:* & b:* & c:* & d:* & e:*");
    }

    @Test
    void emptyWithoutLettersOrDigits() {
        assertThat(SearchQuery.parse(null).isEmpty()).isTrue();
        assertThat(SearchQuery.parse("  ").isEmpty()).isTrue();
        assertThat(SearchQuery.parse("&|!:*").isEmpty()).isTrue();
    }

    @Test
    void limitsWordCountAndLength() {
        SearchQuery query = SearchQuery.parse("aa bb cc dd ee ff gg hh ii jj " + "x".repeat(80));

        assertThat(query.words()).hasSize(8);
        assertThat(SearchQuery.parse("y".repeat(80)).words().getFirst()).hasSize(50);
    }

    @Test
    void dropsStrayLettersNextToWords() {
        assertThat(SearchQuery.parse("сымбат?ю").words()).containsExactly("сымбат");
        assertThat(SearchQuery.parse("манас 1").words()).containsExactly("манас", "1");
        assertThat(SearchQuery.parse("ю").words()).containsExactly("ю");
    }

    @Test
    void transliteratesToOtherAlphabet() {
        assertThat(SearchQuery.parse("Aidar 1995").transliterated().words()).containsExactly("айдар", "1995");
        assertThat(SearchQuery.parse("1995").transliterated().isEmpty()).isTrue();
    }

    @Test
    void keepsKyrgyzLetters() {
        assertThat(SearchQuery.parse("Өзбек ырлары, Түңкү").words()).containsExactly("өзбек", "ырлары", "түңкү");
    }
}
