# Hướng dẫn Chuẩn hóa Backend Pigit theo Kiến trúc Modular Monolith + Hybrid

Tài liệu này tổng hợp hiện trạng thực tế của `Pigit-app/backend` sau khi chuyển sang **Modular Monolith** (`com.pigit.*`) và hướng dẫn lộ trình áp dụng mô hình **Hybrid thực dụng** (kết hợp Spring Data JPA + `JdbcTemplate` cho SQL/Views phức tạp, kèm DTO validation và Swagger UI) mà vẫn giữ nguyên ranh giới module của Spring Modulith.

---

## 1. Đánh giá hiện trạng & Có cần làm Hybrid không?

**Câu trả lời: Có — và mô hình Hybrid rất phù hợp khi đặt bên trong từng module của Modular Monolith.**

Sau khi merge nhánh `feature/kien-development`, backend đã có nền tảng kiến trúc tốt ở cấp module, nhưng tầng dữ liệu và API contract vẫn đang ở dạng thô:

- **Điểm đã đạt được (Modular Monolith)**
  - Tách thành 11 module nghiệp vụ độc lập dưới `com.pigit`: `identity`, `customer`, `farm`, `hr`, `warehouse`, `sales`, `ledger`, `shipping`, `notification`, `reporting` và `shared`.
  - Mỗi module tổ chức theo 4 lớp nội bộ: `web/` (Controller), `application/` (Use-case Service/Handler), `domain/` (model/enum nghiệp vụ), `infrastructure/` (Repository/Security/Config), cùng interface công khai `<Module>Api.java` ở root module.
  - Có kiểm thử kiến trúc tự động: `ModulithArchitectureTest` (Spring Modulith) và `LedgerPostingArchTest` (ArchUnit).
  - Lớp `web/` đã sạch SQL (không còn `JdbcTemplate` trong Controller).
  - Đã có `AppProperties` (`@ConfigurationProperties(prefix = "app")`), `SecurityConfig` thống nhất dùng `JwtAuthFilter` + `JwtService` + `UserPrincipal` + cookie `pigit_token`, và `GlobalExceptionHandler` trả lỗi dạng `{"error": "..."}` khớp với `frontend/src/services/api.js`.

- **Điểm chưa đạt (Lý do cần chuẩn hóa Hybrid)**
  - **Chưa có JPA (`@Entity` / `JpaRepository`)**: 100% truy vấn hiện tại dùng `JdbcTemplate` với SQL thuần và trả về `Map<String, Object>`.
  - **16 class ở tầng `application/` vẫn inject `JdbcTemplate` trực tiếp** thay vì đi qua `infrastructure/`:
    - `identity/application/`: `AuthService`, `IdentityApiImpl`, `UserAdminService`
    - `ledger/application/`: `LedgerQueryService`
    - `notification/application/`: `NotificationApiImpl`, `NotificationInboxService`
    - `reporting/application/`: `ReportingService`
    - `sales/application/`: `CreateOrderHandler`
    - `shipping/application/`: `CreateTripService`, `PayShipperTripService`, `ResolveMismatchService`, `ShippingQueryService`, `UpdateStopStatusService`
    - `warehouse/application/`: `CreateProductService`, `StockIntakeService`, `WarehouseOverviewService`
  - **Thiếu DTO & Swagger**: Các Controller đang nhận `@RequestBody Map<String, ...>` và trả `Map<String, Object>`/`List<Map<String, Object>>`, chưa có Jakarta Validation (`@Valid`), chưa có `@Schema` / `@Tag` / `@Operation` cho Swagger UI (`/swagger-ui.html`).

---

## 2. Kiến trúc mục tiêu: Modular Monolith + Hybrid trong từng Module

Trong mỗi module `com.pigit.<module>`, giữ nguyên ranh giới Spring Modulith và chuẩn hóa 4 lớp nội bộ như sau:

