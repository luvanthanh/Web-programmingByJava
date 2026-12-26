
package com.smartsales.controller;

import com.smartsales.entity.Product;
import com.smartsales.entity.ProductImage;
import com.smartsales.repository.ProductImageRepository;
import com.smartsales.repository.ProductRepository;
import com.smartsales.service.ImageFileService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/products")
public class ProductImageController {

    private final ProductRepository productRepository;

    private final ProductImageRepository productImageRepository;

    private final ImageFileService imageFileService;

    public ProductImageController(
            ProductRepository productRepository,
            ProductImageRepository productImageRepository,
            ImageFileService imageFileService
    ) {

        this.productRepository =
                productRepository;

        this.productImageRepository =
                productImageRepository;

        this.imageFileService =
                imageFileService;
    }

    @GetMapping("/{productId}/images")
    public ResponseEntity<?> getProductImages(
            @PathVariable Long productId
    ) {

        if (!productRepository.existsById(productId)) {

            return ResponseEntity
                    .notFound()
                    .build();
        }

        List<ProductImage> images =
                productImageRepository
                        .findByProductIdOrderByDisplayOrderAsc(
                                productId
                        );

        return ResponseEntity.ok(images);
    }

    @PostMapping("/{productId}/images")
    public ResponseEntity<?> addProductImages(
            @PathVariable Long productId,
            @RequestBody List<String> imageUrls
    ) {

        Product product =
                productRepository
                        .findById(productId)
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Không tìm thấy sản phẩm"
                                )
                        );

        List<ProductImage> currentImages =
                productImageRepository
                        .findByProductIdOrderByDisplayOrderAsc(
                                productId
                        );

        int startOrder =
                currentImages.size() + 1;

        for (int i = 0;
             i < imageUrls.size();
             i++) {

            String imageUrl =
                    imageUrls.get(i);

            if (
                    imageUrl == null ||
                            imageUrl.trim().isEmpty()
            ) {
                continue;
            }

            ProductImage image =
                    new ProductImage();

            image.setProduct(product);

            image.setImageUrl(imageUrl);

            image.setDisplayOrder(
                    startOrder + i
            );

            image.setPrimary(
                    currentImages.isEmpty()
                            && i == 0
            );

            productImageRepository.save(image);
        }

        return ResponseEntity.ok(
                productImageRepository
                        .findByProductIdOrderByDisplayOrderAsc(
                                productId
                        )
        );
    }

    @DeleteMapping("/{productId}/images/{imageId}")
    public ResponseEntity<?> deleteProductImage(
            @PathVariable Long productId,
            @PathVariable Long imageId
    ) {

        Product product =
                productRepository
                        .findById(productId)
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Không tìm thấy sản phẩm"
                                )
                        );

        ProductImage image =
                productImageRepository
                        .findById(imageId)
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Không tìm thấy ảnh"
                                )
                        );

        if (
                image.getProduct() == null ||
                        !image.getProduct()
                                .getId()
                                .equals(product.getId())
        ) {

            return ResponseEntity
                    .badRequest()
                    .body(
                            "Ảnh không thuộc sản phẩm này."
                    );
        }

        boolean wasPrimary =
                Boolean.TRUE.equals(
                        image.getPrimary()
                );

        String imageUrl =
                image.getImageUrl();

        productImageRepository.delete(image);

        imageFileService.deleteImage(
                imageUrl
        );

        List<ProductImage> remainingImages =
                productImageRepository
                        .findByProductIdOrderByDisplayOrderAsc(
                                productId
                        );

        if (remainingImages.isEmpty()) {

            product.setImageUrl(null);

            productRepository.save(product);

        }

        else {

            for (int i = 0;
                 i < remainingImages.size();
                 i++) {

                remainingImages
                        .get(i)
                        .setDisplayOrder(
                                i + 1
                        );
            }

            if (wasPrimary) {

                for (ProductImage item :
                        remainingImages) {

                    item.setPrimary(false);
                }

                ProductImage newPrimary =
                        remainingImages.get(0);

                newPrimary.setPrimary(true);

                product.setImageUrl(
                        newPrimary.getImageUrl()
                );

            }

            else {

                ProductImage primary =
                        remainingImages
                                .stream()
                                .filter(item ->
                                        Boolean.TRUE.equals(
                                                item.getPrimary()
                                        )
                                )
                                .findFirst()
                                .orElse(
                                        remainingImages.get(0)
                                );

                for (ProductImage item :
                        remainingImages) {

                    item.setPrimary(
                            item.getId()
                                    .equals(
                                            primary.getId()
                                    )
                    );
                }

                product.setImageUrl(
                        primary.getImageUrl()
                );
            }

            productImageRepository.saveAll(
                    remainingImages
            );

            productRepository.save(product);
        }

        return ResponseEntity.ok(
                remainingImages
        );
    }

    @PutMapping("/{productId}/images/reorder")
    public ResponseEntity<?> reorderProductImages(
            @PathVariable Long productId,
            @RequestBody List<Long> imageIds
    ) {

        if (!productRepository.existsById(productId)) {

            return ResponseEntity
                    .notFound()
                    .build();
        }

        List<ProductImage> currentImages =
                productImageRepository
                        .findByProductIdOrderByDisplayOrderAsc(
                                productId
                        );

        if (
                imageIds == null ||
                        imageIds.size() != currentImages.size()
        ) {

            return ResponseEntity
                    .badRequest()
                    .body(
                            "Danh sách thứ tự ảnh không hợp lệ."
                    );
        }

        for (Long imageId : imageIds) {

            boolean exists =
                    currentImages
                            .stream()
                            .anyMatch(image ->
                                    image.getId()
                                            .equals(imageId)
                            );

            if (!exists) {

                return ResponseEntity
                        .badRequest()
                        .body(
                                "Ảnh không thuộc sản phẩm."
                        );
            }
        }

        for (int i = 0;
             i < imageIds.size();
             i++) {

            Long imageId =
                    imageIds.get(i);

            for (ProductImage image :
                    currentImages) {

                if (
                        image.getId()
                                .equals(imageId)
                ) {

                    image.setDisplayOrder(
                            i + 1
                    );

                    break;
                }
            }
        }

        productImageRepository.saveAll(
                currentImages
        );

        return ResponseEntity.ok(
                productImageRepository
                        .findByProductIdOrderByDisplayOrderAsc(
                                productId
                        )
        );
    }

    @PutMapping(
            "/{productId}/images/{imageId}/primary"
    )
    public ResponseEntity<?> setPrimaryImage(
            @PathVariable Long productId,
            @PathVariable Long imageId
    ) {

        Product product =
                productRepository
                        .findById(productId)
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Không tìm thấy sản phẩm"
                                )
                        );

        ProductImage selectedImage =
                productImageRepository
                        .findById(imageId)
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Không tìm thấy ảnh"
                                )
                        );

        if (
                selectedImage.getProduct() == null ||
                        !selectedImage
                                .getProduct()
                                .getId()
                                .equals(productId)
        ) {

            return ResponseEntity
                    .badRequest()
                    .body(
                            "Ảnh không thuộc sản phẩm này."
                    );
        }

        List<ProductImage> images =
                productImageRepository
                        .findByProductIdOrderByDisplayOrderAsc(
                                productId
                        );

        for (ProductImage image :
                images) {

            image.setPrimary(
                    image.getId()
                            .equals(imageId)
            );
        }

        product.setImageUrl(
                selectedImage.getImageUrl()
        );

        productImageRepository.saveAll(
                images
        );

        productRepository.save(product);

        return ResponseEntity.ok(
                productImageRepository
                        .findByProductIdOrderByDisplayOrderAsc(
                                productId
                        )
        );
    }
}

