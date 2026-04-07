package com.canteengo.model.entity;

import com.canteengo.model.enums.StockTrackingMode;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "canteen_settings")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CanteenSettings {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "canteen_id", nullable = false, unique = true)
    private Canteen canteen;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private StockTrackingMode stockTrackingMode = StockTrackingMode.BOOLEAN;

    @Column(nullable = false)
    @Builder.Default
    private Boolean sharedMenuMode = false;

    @Column(nullable = false)
    @Builder.Default
    private Boolean multiFoodcourtOrdering = false;

    @Column(nullable = false)
    @Builder.Default
    private Integer maxOrderItems = 10;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(nullable = false)
    private LocalDateTime updatedAt;
}
