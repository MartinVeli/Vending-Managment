package com.tu.vendingmanagement.mapper;

import com.tu.vendingmanagement.dto.ProductResponse;
import com.tu.vendingmanagement.dto.ProductResponse.CategoryResponse;
import com.tu.vendingmanagement.model.Product;
import org.springframework.stereotype.Component;

@Component
public class ProductMapper {

    public ProductResponse toResponse(Product product) {
        return new ProductResponse(
                product.getId(),
                product.getSku(),
                product.getName(),
                product.getPrice(),
                product.getCategories().stream()
                        .map(category -> new CategoryResponse(category.getId(), category.getName()))
                        .toList()
        );
    }
}
