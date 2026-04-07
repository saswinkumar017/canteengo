package com.canteengo.repository;

import com.canteengo.model.entity.Printer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface PrinterRepository extends JpaRepository<Printer, UUID> {

    List<Printer> findAllByFoodcourtIdAndIsActiveTrue(UUID foodcourtId);

    Optional<Printer> findByIdAndFoodcourtIdAndIsActiveTrue(UUID id, UUID foodcourtId);

    Optional<Printer> findFirstByFoodcourtIdAndIsActiveTrueOrderByLastPingAtDesc(UUID foodcourtId);

    boolean existsByIdAndFoodcourtId(UUID id, UUID foodcourtId);
}
