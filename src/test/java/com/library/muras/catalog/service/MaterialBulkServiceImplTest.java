package com.library.muras.catalog.service;

import com.library.muras.catalog.dto.response.BulkSubmitResponse;
import com.library.muras.catalog.exception.BadRequestException;
import com.library.muras.catalog.exception.ConflictException;
import com.library.muras.catalog.exception.ErrorCode;
import com.library.muras.catalog.service.impl.MaterialBulkServiceImpl;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class MaterialBulkServiceImplTest {

    private final MaterialService materialService = mock(MaterialService.class);
    private final MaterialBulkServiceImpl service = new MaterialBulkServiceImpl(materialService);

    @Test
    void submitsWhatItCanAndReportsTheRest() {
        UUID ready = UUID.randomUUID();
        UUID incomplete = UUID.randomUUID();
        UUID published = UUID.randomUUID();
        when(materialService.submitForReview(incomplete))
                .thenThrow(new BadRequestException(ErrorCode.REQUIRED_FIELDS_MISSING, "Fill in required fields: source",
                        Map.of("fields", List.of("source"))));
        when(materialService.submitForReview(published))
                .thenThrow(new ConflictException(ErrorCode.MATERIAL_STATUS_CHANGED,
                        "Material cannot be submitted in status: PUBLISHED"));

        BulkSubmitResponse response = service.submitForReview(List.of(ready, incomplete, ready, published));

        assertThat(response.submitted()).containsExactly(ready);
        assertThat(response.failed()).containsExactly(
                new BulkSubmitResponse.Failure(incomplete, ErrorCode.REQUIRED_FIELDS_MISSING,
                        "Fill in required fields: source", Map.of("fields", List.of("source"))),
                new BulkSubmitResponse.Failure(published, ErrorCode.MATERIAL_STATUS_CHANGED,
                        "Material cannot be submitted in status: PUBLISHED", Map.of()));
        verify(materialService, times(1)).submitForReview(ready);
    }
}
