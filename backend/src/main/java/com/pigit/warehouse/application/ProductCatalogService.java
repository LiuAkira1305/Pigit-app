package com.pigit.warehouse.application;

import com.pigit.identity.IdentityApi;
import com.pigit.shared.config.BusinessProperties;
import com.pigit.shared.exception.BusinessException;
import com.pigit.shared.exception.ErrorCode;
import com.pigit.shared.time.BusinessClock;
import com.pigit.warehouse.domain.Category;
import com.pigit.warehouse.domain.Product;
import com.pigit.warehouse.domain.Supplier;
import com.pigit.warehouse.infrastructure.CategoryJpaRepository;
import com.pigit.warehouse.infrastructure.ProductJpaRepository;
import com.pigit.warehouse.infrastructure.SupplierJpaRepository;
import com.pigit.warehouse.web.dto.WarehouseDtos.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class ProductCatalogService {

    private final CategoryJpaRepository categoryRepository;
    private final SupplierJpaRepository supplierRepository;
    private final ProductJpaRepository productRepository;
    private final IdentityApi identityApi;
    private final BusinessProperties businessProperties;
    private final BusinessClock clock;

    public ProductCatalogService(
            CategoryJpaRepository categoryRepository,
            SupplierJpaRepository supplierRepository,
            ProductJpaRepository productRepository,
            IdentityApi identityApi,
            BusinessProperties businessProperties,
            BusinessClock clock
    ) {
        this.categoryRepository = categoryRepository;
        this.supplierRepository = supplierRepository;
        this.productRepository = productRepository;
        this.identityApi = identityApi;
        this.businessProperties = businessProperties;
        this.clock = clock;
    }

    // ---- Categories ----

    public List<Category> listCategories() {
        return categoryRepository.findAllByOrderByCategoryIdAsc();
    }

    @Transactional
    public Category createCategory(Long actorUserId, CategoryRequest req, String ip) {
        if (categoryRepository.existsByCategoryNameIgnoreCase(req.name().trim())) {
            throw BusinessException.conflict(ErrorCode.DUPLICATE_RESOURCE, "Danh mục này đã tồn tại.");
        }
        Category saved = categoryRepository.save(Category.create(req.name()));
        identityApi.audit(actorUserId, "CREATE_CATEGORY", "categories", saved.getCategoryId(),
                null, Map.of("name", saved.getCategoryName()), ip);
        return saved;
    }

    @Transactional
    public Category updateCategory(Long actorUserId, Long id, CategoryRequest req, String ip) {
        Category cat = categoryRepository.findById(id)
                .orElseThrow(() -> BusinessException.notFound("Không tìm thấy danh mục #" + id));
        String oldName = cat.getCategoryName();
        cat.rename(req.name());
        Category saved = categoryRepository.save(cat);
        identityApi.audit(actorUserId, "UPDATE_CATEGORY", "categories", id,
                Map.of("name", oldName), Map.of("name", saved.getCategoryName()), ip);
        return saved;
    }

    @Transactional
    public void deleteCategory(Long actorUserId, Long id, String ip) {
        Category cat = categoryRepository.findById(id)
                .orElseThrow(() -> BusinessException.notFound("Không tìm thấy danh mục #" + id));
        if (productRepository.existsByCategoryIdAndActiveTrue(id)) {
            throw BusinessException.conflict(ErrorCode.CONFLICT, "Không thể xóa danh mục đang có sản phẩm hoạt động.");
        }
        categoryRepository.delete(cat);
        identityApi.audit(actorUserId, "DELETE_CATEGORY", "categories", id,
                Map.of("name", cat.getCategoryName()), null, ip);
    }

    // ---- Suppliers ----

    public List<Supplier> listSuppliers() {
        return supplierRepository.findAllByOrderBySupplierIdAsc();
    }

    @Transactional
    public Supplier createSupplier(Long actorUserId, SupplierRequest req, String ip) {
        if (supplierRepository.existsBySupplierNameIgnoreCase(req.name().trim())) {
            throw BusinessException.conflict(ErrorCode.DUPLICATE_RESOURCE, "Nhà cung cấp này đã tồn tại.");
        }
        Supplier saved = supplierRepository.save(Supplier.create(req.name(), req.phone()));
        identityApi.audit(actorUserId, "CREATE_SUPPLIER", "suppliers", saved.getSupplierId(),
                null, Map.of("name", saved.getSupplierName(), "phone", saved.getPhone() != null ? saved.getPhone() : ""), ip);
        return saved;
    }

    @Transactional
    public Supplier updateSupplier(Long actorUserId, Long id, SupplierRequest req, String ip) {
        Supplier sup = supplierRepository.findById(id)
                .orElseThrow(() -> BusinessException.notFound("Không tìm thấy nhà cung cấp #" + id));
        Map<String, Object> oldVal = Map.of("name", sup.getSupplierName(), "phone", sup.getPhone() != null ? sup.getPhone() : "");
        sup.update(req.name(), req.phone());
        Supplier saved = supplierRepository.save(sup);
        identityApi.audit(actorUserId, "UPDATE_SUPPLIER", "suppliers", id,
                oldVal, Map.of("name", saved.getSupplierName(), "phone", saved.getPhone() != null ? saved.getPhone() : ""), ip);
        return saved;
    }

    @Transactional
    public void deleteSupplier(Long actorUserId, Long id, String ip) {
        Supplier sup = supplierRepository.findById(id)
                .orElseThrow(() -> BusinessException.notFound("Không tìm thấy nhà cung cấp #" + id));
        if (productRepository.existsBySupplierIdAndActiveTrue(id)) {
            throw BusinessException.conflict(ErrorCode.CONFLICT, "Không thể xóa nhà cung cấp đang có sản phẩm hoạt động.");
        }
        supplierRepository.delete(sup);
        identityApi.audit(actorUserId, "DELETE_SUPPLIER", "suppliers", id,
                Map.of("name", sup.getSupplierName()), null, ip);
    }

    // ---- Products ----

    @Transactional
    public ProductCreateResponse createProduct(Long actorUserId, CreateProductRequest req, String ip) {
        if (!categoryRepository.existsById(req.categoryId())) {
            throw BusinessException.notFound("Không tìm thấy danh mục #" + req.categoryId());
        }
        if (!supplierRepository.existsById(req.supplierId())) {
            throw BusinessException.notFound("Không tìm thấy nhà cung cấp #" + req.supplierId());
        }
        if (productRepository.existsByProductCodeIgnoreCase(req.code().trim())) {
            throw BusinessException.conflict(ErrorCode.DUPLICATE_RESOURCE, "Mã sản phẩm đã tồn tại: " + req.code());
        }

        BigDecimal weightKg = req.weightKg() != null ? req.weightKg() : BigDecimal.valueOf(25.0);
        long importPrice = req.importPrice() != null ? req.importPrice() : 0L;
        long salePrice = req.salePrice() != null ? req.salePrice() : 0L;
        int minStock = req.minStockAlert() != null
                ? req.minStockAlert()
                : businessProperties.warehouse().defaultMinStockAlert();

        Product saved = productRepository.saveAndFlush(Product.create(
                req.code(), req.name(), req.categoryId(), req.supplierId(),
                req.unit(), weightKg, importPrice, salePrice, minStock, clock.now()
        ));

        identityApi.audit(actorUserId, "CREATE_PRODUCT", "products", saved.getProductId(),
                null, productSnapshot(saved), ip);
        return new ProductCreateResponse(
                saved.getProductId(),
                saved.getProductCode(),
                "Đã thêm mặt hàng " + saved.getProductCode() + " thành công."
        );
    }

    @Transactional
    public ProductIdMessageResponse updateProduct(Long actorUserId, Long productId, UpdateProductRequest req, String ip) {
        Product product = productRepository.findByProductIdAndActiveTrue(productId)
                .orElseThrow(() -> BusinessException.notFound("Không tìm thấy sản phẩm #" + productId));
        if (!categoryRepository.existsById(req.categoryId())) {
            throw BusinessException.notFound("Không tìm thấy danh mục #" + req.categoryId());
        }
        if (!supplierRepository.existsById(req.supplierId())) {
            throw BusinessException.notFound("Không tìm thấy nhà cung cấp #" + req.supplierId());
        }

        Map<String, Object> oldSnapshot = productSnapshot(product);
        product.update(
                req.name(), req.categoryId(), req.supplierId(), req.unit(),
                req.weightKg(), req.importPrice(), req.salePrice(), req.minStockAlert(), clock.now()
        );
        productRepository.save(product);
        identityApi.audit(actorUserId, "UPDATE_PRODUCT", "products", productId,
                oldSnapshot, productSnapshot(product), ip);
        return new ProductIdMessageResponse(productId, "Đã cập nhật sản phẩm " + product.getProductCode() + " thành công.");
    }

    @Transactional
    public ProductIdMessageResponse softDeleteProduct(Long actorUserId, Long productId, String ip) {
        Product product = productRepository.findByProductIdAndActiveTrue(productId)
                .orElseThrow(() -> BusinessException.notFound("Không tìm thấy sản phẩm #" + productId));
        product.softDelete(clock.now());
        productRepository.save(product);
        identityApi.audit(actorUserId, "SOFT_DELETE_PRODUCT", "products", productId,
                Map.of("active", true), Map.of("active", false), ip);
        return new ProductIdMessageResponse(productId, "Đã ngừng kinh doanh sản phẩm " + product.getProductCode() + ".");
    }

    private static Map<String, Object> productSnapshot(Product p) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("productCode", p.getProductCode());
        map.put("productName", p.getProductName());
        map.put("categoryId", p.getCategoryId());
        map.put("supplierId", p.getSupplierId());
        map.put("importPrice", p.getImportPrice());
        map.put("salePrice", p.getSalePrice());
        map.put("minStockAlert", p.getMinStockAlert());
        return map;
    }
}
