package com.canteengo.repository;

import com.canteengo.model.entity.FailedEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Repository
public interface FailedEventRepository extends JpaRepository<FailedEvent, UUID> {

    @Query("SELECT f FROM FailedEvent f WHERE f.resolved = false AND f.retryCount < f.maxRetries AND (f.nextRetryAt IS NULL OR f.nextRetryAt <= :now) ORDER BY f.createdAt ASC")
    List<FailedEvent> findRetryableEvents(@Param("now") LocalDateTime now);

    long countByResolvedFalse();

    long countByResolvedFalseAndEventType(String eventType);
}
