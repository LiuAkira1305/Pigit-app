package com.pigit.customer.application;

import com.pigit.customer.infrastructure.CustomerRepository;
import com.pigit.customer.web.dto.CustomerDtos.*;
import com.pigit.identity.IdentityApi;
import com.pigit.identity.UserPrincipal;
import com.pigit.reporting.ReportingApi;
import com.pigit.shared.exception.BusinessException;
import com.pigit.shared.exception.ErrorCode;
import com.pigit.shared.web.jdbc.JdbcRows;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Service
public class CustomerService {

    private final CustomerRepository customerRepository;
    private final IdentityApi identityApi;
    private final ReportingApi reportingApi;

    public CustomerService(
            CustomerRepository customerRepository,
            IdentityApi identityApi,
            ReportingApi reportingApi
    ) {
        this.customerRepository = customerRepository;
        this.identityApi = identityApi;
        this.reportingApi = reportingApi;
    }

    public List<CustomerWithBalanceResponse> listCustomers() {
        return reportingApi.customersWithBalances().stream().map(this::mapCustomerBalance).toList();
    }

    public CustomerDetailResponse getCustomer(Long customerId) {
        Map<String, Object> row = customerRepository.findById(customerId)
                .orElseThrow(() -> BusinessException.notFound("Không tìm thấy khách hàng #" + customerId));
        return JdbcRows.one(row, CustomerDetailResponse.class);
    }

    @Transactional
    public CustomerIdMessageResponse createCustomer(Long actorUserId, CreateCustomerRequest req, String ip) {
        String name = req.name().trim();
        String phone = req.phone().trim();
        String address = req.address().trim();
        String tier = req.tier() != null && !req.tier().isBlank() ? req.tier().trim() : "Hộ chăn nuôi lẻ";
        String note = req.note() != null && !req.note().isBlank() ? req.note().trim() : null;

        if (req.userId() != null) {
            validateCustomerUser(req.userId(), null);
        }

        Long id = customerRepository.insertCustomer(name, phone, address, tier, note, req.userId());
        identityApi.audit(actorUserId, "CREATE_CUSTOMER", "customers", id, ip);
        return new CustomerIdMessageResponse(id, "Đã thêm khách hàng " + name + " thành công.");
    }

    @Transactional
    public CustomerIdMessageResponse updateCustomer(Long actorUserId, Long customerId, UpdateCustomerRequest req, String ip) {
        ensureActive(customerId);
        String tier = req.tier() != null && !req.tier().isBlank() ? req.tier().trim() : "Hộ chăn nuôi lẻ";
        String note = req.note() != null && !req.note().isBlank() ? req.note().trim() : null;

        customerRepository.updateCustomer(
                customerId,
                req.name().trim(),
                req.phone().trim(),
                req.address().trim(),
                tier,
                note
        );
        identityApi.audit(actorUserId, "UPDATE_CUSTOMER", "customers", customerId, ip);
        return new CustomerIdMessageResponse(customerId, "Đã cập nhật thông tin khách hàng thành công.");
    }

    @Transactional
    public CustomerIdMessageResponse softDeleteCustomer(Long adminUserId, Long customerId, String ip) {
        ensureActive(customerId);
        customerRepository.softDelete(customerId);
        identityApi.audit(adminUserId, "SOFT_DELETE_CUSTOMER", "customers", customerId, ip);
        return new CustomerIdMessageResponse(customerId, "Đã vô hiệu hóa khách hàng thành công.");
    }

    @Transactional
    public CustomerUserLinkResponse linkUser(Long actorUserId, Long customerId, Long userId, String ip) {
        ensureActive(customerId);
        validateCustomerUser(userId, customerId);
        customerRepository.linkUser(customerId, userId);
        identityApi.audit(actorUserId, "LINK_CUSTOMER_USER", "customers", customerId, ip);
        return new CustomerUserLinkResponse(customerId, userId, "Đã gán tài khoản CUSTOMER cho khách hàng.");
    }

    @Transactional
    public CustomerIdMessageResponse unlinkUser(Long actorUserId, Long customerId, String ip) {
        ensureActive(customerId);
        customerRepository.unlinkUser(customerId);
        identityApi.audit(actorUserId, "UNLINK_CUSTOMER_USER", "customers", customerId, ip);
        return new CustomerIdMessageResponse(customerId, "Đã gỡ liên kết tài khoản khỏi khách hàng.");
    }

    @SuppressWarnings("unchecked")
    private CustomerWithBalanceResponse mapCustomerBalance(Map<String, Object> c) {
        CustomerDetailResponse detail = JdbcRows.one(c, CustomerDetailResponse.class);
        List<Map<String, Object>> ledgers = (List<Map<String, Object>>) c.get("recentLedgers");
        List<Map<String, Object>> purchases = (List<Map<String, Object>>) c.get("purchases");
        return new CustomerWithBalanceResponse(
                detail.customerId(),
                detail.fullName(),
                detail.phone(),
                detail.addressText(),
                detail.userId(),
                detail.tier(),
                detail.isActive(),
                detail.note(),
                longVal(c.get("current_debt")),
                longVal(c.get("total_paid")),
                JdbcRows.many(ledgers, CustomerLedgerSnippet.class),
                JdbcRows.many(purchases, CustomerPurchaseSnippet.class)
        );
    }

