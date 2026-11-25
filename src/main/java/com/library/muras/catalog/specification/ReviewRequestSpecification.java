package com.library.muras.catalog.specification;

import com.library.muras.catalog.dto.requests.ReviewRequestFilter;
import com.library.muras.catalog.entity.*;
import org.springframework.data.jpa.domain.Specification;

import java.util.UUID;

public final class ReviewRequestSpecification {

    private ReviewRequestSpecification() {
    }

    public static Specification<ReviewRequest> requestedBy(UUID userId) {
        if (userId == null) {
            return Specification.unrestricted();
        }
        return (root, query, cb) -> cb.equal(root.get(ReviewRequest_.requestedBy).get("id"), userId);
    }

    // удалённые мягким удалением материалы в списках не показываем
    public static Specification<ReviewRequest> materialEnabled() {
        return (root, query, cb) -> cb.isTrue(root.get(ReviewRequest_.material).get(Material_.enabled));
    }

    public static Specification<ReviewRequest> withFilters(ReviewRequestFilter filter) {
        Specification<ReviewRequest> spec = Specification.unrestricted();
        if (filter == null) {
            return spec;
        }
        if (filter.getType() != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get(ReviewRequest_.requestType), filter.getType()));
        }
        if (filter.getDecision() != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get(ReviewRequest_.decision), filter.getDecision()));
        }
        if (filter.getMaterialTypeCode() != null && !filter.getMaterialTypeCode().isBlank()) {
            spec = spec.and((root, query, cb) -> cb.equal(
                    root.join(ReviewRequest_.material).join(Material_.materialType).get(MaterialType_.code),
                    filter.getMaterialTypeCode()));
        }
        if (filter.getSearch() != null && !filter.getSearch().isBlank()) {
            spec = spec.and((root, query, cb) -> MaterialSpecification.titleContains(
                    root.get(ReviewRequest_.material), filter.getSearch(), query, cb));
        }
        return spec;
    }
}
