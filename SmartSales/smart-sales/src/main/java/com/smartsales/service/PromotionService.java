package com.smartsales.service;

import com.smartsales.entity.Category;
import com.smartsales.entity.Product;
import com.smartsales.entity.Promotion;
import com.smartsales.entity.PromotionCategory;
import com.smartsales.entity.PromotionProduct;
import com.smartsales.repository.CategoryRepository;
import com.smartsales.repository.ProductRepository;
import com.smartsales.repository.PromotionCategoryRepository;
import com.smartsales.repository.PromotionProductRepository;
import com.smartsales.repository.PromotionRepository;
import com.smartsales.repository.PromotionUsageRepository;
import jakarta.transaction.Transactional;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
public class PromotionService {

    private final PromotionRepository promotionRepository;

    private final PromotionUsageRepository promotionUsageRepository;

    private final PromotionCategoryRepository promotionCategoryRepository;

    private final PromotionProductRepository promotionProductRepository;

    private final CategoryRepository categoryRepository;

    private final ProductRepository productRepository;

    public PromotionService(
            PromotionRepository promotionRepository,
            PromotionUsageRepository promotionUsageRepository,
            PromotionCategoryRepository promotionCategoryRepository,
            PromotionProductRepository promotionProductRepository,
            CategoryRepository categoryRepository,
            ProductRepository productRepository
    ) {

        this.promotionRepository =
                promotionRepository;

        this.promotionUsageRepository =
                promotionUsageRepository;

        this.promotionCategoryRepository =
                promotionCategoryRepository;

        this.promotionProductRepository =
                promotionProductRepository;

        this.categoryRepository =
                categoryRepository;

        this.productRepository =
                productRepository;
    }

    @Transactional
    public void deactivateExpiredPromotions() {

        promotionRepository.deactivateExpiredPromotions(
                LocalDateTime.now()
        );
    }

    @Scheduled(
            fixedRate = 60000,
            initialDelay = 1000
    )
    @Transactional
    public void scheduledDeactivateExpiredPromotions() {

        deactivateExpiredPromotions();
    }

    @Transactional
    public List<Promotion> getAllPromotions() {

        deactivateExpiredPromotions();

        return promotionRepository.findAll();
    }

    @Transactional
    public Promotion getPromotionById(Long id) {

        deactivateExpiredPromotions();

        if (id == null) {

            throw new RuntimeException(
                    "ID khuyến mại không được để trống"
            );
        }

        return promotionRepository
                .findById(id)
                .orElseThrow(() ->
                        new RuntimeException(
                                "Không tìm thấy khuyến mại với id: "
                                        + id
                        )
                );
    }

    public List<Long> getPromotionCategoryIds(
            Long promotionId
    ) {

        return promotionCategoryRepository
                .findByPromotionId(promotionId)
                .stream()
                .map(item ->
                        item.getCategory().getId()
                )
                .collect(Collectors.toList());
    }

    public List<Long> getPromotionProductIds(
            Long promotionId
    ) {

        return promotionProductRepository
                .findByPromotionId(promotionId)
                .stream()
                .map(item ->
                        item.getProduct().getId()
                )
                .collect(Collectors.toList());
    }

    @Transactional
    public Promotion createPromotion(
            Promotion promotion,
            List<Long> categoryIds,
            List<Long> productIds
    ) {

        validatePromotionData(
                promotion
        );

        String code =
                promotion.getCode()
                        .trim()
                        .toUpperCase();

        promotion.setCode(code);

        if (promotionRepository.existsByCode(code)) {

            throw new RuntimeException(
                    "Mã khuyến mại "
                            + code
                            + " đã tồn tại"
            );
        }

        promotion.setUsedCount(0);

        String scopeType =
                normalizeScope(
                        promotion.getScopeType()
                );

        promotion.setScopeType(
                scopeType
        );

        Promotion savedPromotion =
                promotionRepository.save(
                        promotion
                );

        savePromotionScope(
                savedPromotion,
                categoryIds,
                productIds
        );

        return savedPromotion;
    }

