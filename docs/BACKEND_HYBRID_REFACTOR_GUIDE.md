# Hướng dẫn Chuẩn hóa Backend Pigit theo Kiến trúc Hybrid Thực dụng

Tài liệu này tổng hợp bối cảnh hiện tại, kiến trúc mục tiêu và lộ trình từng bước để tiếp tục chuẩn hóa backend Spring Boot (`Pigit-app/backend`) sang mô hình **Hybrid thực dụng** (giữ nguyên MySQL + Views/Triggers nhưng tách rõ DTO, Service, Repository và đồng bộ Swagger UI).

---

## 1. Bối cảnh hiện tại của dự án

Sau khi xử lý merge conflict, backend đang ở trạng thái sau:

- **Database**: MySQL (`farm_management`), sử dụng `jpa.hibernate.ddl-auto: ${JPA_DDL_AUTO:none}` cùng các MySQL Views (`v_customer_balances`, `v_customer_purchases`) và Triggers (như khóa `append-only` trên `main_ledgers`, constraint `chk_inv_qty`).
- **Security & JWT đang chạy thực tế**:
  - `SecurityConfig.java` dùng `JwtAuthFilter`, `JwtAuthenticationEntryPoint`, `CustomAccessDeniedHandler` và `CorsConfig`.
  - `JwtAuthFilter` xác thực qua header `Authorization: Bearer ...` hoặc cookie `pigit_token`, đặt `UserPrincipal` vào `SecurityContextHolder`.
  - Lưu ý: vẫn còn tồn tại song song bộ class từ nhánh cũ (`JwtTokenProvider`, `JwtAuthenticationFilter`, `CustomUserDetails`, `AuthServiceImpl`) cần dọn/hợp nhất khi chuẩn hóa `AuthController`.
- **Exception & API Response**:
  - `GlobalExceptionHandler.java` trả về `ApiResponse<Void>`.
  - `ApiResponse.java` đã có cả field `message` và `error` để tương thích đồng thời với Swagger UI và `frontend/src/services/api.js` (đọc `data.error`).
- **Controllers hiện có**:
  - Đã có Swagger `@Tag` / `@Operation`: `AuthController`, `HealthCheckController`.
  - Chưa tách DTO/Service/Repository và chưa gắn Swagger: `UserController`, `CustomerController`, `InventoryController`, `LedgerController`, `LogisticsController`, `FarmController`, `HrController`, `PortalController`.

---

## 2. Kiến trúc mục tiêu (4 tầng)

Mục tiêu là không viết SQL trực tiếp (`JdbcTemplate`) và `Map<String, Object>` trong Controller nữa, mà phân tầng như sau:

1. **`controller/`**
   - Nhận Request DTO có `@Valid`.
   - Kiểm tra phân quyền bằng `@PreAuthorize`.
   - Gọi `Service` và trả về Response DTO / `List<...Response>` (hoặc `ApiResponse<...>` nếu khớp Frontend).
   - Gắn `@Tag` và `@Operation` đầy đủ cho Swagger UI (`/swagger-ui.html`).
   - Không chứa `JdbcTemplate`, SQL hay logic nghiệp vụ.

2. **`dto/request/` và `dto/response/`** *(lớp kiểm soát schema tương đương Pydantic ở Python)*
   - Validate dữ liệu đầu vào bằng Jakarta Validation (`@NotBlank`, `@NotNull`, `@Min`, `@Email`, `@Size`, ...).
   - Gắn `@Schema(description = "...", example = "...")` để Swagger UI sinh tài liệu và form thử nghiệm chính xác.

3. **`service/` và `service/impl/`**
   - Chứa logic nghiệp vụ, kiểm tra điều kiện, phân quyền dữ liệu chi tiết.
   - Đánh dấu `@Transactional` cho các thao tác ghi nhiều bảng.
   - Gọi `AuditService.log(...)` tại tầng này.
   - Ném exception (`IllegalArgumentException`, `IllegalStateException`, `BadRequestException`, `ResourceNotFoundException`, `SecurityException`) để `GlobalExceptionHandler` xử lý tập trung.

4. **`repository/`** *(Kết hợp thực dụng JPA + JdbcTemplate)*
   - Dùng **Spring Data JPA (`JpaRepository`)** cho các bảng CRUD chuẩn.
   - Dùng **`JdbcTemplate` (trong `*JdbcRepository` / `*Dao`)** cho các truy vấn phức tạp, join nhiều bảng, hoặc đọc từ MySQL View (`v_customer_balances`, `v_customer_purchases`), nhưng **map kết quả ra DTO/Java Record** có kiểu rõ ràng thay vì `Map<String, Object>`.

---

## 3. Quy trình chuẩn hóa một module (4 bước)

Áp dụng lần lượt cho từng controller theo quy trình sau:

### Bước 1: Kiểm tra Frontend & Tạo Request/Response DTO

Trước khi tạo DTO, cần kiểm tra page tương ứng trong `frontend/src/pages/` xem Frontend đang gửi lên và đọc về **đúng tên field JSON nào** để không làm hỏng giao diện.

Ví dụ cấu trúc Request DTO trong `dto/request/`:

