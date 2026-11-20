package com.library.muras.catalog.service.impl;

import com.library.muras.auth.dal.entity.User;
import com.library.muras.auth.dal.repository.UserRepository;
import com.library.muras.auth.service.impl.CurrentUserService;
import com.library.muras.catalog.dto.requests.MaterialCreateRequest;
import com.library.muras.catalog.dto.requests.MaterialFilterRequest;
import com.library.muras.catalog.dto.requests.MaterialUpdateRequest;
import com.library.muras.catalog.dto.response.MaterialResponse;
import com.library.muras.catalog.entity.*;
import com.library.muras.catalog.enums.FileRole;
import com.library.muras.catalog.enums.MaterialStatus;
import com.library.muras.catalog.exception.BadRequestException;
import com.library.muras.catalog.exception.NotFoundException;
import com.library.muras.catalog.mapper.MaterialMapper;
import com.library.muras.catalog.mapper.MaterialTranslationMapper;
import com.library.muras.catalog.repository.*;
import com.library.muras.catalog.service.MaterialService;
import com.library.muras.catalog.specification.MaterialSpecification;
import com.library.muras.common.SlugService;
import com.library.muras.common.EntityUtils;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Set;
import java.util.*;

@Service
@RequiredArgsConstructor
public class MaterialServiceImpl implements MaterialService {
    private final MaterialRepository materialRepository;
    private final CategoryRepository categoryRepository;
    private final AuthorRepository authorRepository;
    private final MaterialTranslationRepository materialTranslationRepository;
    private final LanguageRepository languageRepository;
    private final MaterialTypeRepository materialTypeRepository;
    private final MaterialTranslationMapper materialTranslationMapper;
    private final MaterialMapper materialMapper;
    private final CountryRepository countryRepository;
    private final SlugService slugService;
    private final MaterialFileRepository materialFileRepository;
    private final UserRepository userRepository;
    private final CurrentUserService currentUserService;

    @Transactional
    @Override
    public MaterialResponse createMaterial(MaterialCreateRequest request){
        MaterialType materialType = materialTypeRepository.findById(request.getMaterialTypeId())
                .orElseThrow(() -> new NotFoundException("Material Type Not Found " + request.getMaterialTypeId()));
        Country country = countryRepository.findById(request.getCountryId())
                .orElseThrow(() -> new NotFoundException("Country not found: " + request.getCountryId()));
        Set<Category> categories = EntityUtils.findAllByIdsOrThrow(
                request.getCategoryIds(),
                categoryRepository::findAllById,
                Category::getId,
                "Categories"
        );

        Set<Author> authors = EntityUtils.findAllByIdsOrThrow(
                request.getAuthorIds(),
                authorRepository::findAllById,
                Author::getId,
                "Authors"
        );
        User currentUser = currentUserService.getCurrentUser();

        Material material = materialMapper.toEntity(request);
        material.setMaterialType(materialType);
        material.setCreatedBy(currentUser);
        material.setMaterialStatus(MaterialStatus.DRAFT);
        material.setCategories(categories);
        material.setAuthors(authors);
        material.setCountry(country);
        material.setCreatedAt(Instant.now());
        Material savedMaterial = materialRepository.save(material);
        return materialMapper.toResponse(savedMaterial);
    }
    @Override
    public MaterialResponse getMaterialById(UUID materialId){
        Material material = materialRepository.findById(materialId)
                .orElseThrow(() -> new NotFoundException("Material Not Found: " + materialId));
        if(!material.isEnabled()){ throw new NotFoundException("Material Not Found " + materialId);}
        User currentUser = currentUserService.getCurrentUser();
        if(material.getCreatedBy().getId() != currentUser.getId()){
            throw new BadRequestException("You're not allowed to view that material");
        }
        return materialMapper.toResponse(material);
    }
    @Transactional
    @Override
    public MaterialResponse updateMaterial(UUID materialId, MaterialUpdateRequest request){
        Material material = materialRepository.findById(materialId)
                .orElseThrow(() -> new NotFoundException("Material Not Found: " + materialId));
        if(material.getMaterialStatus() != MaterialStatus.DRAFT && material.getMaterialStatus() != MaterialStatus.CHANGES_REQUESTED){
            throw new BadRequestException("Material cannot be edited in status: " + material.getMaterialStatus());
        }
        if(!material.isEnabled()){throw new NotFoundException("Material Not Found " + materialId);}
        User currentUser = currentUserService.getCurrentUser();
        if(material.getCreatedBy().getId() != currentUser.getId()){
            throw new BadRequestException("You're Not Allowed to Edit this material");
        }
        materialMapper.updateMaterial(request, material);
        Material saved = materialRepository.save(material);
        return materialMapper.toResponse(saved);
    }
    @Transactional
    @Override
    public void deleteMaterialById(UUID materialId) {
        Material material = materialRepository.findById(materialId)
                .orElseThrow(() -> new NotFoundException("Material Not Found " + materialId));
        if(material.getMaterialStatus() != MaterialStatus.DRAFT && material.getMaterialStatus() != MaterialStatus.CHANGES_REQUESTED && material.getMaterialStatus() != MaterialStatus.REJECTED){
            throw new BadRequestException("Material cannot be edited in status: " + material.getMaterialStatus());
        }
        if(material.isEnabled()){ throw new NotFoundException("This material id deleted already " + material.isEnabled());}
        material.setEnabled(false);

    }
    @Transactional
    @Override
    public MaterialResponse submitMaterial(UUID materialId) {
        Material material = materialRepository.findById(materialId)
                .orElseThrow(() -> new NotFoundException("Material Not Found: " + materialId));
        if(material.getMaterialStatus() != MaterialStatus.DRAFT && material.getMaterialStatus() != MaterialStatus.CHANGES_REQUESTED){
            throw new BadRequestException("Material cannot be submitted in that status" + material.getMaterialStatus());
        }
        User currentUser = currentUserService.getCurrentUser();
        if(material.getCreatedBy().getId() != currentUser.getId()){
            throw new BadRequestException("You're Not Allowed to submit this material");
        }
        List<MaterialFile> files = materialFileRepository.findMaterialFileByMaterialId(materialId);
        boolean hasCover = files.stream()
                        .anyMatch(file -> file.getFileRole() == FileRole.COVER);
        boolean hasPrimary = files.stream()
                        .anyMatch(file -> file.getFileRole() == FileRole.PRIMARY);
        if(!hasCover || !hasPrimary){ throw new BadRequestException("Material cover and material primary file needed for submitting");}
        material.setMaterialStatus(MaterialStatus.IN_REVIEW);
        Material saved = materialRepository.save(material);
        return materialMapper.toResponse(saved);
    }

