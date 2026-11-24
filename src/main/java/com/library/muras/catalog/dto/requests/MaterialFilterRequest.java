package com.library.muras.catalog.dto.requests;

import com.library.muras.catalog.enums.MaterialStatus;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Getter
@Setter
public class MaterialFilterRequest {

    private String materialTypeCode;

    private UUID countryId;

    private UUID categoryId;

    private String search;

    private MaterialStatus status;
}