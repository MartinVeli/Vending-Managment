
package com.tu.vendingmanagement.service;

import com.tu.vendingmanagement.dto.ProductRequest;
import com.tu.vendingmanagement.dto.ProductResponse;
import com.tu.vendingmanagement.exception.BadRequestException;
import com.tu.vendingmanagement.mapper.ProductMapper;
import com.tu.vendingmanagement.model.Product;
import com.tu.vendingmanagement.repository.ProductRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock
    private ProductRepository productRepository;

    @Spy
    private ProductMapper productMapper;

    @InjectMocks
    private ProductService productService;

    @Test
    void createProductSuccessfully() {
        ProductRequest request = mock(ProductRequest.class);

        when(request.sku()).thenReturn("SKU-001");
        when(request.name()).thenReturn("Water");
        when(request.price()).thenReturn(new BigDecimal("1.50"));

        when(productRepository.existsBySku("SKU-001"))
                .thenReturn(false);

        when(productRepository.save(any(Product.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ProductResponse result = productService.create(request);

        assertEquals("SKU-001", result.sku());
        assertEquals("Water", result.name());
        assertEquals(new BigDecimal("1.50"), result.price());
        assertTrue(result.categories().isEmpty());

        verify(productRepository).save(any(Product.class));
    }

    @Test
    void createProductWithDuplicateSkuThrowsException() {
        ProductRequest request = mock(ProductRequest.class);

        when(request.sku()).thenReturn("SKU-001");

        when(productRepository.existsBySku("SKU-001"))
                .thenReturn(true);

        BadRequestException exception = assertThrows(
                BadRequestException.class,
                () -> productService.create(request)
        );

        assertEquals("SKU already exists", exception.getMessage());

        verify(productRepository, never())
                .save(any(Product.class));
    }
}
