package com.canteengo.service;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CollegeService {

    record CreateRequest(String name, String location, String code) {}

    record UpdateRequest(String name, String location) {}

    record CollegeResponse(UUID id, String name, String location, String code, Boolean isActive) {}

    List<CollegeResponse> listActive();

    Optional<CollegeResponse> getById(UUID id);

    Optional<CollegeResponse> getByCode(String code);

    CollegeResponse create(CreateRequest request);

    CollegeResponse update(UUID id, UpdateRequest request);

    void deactivate(UUID id);

    void hardDeleteCollege(UUID id);

    CollegeResponse reactivateCollege(UUID id);
}
