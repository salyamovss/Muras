package com.library.muras.catalog.dto.requests;

import com.library.muras.catalog.enums.AccessType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.Set;
import java.util.UUID;

// используется и для создания, и для правки черновика (полное состояние материала).
// Тип материала не передаётся: он ставится по формату основного файла
public record MaterialSaveRequest(
        @NotNull
        AccessType accessType,

        // код из справочника языков оригинала (/api/v1/original-languages)
        @NotBlank
        @Size(max = 30)
        String originalLanguageCode,

        // только если язык оригинала не ky, ru, en; для ky, ru, en эти поля очищаются
        @Size(max = 255)
        String originalTitle,
        String originalDescription,
        @Size(max = 500)
        String originalKeywords,
        @Size(max = 255)
        String originalAuthorName,
        @Size(max = 255)
        String originalPlaceOfOrigin,
        @Size(max = 250)
        String originalSource,
        @Size(max = 250)
        String originalRightsHolder,

        // ниже необязательно для черновика, проверяется при отправке на проверку
        UUID countryId,
        @Size(max = 100)
        String yearOrPeriod,
        @DecimalMin("-90") @DecimalMax("90")
        Double placeLatitude,
        @DecimalMin("-180") @DecimalMax("180")
        Double placeLongitude,
        Set<UUID> categoryIds,

        // может быть пустым, если админ заполнил только оригинал на другом языке
        @NotNull
        @Valid
        List<MaterialTranslationInput> translations
) {
}