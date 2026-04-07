package com.canteengo.repository;

import com.canteengo.model.entity.User;
import com.canteengo.model.enums.UserRole;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface UserRepository extends JpaRepository<User, UUID> {

    Optional<User> findByEmail(String email);

    Optional<User> findByEmailAndIsActiveTrue(String email);

    boolean existsByEmail(String email);

    boolean existsByPhone(String phone);

    List<User> findAllByRoleAndCanteenIdAndIsActiveTrue(UserRole role, UUID canteenId);

    List<User> findAllByRoleAndFoodcourtIdAndIsActiveTrue(UserRole role, UUID foodcourtId);

    Optional<User> findByIdAndCanteenIdAndIsActiveTrue(UUID id, UUID canteenId);

    Optional<User> findByIdAndFoodcourtIdAndIsActiveTrue(UUID id, UUID foodcourtId);

    boolean existsByIdAndCanteenId(UUID id, UUID canteenId);

    List<User> findAllByRoleAndIsActiveTrue(UserRole role);
}
