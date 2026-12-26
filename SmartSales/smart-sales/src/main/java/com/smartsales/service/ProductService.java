package com.smartsales.service;

import com.smartsales.entity.Category;
import com.smartsales.entity.Product;
import com.smartsales.entity.ProductImage;
import com.smartsales.repository.ProductImageRepository;
import com.smartsales.repository.ProductRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class ProductService {

    private final ProductRepository productRepository;
    private final ProductImageRepository productImageRepository;
    private final ImageFileService imageFileService;

    public ProductService(
            ProductRepository productRepository,
            ProductImageRepository productImageRepository,
            ImageFileService imageFileService) {
        this.productRepository = productRepository;
        this.productImageRepository = productImageRepository;
        this.imageFileService = imageFileService;
    }

    public List<Product> getAllProducts() {
        return productRepository.findByStatusAndCategory_Status(
                Product.Status.ACTIVE,
                Category.Status.ACTIVE);
    }

    public List<Product> getAllProductsForManagement() {
        return productRepository.findAll();
    }

    public Product getProductById(Long id) {
        return productRepository.findById(id)
                .filter(product ->
                        product.getStatus() == Product.Status.ACTIVE
                                && product.getCategory() != null
                                && product.getCategory().getStatus() == Category.Status.ACTIVE)
                .orElse(null);
    }

    public Product getProductByIdForManagement(Long id) {
        return productRepository.findById(id).orElse(null);
    }

    public Product createProduct(Product product) {
        return productRepository.save(product);
    }

    public Product updateProduct(Long id, Product product) {
        Product existingProduct = productRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy sản phẩm"));

        existingProduct.setCategory(product.getCategory());
        existingProduct.setName(product.getName());
        existingProduct.setDescription(product.getDescription());
        existingProduct.setSpecifications(product.getSpecifications());
        existingProduct.setPrice(product.getPrice());
        existingProduct.setImageUrl(product.getImageUrl());
        existingProduct.setStatus(product.getStatus());
        existingProduct.setQuantity(product.getQuantity());

        return productRepository.save(existingProduct);
    }

    @Transactional
    public void deleteProduct(Long id) {
        Product existingProduct = productRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy sản phẩm"));

        deleteProductImages(existingProduct);
        productRepository.delete(existingProduct);
    }

    @Transactional
    public void deleteProductsByCategoryId(Long categoryId) {
        List<Product> products = productRepository.findByCategoryId(categoryId);

        if (products.isEmpty()) {
            return;
        }

        for (Product product : products) {
            deleteProductImages(product);
        }

        productRepository.deleteAll(products);
    }

    private void deleteProductImages(Product product) {
        Set<String> imageUrls = new HashSet<>();

        if (hasValue(product.getImageUrl())) {
            imageUrls.add(product.getImageUrl());
        }

        List<ProductImage> productImages =
                productImageRepository.findByProductIdOrderByDisplayOrderAsc(product.getId());

        for (ProductImage productImage : productImages) {
            if (hasValue(productImage.getImageUrl())) {
                imageUrls.add(productImage.getImageUrl());
            }
        }

        productImageRepository.deleteByProductId(product.getId());

        for (String imageUrl : imageUrls) {
            imageFileService.deleteImage(imageUrl);
        }
    }

    private boolean hasValue(String value) {
        return value != null && !value.trim().isEmpty();
    }
}
