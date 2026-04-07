package com.canteengo.repository;

import com.canteengo.model.entity.Canteen;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface CanteenRepository extends JpaRepository<Canteen, UUID> {

    List<Canteen> findAllByCollegeIdAndIsActiveTrue(UUID collegeId);

    List<Canteen> findAllByCollegeIdOrderByCreatedAtDesc(UUID collegeId);

    Optional<Canteen> findByIdAndIsActiveTrue(UUID id);

    Optional<Canteen> findByIdAndCollegeIdAndIsActiveTrue(UUID id, UUID collegeId);

    boolean existsByIdAndCollegeIdAndIsActiveTrue(UUID id, UUID collegeId);

    boolean existsByNameAndCollegeId(String name, UUID collegeId);

    boolean existsByNameAndCollegeIdAndIsActiveTrue(String name, UUID collegeId);
}
