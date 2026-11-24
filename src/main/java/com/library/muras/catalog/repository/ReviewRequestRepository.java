package com.library.muras.catalog.repository;

import com.library.muras.catalog.entity.ReviewRequest;
import com.library.muras.catalog.enums.ReviewDecision;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ReviewRequestRepository extends JpaRepository<ReviewRequest, UUID> {

    // активный запрос по материалу (он может быть только один)
    Optional<ReviewRequest> findByMaterialIdAndDecision(UUID materialId, ReviewDecision decision);

    // последний запрос: из него админ берёт причину отказа
    Optional<ReviewRequest> findFirstByMaterialIdOrderByRequestedAtDesc(UUID materialId);

    // вся история по материалу, для суперадмина
    List<ReviewRequest> findAllByMaterialIdOrderByRequestedAtDesc(UUID materialId);
}