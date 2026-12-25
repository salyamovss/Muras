package com.library.muras.catalog.repository;

import com.library.muras.catalog.entity.TopicRequest;
import com.library.muras.catalog.enums.TopicRequestStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TopicRequestRepository extends JpaRepository<TopicRequest, UUID> {

    List<TopicRequest> findAllByStatusOrderByCreatedAtAsc(TopicRequestStatus status);

    boolean existsByRequestedBy_IdAndStatusAndNameIgnoreCase(UUID userId, TopicRequestStatus status, String name);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from TopicRequest r where r.id = :id")
    Optional<TopicRequest> findForUpdate(@Param("id") UUID id);
}
