package com.canteengo.idempotency;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface IdempotencyKeyRepository extends JpaRepository<IdempotencyKey, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<IdempotencyKey> findByKeyValue(String keyValue);

    @Modifying
    @Query(value = """
            INSERT INTO idempotency_keys (id, key_value, endpoint, user_id, request_body, status, created_at)
            VALUES (:id, :keyValue, :endpoint, :userId, :requestBody, 'PROCESSING', :createdAt)
            ON CONFLICT (key_value) DO NOTHING
            """, nativeQuery = true)
    int insertIfNotExists(
            @Param("id") UUID id,
            @Param("keyValue") String keyValue,
            @Param("endpoint") String endpoint,
            @Param("userId") String userId,
            @Param("requestBody") String requestBody,
            @Param("createdAt") LocalDateTime createdAt);

    @Modifying
    @Query("UPDATE IdempotencyKey ik SET ik.status = 'COMPLETED', ik.responseBody = :responseBody, " +
           "ik.httpStatus = :httpStatus, ik.completedAt = :completedAt WHERE ik.keyValue = :keyValue")
    int markCompleted(
            @Param("keyValue") String keyValue,
            @Param("responseBody") String responseBody,
            @Param("httpStatus") Integer httpStatus,
            @Param("completedAt") LocalDateTime completedAt);

    long deleteByCreatedAtBefore(LocalDateTime cutoff);
}
