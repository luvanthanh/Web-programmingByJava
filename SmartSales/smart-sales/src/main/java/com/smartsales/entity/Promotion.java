
package com.smartsales.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "promotions")
@Getter
@Setter
@NoArgsConstructor
public class Promotion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, length = 150)
    private String name;
    @Column(nullable = false, unique = true, length = 50)
    private String code;
    @Column(name = "discount_type", nullable = false, length = 20)
    private String discountType;
    @Column(
            name = "discount_value",
            nullable = false,
            precision = 15,
            scale = 2
    )
    private BigDecimal discountValue;
    @Column(
            name = "max_discount",
            precision = 15,
            scale = 2
    )
    private BigDecimal maxDiscount;
    @Column(
            name = "min_order_amount",
            nullable = false,
            precision = 15,
            scale = 2
    )
    private BigDecimal minOrderAmount = BigDecimal.ZERO;
    @Column(name = "usage_limit", nullable = false)
    private Integer usageLimit;
    @Column(name = "used_count", nullable = false)
    private Integer usedCount = 0;

    @Column(name = "start_date", nullable = false)
    private LocalDateTime startDate;

    @Column(name = "end_date", nullable = false)
    private LocalDateTime endDate;
    @Column(nullable = false, length = 20)
    private String status = "ACTIVE";

    @Column(name = "scope_type", nullable = false, length = 20)
    private String scopeType = "ALL";

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {

        LocalDateTime now = LocalDateTime.now();

        createdAt = now;
        updatedAt = now;

        if (usedCount == null) {
            usedCount = 0;
        }

        if (minOrderAmount == null) {
            minOrderAmount = BigDecimal.ZERO;
        }

        if (status == null || status.isBlank()) {
            status = "ACTIVE";
        }
        if (scopeType == null || scopeType.isBlank()) {
            scopeType = "ALL";
        }
    }

    @PreUpdate
    protected void onUpdate() {

        updatedAt = LocalDateTime.now();
    }
}

