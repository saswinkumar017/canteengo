package com.canteengo.service;

import com.canteengo.exception.BusinessRuleException;
import com.canteengo.exception.ResourceNotFoundException;
import com.canteengo.exception.ValidationException;
import com.canteengo.model.entity.College;
import com.canteengo.repository.CollegeRepository;
import com.canteengo.security.SecurityUtils;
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
public class CollegeServiceImpl implements CollegeService {

    private final CollegeRepository collegeRepository;
    private final SecurityUtils securityUtils;

    @Override
    @Transactional(readOnly = true)
    public List<CollegeResponse> listActive() {
        return collegeRepository.findAllByIsActiveTrueOrderByCreatedAtDesc()
                .stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<CollegeResponse> getById(UUID id) {
        return collegeRepository.findByIdAndIsActiveTrue(id)
                .map(this::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<CollegeResponse> getByCode(String code) {
        return collegeRepository.findByCode(code)
                .map(this::toResponse);
    }

    @Override
    @Transactional
    public CollegeResponse create(CreateRequest request) {
        if (!securityUtils.isDeveloper()) {
            throw new com.canteengo.exception.AccessDeniedException("Only developers can create colleges");
        }

        if (request.name() == null || request.name().isBlank()) {
            throw new ValidationException("College name is required");
        }
        if (request.code() == null || request.code().isBlank()) {
            throw new ValidationException("College code is required");
        }
        if (request.location() == null || request.location().isBlank()) {
            throw new ValidationException("College location is required");
        }

        if (collegeRepository.existsByCodeAndIsActiveTrue(request.code())) {
            throw new BusinessRuleException("College code already exists");
        }

        College college = College.builder()
                .name(request.name())
                .code(request.code().toUpperCase())
                .location(request.location())
                .isActive(true)
                .build();

        college = collegeRepository.save(college);
        log.info("College created: id={}, name={}", college.getId(), college.getName());
        return toResponse(college);
    }

    @Override
    @Transactional
    public CollegeResponse update(UUID id, UpdateRequest request) {
        if (!securityUtils.isDeveloper()) {
            throw new com.canteengo.exception.AccessDeniedException("Only developers can update colleges");
        }

        College college = collegeRepository.findByIdAndIsActiveTrue(id)
                .orElseThrow(() -> new ResourceNotFoundException("College not found"));

        if (request.name() != null && !request.name().isBlank()) {
            college.setName(request.name());
        }
        if (request.location() != null && !request.location().isBlank()) {
            college.setLocation(request.location());
        }

        college = collegeRepository.save(college);
        log.info("College updated: id={}", college.getId());
        return toResponse(college);
    }

    @Override
    @Transactional
    public void deactivate(UUID id) {
        if (!securityUtils.isDeveloper()) {
            throw new com.canteengo.exception.AccessDeniedException("Only developers can deactivate colleges");
        }

        College college = collegeRepository.findByIdAndIsActiveTrue(id)
                .orElseThrow(() -> new ResourceNotFoundException("College not found"));

        college.setIsActive(false);
        collegeRepository.save(college);
        log.info("College deactivated: id={}", id);
    }

    @Override
    @Transactional
    public void hardDeleteCollege(UUID id) {
        if (!securityUtils.isDeveloper()) {
            throw new com.canteengo.exception.AccessDeniedException("Only developers can delete colleges");
        }

        College college = collegeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("College not found"));

        log.warn("Hard delete initiated for college: {} by developer: {}", id, securityUtils.getCurrentUserId());
        collegeRepository.deleteById(id);
        log.warn("College permanently deleted: {} by: {}", id, securityUtils.getCurrentUserId());
    }

    @Override
    @Transactional
    public CollegeResponse reactivateCollege(UUID id) {
        if (!securityUtils.isDeveloper()) {
            throw new com.canteengo.exception.AccessDeniedException("Only developers can reactivate colleges");
        }

        College college = collegeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("College not found"));

        college.setIsActive(true);
        college = collegeRepository.save(college);
        log.info("College reactivated: id={}", id);
        return toResponse(college);
    }

    private CollegeResponse toResponse(College college) {
        return new CollegeResponse(
                college.getId(),
                college.getName(),
                college.getLocation(),
                college.getCode(),
                college.getIsActive()
        );
    }
}
