package com.smartsales.repository;

import com.smartsales.entity.Promotion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Optional;

import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

@Repository
public interface PromotionRepository extends JpaRepository<Promotion, Long> {

    Optional<Promotion> findByCode(String code);

    boolean existsByCode(String code);

    @Modifying
    @Query("""
            UPDATE Promotion p
               SET p.status = 'INACTIVE'
             WHERE p.status = 'ACTIVE'
               AND p.endDate <= :now
            """)
    int deactivateExpiredPromotions(
            @Param("now") LocalDateTime now
    );
}