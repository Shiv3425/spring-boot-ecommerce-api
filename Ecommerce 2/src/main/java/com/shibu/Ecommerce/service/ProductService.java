package com.shibu.Ecommerce.service;

import com.shibu.Ecommerce.dto.ProductRequest;
import com.shibu.Ecommerce.dto.ProductResponse;
import com.shibu.Ecommerce.entity.Product;
import com.shibu.Ecommerce.exception.ProductNotFoundException;
import com.shibu.Ecommerce.repository.ProductRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Service
public class ProductService {

    private final ProductRepository productRepository;
    private final ProductImageStorageService imageStorageService;

    public ProductService(
            ProductRepository productRepository,
            ProductImageStorageService imageStorageService) {
        this.productRepository = productRepository;
        this.imageStorageService = imageStorageService;
    }

    @Transactional
    public ProductResponse addProduct(ProductRequest request) {
        Product product = new Product();
        applyRequest(product, request);
        return convertToResponse(productRepository.save(product));
    }

    @Transactional
    public ProductResponse addProduct(ProductRequest request, MultipartFile image) {
        String imageUrl = imageStorageService.store(image);
        registerDeleteOnRollback(imageUrl);

        Product product = new Product();
        applyRequest(product, request);
        product.setImageUrl(imageUrl);

        return convertToResponse(productRepository.saveAndFlush(product));
    }

    @Transactional(readOnly = true)
    public Page<ProductResponse> getAllProducts(Pageable pageable) {
        return productRepository.findAll(pageable)
                .map(this::convertToResponse);
    }

    @Transactional(readOnly = true)
    public ProductResponse getProductById(Long id) {
        return convertToResponse(findProduct(id));
    }

    @Transactional
    public ProductResponse updateProduct(Long id, ProductRequest request) {
        Product product = findProductForUpdate(id);
        applyRequest(product, request);
        return convertToResponse(productRepository.save(product));
    }

    @Transactional
    public ProductResponse updateProduct(Long id, ProductRequest request, MultipartFile image) {
        Product product = findProductForUpdate(id);
        String oldImageUrl = product.getImageUrl();
        String newImageUrl = oldImageUrl;

        if (image != null && !image.isEmpty()) {
            newImageUrl = imageStorageService.store(image);
            registerImageReplacementCleanup(oldImageUrl, newImageUrl);
        }

        applyRequest(product, request);
        product.setImageUrl(newImageUrl);
        return convertToResponse(productRepository.saveAndFlush(product));
    }

    @Transactional
    public ProductResponse updateProductImage(Long id, MultipartFile image) {
        Product product = findProductForUpdate(id);
        String oldImageUrl = product.getImageUrl();
        String newImageUrl = imageStorageService.store(image);

        registerImageReplacementCleanup(oldImageUrl, newImageUrl);
        product.setImageUrl(newImageUrl);
        return convertToResponse(productRepository.saveAndFlush(product));
    }

    @Transactional
    public ProductResponse removeProductImage(Long id) {
        Product product = findProductForUpdate(id);
        String oldImageUrl = product.getImageUrl();
        product.setImageUrl(null);

        ProductResponse response = convertToResponse(productRepository.saveAndFlush(product));
        registerDeleteAfterCommit(oldImageUrl);
        return response;
    }

    /**
     * Product deletion is intentionally implemented as a soft archive.
     * Historical order items keep their product relationship intact.
     */
    @Transactional
    public void archiveProduct(Long id) {
        Product product = findProductForUpdate(id);
        product.setAvailable(false);
        productRepository.save(product);
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> searchProducts(String name) {
        return productRepository.findByNameContainingIgnoreCase(name)
                .stream()
                .map(this::convertToResponse)
                .toList();
    }

    private Product findProduct(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ProductNotFoundException("Product not found"));
    }

    private Product findProductForUpdate(Long id) {
        return productRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ProductNotFoundException("Product not found"));
    }

    private void applyRequest(Product product, ProductRequest request) {
        product.setName(request.getName().trim());
        product.setDescription(request.getDescription());
        product.setBrand(request.getBrand().trim());
        product.setPrice(request.getPrice());
        product.setCategory(request.getCategory().trim());
        product.setAvailable(request.getAvailable());
        product.setQuantity(request.getQuantity());
    }

    private ProductResponse convertToResponse(Product product) {
        return new ProductResponse(
                product.getId(),
                product.getName(),
                product.getDescription(),
                product.getBrand(),
                product.getPrice(),
                product.getCategory(),
                product.getAvailable(),
                product.getQuantity(),
                product.getImageUrl()
        );
    }

    private void registerDeleteOnRollback(String newImageUrl) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            return;
        }

        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status != STATUS_COMMITTED) {
                    imageStorageService.deleteQuietly(newImageUrl);
                }
            }
        });
    }

    private void registerDeleteAfterCommit(String oldImageUrl) {
        if (oldImageUrl == null || oldImageUrl.isBlank()) {
            return;
        }

        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            imageStorageService.deleteQuietly(oldImageUrl);
            return;
        }

        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                imageStorageService.deleteQuietly(oldImageUrl);
            }
        });
    }

    private void registerImageReplacementCleanup(String oldImageUrl, String newImageUrl) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            imageStorageService.deleteQuietly(oldImageUrl);
            return;
        }

        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                imageStorageService.deleteQuietly(oldImageUrl);
            }

            @Override
            public void afterCompletion(int status) {
                if (status != STATUS_COMMITTED) {
                    imageStorageService.deleteQuietly(newImageUrl);
                }
            }
        });
    }
}
