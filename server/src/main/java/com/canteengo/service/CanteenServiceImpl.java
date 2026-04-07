package com.canteengo.service;

import com.canteengo.exception.BusinessRuleException;
import com.canteengo.exception.ResourceNotFoundException;
import com.canteengo.exception.ValidationException;
import com.canteengo.model.entity.Canteen;
import com.canteengo.model.entity.CanteenSettings;
import com.canteengo.model.entity.College;
import com.canteengo.model.enums.StockTrackingMode;
import com.canteengo.repository.CanteenRepository;
import com.canteengo.repository.CanteenSettingsRepository;
import com.canteengo.repository.CollegeRepository;
import com.canteengo.security.SecurityUtils;
import com.canteengo.security.annotation.RequireCanteenScope;
import com.canteengo.security.dto.AuthenticatedUser;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class CanteenServiceImpl implements CanteenService {

    private final CanteenRepository canteenRepository;
    private final CollegeRepository collegeRepository;
    private final CanteenSettingsRepository canteenSettingsRepository;
    private final SecurityUtils securityUtils;

    @Override
    @Transactional(readOnly = true)
    public List<CanteenResponse> listByCollege(UUID collegeId) {
        return canteenRepository.findAllByCollegeIdAndIsActiveTrue(collegeId)
                .stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<CanteenResponse> getById(UUID id) {
        return canteenRepository.findByIdAndIsActiveTrue(id)
                .map(this::toResponse);
    }

    @Override
    @Transactional
    public CanteenResponse create(CreateRequest request) {
        if (!securityUtils.isDeveloper()) {
            throw new com.canteengo.exception.AccessDeniedException("Only developers can create canteens");
        }

        if (request.name() == null || request.name().isBlank()) {
            throw new ValidationException("Canteen name is required");
        }
        if (request.collegeId() == null) {
            throw new ValidationException("College ID is required");
        }

        College college = collegeRepository.findByIdAndIsActiveTrue(request.collegeId())
                .orElseThrow(() -> new ResourceNotFoundException("College not found"));

        if (canteenRepository.existsByNameAndCollegeIdAndIsActiveTrue(request.name(), request.collegeId())) {
            throw new BusinessRuleException("Canteen with this name already exists in the college");
        }

        Canteen canteen = Canteen.builder()
                .name(request.name())
                .description(request.description())
                .college(college)
                .isActive(true)
                .build();

        canteen = canteenRepository.save(canteen);

        CanteenSettings settings = CanteenSettings.builder()
                .canteen(canteen)
                .stockTrackingMode(StockTrackingMode.BOOLEAN)
                .sharedMenuMode(false)
                .multiFoodcourtOrdering(false)
                .maxOrderItems(10)
                .build();
        canteenSettingsRepository.save(settings);

        log.info("Canteen created: id={}, name={}, collegeId={}", canteen.getId(), canteen.getName(), college.getId());
        return toResponse(canteen);
    }

    @Override
    @Transactional
    @RequireCanteenScope
    public CanteenResponse update(UUID id, UpdateRequest request) {
        Canteen canteen = canteenRepository.findByIdAndCollegeIdAndIsActiveTrue(id, securityUtils.getCurrentCollegeId())
                .orElseThrow(() -> new ResourceNotFoundException("Canteen not found"));

        if (request.name() != null && !request.name().isBlank()) {
            canteen.setName(request.name());
        }
        if (request.description() != null) {
            canteen.setDescription(request.description());
        }

        canteen = canteenRepository.save(canteen);
        log.info("Canteen updated: id={}", canteen.getId());
        return toResponse(canteen);
    }

    @Override
    @Transactional
    public void deactivate(UUID id) {
        if (!securityUtils.isDeveloper()) {
            throw new com.canteengo.exception.AccessDeniedException("Only developers can deactivate canteens");
        }

        Canteen canteen = canteenRepository.findByIdAndIsActiveTrue(id)
                .orElseThrow(() -> new ResourceNotFoundException("Canteen not found"));

        canteen.setIsActive(false);
        canteenRepository.save(canteen);
        log.info("Canteen deactivated: id={}", id);
    }

    @Override
    @Transactional
    public void hardDeleteCanteen(UUID id) {
        if (!securityUtils.isDeveloper()) {
            throw new com.canteengo.exception.AccessDeniedException("Only developers can delete canteens");
        }

        Canteen canteen = canteenRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Canteen not found"));

        log.warn("Hard delete initiated for canteen: {} by developer: {}", id, securityUtils.getCurrentUserId());
        canteenRepository.deleteById(id);
        log.warn("Canteen permanently deleted: {} by: {}", id, securityUtils.getCurrentUserId());
    }

    @Override
    @Transactional
    public CanteenResponse reactivateCanteen(UUID id) {
        if (!securityUtils.isDeveloper()) {
            throw new com.canteengo.exception.AccessDeniedException("Only developers can reactivate canteens");
        }

        Canteen canteen = canteenRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Canteen not found"));

        canteen.setIsActive(true);
        canteen = canteenRepository.save(canteen);
        log.info("Canteen reactivated: id={}", id);
        return toResponse(canteen);
    }

    @Override
    @Transactional(readOnly = true)
    public SettingsResponse getSettings(UUID canteenId) {
        CanteenSettings settings = canteenSettingsRepository.findByCanteenId(canteenId)
                .orElseThrow(() -> new ResourceNotFoundException("Canteen settings not found"));
        return toSettingsResponse(settings);
    }

    @Override
    @Transactional
    public SettingsResponse updateSettings(UUID canteenId, UpdateSettingsRequest request) {
        CanteenSettings settings = canteenSettingsRepository.findByCanteenId(canteenId)
                .orElseThrow(() -> new ResourceNotFoundException("Canteen settings not found"));

        if (request.stockTrackingMode() != null) {
            settings.setStockTrackingMode(StockTrackingMode.valueOf(request.stockTrackingMode()));
        }
        if (request.sharedMenuMode() != null) {
            settings.setSharedMenuMode(request.sharedMenuMode());
        }
        if (request.multiFoodcourtOrdering() != null) {
            settings.setMultiFoodcourtOrdering(request.multiFoodcourtOrdering());
        }
        if (request.maxOrderItems() != null) {
            if (request.maxOrderItems() < 1 || request.maxOrderItems() > 50) {
                throw new ValidationException("Max order items must be between 1 and 50");
            }
            settings.setMaxOrderItems(request.maxOrderItems());
        }

        settings = canteenSettingsRepository.save(settings);
        log.info("Canteen settings updated: canteenId={}, settingsId={}", canteenId, settings.getId());
        return toSettingsResponse(settings);
    }

    private CanteenResponse toResponse(Canteen canteen) {
        return new CanteenResponse(
                canteen.getId(),
                canteen.getCollege().getId(),
                canteen.getCollege().getName(),
                canteen.getName(),
                canteen.getDescription(),
                canteen.getIsActive()
        );
    }

    private SettingsResponse toSettingsResponse(CanteenSettings settings) {
        return new SettingsResponse(
                settings.getId(),
                settings.getCanteen().getId(),
                settings.getStockTrackingMode().name(),
                settings.getSharedMenuMode(),
                settings.getMultiFoodcourtOrdering(),
                settings.getMaxOrderItems()
        );
    }
}
