package com.canteengo.repository;

import com.canteengo.model.entity.CanteenSettings;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface CanteenSettingsRepository extends JpaRepository<CanteenSettings, UUID> {

    Optional<CanteenSettings> findByCanteenId(UUID canteenId);

    boolean existsByCanteenId(UUID canteenId);
}