1. **`web/` và `web/dto/`**
   - Controller nhận Request DTO có `@Valid`, kiểm tra quyền bằng `@PreAuthorize`.
   - Trả về Response DTO / Java `record` có kiểu rõ ràng (khớp đúng tên field JSON mà Frontend đang dùng).
   - Gắn `@Tag` và `@Operation` đầy đủ cho Swagger UI.
   - Request/Response DTO gắn Jakarta Validation (`@NotBlank`, `@NotNull`, `@Min`, ...) và `@Schema`.
   - **Quy tắc tổ chức & đặt tên DTO**: Bắt buộc chia `web/dto/` thành 2 thư mục con là `web/dto/request/` và `web/dto/response/`. Mọi file/class/record trong `request/` chỉ được đặt tên kết thúc bằng hậu tố `Request` (ví dụ: `CreateCustomerRequest`), và mọi file/class/record trong `response/` chỉ được đặt tên kết thúc bằng hậu tố `Response` (ví dụ: `CustomerSummaryResponse`, `PortalOrderResponse`), không dùng hậu tố `Dto` hay hậu tố khác.

2. **`application/`**
   - Chứa use-case handler / service (`@Transactional`, nghiệp vụ, kiểm tra quyền chi tiết, gọi `<OtherModule>Api`).
   - **Không** chứa `JdbcTemplate` hay câu lệnh SQL.

3. **`domain/`**
   - Chứa entity/value object/enum nghiệp vụ nội bộ của module.
   - **Lưu ý Modular Monolith**: `@Entity` chỉ dùng nội bộ trong module, không expose trực tiếp entity qua `<Module>Api`; giao tiếp liên module vẫn dùng DTO/Snapshot (`OrderSnapshot`, `LedgerEntryPosted`, ...).

4. **`infrastructure/` (Tầng Hybrid: JPA + JdbcTemplate)**
   - **Spring Data JPA (`JpaRepository`)**: Dùng cho các bảng CRUD chuẩn (ví dụ: `users`, `roles`, `customers`, `farms`, `products`, `notifications`, ...).
   - **`JdbcTemplate` (trong `*Repository` / `*QueryRepository`)**: Giữ nguyên cho các truy vấn phức tạp, join nhiều bảng, đọc từ MySQL Views (`v_customer_balances`, `v_customer_purchases`), hoặc bảng có trigger đặc thù (`main_ledgers` append-only, `chk_inv_qty`), nhưng **map kết quả sang DTO/Record** thay vì `Map<String, Object>`.

---

## 3. Quy trình chuẩn hóa một Module (4 bước)

Thực hiện cuốn chiếu từng module theo thứ tự sau:

### Bước 1: Đối chiếu Frontend & Tạo DTO trong `web/dto/`

Kiểm tra file trang tương ứng ở `frontend/src/pages/` để giữ nguyên 100% tên key JSON mà Frontend gửi lên và đọc về.

Tạo đầy đủ 2 thư mục con `web/dto/request/` (chỉ chứa `*Request.java`) và `web/dto/response/` (chỉ chứa `*Response.java`).

Ví dụ Request DTO với Validation + Swagger `@Schema`:

```java
package com.pigit.customer.web.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

public record CreateCustomerRequest(
        @NotBlank(message = "Tên khách hàng là bắt buộc.")
        @Schema(description = "Họ và tên khách hàng", example = "Nguyễn Văn A")
        String name,

        @NotBlank(message = "Số điện thoại là bắt buộc.")
        @Schema(description = "Số điện thoại liên hệ", example = "0905123456")
        String phone,

        @NotBlank(message = "Địa chỉ là bắt buộc.")
        @Schema(description = "Địa chỉ giao hàng", example = "Hòa Phong, Hòa Vang")
        String address,

        @Schema(description = "Phân loại khách hàng", example = "Hộ chăn nuôi lẻ")
        String tier,

        @Min(value = 0, message = "Hạn mức công nợ không được âm.")
        @Schema(description = "Hạn mức công nợ (VNĐ)", example = "50000000")
        Long creditLimit,

        String note
) {
}
```

