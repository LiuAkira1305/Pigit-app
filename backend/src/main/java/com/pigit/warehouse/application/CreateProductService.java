package com.pigit.warehouse.application;

import com.pigit.identity.IdentityApi;
import com.pigit.warehouse.domain.Product;
import com.pigit.warehouse.infrastructure.InventoryRepository;
import com.pigit.warehouse.infrastructure.ProductJpaRepository;
import com.pigit.warehouse.web.dto.request.CreateProductRequest;
import com.pigit.warehouse.web.dto.response.CreateProductResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
public class CreateProductService {

    private final ProductJpaRepository productJpaRepository;
    private final InventoryRepository inventoryRepository;
    private final IdentityApi identityApi;

    public CreateProductService(
            ProductJpaRepository productJpaRepository,
            InventoryRepository inventoryRepository,
            IdentityApi identityApi
    ) {
        this.productJpaRepository = productJpaRepository;
        this.inventoryRepository = inventoryRepository;
        this.identityApi = identityApi;
    }

    @Transactional
    public CreateProductResponse create(Long actorUserId, CreateProductRequest body, String ip) {
        String code = body.code().trim().toUpperCase();
        String name = body.name().trim();
        if (code.isEmpty() || name.isEmpty()) {
            throw new IllegalArgumentException("Mã cám và tên mặt hàng là bắt buộc.");
        }

        BigDecimal weightKg = body.weightKg() != null ? BigDecimal.valueOf(body.weightKg()) : BigDecimal.valueOf(25.0);
        long importPrice = body.importPrice() != null ? body.importPrice() : 0L;
        long salePrice = body.salePrice() != null ? body.salePrice() : 0L;
        int minStock = body.minStockAlert() != null ? body.minStockAlert() : 50;

        Long categoryId = inventoryRepository.findDefaultCategoryId();
        Long supplierId = inventoryRepository.findDefaultSupplierId();

        Product saved = productJpaRepository.save(new Product(
                code,
                name,
                categoryId,
                supplierId,
                weightKg,
                importPrice,
                salePrice,
                minStock
        ));

        identityApi.audit(actorUserId, "CREATE_PRODUCT", "products", saved.getProductId(), ip);
        return new CreateProductResponse(saved.getProductId(), "Đã thêm mặt hàng " + code + " thành công.");
    }
}
