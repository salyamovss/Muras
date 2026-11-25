package com.library.muras.catalog.repository;

import com.library.muras.catalog.enums.MaterialStatus;

public interface StatusCount {
    MaterialStatus getStatus();

    long getTotal();
}