```java
package com.farm.management.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CreateCustomerRequest {

    @NotBlank(message = "Tên khách hàng là bắt buộc.")
    @Schema(description = "Họ và tên khách hàng", example = "Nguyễn Văn A")
    private String name;

    @NotBlank(message = "Số điện thoại là bắt buộc.")
    @Schema(description = "Số điện thoại liên hệ", example = "0905123456")
    private String phone;

    @NotBlank(message = "Địa chỉ là bắt buộc.")
    @Schema(description = "Địa chỉ giao hàng", example = "Hòa Phong, Hòa Vang")
    private String address;

    @Schema(description = "Phân loại khách hàng", example = "Hộ chăn nuôi lẻ")
    private String tier = "Hộ chăn nuôi lẻ";

    @Min(value = 0, message = "Hạn mức công nợ không được âm.")
    @Schema(description = "Hạn mức công nợ (VNĐ)", example = "50000000")
    private Long creditLimit = 50000000L;

    private String note = "";
}
```

### Bước 2: Chuyển SQL sang `repository/*JdbcRepository.java`

Đưa toàn bộ `JdbcTemplate` ra khỏi Controller, map cột SQL sang Record/DTO thay vì `Map<String, Object>`. Lưu ý tránh lỗi N+1 query (ví dụ: ở `CustomerController.listCustomers()` hiện đang lặp `for` query `main_ledgers` và `v_customer_purchases` cho từng khách hàng).

### Bước 3: Tạo `service/*Service.java` và `service/impl/*ServiceImpl.java`

Chuyển logic xử lý, `@Transactional`, và `auditService.log(...)` vào ServiceImpl.

### Bước 4: Làm gọn Controller và gắn Swagger UI

Controller chỉ gọi Service và gắn `@Tag` + `@Operation`:

```java
@RestController
@RequestMapping("/api/customers")
@RequiredArgsConstructor
@Tag(name = "Customers", description = "Quản lý khách hàng và công nợ")
public class CustomerController {

    private final CustomerService customerService;

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','SENIOR_STAFF','COMPANY_STAFF')")
    @Operation(summary = "Danh sách khách hàng đang hoạt động")
    public List<CustomerResponse> listCustomers() {
        return customerService.listCustomers();
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','SENIOR_STAFF')")
    @Operation(summary = "Tạo khách hàng mới")
    public CustomerResponse createCustomer(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody CreateCustomerRequest request,
            HttpServletRequest httpRequest
    ) {
        return customerService.createCustomer(principal, request, httpRequest.getRemoteAddr());
    }
}
```

---

## 4. Lộ trình và Checklist theo từng module

Thực hiện cuốn chiếu từng module, xong module nào test ngay trên Swagger UI (`/swagger-ui.html`) và Frontend rồi mới chuyển sang module tiếp theo:

- [x] **Customer**: Chuẩn hóa `CustomerController` (đã bắt đầu tạo `CreateCustomerRequest.java` và `CustomerResponse.java`) -> tạo `CustomerJdbcRepository`, `CustomerService`, `CustomerServiceImpl`, đối chiếu `frontend/src/pages/CustomerPage.jsx`.
- [x] **Auth (Dọn trùng lặp)**: Hợp nhất logic của `AuthController` hiện tại vào `AuthService` / `AuthServiceImpl` dùng thống nhất `JwtService` + `UserPrincipal` + cookie `pigit_token` (giữ nguyên JSON `{ token, user }` cho `LoginPage.jsx`); dọn `JwtTokenProvider`, `JwtAuthenticationFilter`, `CustomUserDetails` nếu không còn dùng.
- [ ] **User**: Chuẩn hóa `UserController` -> `UserService` + DTOs + Swagger.
- [ ] **Inventory**: Chuẩn hóa `InventoryController` -> `InventoryService` + DTOs + Swagger.
- [ ] **Ledger**: Chuẩn hóa `LedgerController` -> `LedgerService` + DTOs + Swagger.
- [ ] **Logistics**: Chuẩn hóa `LogisticsController` -> `LogisticsService` + DTOs + Swagger.
- [ ] **Farm**: Chuẩn hóa `FarmController` -> `FarmService` + DTOs + Swagger.
- [ ] **HR**: Chuẩn hóa `HrController` -> `HrService` + DTOs + Swagger.
- [ ] **Portal**: Chuẩn hóa `PortalController` -> `PortalService` + DTOs + Swagger.

---

## 5. Lưu ý quan trọng để không làm gãy hệ thống

1. **Giữ nguyên hợp đồng JSON với Frontend**: Hiện tại hầu hết các controller mới trả trực tiếp `List<...>` hoặc `Object` (không bọc trong `ApiResponse`), và `apiFetch` trong `frontend/src/services/api.js` đọc trực tiếp dữ liệu trả về (chỉ đọc `data.error` khi HTTP status lỗi). Không tự ý đổi response thành `ApiResponse<T>` trừ khi sửa đồng bộ cả Frontend.
2. **Thống nhất JWT**: Mọi endpoint có `@AuthenticationPrincipal UserPrincipal` đều phụ thuộc vào `JwtAuthFilter` + `JwtService` (subject là `userId`). Không dùng `JwtTokenProvider` (subject là `phone`) lẫn vào luồng đăng nhập.
3. **Kiểm tra biên dịch thường xuyên**: Sau mỗi module, chạy `.\mvnw.cmd test-compile` trong thư mục `backend` để đảm bảo không lỗi biên dịch.

---

## 6. Câu lệnh gợi ý để bắt đầu phiên chat mới

Khi mở phiên chat mới, bạn có thể gửi đoạn sau để AI nắm lại toàn bộ ngữ cảnh ngay lập tức:

```text
Hãy đọc tài liệu @docs/BACKEND_HYBRID_REFACTOR_GUIDE.md và tiếp tục chuẩn hóa module [tên module, ví dụ: Customer] theo đúng kiến trúc Hybrid đã thống nhất, đảm bảo khớp field JSON với frontend tương ứng và có đầy đủ Swagger annotation.
```
