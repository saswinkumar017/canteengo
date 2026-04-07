package com.canteengo.model.entity;

import com.canteengo.model.enums.BillType;
import com.canteengo.model.enums.DeliveryStatus;
import com.canteengo.model.enums.OnlineChannel;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "bills")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Bill {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id", nullable = false, unique = true)
    private Order order;

    @Column(unique = true, nullable = false)
    private String billNumber;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private BillType billType;

    @Column(columnDefinition = "jsonb", nullable = false)
    private String billData;

    private LocalDateTime onlineSentAt;

    @Enumerated(EnumType.STRING)
    private OnlineChannel onlineChannel;

    @Enumerated(EnumType.STRING)
    private DeliveryStatus onlineDeliveryStatus;

    private LocalDateTime posPrintedAt;

    @Column(nullable = false)
    @Builder.Default
    private Integer posPrintCount = 0;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "pos_printed_by")
    private User posPrintedBy;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(nullable = false)
    private LocalDateTime updatedAt;
}
