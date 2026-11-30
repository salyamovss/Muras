package com.library.muras.catalog.dto.requests;

import com.library.muras.catalog.enums.MaterialSort;
import com.library.muras.catalog.enums.MaterialStatus;
import lombok.Getter;
import lombok.Setter;

import java.util.List;
import java.util.UUID;

@Getter
@Setter
public class MaterialFilterRequest {

    // фильтры каталога с галочками: можно выбрать несколько значений, внутри группы работает "или"
    private List<String> materialTypeCode;

    private List<UUID> countryId;

    private List<UUID> categoryId;

    private String search;

    private MaterialStatus status;

    // только для суперадмина в «Все материалы»
    private UUID createdById;

    private MaterialSort sort;

    // язык названия для сортировки по алфавиту: ky, ru, en
    private String lang;
}
