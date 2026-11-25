package com.library.muras.catalog.exception;

import lombok.Getter;

@Getter
public class RangeNotSatisfiableException extends RuntimeException {

    private final long totalSize;

    public RangeNotSatisfiableException(long totalSize) {
        super("Requested range not satisfiable");
        this.totalSize = totalSize;
    }
}
