package com.canteengo.repository;

import com.canteengo.model.entity.PrintJob;
import com.canteengo.model.enums.PrintJobStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Repository
public interface PrintJobRepository extends JpaRepository<PrintJob, UUID> {

    List<PrintJob> findAllByBillIdOrderByAttemptedAtDesc(UUID billId);

    List<PrintJob> findAllByPrinterIdAndStatusOrderByAttemptedAtDesc(UUID printerId, PrintJobStatus status);

    Page<PrintJob> findAllByInitiatedByAndAttemptedAtBetween(
            UUID initiatedBy,
            LocalDateTime start,
            LocalDateTime end,
            Pageable pageable);

    boolean existsByBillIdAndStatus(UUID billId, PrintJobStatus status);
}
