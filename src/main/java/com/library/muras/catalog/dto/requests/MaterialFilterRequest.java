package com.library.muras.catalog.dto.requests;


import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Getter
@Setter
public class MaterialFilterRequest {

    private String materialTypeCode;

    private UUID countryId;

    private UUID authorId;

    private UUID categoryId;

    private Integer yearFrom;

    private Integer yearTo;
}