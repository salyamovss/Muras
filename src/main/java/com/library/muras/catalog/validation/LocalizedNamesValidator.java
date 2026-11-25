package com.library.muras.catalog.validation;

import com.library.muras.catalog.service.OriginalLanguageService;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.util.Map;

public class LocalizedNamesValidator implements ConstraintValidator<LocalizedNames, Map<String, String>> {
    private int max;

    @Override
    public void initialize(LocalizedNames annotation) {
        max = annotation.max();
    }

    @Override
    public boolean isValid(Map<String, String> names, ConstraintValidatorContext context) {
        if (names == null || !names.keySet().equals(OriginalLanguageService.MAIN_LANGUAGES)) {
            return false;
        }
        return names.values().stream()
                .allMatch(name -> name != null && !name.isBlank() && name.trim().length() <= max);
    }
}
