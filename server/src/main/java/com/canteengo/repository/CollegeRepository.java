package com.canteengo.repository;

import com.canteengo.model.entity.College;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface CollegeRepository extends JpaRepository<College, UUID> {

    Optional<College> findByCode(String code);

    Optional<College> findByIdAndIsActiveTrue(UUID id);

    List<College> findAllByIsActiveTrue();

    List<College> findAllByIsActiveTrueOrderByCreatedAtDesc();

    boolean existsByCode(String code);

    boolean existsByCodeAndIsActiveTrue(String code);

    boolean existsByIdAndIsActiveTrue(UUID id);
}
