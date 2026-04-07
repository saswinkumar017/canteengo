package com.canteengo.repository;

import com.canteengo.model.entity.QrToken;
import com.canteengo.model.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface QrTokenRepository extends JpaRepository<QrToken, UUID> {

    Optional<QrToken> findByOrderId(UUID orderId);

    @Query("SELECT q FROM QrToken q WHERE q.token = :token AND q.isUsed = false AND q.expiresAt > :now")
    Optional<QrToken> findValidToken(
            @Param("token") String token,
            @Param("now") LocalDateTime now);

    boolean existsByOrderIdAndIsUsedFalse(UUID orderId);

    @Modifying
    @Transactional
    @Query("UPDATE QrToken q SET q.isUsed = true, q.usedAt = :usedAt, q.usedBy = (SELECT u FROM User u WHERE u.id = :usedById) WHERE q.id = :id AND q.isUsed = false")
    int markTokenAsUsedAtomic(
            @Param("id") UUID id,
            @Param("usedAt") LocalDateTime usedAt,
            @Param("usedById") UUID usedById);
}