    @Transactional
    public Promotion updatePromotion(
            Long id,
            Promotion requestPromotion,
            List<Long> categoryIds,
            List<Long> productIds
    ) {

        Promotion existingPromotion =
                getPromotionById(id);

        validatePromotionData(
                requestPromotion
        );

        String newCode =
                requestPromotion
                        .getCode()
                        .trim()
                        .toUpperCase();

        if (!existingPromotion
                .getCode()
                .equalsIgnoreCase(newCode)) {

            if (promotionRepository
                    .existsByCode(newCode)) {

                throw new RuntimeException(
                        "Mã khuyến mại "
                                + newCode
                                + " đã tồn tại"
                );
            }
        }

        existingPromotion.setName(
                requestPromotion.getName().trim()
        );

        existingPromotion.setCode(
                newCode
        );

        existingPromotion.setDiscountType(
                requestPromotion
                        .getDiscountType()
                        .trim()
                        .toUpperCase()
        );

        existingPromotion.setDiscountValue(
                requestPromotion.getDiscountValue()
        );

        existingPromotion.setMaxDiscount(
                requestPromotion.getMaxDiscount()
        );

        existingPromotion.setMinOrderAmount(
                requestPromotion.getMinOrderAmount()
        );

        existingPromotion.setUsageLimit(
                requestPromotion.getUsageLimit()
        );

        existingPromotion.setStartDate(
                requestPromotion.getStartDate()
        );

        existingPromotion.setEndDate(
                requestPromotion.getEndDate()
        );

        existingPromotion.setStatus(
                requestPromotion
                        .getStatus()
                        .trim()
                        .toUpperCase()
        );

        String scopeType =
                normalizeScope(
                        requestPromotion.getScopeType()
                );

        existingPromotion.setScopeType(
                scopeType
        );

        Promotion savedPromotion =
                promotionRepository.save(
                        existingPromotion
                );

        promotionCategoryRepository
                .deleteByPromotionId(id);

        promotionProductRepository
                .deleteByPromotionId(id);

        savePromotionScope(
                savedPromotion,
                categoryIds,
                productIds
        );

        return savedPromotion;
    }

    @Transactional
    public void deletePromotion(
            Long id
    ) {

        Promotion promotion =
                getPromotionById(id);

        boolean hasUsage =
                promotionUsageRepository
                        .existsByPromotionId(id);

        if (hasUsage) {

            throw new RuntimeException(
                    "Không thể xóa khuyến mại đã phát sinh "
                            + "lịch sử sử dụng. "
                            + "Hãy chuyển trạng thái sang INACTIVE."
            );
        }

        promotionCategoryRepository
                .deleteByPromotionId(id);

        promotionProductRepository
                .deleteByPromotionId(id);

        promotionRepository.delete(
                promotion
        );
    }

    private void savePromotionScope(
            Promotion promotion,
            List<Long> categoryIds,
            List<Long> productIds
    ) {

        String scopeType =
                promotion.getScopeType();

        if ("ALL".equals(scopeType)) {

            return;
        }

        if ("CATEGORY".equals(scopeType)) {

            if (categoryIds == null
                    || categoryIds.isEmpty()) {

                throw new RuntimeException(
                        "Vui lòng chọn ít nhất một danh mục"
                );
            }

            List<Long> distinctCategoryIds =
                    categoryIds
                            .stream()
                            .filter(Objects::nonNull)
                            .distinct()
                            .collect(Collectors.toList());

            for (Long categoryId :
                    distinctCategoryIds) {

                Category category =
                        categoryRepository
                                .findById(categoryId)
                                .orElseThrow(() ->
                                        new RuntimeException(
                                                "Không tìm thấy danh mục với id: "
                                                        + categoryId
                                        )
                                );

                PromotionCategory
                        promotionCategory =
                        new PromotionCategory();

                promotionCategory.setPromotion(
                        promotion
                );

                promotionCategory.setCategory(
                        category
                );

                promotionCategoryRepository.save(
                        promotionCategory
                );
            }

            return;
        }

        if ("PRODUCT".equals(scopeType)) {

            if (productIds == null
                    || productIds.isEmpty()) {

                throw new RuntimeException(
                        "Vui lòng chọn ít nhất một sản phẩm"
                );
            }

            List<Long> distinctProductIds =
                    productIds
                            .stream()
                            .filter(Objects::nonNull)
                            .distinct()
                            .collect(Collectors.toList());

            for (Long productId :
                    distinctProductIds) {

                Product product =
                        productRepository
                                .findById(productId)
                                .orElseThrow(() ->
                                        new RuntimeException(
                                                "Không tìm thấy sản phẩm với id: "
                                                        + productId
                                        )
                                );

                PromotionProduct
                        promotionProduct =
                        new PromotionProduct();

                promotionProduct.setPromotion(
                        promotion
                );

                promotionProduct.setProduct(
                        product
                );

                promotionProductRepository.save(
                        promotionProduct
                );
            }

            return;
        }

        throw new RuntimeException(
                "Phạm vi khuyến mại không hợp lệ"
        );
    }

