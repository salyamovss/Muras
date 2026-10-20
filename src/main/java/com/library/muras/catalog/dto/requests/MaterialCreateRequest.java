package com.library.muras.catalog.dto.requests;
import com.library.muras.catalog.enums.AccessType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.*;
import lombok.experimental.FieldDefaults;

import java.util.List;
import java.util.Set;
import java.util.UUID;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class MaterialCreateRequest {
    @NotBlank
    String originalTitle;
    @NotBlank
    String originalDescription;
    @NotNull
    UUID materialTypeId;
    @NotNull
    UUID countryId;
    @Min(1)
    @Max(2100)
    Integer year;
    @NotNull
    AccessType accessType;

    String source;

    String rightsHolder;

    @NotBlank
    String originalLanguageCode;
    Set<UUID> categoryIds;
    Set<UUID> authorIds;

}
