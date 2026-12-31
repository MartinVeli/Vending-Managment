
package com.tu.vendingmanagement.service;

import com.tu.vendingmanagement.dto.ProductRequest;
import com.tu.vendingmanagement.dto.ProductResponse;
import com.tu.vendingmanagement.mapper.ProductMapper;
import com.tu.vendingmanagement.model.Product;
import com.tu.vendingmanagement.exception.BadRequestException;
import com.tu.vendingmanagement.repository.ProductRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ProductService {

    private final ProductRepository repo;
    private final ProductMapper mapper;

    public ProductService(ProductRepository repo, ProductMapper mapper) {
        this.repo = repo;
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> all() {
        return repo.findAllWithCategories().stream()
                .map(mapper::toResponse)
                .toList();
    }

    @Transactional
    public ProductResponse create(ProductRequest r) {
        if (repo.existsBySku(r.sku())) {
            throw new BadRequestException("SKU already exists");
        }
        return mapper.toResponse(repo.save(new Product(r.sku(), r.name(), r.price())));
    }
}