    private void validatePromotionData(
            Promotion promotion
    ) {

        if (promotion == null) {

            throw new RuntimeException(
                    "Thông tin khuyến mại không hợp lệ"
            );
        }

        if (promotion.getName() == null
                || promotion.getName().trim().isEmpty()) {

            throw new RuntimeException(
                    "Tên khuyến mại không được để trống"
            );
        }

        if (promotion.getCode() == null
                || promotion.getCode().trim().isEmpty()) {

            throw new RuntimeException(
                    "Mã khuyến mại không được để trống"
            );
        }

        if (promotion.getDiscountType() == null
                || promotion.getDiscountType()
                .trim()
                .isEmpty()) {

            throw new RuntimeException(
                    "Loại khuyến mại không được để trống"
            );
        }

        String discountType =
                promotion.getDiscountType()
                        .trim()
                        .toUpperCase();

        if (!"PERCENT".equals(discountType)
                && !"FIXED".equals(discountType)) {

            throw new RuntimeException(
                    "Loại khuyến mại không hợp lệ"
            );
        }

        if (promotion.getDiscountValue() == null
                || promotion.getDiscountValue()
                .compareTo(BigDecimal.ZERO) <= 0) {

            throw new RuntimeException(
                    "Giá trị giảm phải lớn hơn 0"
            );
        }

        if ("PERCENT".equals(discountType)
                && promotion.getDiscountValue()
                .compareTo(BigDecimal.valueOf(100)) > 0) {

            throw new RuntimeException(
                    "Giảm theo phần trăm không được lớn hơn 100%"
            );
        }

        if (promotion.getMaxDiscount() != null
                && promotion.getMaxDiscount()
                .compareTo(BigDecimal.ZERO) < 0) {

            throw new RuntimeException(
                    "Mức giảm tối đa không được âm"
            );
        }

        if (promotion.getMinOrderAmount() == null) {

            promotion.setMinOrderAmount(
                    BigDecimal.ZERO
            );
        }

        if (promotion.getMinOrderAmount()
                .compareTo(BigDecimal.ZERO) < 0) {

            throw new RuntimeException(
                    "Giá trị đơn hàng tối thiểu không được âm"
            );
        }

        if (promotion.getUsageLimit() == null
                || promotion.getUsageLimit() <= 0) {

            throw new RuntimeException(
                    "Giới hạn lượt sử dụng phải lớn hơn 0"
            );
        }

        if (promotion.getStartDate() == null
                || promotion.getEndDate() == null) {

            throw new RuntimeException(
                    "Ngày bắt đầu và ngày kết thúc không được để trống"
            );
        }

        if (promotion.getEndDate()
                .isBefore(
                        promotion.getStartDate()
                )) {

            throw new RuntimeException(
                    "Ngày kết thúc phải sau ngày bắt đầu"
            );
        }

        if (promotion.getStatus() == null
                || promotion.getStatus()
                .trim()
                .isEmpty()) {

            promotion.setStatus(
                    "ACTIVE"
            );
        }

        String status =
                promotion.getStatus()
                        .trim()
                        .toUpperCase();

        if (!"ACTIVE".equals(status)
                && !"INACTIVE".equals(status)) {

            throw new RuntimeException(
                    "Trạng thái khuyến mại không hợp lệ"
            );
        }

        promotion.setStatus(status);
        promotion.setDiscountType(discountType);
    }

    private String normalizeScope(
            String scopeType
    ) {

        if (scopeType == null
                || scopeType.trim().isEmpty()) {

            return "ALL";
        }

        String normalized =
                scopeType.trim().toUpperCase();

        if (!"ALL".equals(normalized)
                && !"CATEGORY".equals(normalized)
                && !"PRODUCT".equals(normalized)) {

            throw new RuntimeException(
                    "Phạm vi khuyến mại không hợp lệ"
            );
        }

        return normalized;
    }

    public Promotion findByCode(String code) {

        if (code == null
                || code.trim().isEmpty()) {

            return null;
        }

        String normalizedCode =
                code.trim().toUpperCase();

        return promotionRepository
                .findByCode(normalizedCode)
                .orElse(null);
    }

