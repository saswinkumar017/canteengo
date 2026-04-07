package com.canteengo.service;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface FoodcourtService {

    record CreateRequest(String name, String description, UUID canteenId) {}

    record UpdateRequest(String name, String description) {}

    record FoodcourtResponse(UUID id, UUID canteenId, String canteenName, String name, String description, Boolean isActive) {}

    List<FoodcourtResponse> listByCanteen(UUID canteenId);

    Optional<FoodcourtResponse> getById(UUID id);

    FoodcourtResponse create(CreateRequest request);

    FoodcourtResponse update(UUID id, UpdateRequest request);

    void deactivate(UUID id);

    void hardDeleteFoodcourt(UUID id);

    FoodcourtResponse reactivateFoodcourt(UUID id);
}
