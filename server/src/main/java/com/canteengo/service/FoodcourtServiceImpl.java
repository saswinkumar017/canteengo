package com.canteengo.service;

import com.canteengo.exception.BusinessRuleException;
import com.canteengo.exception.ResourceNotFoundException;
import com.canteengo.exception.ValidationException;
import com.canteengo.model.entity.Canteen;
import com.canteengo.model.entity.Foodcourt;
import com.canteengo.repository.CanteenRepository;
import com.canteengo.repository.FoodcourtRepository;
import com.canteengo.security.SecurityUtils;
import com.canteengo.security.annotation.RequireCanteenScope;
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
public class FoodcourtServiceImpl implements FoodcourtService {

    private final FoodcourtRepository foodcourtRepository;
    private final CanteenRepository canteenRepository;
    private final SecurityUtils securityUtils;

    @Override
    @Transactional(readOnly = true)
    public List<FoodcourtResponse> listByCanteen(UUID canteenId) {
        return foodcourtRepository.findAllByCanteenIdAndIsActiveTrue(canteenId)
                .stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<FoodcourtResponse> getById(UUID id) {
        return foodcourtRepository.findByIdAndIsActiveTrue(id)
                .map(this::toResponse);
    }

    @Override
    @Transactional
    @RequireCanteenScope
    public FoodcourtResponse create(CreateRequest request) {
        if (request.name() == null || request.name().isBlank()) {
            throw new ValidationException("Foodcourt name is required");
        }
        if (request.canteenId() == null) {
            throw new ValidationException("Canteen ID is required");
        }

        Canteen canteen = canteenRepository.findByIdAndCollegeIdAndIsActiveTrue(request.canteenId(), securityUtils.getCurrentCollegeId())
                .orElseThrow(() -> new ResourceNotFoundException("Canteen not found"));

        if (foodcourtRepository.existsByNameAndCanteenIdAndIsActiveTrue(request.name(), request.canteenId())) {
            throw new BusinessRuleException("Foodcourt with this name already exists in the canteen");
        }

        Foodcourt foodcourt = Foodcourt.builder()
                .name(request.name())
                .description(request.description())
                .canteen(canteen)
                .isActive(true)
                .build();

        foodcourt = foodcourtRepository.save(foodcourt);
        log.info("Foodcourt created: id={}, name={}, canteenId={}", foodcourt.getId(), foodcourt.getName(), canteen.getId());
        return toResponse(foodcourt);
    }

    @Override
    @Transactional
    @RequireCanteenScope
    public FoodcourtResponse update(UUID id, UpdateRequest request) {
        Foodcourt foodcourt = foodcourtRepository.findByIdAndCanteenIdAndIsActiveTrue(id, securityUtils.getCurrentCanteenId())
                .orElseThrow(() -> new ResourceNotFoundException("Foodcourt not found"));

        if (request.name() != null && !request.name().isBlank()) {
            foodcourt.setName(request.name());
        }
        if (request.description() != null) {
            foodcourt.setDescription(request.description());
        }

        foodcourt = foodcourtRepository.save(foodcourt);
        log.info("Foodcourt updated: id={}", foodcourt.getId());
        return toResponse(foodcourt);
    }

    @Override
    @Transactional
    @RequireCanteenScope
    public void deactivate(UUID id) {
        Foodcourt foodcourt = foodcourtRepository.findByIdAndCanteenIdAndIsActiveTrue(id, securityUtils.getCurrentCanteenId())
                .orElseThrow(() -> new ResourceNotFoundException("Foodcourt not found"));

        foodcourt.setIsActive(false);
        foodcourtRepository.save(foodcourt);
        log.info("Foodcourt deactivated: id={}", id);
    }

    @Override
    @Transactional
    @RequireCanteenScope
    public void hardDeleteFoodcourt(UUID id) {
        Foodcourt foodcourt = foodcourtRepository.findByIdAndCanteenIdAndIsActiveTrue(id, securityUtils.getCurrentCanteenId())
                .orElseThrow(() -> new ResourceNotFoundException("Foodcourt not found"));

        log.warn("Hard delete initiated for foodcourt: {} by user: {}", id, securityUtils.getCurrentUserId());
        foodcourtRepository.deleteById(id);
        log.warn("Foodcourt permanently deleted: {} by: {}", id, securityUtils.getCurrentUserId());
    }

    @Override
    @Transactional
    @RequireCanteenScope
    public FoodcourtResponse reactivateFoodcourt(UUID id) {
        Foodcourt foodcourt = foodcourtRepository.findByIdAndCanteenIdAndIsActiveTrue(id, securityUtils.getCurrentCanteenId())
                .orElseThrow(() -> new ResourceNotFoundException("Foodcourt not found"));

        foodcourt.setIsActive(true);
        foodcourt = foodcourtRepository.save(foodcourt);
        log.info("Foodcourt reactivated: id={}", id);
        return toResponse(foodcourt);
    }

    private FoodcourtResponse toResponse(Foodcourt foodcourt) {
        return new FoodcourtResponse(
                foodcourt.getId(),
                foodcourt.getCanteen().getId(),
                foodcourt.getCanteen().getName(),
                foodcourt.getName(),
                foodcourt.getDescription(),
                foodcourt.getIsActive()
        );
    }
}