    @Transactional
    public Promotion validatePromotion(
            String code,
            BigDecimal orderAmount,
            Long customerId
    ) {

        deactivateExpiredPromotions();

        if (code == null
                || code.trim().isEmpty()) {

            throw new RuntimeException(
                    "Vui lòng nhập mã khuyến mại"
            );
        }

        if (customerId == null) {

            throw new RuntimeException(
                    "Không xác định được khách hàng"
            );
        }

        String normalizedCode =
                code.trim().toUpperCase();

        Promotion promotion =
                promotionRepository
                        .findByCode(normalizedCode)
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Mã khuyến mại không tồn tại"
                                )
                        );

        if (!"ACTIVE".equalsIgnoreCase(
                promotion.getStatus()
        )) {

            throw new RuntimeException(
                    "Mã khuyến mại hiện không hoạt động"
            );
        }

        LocalDateTime now =
                LocalDateTime.now();

        if (now.isBefore(
                promotion.getStartDate()
        )) {

            throw new RuntimeException(
                    "Mã khuyến mại chưa bắt đầu"
            );
        }

        if (now.isAfter(
                promotion.getEndDate()
        )) {

            throw new RuntimeException(
                    "Mã khuyến mại đã hết hạn"
            );
        }

        if (promotion.getUsedCount()
                >= promotion.getUsageLimit()) {

            throw new RuntimeException(
                    "Mã khuyến mại đã hết lượt sử dụng"
            );
        }

        if (orderAmount == null) {

            throw new RuntimeException(
                    "Không xác định được giá trị đơn hàng"
            );
        }

        if (orderAmount.compareTo(
                promotion.getMinOrderAmount()
        ) < 0) {

            throw new RuntimeException(
                    "Đơn hàng chưa đạt giá trị tối thiểu "
                            + formatMoney(
                            promotion.getMinOrderAmount()
                    )
            );
        }

        boolean alreadyUsed =
                promotionUsageRepository
                        .existsByPromotionIdAndCustomerId(
                                promotion.getId(),
                                customerId
                        );

        if (alreadyUsed) {

            throw new RuntimeException(
                    "Bạn đã sử dụng mã khuyến mại này rồi"
            );
        }

        return promotion;
    }

    public BigDecimal calculateDiscount(
            Promotion promotion,
            BigDecimal orderAmount
    ) {

        if (promotion == null) {
            return BigDecimal.ZERO;
        }

        if (orderAmount == null
                || orderAmount.compareTo(
                BigDecimal.ZERO
        ) <= 0) {

            return BigDecimal.ZERO;
        }

        BigDecimal discount;

        if ("PERCENT".equalsIgnoreCase(
                promotion.getDiscountType()
        )) {

            discount =
                    orderAmount
                            .multiply(
                                    promotion.getDiscountValue()
                            )
                            .divide(
                                    BigDecimal.valueOf(100),
                                    2,
                                    RoundingMode.HALF_UP
                            );
        }

        else if ("FIXED".equalsIgnoreCase(
                promotion.getDiscountType()
        )) {

            discount =
                    promotion.getDiscountValue();
        }

        else {

            throw new RuntimeException(
                    "Loại khuyến mại không hợp lệ"
            );
        }

        if (promotion.getMaxDiscount() != null
                && discount.compareTo(
                promotion.getMaxDiscount()
        ) > 0) {

            discount =
                    promotion.getMaxDiscount();
        }

        if (discount.compareTo(
                orderAmount
        ) > 0) {

            discount =
                    orderAmount;
        }

        return discount.setScale(
                2,
                RoundingMode.HALF_UP
        );
    }

    public BigDecimal calculateFinalAmount(
            BigDecimal orderAmount,
            BigDecimal discount
    ) {

        if (orderAmount == null) {

            return BigDecimal.ZERO;
        }

        if (discount == null) {

            discount =
                    BigDecimal.ZERO;
        }

        BigDecimal finalAmount =
                orderAmount.subtract(
                        discount
                );

        if (finalAmount.compareTo(
                BigDecimal.ZERO
        ) < 0) {

            finalAmount =
                    BigDecimal.ZERO;
        }

        return finalAmount.setScale(
                2,
                RoundingMode.HALF_UP
        );
    }

    public boolean isProductEligible(
            Promotion promotion,
            Long productId,
            Long categoryId
    ) {

        if (promotion == null) {

            return false;
        }

        if (productId == null) {

            return false;
        }

        String scopeType =
                promotion.getScopeType();

        if ("ALL".equalsIgnoreCase(
                scopeType
        )) {

            return true;
        }

        if ("CATEGORY".equalsIgnoreCase(
                scopeType
        )) {

            if (categoryId == null) {

                return false;
            }

            return promotionCategoryRepository
                    .existsByPromotionIdAndCategoryId(
                            promotion.getId(),
                            categoryId
                    );
        }

        if ("PRODUCT".equalsIgnoreCase(
                scopeType
        )) {

            return promotionProductRepository
                    .existsByPromotionIdAndProductId(
                            promotion.getId(),
                            productId
                    );
        }

        return false;
    }

    public boolean isPromotionApplicableToProduct(
            Promotion promotion,
            Long productId,
            Long categoryId
    ) {

        return isProductEligible(
                promotion,
                productId,
                categoryId
        );
    }

    public boolean existsByCode(
            String code
    ) {

        if (code == null
                || code.trim().isEmpty()) {

            return false;
        }

        return promotionRepository
                .existsByCode(
                        code.trim().toUpperCase()
                );
    }

    private String formatMoney(
            BigDecimal amount
    ) {

        if (amount == null) {

            return "0đ";
        }

        return amount
                .setScale(
                        0,
                        RoundingMode.HALF_UP
                )
                .toPlainString()
                + "đ";
    }
}