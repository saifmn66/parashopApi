package com.example.inventory_service.client;

import com.example.inventory_service.exception.ProductValidationException;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Client for validating products against {@code product-service}.
 */
@Component
@RequiredArgsConstructor
public class ProductClient {

    private final RestClient.Builder restClientBuilder;

    @Value("${app.product-validation.enabled:true}")
    private boolean productValidationEnabled;

    public void validateProductExists(Long productId, String sku) {
        if (!productValidationEnabled) {
            return;
        }
        try {
            ProductSummary product = restClientBuilder.build()
                    .get()
                    .uri("http://product-service/api/products/{id}", productId)
                    .retrieve()
                    .body(ProductSummary.class);

            if (product == null) {
                throw new ProductValidationException("Product not found with id: " + productId);
            }
            if (product.sku() != null && !product.sku().equalsIgnoreCase(sku)) {
                throw new ProductValidationException(
                        "SKU mismatch for product id " + productId + ": expected " + product.sku());
            }
        } catch (HttpClientErrorException.NotFound ex) {
            throw new ProductValidationException("Product not found with id: " + productId, ex);
        } catch (RestClientException ex) {
            throw new ProductValidationException(
                    "Unable to validate product with product-service: " + ex.getMessage(), ex);
        }
    }

    private record ProductSummary(Long id, String sku, String name, Boolean active) {
    }
}
