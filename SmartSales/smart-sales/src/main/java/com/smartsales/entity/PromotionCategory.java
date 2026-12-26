package com.smartsales.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(
        name = "promotion_categories",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_promotion_category",
                        columnNames = {
                                "promotion_id",
                                "category_id"
                        }
                )
        }
)
@Getter
@Setter
@NoArgsConstructor
public class PromotionCategory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "promotion_id",
            nullable = false
    )
    private Promotion promotion;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "category_id",
            nullable = false
    )
    private Category category;

}