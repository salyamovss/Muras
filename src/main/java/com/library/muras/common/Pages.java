package com.library.muras.common;

import com.library.muras.catalog.exception.ErrorCode;
import com.library.muras.catalog.exception.BadRequestException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

public final class Pages {

    public static final int MAX_SIZE = 100;

    private Pages() {
    }

    public static Pageable of(int page, int size, Sort sort) {
        if (page < 0) {
            throw new BadRequestException(ErrorCode.INVALID_PARAMETER, "Page cannot be negative");
        }
        if (size < 1 || size > MAX_SIZE) {
            throw new BadRequestException(ErrorCode.INVALID_PARAMETER, "Size must be between 1 and " + MAX_SIZE);
        }
        return PageRequest.of(page, size, sort);
    }
}
