package com.library.muras.catalog.specification;

import com.library.muras.catalog.dto.requests.MaterialFilterRequest;
import com.library.muras.catalog.entity.*;
import com.library.muras.catalog.enums.MaterialStatus;
import org.springframework.data.jpa.domain.Specification;

import java.util.UUID;

public class MaterialSpecification {

    public static Specification<Material> hasMaterialTypeCode(String materialTypeCode){
        if(materialTypeCode == null || materialTypeCode.isBlank()){return Specification.unrestricted();}
        return(root, query, cb) ->
                cb.equal(root.join(Material_.materialType).get(MaterialType_.code),
                        materialTypeCode);
    }
    public static Specification<Material> hasCountryId(UUID countryId){
        if(countryId == null){ return Specification.unrestricted();}
        return (root, query, cb) ->
                cb.equal(root.join(Material_.country).get(Country_.id),
                        countryId);
    }
    public static Specification<Material> hasYearRange(Integer yearFrom, Integer yearTo){
        if(yearFrom != null && yearTo != null){return (root, query, cb) ->
                cb.between(root.get(Material_.year),
                        yearFrom, yearTo);}
        if(yearFrom != null){return (root, query, cb) ->
                cb.greaterThanOrEqualTo(root.get(Material_.year),
                        yearFrom);}
        if(yearTo != null){return(root, query, cb) ->
                cb.lessThanOrEqualTo(root.get(Material_.year),
                        yearTo);}
        return Specification.unrestricted();
    }
    public static Specification<Material> hasAuthorId(UUID authorId){
        if(authorId == null){return Specification.unrestricted();}
        return(root, query, cb) ->
                cb.equal(root.join(Material_.authors).get(Author_.id),
                        authorId);
    }
    public  static Specification<Material> hasCategoryId(UUID categoryId){
        if(categoryId == null){return Specification.unrestricted();}
        return (root, query, cb) ->
                cb.equal(root.join(Material_.categories).get(Category_.id),
                        categoryId);
    }
    public static Specification<Material> isPublishedAndEnabled() {
        return (root, query, cb) ->
                cb.and(
                        cb.equal(
                                root.get(Material_.materialStatus),
                                MaterialStatus.PUBLISHED
                        ),
                        cb.isTrue(root.get(Material_.enabled))
                );
    }
    public static Specification<Material> withFilters(
            MaterialFilterRequest filters
    ) {
        Specification<Material> spec = isPublishedAndEnabled();

        if (filters == null) {
            return spec;
        }

        return spec
                .and(hasMaterialTypeCode(filters.getMaterialTypeCode()))
                .and(hasCountryId(filters.getCountryId()))
                .and(hasAuthorId(filters.getAuthorId()))
                .and(hasCategoryId(filters.getCategoryId()))
                .and(hasYearRange(
                        filters.getYearFrom(),
                        filters.getYearTo()
                ));
    }
}
