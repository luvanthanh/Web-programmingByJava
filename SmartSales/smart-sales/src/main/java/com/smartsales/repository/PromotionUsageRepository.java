package com.smartsales.repository;

import com.smartsales.entity.PromotionUsage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface PromotionUsageRepository
        extends JpaRepository<PromotionUsage, Long> {

    boolean existsByPromotionIdAndCustomerId(
            Long promotionId,
            Long customerId
    );

    boolean existsByPromotionId(
            Long promotionId
    );
}