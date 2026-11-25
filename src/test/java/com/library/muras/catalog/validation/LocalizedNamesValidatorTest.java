package com.library.muras.catalog.validation;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class LocalizedNamesValidatorTest {

    record Form(@LocalizedNames Map<String, String> names) {
    }

    private final LocalizedNamesValidator validator = new LocalizedNamesValidator();

    @BeforeEach
    void setUp() {
        validator.initialize(Form.class.getRecordComponents()[0].getAnnotation(LocalizedNames.class));
    }

    private boolean valid(Map<String, String> names) {
        return validator.isValid(names, null);
    }

    @Test
    void allThreeMainLanguagesAreRequired() {
        assertThat(valid(Map.of("ky", "Тарых", "ru", "История", "en", "History"))).isTrue();
        assertThat(valid(Map.of("ru", "История", "en", "History"))).isFalse();
        assertThat(valid(null)).isFalse();
    }

    @Test
    void otherLanguagesAndBlankNamesAreRejected() {
        assertThat(valid(Map.of("ky", "Тарых", "ru", "История", "en", "History", "kk", "Тарих"))).isFalse();
        assertThat(valid(Map.of("ky", " ", "ru", "История", "en", "History"))).isFalse();

        Map<String, String> withNull = new HashMap<>(Map.of("ru", "История", "en", "History"));
        withNull.put("ky", null);
        assertThat(valid(withNull)).isFalse();
    }

    @Test
    void nameLengthIsLimited() {
        assertThat(valid(Map.of("ky", "a".repeat(100), "ru", "b", "en", "c"))).isTrue();
        assertThat(valid(Map.of("ky", "a".repeat(101), "ru", "b", "en", "c"))).isFalse();
    }
}
