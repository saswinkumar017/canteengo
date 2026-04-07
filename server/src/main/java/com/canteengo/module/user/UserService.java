package com.canteengo.module.user;

import com.canteengo.model.entity.User;
import com.canteengo.model.enums.UserRole;
import com.canteengo.repository.UserRepository;
import com.canteengo.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public Optional<User> findById(UUID id) {
        return userRepository.findById(id);
    }

    @Transactional(readOnly = true)
    public List<User> findByCollegeId(UUID collegeId) {
        return userRepository.findAllByRoleAndIsActiveTrue(UserRole.CUSTOMER)
                .stream()
                .filter(u -> u.getCollege() != null && u.getCollege().getId().equals(collegeId))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<User> findByCanteenId(UUID canteenId) {
        return userRepository.findAllByRoleAndCanteenIdAndIsActiveTrue(UserRole.CANTEEN_ADMIN, canteenId);
    }

    @Transactional(readOnly = true)
    public List<User> findByFoodcourtId(UUID foodcourtId) {
        return userRepository.findAllByRoleAndFoodcourtIdAndIsActiveTrue(UserRole.FOODCOURT_ADMIN, foodcourtId);
    }

    @Transactional(readOnly = true)
    public List<User> findByRole(UserRole role) {
        return userRepository.findAllByRoleAndIsActiveTrue(role);
    }

    @Transactional(readOnly = true)
    public Optional<User> findByEmail(String email) {
        return userRepository.findByEmailAndIsActiveTrue(email);
    }

    @Transactional(readOnly = true)
    public boolean existsByEmail(String email) {
        return userRepository.existsByEmail(email);
    }

    @Transactional
    public User deactivate(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + userId));
        user.setIsActive(false);
        return userRepository.save(user);
    }

    @Transactional
    public User reactivate(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + userId));
        user.setIsActive(true);
        return userRepository.save(user);
    }
}
