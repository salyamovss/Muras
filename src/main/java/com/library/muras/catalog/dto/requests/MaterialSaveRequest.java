package com.library.muras.catalog.dto.requests;

import com.library.muras.catalog.enums.AccessType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.Set;
import java.util.UUID;

// используется и для создания, и для правки черновика (полное состояние материала)
public record MaterialSaveRequest(
        @NotNull
        UUID materialTypeId,

        @NotNull
        AccessType accessType,

        @NotBlank
        @Size(min = 2, max = 2)
        String originalLanguageCode,

        // только если язык оригинала не ky, ru, en
        @Size(max = 255)
        String originalTitle,
        String originalDescription,

        // ниже необязательно для черновика, проверяется при отправке на проверку
        UUID countryId,
        @Size(max = 250)
        String source,
        @Size(max = 250)
        String rightsHolder,
        @Size(max = 100)
        String yearOrPeriod,
        Set<UUID> categoryIds,

        @NotEmpty
        @Valid
        List<MaterialTranslationInput> translations
) {
}