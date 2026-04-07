package com.canteengo.service;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CanteenService {

    record CreateRequest(String name, String description, UUID collegeId) {}

    record UpdateRequest(String name, String description) {}

    record CanteenResponse(UUID id, UUID collegeId, String collegeName, String name, String description, Boolean isActive) {}

    record SettingsResponse(UUID id, UUID canteenId, String stockTrackingMode, Boolean sharedMenuMode, Boolean multiFoodcourtOrdering, Integer maxOrderItems) {}

    List<CanteenResponse> listByCollege(UUID collegeId);

    Optional<CanteenResponse> getById(UUID id);

    CanteenResponse create(CreateRequest request);

    CanteenResponse update(UUID id, UpdateRequest request);

    void deactivate(UUID id);

    void hardDeleteCanteen(UUID id);

    CanteenResponse reactivateCanteen(UUID id);

    SettingsResponse getSettings(UUID canteenId);

    SettingsResponse updateSettings(UUID canteenId, UpdateSettingsRequest request);

    record UpdateSettingsRequest(String stockTrackingMode, Boolean sharedMenuMode, Boolean multiFoodcourtOrdering, Integer maxOrderItems) {}
}
