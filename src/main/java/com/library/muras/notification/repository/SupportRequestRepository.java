package com.library.muras.notification.repository;

import com.library.muras.notification.entity.SupportRequest;
import com.library.muras.notification.entity.SupportRequestStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface SupportRequestRepository extends JpaRepository<SupportRequest, UUID> {

    Page<SupportRequest> findByStatus(SupportRequestStatus status, Pageable pageable);

    long countByStatus(SupportRequestStatus status);
}