    private static long longVal(Object value) {
        if (value == null) {
            return 0L;
        }
        return ((Number) value).longValue();
    }

    /**
     * Customer self-service portal: only the linked CUSTOMER account may call this.
     */
    public PortalMeResponse portalFor(UserPrincipal principal) {
        if (!"CUSTOMER".equals(principal.roleCode())) {
            throw BusinessException.forbidden(
                    "Chỉ tài khoản khách hàng được xem cổng /api/portal/me. "
                            + "Admin dùng GET /api/admin/customers/{customerId}."
            );
        }
        Long customerId = customerRepository.findIdByUserId(principal.userId())
                .orElseThrow(() -> BusinessException.badRequest(ErrorCode.VALIDATION_ERROR,
                        "Tài khoản chưa được liên kết với hồ sơ khách hàng."));
        return mapPortal(reportingApi.portalForCustomer(customerId));
    }

    /**
     * Admin read of a specific customer's portal view (profile, orders, repayments, debt).
     */
    public PortalMeResponse portalForCustomerAsAdmin(Long customerId) {
        ensureExists(customerId);
        return mapPortal(reportingApi.portalForCustomer(customerId));
    }

    public List<PortalDebtEntry> debtHistoryFor(UserPrincipal principal) {
        return portalFor(principal).debtHistory();
    }

    @SuppressWarnings("unchecked")
    private PortalMeResponse mapPortal(Map<String, Object> raw) {
        Map<String, Object> p = (Map<String, Object>) raw.get("profile");
        PortalProfile profile = new PortalProfile(
                ((Number) p.get("customerId")).longValue(),
                (String) p.get("fullName"),
                (String) p.get("phone"),
                (String) p.get("address"),
                (String) p.get("tier"),
                ((Number) p.get("currentDebt")).longValue(),
                ((Number) p.get("totalPaid")).longValue(),
                ((Number) p.get("totalPurchased")).longValue()
        );

        List<PortalOrder> orders = ((List<Map<String, Object>>) raw.get("orders")).stream()
                .map(o -> {
                    List<PortalOrderItem> items = ((List<Map<String, Object>>) o.get("items")).stream()
                            .map(i -> new PortalOrderItem(
                                    (String) i.get("productName"),
                                    ((Number) i.get("orderedQty")).intValue(),
                                    i.get("deliveredQty") != null ? ((Number) i.get("deliveredQty")).intValue() : null
                            ))
                            .toList();
                    return new PortalOrder(
                            (String) o.get("orderCode"),
                            (String) o.get("orderStatus"),
                            toLocalDate(o.get("orderDate")),
                            ((Number) o.get("totalAmount")).longValue(),
                            (String) o.get("note"),
                            (String) o.get("tripCode"),
                            (String) o.get("shipperName"),
                            (String) o.get("shipperPhone"),
                            (String) o.get("itemsSummary"),
                            items
                    );
                })
                .toList();

        List<PortalRepayment> repayments = ((List<Map<String, Object>>) raw.get("repayments")).stream()
                .map(r -> new PortalRepayment(
                        (String) r.get("repaymentCode"),
                        ((Number) r.get("amount")).longValue(),
                        (String) r.get("note"),
                        toLocalDate(r.get("transactionDate")),
                        (String) r.get("collectorName")
                ))
                .toList();

        List<PortalDebtEntry> debtHistory = ((List<Map<String, Object>>) raw.get("debtHistory")).stream()
                .map(d -> new PortalDebtEntry(
                        (String) d.get("entryCode"),
                        (String) d.get("transactionType"),
                        ((Number) d.get("amount")).longValue(),
                        (String) d.get("note"),
                        toLocalDate(d.get("transactionDate"))
                ))
                .toList();

        return new PortalMeResponse(profile, orders, repayments, debtHistory);
    }

    private void ensureExists(Long customerId) {
        if (customerRepository.findById(customerId).isEmpty()) {
            throw BusinessException.notFound("Không tìm thấy khách hàng #" + customerId);
        }
    }

    private void ensureActive(Long customerId) {
        if (!customerRepository.exists(customerId)) {
            throw BusinessException.notFound("Không tìm thấy khách hàng #" + customerId);
        }
    }

    private void validateCustomerUser(Long userId, Long excludeCustomerId) {
        IdentityApi.UserView user = identityApi.findUser(userId)
                .orElseThrow(() -> BusinessException.notFound("Không tìm thấy tài khoản #" + userId));
        if (!user.active()) {
            throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR, "Tài khoản đã bị khóa.");
        }
        if (!"CUSTOMER".equals(user.roleCode())) {
            throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR,
                    "Chỉ được gán tài khoản có vai trò CUSTOMER cho hồ sơ khách hàng.");
        }
        if (customerRepository.isUserLinkedToOtherCustomer(userId, excludeCustomerId)) {
            throw BusinessException.conflict(ErrorCode.DUPLICATE_RESOURCE,
                    "Tài khoản này đã được gán cho một khách hàng khác.");
        }
    }

    private static LocalDate toLocalDate(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof LocalDate ld) {
            return ld;
        }
        if (value instanceof java.sql.Date sd) {
            return sd.toLocalDate();
        }
        return LocalDate.parse(String.valueOf(value));
    }
}