### Bước 2: Chuẩn hóa `infrastructure/` theo Hybrid (JPA + JdbcTemplate)

- Tạo `@Entity` (ở `domain/` hoặc `infrastructure/`) và `JpaRepository` cho các thao tác CRUD đơn giản.
- Di chuyển toàn bộ `JdbcTemplate` đang nằm ở `application/` xuống `infrastructure/*Repository.java`.
- Map `ResultSet` sang Record/DTO thay vì trả `Map<String, Object>`, tránh N+1 query nếu có vòng lặp gọi SQL.

### Bước 3: Làm sạch `application/`

- Service/Handler trong `application/` chỉ làm việc với Repository interface, `<Module>Api`, và Domain model/DTO.
- Đặt `@Transactional` cho các luồng ghi nhiều bảng.

### Bước 4: Gắn Swagger UI ở `web/*Controller.java` và kiểm tra kiến trúc

- Thêm `@Tag`, `@Operation`, `@Valid` vào Controller.
- Chạy test kiến trúc để đảm bảo không vi phạm ranh giới module:

```powershell
cd backend
.\mvnw.cmd test "-Dtest=ModulithArchitectureTest,LedgerPostingArchTest"
```

---

## 4. Lộ trình & Checklist theo từng Module

- [x] **`identity`**: Đưa `JdbcTemplate` ra khỏi `AuthService`, `UserAdminService`, `IdentityApiImpl` sang `infrastructure/` (có thể dùng JPA cho `User`/`Role`); thêm DTO + Swagger cho `AuthController`, `UserController`.
- [x] **`customer`**: Đã tách `CustomerRepository`; cần bổ sung DTO + Swagger cho `CustomerController`, `PortalController`, chuyển CRUD khách hàng sang JPA và giữ MySQL View (`v_customer_balances`, `v_customer_purchases`) ở `JdbcTemplate` (kèm xử lý N+1 ở `listActiveWithBalances`).
- [x] **`notification`**: Đã đưa `JdbcTemplate` ra khỏi `NotificationInboxService`, `NotificationApiImpl` sang `infrastructure/` (`NotificationJpaRepository` cho bảng `notifications` và `NotificationRepository` cho insert theo role `ADMIN`); đã thêm DTO (`NotificationItemResponse`, `NotificationActionResponse`) + Swagger cho `NotificationController`.
- [x] **`farm`**: Đã chuẩn hóa Hybrid (`Pen`, `PigBatchAllocation`, `PigHealthReport`, `PigDeath`, `PigSale`, `FeedUsage` dùng JPA; các truy vấn tổng hợp/views `v_pig_allocation_stats`, `v_allocation_costs` dùng `JdbcTemplate` map sang DTO trong `FarmRepository`); đã thêm Request/Response DTO (`web/dto/request/*Request`, `web/dto/response/*Response`) + Swagger cho `FarmController`.
- [x] **`hr`**: Đã chuẩn hóa Hybrid (`Timesheet`, `Payroll` dùng JPA trong `domain/` & `infrastructure/*JpaRepository`; các truy vấn tổng hợp `payrolls`, `timesheets`, `staffOptions` dùng `JdbcTemplate` map sang DTO trong `HrRepository`, và truy vấn `trips` đã tách sang `ShippingApi.listShipperTrips`); đã thêm Request/Response DTO (`web/dto/request/*Request`, `web/dto/response/*Response`) + Swagger cho `HrController`.
- [x] **`warehouse`**: Đã chuẩn hóa Hybrid (`Product`, `ImportBatch`, `ImportDetail` dùng JPA trong `domain/` & `infrastructure/*JpaRepository`; các truy vấn tổng hợp/view `v_lot_balances` và cập nhật tồn kho/sổ cái kho giữ ở `InventoryRepository` dùng `JdbcTemplate` map sang DTO); đã thêm Request/Response DTO (`web/dto/request/*Request`, `web/dto/response/*Response`) + Swagger cho `WarehouseController`.
- [x] **`sales`**: Đã chuẩn hóa Hybrid (`Order`, `OrderDetail` dùng JPA trong `domain/` & `infrastructure/*JpaRepository`; đã đưa `JdbcTemplate` ra khỏi `CreateOrderHandler` về `OrderRepository`, map `ResultSet` sang `OrderSnapshot` không dùng `Map<String, Object>`, và giữ nguyên `SalesApi` / `OrderSnapshot`).
- [x] **`ledger`**: Đã chuẩn hóa Hybrid (`DraftLedger`, `LedgerAuditLog` dùng JPA trong `domain/` & `infrastructure/*JpaRepository`; đã đưa `JdbcTemplate` ra khỏi `LedgerQueryService` về `MainLedgerRepository`, `DraftLedgerRepository`, `LedgerAuditLogRepository`, map `ResultSet` sang DTO; giữ nguyên cơ chế append-only của `main_ledgers` và bảo vệ của `LedgerPostingArchTest`); đã thêm Request/Response DTO (`web/dto/request/*Request`, `web/dto/response/*Response`) + Swagger cho `LedgerController`.
- [x] **`shipping`**: Đã chuẩn hóa Hybrid (`Trip`, `TripStop` dùng JPA trong `domain/` & `infrastructure/*JpaRepository`; đã đưa `JdbcTemplate` ra khỏi `CreateTripService`, `PayShipperTripService`, `ResolveMismatchService`, `ShippingQueryService`, `UpdateStopStatusService` sang `infrastructure/ShippingRepository` map sang DTO và khử N+1 query ở `listTrips`; đã bổ sung `ShippingApi.listShipperTrips` cho `hr`); đã thêm Request/Response DTO (`web/dto/request/*Request`, `web/dto/response/*Response`) + Swagger cho `ShippingController`.
- [x] **`reporting`**: Đã chuẩn hóa Hybrid (đưa `JdbcTemplate` ra khỏi `ReportingService` sang `infrastructure/ReportingRepository`, map `ResultSet` sang Java Record `DebtAgingReport` và `FarmProfitReport` gắn `@JsonProperty` & `@Schema` khớp field JSON với frontend; cập nhật `ReportingApi` và `DebtSummaryResponse` dùng kiểu trả về tường minh thay cho `Map<String, Object>`).

