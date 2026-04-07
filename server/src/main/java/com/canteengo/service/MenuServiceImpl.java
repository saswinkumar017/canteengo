package com.canteengo.service;

import com.canteengo.exception.BusinessRuleException;
import com.canteengo.exception.ResourceNotFoundException;
import com.canteengo.exception.ValidationException;
import com.canteengo.model.entity.*;
import com.canteengo.model.enums.StockTrackingMode;
import com.canteengo.repository.*;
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
public class MenuServiceImpl implements MenuService {

    private final CategoryRepository categoryRepository;
    private final FoodRepository foodRepository;
    private final CanteenSettingsRepository canteenSettingsRepository;
    private final CanteenRepository canteenRepository;
    private final FoodcourtRepository foodcourtRepository;
    private final SecurityUtils securityUtils;

    @Override
    @Transactional(readOnly = true)
    public List<CategoryResponse> listCategoriesByCanteen(UUID canteenId) {
        return categoryRepository.findAllByCanteenIdAndIsActiveTrue(canteenId)
                .stream()
                .map(this::toCategoryResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<CategoryResponse> listCategoriesByFoodcourt(UUID foodcourtId) {
        return categoryRepository.findAllByFoodcourtIdAndIsActiveTrue(foodcourtId)
                .stream()
                .map(this::toCategoryResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<CategoryResponse> getCategoryById(UUID id) {
        return categoryRepository.findById(id)
                .filter(c -> c.getIsActive())
                .map(this::toCategoryResponse);
    }

    @Override
    @Transactional
    @RequireCanteenScope
    public CategoryResponse createCategory(CategoryRequest request, UUID canteenId, UUID foodcourtId) {
        if (request.name() == null || request.name().isBlank()) {
            throw new ValidationException("Category name is required");
        }

        if (canteenId != null && categoryRepository.existsByNameAndCanteenIdAndIsActiveTrue(request.name(), canteenId)) {
            throw new BusinessRuleException("Category with this name already exists");
        }
        if (foodcourtId != null && categoryRepository.existsByNameAndFoodcourtIdAndIsActiveTrue(request.name(), foodcourtId)) {
            throw new BusinessRuleException("Category with this name already exists");
        }

        Category category = Category.builder()
                .name(request.name())
                .description(request.description())
                .isActive(true)
                .build();

        if (canteenId != null) {
            Canteen canteen = canteenRepository.findByIdAndCollegeIdAndIsActiveTrue(canteenId, securityUtils.getCurrentCollegeId())
                    .orElseThrow(() -> new ResourceNotFoundException("Canteen not found"));
            category.setCanteen(canteen);
        }
        if (foodcourtId != null) {
            Foodcourt foodcourt = foodcourtRepository.findByIdAndCanteenIdAndIsActiveTrue(foodcourtId, canteenId)
                    .orElseThrow(() -> new ResourceNotFoundException("Foodcourt not found"));
            category.setFoodcourt(foodcourt);
        }

        category = categoryRepository.save(category);
        log.info("Category created: id={}, name={}", category.getId(), category.getName());
        return toCategoryResponse(category);
    }

    @Override
    @Transactional
    @RequireCanteenScope
    public CategoryResponse updateCategory(UUID id, CategoryRequest request, UUID canteenId, UUID foodcourtId) {
        Category category = findCategoryByScope(id, canteenId, foodcourtId);

        if (request.name() != null && !request.name().isBlank()) {
            category.setName(request.name());
        }
        if (request.description() != null) {
            category.setDescription(request.description());
        }

        category = categoryRepository.save(category);
        log.info("Category updated: id={}", category.getId());
        return toCategoryResponse(category);
    }

    @Override
    @Transactional
    @RequireCanteenScope
    public void deactivateCategory(UUID id) {
        Category category = categoryRepository.findById(id)
                .filter(c -> c.getIsActive())
                .orElseThrow(() -> new ResourceNotFoundException("Category not found"));
        category.setIsActive(false);
        categoryRepository.save(category);
        log.info("Category deactivated: id={}", id);
    }

    @Override
    @Transactional
    @RequireCanteenScope
    public void hardDeleteCategory(UUID id) {
        Category category = categoryRepository.findByIdAndCanteenIdAndIsActiveTrue(id, securityUtils.getCurrentCanteenId())
                .orElseThrow(() -> new ResourceNotFoundException("Category not found"));

        log.warn("Hard delete initiated for category: {} by user: {}", id, securityUtils.getCurrentUserId());
        categoryRepository.deleteById(id);
        log.warn("Category permanently deleted: {} by: {}", id, securityUtils.getCurrentUserId());
    }

    @Override
    @Transactional
    @RequireCanteenScope
    public void hardDeleteFood(UUID id) {
        Food food = foodRepository.findByIdAndCanteenId(id, securityUtils.getCurrentCanteenId())
                .orElseThrow(() -> new ResourceNotFoundException("Food not found"));

        log.warn("Hard delete initiated for food: {} by user: {}", id, securityUtils.getCurrentUserId());
        foodRepository.deleteById(id);
        log.warn("Food permanently deleted: {} by: {}", id, securityUtils.getCurrentUserId());
    }

    @Override
    @Transactional(readOnly = true)
    public List<FoodResponse> listFoodsByCanteen(UUID canteenId) {
        return foodRepository.findAllByCanteenIdAndIsAvailableTrue(canteenId)
                .stream()
                .map(this::toFoodResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<FoodResponse> listFoodsByFoodcourt(UUID foodcourtId) {
        return foodRepository.findAllByFoodcourtIdAndIsAvailableTrue(foodcourtId)
                .stream()
                .map(this::toFoodResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<FoodResponse> listFoodsByCategory(UUID categoryId) {
        return foodRepository.findAllByCategoryIdAndIsAvailableTrue(categoryId)
                .stream()
                .map(this::toFoodResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<FoodResponse> getFoodById(UUID id) {
        return foodRepository.findByIdAndIsAvailableTrue(id)
                .map(this::toFoodResponse);
    }

    @Override
    @Transactional
    @RequireCanteenScope
    public FoodResponse createFood(FoodRequest request) {
        if (request.name() == null || request.name().isBlank()) {
            throw new ValidationException("Food name is required");
        }
        if (request.price() == null || request.price().compareTo(java.math.BigDecimal.ZERO) <= 0) {
            throw new ValidationException("Food price must be greater than zero");
        }
        if (request.categoryId() == null) {
            throw new ValidationException("Category ID is required");
        }

        Category category = categoryRepository.findById(request.categoryId())
                .filter(c -> c.getIsActive())
                .orElseThrow(() -> new ResourceNotFoundException("Category not found"));

        if (foodRepository.existsByNameAndCategoryIdAndIsAvailableTrue(request.name(), request.categoryId())) {
            throw new BusinessRuleException("Food with this name already exists in the category");
        }

        CanteenSettings settings = canteenSettingsRepository.findByCanteenId(request.canteenId()).orElse(null);
        StockTrackingMode trackingMode = settings != null ? settings.getStockTrackingMode() : StockTrackingMode.BOOLEAN;
        Integer stockCount = (trackingMode == StockTrackingMode.QUANTITY) ? request.stockCount() : null;

        Food food = Food.builder()
                .name(request.name())
                .description(request.description())
                .price(request.price())
                .imageUrl(request.imageUrl())
                .stockCount(stockCount)
                .isAvailable(true)
                .category(category)
                .build();

        if (request.canteenId() != null) {
            Canteen canteen = canteenRepository.findByIdAndCollegeIdAndIsActiveTrue(request.canteenId(), securityUtils.getCurrentCollegeId())
                    .orElseThrow(() -> new ResourceNotFoundException("Canteen not found"));
            food.setCanteen(canteen);
        }
        if (request.foodcourtId() != null) {
            Foodcourt foodcourt = foodcourtRepository.findByIdAndCanteenIdAndIsActiveTrue(request.foodcourtId(), request.canteenId())
                    .orElseThrow(() -> new ResourceNotFoundException("Foodcourt not found"));
            food.setFoodcourt(foodcourt);
        }

        food = foodRepository.save(food);
        log.info("Food created: id={}, name={}", food.getId(), food.getName());
        return toFoodResponse(food);
    }

    @Override
    @Transactional
    @RequireCanteenScope
    public FoodResponse updateFood(UUID id, FoodRequest request) {
        Food food = foodRepository.findByIdAndCanteenId(id, securityUtils.getCurrentCanteenId())
                .orElseThrow(() -> new ResourceNotFoundException("Food not found"));

        if (request.name() != null && !request.name().isBlank()) {
            food.setName(request.name());
        }
        if (request.description() != null) {
            food.setDescription(request.description());
        }
        if (request.price() != null && request.price().compareTo(java.math.BigDecimal.ZERO) > 0) {
            food.setPrice(request.price());
        }
        if (request.imageUrl() != null) {
            food.setImageUrl(request.imageUrl());
        }
        if (request.stockCount() != null) {
            food.setStockCount(request.stockCount());
        }

        food = foodRepository.save(food);
        log.info("Food updated: id={}", food.getId());
        return toFoodResponse(food);
    }

    @Override
    @Transactional
    @RequireCanteenScope
    public void toggleAvailability(UUID id) {
        Food food = foodRepository.findByIdAndCanteenId(id, securityUtils.getCurrentCanteenId())
                .orElseThrow(() -> new ResourceNotFoundException("Food not found"));
        food.setIsAvailable(!food.getIsAvailable());
        foodRepository.save(food);
        log.info("Food availability toggled: id={}, isAvailable={}", food.getId(), food.getIsAvailable());
    }

    @Override
    @Transactional
    @RequireCanteenScope
    public void updateStock(UUID id, Integer stockCount) {
        if (stockCount == null || stockCount < 0) {
            throw new ValidationException("Stock count must be non-negative");
        }

        CanteenSettings settings = canteenSettingsRepository.findByCanteenId(securityUtils.getCurrentCanteenId())
                .orElseThrow(() -> new ResourceNotFoundException("Canteen settings not found"));

        if (settings.getStockTrackingMode() == StockTrackingMode.BOOLEAN) {
            throw new BusinessRuleException("Canteen is in BOOLEAN tracking mode, cannot update stock count");
        }

        Food food = foodRepository.findByIdAndCanteenId(id, securityUtils.getCurrentCanteenId())
                .orElseThrow(() -> new ResourceNotFoundException("Food not found"));
        food.setStockCount(stockCount);
        foodRepository.save(food);
        log.info("Food stock updated: id={}, stockCount={}", food.getId(), stockCount);
    }

    private Category findCategoryByScope(UUID id, UUID canteenId, UUID foodcourtId) {
        if (canteenId != null) {
            return categoryRepository.findByIdAndCanteenIdAndIsActiveTrue(id, canteenId)
                    .orElseThrow(() -> new ResourceNotFoundException("Category not found"));
        }
        return categoryRepository.findByIdAndFoodcourtIdAndIsActiveTrue(id, foodcourtId)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found"));
    }

    private CategoryResponse toCategoryResponse(Category category) {
        return new CategoryResponse(
                category.getId(),
                category.getName(),
                category.getDescription(),
                category.getIsActive()
        );
    }

    private FoodResponse toFoodResponse(Food food) {
        return new FoodResponse(
                food.getId(),
                food.getName(),
                food.getDescription(),
                food.getPrice(),
                food.getImageUrl(),
                food.getIsAvailable(),
                food.getStockCount(),
                food.getCategory() != null ? food.getCategory().getId() : null,
                food.getCategory() != null ? food.getCategory().getName() : null,
                food.getCanteen() != null ? food.getCanteen().getId() : null,
                food.getFoodcourt() != null ? food.getFoodcourt().getId() : null
        );
    }
}
