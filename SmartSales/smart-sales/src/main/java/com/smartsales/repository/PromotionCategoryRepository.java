package com.smartsales.repository;

import com.smartsales.entity.PromotionCategory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PromotionCategoryRepository extends JpaRepository<PromotionCategory, Long> {

    List<PromotionCategory> findByPromotionId(Long promotionId);

    boolean existsByPromotionIdAndCategoryId(
            Long promotionId,
            Long categoryId
    );

    void deleteByPromotionId(Long promotionId);
}