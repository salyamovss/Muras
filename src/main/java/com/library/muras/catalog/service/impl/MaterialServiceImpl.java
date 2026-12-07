package com.library.muras.catalog.service.impl;

import com.library.muras.auth.dal.entity.User;
import com.library.muras.auth.service.impl.CurrentUserService;
import com.library.muras.catalog.dto.requests.MaterialSaveRequest;
import com.library.muras.catalog.dto.requests.MaterialTranslationInput;
import com.library.muras.catalog.dto.requests.RejectPublicationRequest;
import com.library.muras.catalog.dto.requests.ReviewReasonRequest;
import com.library.muras.catalog.dto.requests.UnpublishRequest;
import com.library.muras.catalog.dto.response.MaterialResponse;
import com.library.muras.catalog.dto.response.ReviewRequestResponse;
import com.library.muras.catalog.entity.Category;
import com.library.muras.catalog.entity.Country;
import com.library.muras.catalog.entity.Language;
import com.library.muras.catalog.entity.Material;
import com.library.muras.catalog.entity.MaterialFile;
import com.library.muras.catalog.entity.MaterialTranslation;
import com.library.muras.catalog.entity.ReviewRequest;
import com.library.muras.catalog.enums.FileRole;
import com.library.muras.catalog.enums.MaterialStatus;
import com.library.muras.catalog.enums.ReviewDecision;
import com.library.muras.catalog.enums.ReviewRequestType;
import com.library.muras.catalog.event.MaterialReviewEvent;
import com.library.muras.catalog.exception.BadRequestException;
import com.library.muras.catalog.exception.ConflictException;
import com.library.muras.catalog.exception.ErrorCode;
import com.library.muras.catalog.exception.NotFoundException;
import com.library.muras.catalog.mapper.MaterialMapper;
import com.library.muras.catalog.mapper.MaterialTranslationMapper;
import com.library.muras.catalog.mapper.ReviewRequestMapper;
import com.library.muras.catalog.repository.CategoryRepository;
import com.library.muras.catalog.repository.CountryRepository;
import com.library.muras.catalog.repository.LanguageRepository;
import com.library.muras.catalog.repository.MaterialRepository;
import com.library.muras.catalog.repository.MaterialTranslationRepository;
import com.library.muras.catalog.repository.OriginalLanguageRepository;
import com.library.muras.catalog.repository.ReviewRemarkRepository;
import com.library.muras.catalog.repository.ReviewRequestRepository;
import com.library.muras.catalog.service.MaterialAccess;
import com.library.muras.catalog.service.MaterialService;
import com.library.muras.catalog.service.OriginalLanguageService;
import com.library.muras.common.EntityUtils;
import com.library.muras.common.SlugService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class MaterialServiceImpl implements MaterialService {

    // обязательные языковые версии; оригинал на одном из них не требует отдельного блока
    private static final Set<String> REQUIRED_LANGUAGES = OriginalLanguageService.MAIN_LANGUAGES;

    private final MaterialRepository materialRepository;
    private final MaterialTranslationRepository translationRepository;
    private final ReviewRequestRepository reviewRequestRepository;
    private final ReviewRemarkRepository reviewRemarkRepository;
    private final CountryRepository countryRepository;
    private final CategoryRepository categoryRepository;
    private final LanguageRepository languageRepository;
    private final OriginalLanguageRepository originalLanguageRepository;
    private final MaterialMapper materialMapper;
    private final MaterialTranslationMapper translationMapper;
    private final ReviewRequestMapper reviewRequestMapper;
    private final SlugService slugService;
    private final CurrentUserService currentUserService;
    private final MaterialAccess materialAccess;
    private final ApplicationEventPublisher eventPublisher;

    // ---------- создание, правка, чтение, удаление ----------

    @Transactional
    @Override
    public MaterialResponse createMaterial(MaterialSaveRequest request) {
        User currentUser = currentUserService.getCurrentUser();
        checkOriginalLanguageExists(request.originalLanguageCode());
        checkHasTitle(request);
        checkNoDuplicateLanguages(request.translations());

        Material material = materialMapper.toEntity(request);
        clearOriginalIfMainLanguage(material);
        applyReferences(material, request);
        material.setCreatedBy(currentUser);
        material.setMaterialStatus(MaterialStatus.DRAFT);

        Material saved = materialRepository.save(material);
        syncTranslations(saved, request.translations());
        return materialMapper.toResponse(saved);
    }

    @Transactional
    @Override
    public MaterialResponse updateMaterial(UUID materialId, MaterialSaveRequest request) {
        User currentUser = currentUserService.getCurrentUser();
        Material material = materialAccess.findVisible(materialId, currentUser);
        materialAccess.requireEditable(material, currentUser);
        checkOriginalLanguageExists(request.originalLanguageCode());
        checkHasTitle(request);
        checkNoDuplicateLanguages(request.translations());

        materialMapper.updateMaterial(request, material);
        clearOriginalIfMainLanguage(material);
        applyReferences(material, request);
        syncTranslations(material, request.translations());
        return materialMapper.toResponse(materialRepository.save(material));
    }

    @Transactional(readOnly = true)
    @Override
    public MaterialResponse getMaterialById(UUID materialId) {
        User currentUser = currentUserService.getCurrentUser();
        return materialMapper.toResponse(materialAccess.findVisible(materialId, currentUser));
    }

    @Transactional
    @Override
    public void deleteMaterial(UUID materialId) {
        User currentUser = currentUserService.getCurrentUser();
        Material material = materialAccess.findVisible(materialId, currentUser);
        if (!materialAccess.isOwner(material, currentUser)
                || !materialAccess.isOwnerEditableStatus(material.getMaterialStatus())) {
            throw new ConflictException(ErrorCode.MATERIAL_STATUS_CHANGED, "Material cannot be deleted in status: " + material.getMaterialStatus());
        }
        material.setEnabled(false);
        materialRepository.save(material);
    }

    // ---------- переходы статусов ----------

    @Transactional
    @Override
    public MaterialResponse submitForReview(UUID materialId) {
        User currentUser = currentUserService.getCurrentUser();
        Material material = materialAccess.findVisible(materialId, currentUser);
        if (!materialAccess.isOwner(material, currentUser)
                || !materialAccess.isOwnerEditableStatus(material.getMaterialStatus())) {
            throw new ConflictException(ErrorCode.MATERIAL_STATUS_CHANGED, "Material cannot be submitted in status: " + material.getMaterialStatus());
        }
        validateReadyForReview(material);

        createPendingRequest(material, ReviewRequestType.PUBLISH, currentUser, null);
        material.setMaterialStatus(MaterialStatus.PENDING_REVIEW);
        return materialMapper.toResponse(materialRepository.save(material));
    }

    @Transactional
    @Override
    public MaterialResponse approveAndPublish(UUID materialId) {
        User currentUser = currentUserService.getCurrentUser();
        materialAccess.requireSuperAdmin(currentUser);
        Material material = materialAccess.findVisible(materialId, currentUser);
        requireStatus(material, MaterialStatus.PENDING_REVIEW);
        // суперадмин мог править материал: проверяем полноту ещё раз
        validateReadyForReview(material);

        decidePendingRequest(material, ReviewDecision.APPROVED, currentUser, null);

        // slug создаётся один раз: при повторной публикации ссылка не меняется
        if (material.getSlug() == null) {
            material.setSlug(slugService.generateUniqueSlug(findTranslation(material, "en").getTitle()));
        }
        material.setPublishedAt(Instant.now());
        material.setMaterialStatus(MaterialStatus.PUBLISHED);
        return materialMapper.toResponse(materialRepository.save(material));
    }

    @Transactional
    @Override
    public MaterialResponse rejectPublication(UUID materialId, RejectPublicationRequest request) {
        User currentUser = currentUserService.getCurrentUser();
        materialAccess.requireSuperAdmin(currentUser);
        Material material = materialAccess.findVisible(materialId, currentUser);
        requireStatus(material, MaterialStatus.PENDING_REVIEW);

        String reason = request == null || isBlank(request.reason()) ? null : request.reason().trim();
        ReviewRequest pending = findPendingRequest(material);
        if (reason == null && reviewRemarkRepository.countByReviewRequestId(pending.getId()) == 0) {
            throw new BadRequestException(ErrorCode.RETURN_REASON_REQUIRED, "Add a reason or remarks to the versions before returning the material");
        }

        decidePendingRequest(material, ReviewDecision.REJECTED, currentUser, reason);
        material.setMaterialStatus(MaterialStatus.REJECTED);
        return materialMapper.toResponse(materialRepository.save(material));
    }

    @Transactional
    @Override
    public MaterialResponse requestDeletion(UUID materialId, ReviewReasonRequest request) {
        User currentUser = currentUserService.getCurrentUser();
        Material material = materialAccess.findVisible(materialId, currentUser);
        if (!materialAccess.isOwner(material, currentUser)) {
            throw new NotFoundException(ErrorCode.MATERIAL_NOT_FOUND, "Material Not Found: " + materialId);
        }
        requireStatus(material, MaterialStatus.PUBLISHED);

        createPendingRequest(material, ReviewRequestType.DELETE, currentUser, request.reason());
        material.setMaterialStatus(MaterialStatus.DELETE_REQUESTED);
        return materialMapper.toResponse(materialRepository.save(material));
    }

    @Transactional
    @Override
    public MaterialResponse approveDeletion(UUID materialId) {
        User currentUser = currentUserService.getCurrentUser();
        materialAccess.requireSuperAdmin(currentUser);
        Material material = materialAccess.findVisible(materialId, currentUser);
        requireStatus(material, MaterialStatus.DELETE_REQUESTED);

        decidePendingRequest(material, ReviewDecision.APPROVED, currentUser, null);
        // снятый материал уходит в архив; slug сохраняем, чтобы ссылка не менялась при возврате
        material.setPublishedAt(null);
        material.setMaterialStatus(MaterialStatus.ARCHIVED);
        return materialMapper.toResponse(materialRepository.save(material));
    }

    @Transactional
    @Override
    public MaterialResponse unpublish(UUID materialId, UnpublishRequest request) {
        User currentUser = currentUserService.getCurrentUser();
        materialAccess.requireSuperAdmin(currentUser);
        Material material = materialAccess.findVisible(materialId, currentUser);
        String reason = request == null || isBlank(request.reason()) ? null : request.reason().trim();

        if (material.getMaterialStatus() == MaterialStatus.DELETE_REQUESTED) {
            decidePendingRequest(material, ReviewDecision.APPROVED, currentUser, reason);
        } else {
            requireStatus(material, MaterialStatus.PUBLISHED);
            // в истории это выглядит как запрос на снятие, который суперадмин сразу одобрил
            ReviewRequest unpublished = new ReviewRequest();
            unpublished.setMaterial(material);
            unpublished.setRequestType(ReviewRequestType.DELETE);
            unpublished.setRequestedBy(currentUser);
            unpublished.setRequestReason(reason);
            unpublished.setDecision(ReviewDecision.APPROVED);
            unpublished.setDecidedBy(currentUser);
            unpublished.setDecidedAt(Instant.now());
            ReviewRequest saved = reviewRequestRepository.save(unpublished);
            eventPublisher.publishEvent(new MaterialReviewEvent(material.getId(), saved.getId(),
                    ReviewRequestType.DELETE, ReviewDecision.APPROVED, reason, true));
        }
        material.setPublishedAt(null);
        material.setMaterialStatus(MaterialStatus.ARCHIVED);
        return materialMapper.toResponse(materialRepository.save(material));
    }

    @Transactional
    @Override
    public MaterialResponse restoreFromArchive(UUID materialId) {
        User currentUser = currentUserService.getCurrentUser();
        materialAccess.requireSuperAdmin(currentUser);
        Material material = materialAccess.findVisible(materialId, currentUser);
        requireStatus(material, MaterialStatus.ARCHIVED);
        validateReadyForReview(material);

        if (material.getSlug() == null) {
            material.setSlug(slugService.generateUniqueSlug(findTranslation(material, "en").getTitle()));
        }
        material.setPublishedAt(Instant.now());
        material.setMaterialStatus(MaterialStatus.PUBLISHED);
        return materialMapper.toResponse(materialRepository.save(material));
    }

    @Transactional
    @Override
    public MaterialResponse returnToAuthor(UUID materialId) {
        User currentUser = currentUserService.getCurrentUser();
        materialAccess.requireSuperAdmin(currentUser);
        Material material = materialAccess.findVisible(materialId, currentUser);
        requireStatus(material, MaterialStatus.ARCHIVED);

        material.setMaterialStatus(MaterialStatus.DRAFT);
        return materialMapper.toResponse(materialRepository.save(material));
    }

    @Transactional
    @Override
    public MaterialResponse rejectDeletion(UUID materialId, ReviewReasonRequest request) {
        User currentUser = currentUserService.getCurrentUser();
        materialAccess.requireSuperAdmin(currentUser);
        Material material = materialAccess.findVisible(materialId, currentUser);
        requireStatus(material, MaterialStatus.DELETE_REQUESTED);

        decidePendingRequest(material, ReviewDecision.REJECTED, currentUser, request.reason());
        material.setMaterialStatus(MaterialStatus.PUBLISHED);
        return materialMapper.toResponse(materialRepository.save(material));
    }

    @Transactional(readOnly = true)
    @Override
    public ReviewRequestResponse getLastReviewRequest(UUID materialId) {
        User currentUser = currentUserService.getCurrentUser();
        materialAccess.findVisible(materialId, currentUser);
        return reviewRequestRepository.findFirstByMaterialIdOrderByRequestedAtDesc(materialId)
                .map(reviewRequestMapper::toResponse)
                .orElseThrow(() -> new NotFoundException(ErrorCode.REVIEW_NOT_FOUND, "No review requests for material: " + materialId));
    }

    private void requireStatus(Material material, MaterialStatus expected) {
        if (material.getMaterialStatus() != expected) {
            throw new ConflictException(ErrorCode.MATERIAL_STATUS_CHANGED,
                    "Material must be in status " + expected + ", current: " + material.getMaterialStatus());
        }
    }

    // ---------- запросы на проверку ----------

    private void createPendingRequest(Material material, ReviewRequestType type, User user, String reason) {
        if (reviewRequestRepository.findByMaterialIdAndDecision(material.getId(), ReviewDecision.PENDING).isPresent()) {
            throw new ConflictException(ErrorCode.REVIEW_ALREADY_PENDING, "Material already has a pending review request");
        }
        ReviewRequest request = new ReviewRequest();
        request.setMaterial(material);
        request.setRequestType(type);
        request.setRequestedBy(user);
        request.setRequestReason(reason);
        ReviewRequest saved = reviewRequestRepository.save(request);
        eventPublisher.publishEvent(
                new MaterialReviewEvent(material.getId(), saved.getId(), type, ReviewDecision.PENDING, reason));
    }

    private void decidePendingRequest(Material material, ReviewDecision decision, User user, String comment) {
        ReviewRequest request = findPendingRequest(material);
        request.setDecision(decision);
        request.setDecidedBy(user);
        request.setDecisionComment(comment);
        request.setDecidedAt(Instant.now());
        reviewRequestRepository.save(request);
        eventPublisher.publishEvent(
                new MaterialReviewEvent(material.getId(), request.getId(), request.getRequestType(), decision, comment));
    }

    private ReviewRequest findPendingRequest(Material material) {
        return reviewRequestRepository
                .findByMaterialIdAndDecision(material.getId(), ReviewDecision.PENDING)
                .orElseThrow(() -> new ConflictException(ErrorCode.REVIEW_NOT_ACTIVE, "No pending review request for this material"));
    }

    // ---------- справочники и переводы ----------

    // язык оригинала берётся из отдельного справочника, который ведёт суперадмин.
    // Если нужного языка нет, админ отправляет запрос через /original-languages/requests.
    private void checkOriginalLanguageExists(String code) {
        if (!originalLanguageRepository.existsById(code)) {
            throw new NotFoundException(ErrorCode.LANGUAGE_NOT_FOUND,
                    "Original language not found: " + code + ". Ask the superadmin to add it");
        }
    }

    // если язык оригинала ky, ru или en, отдельная версия оригинала не нужна:
    // оригиналом считается основная версия на этом языке
    private void clearOriginalIfMainLanguage(Material material) {
        if (OriginalLanguageService.isMain(material.getOriginalLanguageCode())) {
            material.setOriginalTitle(null);
            material.setOriginalDescription(null);
            material.setOriginalKeywords(null);
            material.setOriginalAuthorName(null);
            material.setOriginalPlaceOfOrigin(null);
            material.setOriginalSource(null);
            material.setOriginalRightsHolder(null);
        }
    }

    // название нужно хотя бы на одном языке: в языковой версии или в оригинале
    private void checkHasTitle(MaterialSaveRequest request) {
        boolean original = !OriginalLanguageService.isMain(request.originalLanguageCode())
                && !isBlank(request.originalTitle());
        if (request.translations().isEmpty() && !original) {
            throw new BadRequestException(ErrorCode.REQUIRED_FIELDS_MISSING, "Fill in required fields: title",
                    Map.of("fields", List.of("title")));
        }
    }

    private void checkNoDuplicateLanguages(List<MaterialTranslationInput> inputs) {
        Set<String> codes = new HashSet<>();
        for (MaterialTranslationInput input : inputs) {
            if (!codes.add(input.languageCode())) {
                throw new BadRequestException(ErrorCode.TRANSLATION_DUPLICATE,
                        "Duplicate translation language: " + input.languageCode(),
                        Map.of("language", input.languageCode()));
            }
        }
    }

    // страна и категории; тип материала ставится по загруженному файлу
    private void applyReferences(Material material, MaterialSaveRequest request) {
        Country country = null;
        if (request.countryId() != null) {
            country = countryRepository.findById(request.countryId())
                    .orElseThrow(() -> new NotFoundException(ErrorCode.COUNTRY_NOT_FOUND, "Country not found: " + request.countryId()));
        }
        Set<Category> categories = EntityUtils.findAllByIdsOrThrow(
                request.categoryIds(),
                categoryRepository::findAllById,
                Category::getId,
                "Categories",
                ErrorCode.CATEGORY_NOT_FOUND
        );
        material.setCountry(country);
        material.setCategories(categories);
    }

    // приводит версии материала к списку из запроса: меняет, добавляет, удаляет лишние
    private void syncTranslations(Material material, List<MaterialTranslationInput> inputs) {
        Set<String> codes = inputs.stream().map(MaterialTranslationInput::languageCode).collect(Collectors.toSet());

        Map<String, Language> languages = languageRepository.findAllById(codes).stream()
                .collect(Collectors.toMap(Language::getCode, Function.identity()));
        for (String code : codes) {
            if (!languages.containsKey(code)) {
                throw new NotFoundException(ErrorCode.LANGUAGE_NOT_FOUND, "Language Code Not Found: " + code);
            }
        }

        List<MaterialTranslation> toRemove = material.getTranslations().stream()
                .filter(t -> !codes.contains(t.getLanguage().getCode()))
                .toList();
        translationRepository.deleteAll(toRemove);
        material.getTranslations().removeAll(toRemove);

        Map<String, MaterialTranslation> existing = material.getTranslations().stream()
                .collect(Collectors.toMap(t -> t.getLanguage().getCode(), Function.identity()));

        for (MaterialTranslationInput input : inputs) {
            MaterialTranslation translation = existing.get(input.languageCode());
            if (translation == null) {
                translation = translationMapper.toEntity(input);
                translation.setMaterial(material);
                translation.setLanguage(languages.get(input.languageCode()));
                translation = translationRepository.save(translation);
                material.getTranslations().add(translation);
            } else {
                translationMapper.updateEntity(input, translation);
            }
        }
    }

    private MaterialTranslation findTranslation(Material material, String code) {
        return material.getTranslations().stream()
                .filter(t -> t.getLanguage().getCode().equals(code))
                .findFirst()
                .orElseThrow(() -> new BadRequestException(ErrorCode.TRANSLATION_MISSING,
                        "Need translation for language: " + code, Map.of("language", code)));
    }

    // ---------- проверка полноты ----------

    // все проблемы собираем в одно сообщение, чтобы админ исправил всё за раз.
    // Обязательны все поля: админ заполняет один язык, остальные переводятся автоматически
    private void validateReadyForReview(Material material) {
        List<String> problems = new ArrayList<>();

        if (isBlank(material.getYearOrPeriod())) problems.add("yearOrPeriod");
        if (material.getCountry() == null) problems.add("country");
        if (material.getCategories().isEmpty()) problems.add("category");
        MaterialFile primary = material.getFiles().stream()
                .filter(f -> f.getFileRole() == FileRole.PRIMARY).findFirst().orElse(null);
        if (primary == null) problems.add("file");
        // у фотографии обложкой служит сам снимок
        boolean primaryIsImage = primary != null && primary.getContentType().startsWith("image/");
        boolean hasCover = material.getFiles().stream().anyMatch(f -> f.getFileRole() == FileRole.COVER);
        if (!hasCover && !primaryIsImage) problems.add("cover");

        Map<String, MaterialTranslation> byCode = material.getTranslations().stream()
                .collect(Collectors.toMap(t -> t.getLanguage().getCode(), Function.identity()));

        for (String code : REQUIRED_LANGUAGES) {
            MaterialTranslation t = byCode.get(code);
            if (t == null) {
                problems.add("translation " + code);
                continue;
            }
            if (isBlank(t.getTitle())) problems.add(code + ": title");
            if (isBlank(t.getDescription())) problems.add(code + ": description");
            if (isBlank(t.getKeywords())) problems.add(code + ": keywords");
            if (isBlank(t.getAuthorName())) problems.add(code + ": authorName");
            if (isBlank(t.getPlaceOfOrigin())) problems.add(code + ": placeOfOrigin");
            if (isBlank(t.getSource())) problems.add(code + ": source");
            if (isBlank(t.getRightsHolder())) problems.add(code + ": rightsHolder");
        }

        // slug строится из английского названия
        MaterialTranslation en = byCode.get("en");
        if (en != null && !isBlank(en.getTitle())
                && !en.getTitle().toLowerCase(Locale.ROOT).matches(".*[a-z0-9].*")) {
            problems.add("en: title must contain latin letters or digits");
        }

        if (!REQUIRED_LANGUAGES.contains(material.getOriginalLanguageCode())) {
            if (isBlank(material.getOriginalTitle())) problems.add("originalTitle");
            if (isBlank(material.getOriginalDescription())) problems.add("originalDescription");
            if (isBlank(material.getOriginalKeywords())) problems.add("originalKeywords");
            if (isBlank(material.getOriginalAuthorName())) problems.add("originalAuthorName");
            if (isBlank(material.getOriginalPlaceOfOrigin())) problems.add("originalPlaceOfOrigin");
            if (isBlank(material.getOriginalSource())) problems.add("originalSource");
            if (isBlank(material.getOriginalRightsHolder())) problems.add("originalRightsHolder");
        }

        if (!problems.isEmpty()) {
            throw new BadRequestException(ErrorCode.REQUIRED_FIELDS_MISSING,
                    "Fill in required fields: " + String.join(", ", problems), Map.of("fields", problems));
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}