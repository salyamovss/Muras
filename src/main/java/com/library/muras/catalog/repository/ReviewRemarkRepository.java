package com.library.muras.catalog.repository;

import com.library.muras.catalog.entity.ReviewRemark;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ReviewRemarkRepository extends JpaRepository<ReviewRemark, UUID> {

    List<ReviewRemark> findAllByReviewRequestIdOrderByCreatedAt(UUID reviewRequestId);

    long countByReviewRequestId(UUID reviewRequestId);
}
