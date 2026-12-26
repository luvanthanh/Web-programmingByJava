package com.smartsales.service;

import com.smartsales.entity.Category;
import com.smartsales.repository.CategoryRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CategoryService {

    private final CategoryRepository categoryRepository;
    private final ProductService productService;

    public CategoryService(
            CategoryRepository categoryRepository,
            ProductService productService) {

        this.categoryRepository = categoryRepository;
        this.productService = productService;
    }

    public Category createCategory(Category category) {
        return categoryRepository.save(category);
    }

    public List<Category> getAllCategories() {
        return categoryRepository.findAll();
    }

    public Category getCategoryById(Long id) {

        return categoryRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException(
                                "Không tìm thấy category"
                        ));
    }

    public Category updateCategory(
            Long id,
            Category category) {

        Category existingCategory =
                categoryRepository.findById(id)
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Không tìm thấy category"
                                ));

        existingCategory.setName(
                category.getName()
        );

        existingCategory.setDescription(
                category.getDescription()
        );

        existingCategory.setStatus(
                category.getStatus()
        );

        return categoryRepository.save(
                existingCategory
        );
    }

    public void deleteCategory(Long id) {

        Category existingCategory =
                categoryRepository.findById(id)
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Không tìm thấy category"
                                ));

        productService.deleteProductsByCategoryId(id);

        categoryRepository.delete(existingCategory);
    }
}