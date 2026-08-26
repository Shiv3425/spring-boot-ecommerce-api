package com.shibu.Ecommerce;

import com.shibu.Ecommerce.dto.ProductRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProductRequestValidationTests {

    private final Validator validator = Validation
            .buildDefaultValidatorFactory()
            .getValidator();

    @Test
    void rejectsNegativePriceAndQuantity() {
        ProductRequest request = validRequest();
        request.setPrice(new BigDecimal("-1.00"));
        request.setQuantity(-1);

        Set<ConstraintViolation<ProductRequest>> violations = validator.validate(request);
        assertFalse(violations.isEmpty());
        assertTrue(violations.stream().anyMatch(v -> "price".equals(v.getPropertyPath().toString())));
        assertTrue(violations.stream().anyMatch(v -> "quantity".equals(v.getPropertyPath().toString())));
    }

    @Test
    void acceptsValidProduct() {
        Set<ConstraintViolation<ProductRequest>> violations = validator.validate(validRequest());
        assertTrue(violations.isEmpty());
    }

    private ProductRequest validRequest() {
        ProductRequest request = new ProductRequest();
        request.setName("Test Product");
        request.setDescription("Test description");
        request.setBrand("Demo");
        request.setPrice(new BigDecimal("10.00"));
        request.setCategory("Testing");
        request.setAvailable(true);
        request.setQuantity(5);
        return request;
    }
}