---

## 5. Lưu ý quan trọng để không làm gãy hệ thống

1. **Giữ nguyên JSON contract với Frontend**: `frontend/src/services/api.js` đọc trực tiếp payload trả về (không bọc `ApiResponse<T>`) và đọc `data.error` khi có lỗi. `GlobalExceptionHandler` hiện trả `{"error": "..."}` — giữ nguyên format này.
2. **Tuân thủ Spring Modulith & ArchUnit**: Không import class `infrastructure/` hay `domain/` nội bộ của module khác; mọi giao tiếp liên module phải đi qua `<Module>Api` hoặc Spring Application Events (`LedgerEntryPosted`). Luôn chạy `ModulithArchitectureTest` và `LedgerPostingArchTest` sau khi sửa.
3. **Database MySQL (`pigit`)**: `spring.jpa.hibernate.ddl-auto` đang là `none` — không để Hibernate tự sửa schema vì DB dùng sẵn Views và Triggers.
4. **Hạn chế sửa `PigitApplicationTests` nếu chưa có DB**: Hiện `PigitApplicationTests` exclude `DataSourceAutoConfiguration` nên chưa khởi tạo `JdbcTemplate` khi chạy test không có MySQL; cần cấu hình profile test với H2 hoặc Testcontainers nếu muốn test full context.

---

## 6. Câu lệnh gợi ý để bắt đầu phiên chat mới

```text
Hãy đọc tài liệu @docs/BACKEND_HYBRID_REFACTOR_GUIDE.md và tiếp tục chuẩn hóa module [tên module, ví dụ: identity] theo đúng kiến trúc Modular Monolith + Hybrid, đảm bảo pass ModulithArchitectureTest, khớp field JSON với frontend tương ứng và có đầy đủ Swagger annotation.
```