    @Transactional
    @Override
    public void publishMaterial(UUID materialId) {
        Material material = materialRepository.findById(materialId)
                .orElseThrow(() -> new NotFoundException("Material Not Found: " + materialId));
        if(!material.isEnabled()){throw new NotFoundException("Mateial Not Found "  +materialId);}
        if(material.getMaterialStatus() != MaterialStatus.APPROVED){
            throw new BadRequestException("Material Status must be approved: " + material.getMaterialStatus());
        }
        if(material.getOriginalTitle() == null && material.getOriginalDescription() == null && material.getOriginalLanguageCode() == null){
            throw new BadRequestException("Null Datas");
        }
        List<MaterialTranslation> translations = materialTranslationRepository.findAllByMaterialId(materialId);
        Set<String> codes = new HashSet<>();
        for (MaterialTranslation translation : translations) {
            codes.add(translation.getLanguage().getCode());
        }
        List<String> requiredCodes = new ArrayList<>(List.of("ky", "ru", "en"));
            for (String requiredCode : requiredCodes) {
                if(!codes.contains(requiredCode))
                    throw new BadRequestException("Need Translations for language: " + requiredCode);
                }
            String enTitle = "";
            if(material.getOriginalLanguageCode().equals("en")){
                enTitle = material.getOriginalTitle();
            }else{
                for (MaterialTranslation translation : translations) {
                    translation.getLanguage().getCode().equals("en");
                    enTitle = translation.getTitle();
                }
            }
        String slug = slugService.generateUniqueSlug(enTitle);
            material.setSlug(slug);
            material.setPublishedAt(Instant.now());
            materialRepository.save(material);
            }

    @Override
    @Transactional
    public Page<MaterialResponse> getMaterials(
            MaterialFilterRequest filters,
            int page,
            int size
    ) {
        if (page < 0) {
            throw new BadRequestException("Page cannot be negative");
        }

        if (size < 1 || size > 100) {
            throw new BadRequestException("Size must be between 1 and 100");
        }

        if (filters != null
                && filters.getYearFrom() != null
                && filters.getYearTo() != null
                && filters.getYearFrom() > filters.getYearTo()) {
            throw new BadRequestException("yearFrom cannot exceed yearTo");
        }

        Pageable pageable = PageRequest.of(
                page,
                size,
                Sort.by(Sort.Direction.DESC, "createdAt")
        );

        Specification<Material> spec =
                MaterialSpecification.withFilters(filters);

        Page<Material> materials =
                materialRepository.findAll(spec, pageable);

        return materials.map(materialMapper::toResponse);
    }
}





