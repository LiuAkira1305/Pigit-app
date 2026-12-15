package com.pigit.customer;

import com.pigit.customer.application.CustomerService;
import com.pigit.customer.web.dto.CustomerDtos.*;
import com.pigit.farm.application.FarmService;
import com.pigit.farm.web.dto.FarmDtos.*;
import com.pigit.hr.application.HrService;
import com.pigit.hr.web.dto.HrDtos.*;
import com.pigit.identity.UserPrincipal;
import com.pigit.shared.exception.BusinessException;
import com.pigit.shared.exception.ErrorCode;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("dev")
class CustomerFarmHrIntegrationTest {

    @Autowired
    private CustomerService customerService;

    @Autowired
    private FarmService farmService;

    @Autowired
    private HrService hrService;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void customerCrudLinkPortalHidesSensitiveFields_andDebtHistoryIsReadable() {
        Long adminId = findUserId("ADMIN");
        Long customerUserId = findUserId("CUSTOMER");
        String suffix = UUID.randomUUID().toString().substring(0, 8);

        CustomerIdMessageResponse created = customerService.createCustomer(adminId, new CreateCustomerRequest(
                "KH " + suffix, "09" + suffix.substring(0, 8), "Trại " + suffix,
                20_000_000L, "Hộ chăn nuôi lẻ", "note", null
        ), "127.0.0.1");
        Long customerId = created.customerId();

        customerService.updateCustomer(adminId, customerId, new UpdateCustomerRequest(
                "KH Updated " + suffix, "09" + suffix.substring(0, 8), "Địa chỉ mới",
                25_000_000L, "Đại lý cấp 2", "updated"
        ), "127.0.0.1");

        // Linking non-CUSTOMER role must fail
        Long farmStaffId = findUserId("FARM_STAFF");
        BusinessException badRole = assertThrows(BusinessException.class, () ->
                customerService.linkUser(adminId, customerId, farmStaffId, "127.0.0.1")
        );
        assertEquals(ErrorCode.VALIDATION_ERROR, badRole.getErrorCode());

        // Unlink existing customer user if already linked, then link our new customer
        jdbc.update("UPDATE customers SET user_id = NULL WHERE user_id = ?", customerUserId);
        customerService.linkUser(adminId, customerId, customerUserId, "127.0.0.1");

        UserPrincipal customerPrincipal = new UserPrincipal(
                customerUserId, "cust", "Customer", "CUSTOMER", "Khách hàng", false
        );
        PortalMeResponse portal = customerService.portalFor(customerPrincipal);
        assertEquals(customerId, portal.profile().customerId());
        assertNotNull(portal.debtHistory());

        // Typed portal DTO (mục 1.9.3): display codes only — no raw order_id / source_type / created_by
        portal.orders().forEach(o -> assertTrue(o.orderCode().startsWith("ORD-")));
        portal.repayments().forEach(r -> assertTrue(r.repaymentCode().startsWith("TT-")));
        portal.debtHistory().forEach(d -> assertTrue(d.entryCode().startsWith("SC-")));

        UserPrincipal adminPrincipal = new UserPrincipal(
                adminId, "admin", "Admin", "ADMIN", "Quản trị", false
        );
        BusinessException adminBlocked = assertThrows(BusinessException.class,
                () -> customerService.portalFor(adminPrincipal));
        assertEquals(ErrorCode.FORBIDDEN, adminBlocked.getErrorCode());

        PortalMeResponse adminView = customerService.portalForCustomerAsAdmin(customerId);
        assertEquals(customerId, adminView.profile().customerId());

        customerService.softDeleteCustomer(adminId, customerId, "127.0.0.1");
        assertFalse(customerService.listCustomers().stream()
                .anyMatch(c -> customerId.equals(c.customerId())));
    }

    @Test
    void farmPigBatchAllocationManualFeedAndMortalityCloseHerd_endToEnd() {
        Long adminId = findUserId("ADMIN");
        Long farmStaffId = findUserId("FARM_STAFF");
        String suffix = UUID.randomUUID().toString().substring(0, 6);

        FarmIdMessageResponse farmRes = farmService.createFarm(adminId, new FarmRequest("Trại " + suffix, "Địa chỉ " + suffix), "127.0.0.1");
        Long farmId = farmRes.farmId();
        farmService.assignEmployee(adminId, farmId, farmStaffId, "127.0.0.1");

        PenIdMessageResponse penRes = farmService.createPen(adminId, new PenRequest(farmId, "Chuồng A-" + suffix), "127.0.0.1");
        Long penId = penRes.penId();

        PigImportBatchResponse batchRes = farmService.createPigImportBatch(adminId, new PigImportBatchRequest(
                "LO-" + suffix, LocalDate.of(2026, 12, 1), "Trại giống ABC", "FARM_PIG",
                10, 50_000_000L, "lô test"
        ), "127.0.0.1");
        Long batchId = batchRes.importBatchId();

        // Over-allocate must fail
        BusinessException over = assertThrows(BusinessException.class, () ->
                farmService.allocatePigs(adminId, new PigAllocateRequest(
                        batchId, LocalDate.of(2026, 12, 2),
                        List.of(new PigAllocationLineRequest(penId, 11))
                ), "127.0.0.1")
        );
        assertEquals(ErrorCode.VALIDATION_ERROR, over.getErrorCode());

        AllocatePigsResponse allocRes = farmService.allocatePigs(adminId, new PigAllocateRequest(
                batchId, LocalDate.of(2026, 12, 2),
                List.of(new PigAllocationLineRequest(penId, 10))
        ), "127.0.0.1");
        Long allocationId = allocRes.allocationIds().get(0);

        UserPrincipal staff = new UserPrincipal(farmStaffId, "farm", "Farm Staff", "FARM_STAFF", "Nhân viên trại", false);

        // MANUAL feed does not require product/warehouse
        FeedUsageResponse manual = farmService.logManualFeed(staff, new ManualFeedRequest(
                allocationId, "Cám tự trộn", 3, "bao", 100_000L
        ), "127.0.0.1");
        assertNotNull(manual.usageId());

        // Unassigned farm + batch: staff must not see that pig batch
        FarmIdMessageResponse otherFarmRes = farmService.createFarm(
                adminId, new FarmRequest("Trại ẩn " + suffix, "Địa chỉ ẩn " + suffix), "127.0.0.1"
        );
        Long otherFarmId = otherFarmRes.farmId();
        PenIdMessageResponse otherPenRes = farmService.createPen(
                adminId, new PenRequest(otherFarmId, "Chuồng ẩn-" + suffix), "127.0.0.1"
        );
        Long otherPenId = otherPenRes.penId();
        PigImportBatchResponse otherBatchRes = farmService.createPigImportBatch(adminId, new PigImportBatchRequest(
                "LO-HID-" + suffix, LocalDate.of(2026, 12, 1), "Nguồn ẩn", "NORMAL_PIG",
                5, 10_000_000L, "lô không phân công"
        ), "127.0.0.1");
        Long otherBatchId = otherBatchRes.importBatchId();
        farmService.allocatePigs(adminId, new PigAllocateRequest(
                otherBatchId, LocalDate.of(2026, 12, 2),
                List.of(new PigAllocationLineRequest(otherPenId, 5))
        ), "127.0.0.1");

        // feedLogs / pigBatches scoped: staff only sees farms they are assigned to
        FarmOverviewResponse overviewStaff = farmService.overview(staff);
        var feedLogs = overviewStaff.feedLogs();
        Long manualUsageId = manual.usageId();
        assertTrue(feedLogs.stream().anyMatch(f -> manualUsageId.equals(f.get("usage_id").asLong())));
        List<Long> assignedFarmIds = jdbc.queryForList(
                "SELECT farm_id FROM employee_farms WHERE user_id = ?", Long.class, farmStaffId
        );
        assertTrue(feedLogs.stream().allMatch(f ->
                assignedFarmIds.contains(f.get("farm_id").asLong())
        ));

        var pigBatches = overviewStaff.pigBatches();
        var staffBatch = pigBatches.stream()
                .filter(b -> batchId.equals(b.get("import_batch_id").asLong()))
                .findFirst()
                .orElseThrow();
        assertTrue(pigBatches.stream().noneMatch(b ->
                otherBatchId.equals(b.get("import_batch_id").asLong())
        ));
        // Sensitive import fields must not be exposed to FARM_STAFF
        assertFalse(staffBatch.has("source"));
        assertFalse(staffBatch.has("purchase_cost"));
        assertFalse(staffBatch.has("note"));
        assertFalse(staffBatch.has("total_qty"));
        assertFalse(staffBatch.has("created_by"));

        var staffAllocs = overviewStaff.allocations();
        var staffAlloc = staffAllocs.stream()
                .filter(a -> allocationId.equals(a.get("allocation_id").asLong()))
                .findFirst()
                .orElseThrow();
        assertFalse(staffAlloc.has("source"));
        assertFalse(staffAlloc.has("seed_cost"));
        assertFalse(staffAlloc.has("feed_cost"));
        assertFalse(staffAlloc.has("medicine_cost"));
        assertFalse(staffAlloc.has("revenue"));

        // Kill 10 pigs with FOR UPDATE -> herd CLOSED
        farmService.reportHealth(staff, new HealthReportRequest(allocationId, 0, 10, "Dịch tả"), "127.0.0.1");
        String status = jdbc.queryForObject(
                "SELECT status FROM pig_batch_allocations WHERE allocation_id = ?",
                String.class, allocationId
        );
        assertEquals("CLOSED", status);
        Integer qty = jdbc.queryForObject(
                "SELECT current_qty FROM pig_batch_allocations WHERE allocation_id = ?",
                Integer.class, allocationId
        );
        assertEquals(0, qty);
    }

    @Test
    void hrSalaryConfigPayrollTimesheetBlocksAdminShipper_andFinalizedIsImmutable() {
        Long adminId = findUserId("ADMIN");
        Long shipperId = findUserId("SHIPPER");
        Long farmStaffId = findUserId("FARM_STAFF");
        UserPrincipal adminPrincipal = new UserPrincipal(adminId, "admin", "Admin", "ADMIN", "Chủ đại lý", false);

        // ADMIN / SHIPPER blocked from salary_configs
        BusinessException adminBlocked = assertThrows(BusinessException.class, () ->
                hrService.createSalaryConfig(adminId, new SalaryConfigRequest(
                        adminId, "FIXED_DAILY", 300_000L, 1.5, 8.0, LocalDate.of(2026, 1, 1)
                ), "127.0.0.1")
        );
        assertEquals(ErrorCode.VALIDATION_ERROR, adminBlocked.getErrorCode());

        BusinessException shipperBlocked = assertThrows(BusinessException.class, () ->
                hrService.createSalaryConfig(adminId, new SalaryConfigRequest(
                        shipperId, "HOURLY", 25_000L, 1.5, 8.0, LocalDate.of(2026, 1, 1)
                ), "127.0.0.1")
        );
        assertEquals(ErrorCode.VALIDATION_ERROR, shipperBlocked.getErrorCode());

        // Raise salary: new config after currently-open seed config (auto-close old)
        LocalDate openFrom = jdbc.queryForObject(
                "SELECT effective_from FROM salary_configs WHERE user_id = ? AND effective_to IS NULL",
                LocalDate.class, farmStaffId
        );
        LocalDate from1 = openFrom.plusMonths(1).withDayOfMonth(1);
        SalaryConfigCreateResponse cfg1 = hrService.createSalaryConfig(adminId, new SalaryConfigRequest(
                farmStaffId, "FIXED_DAILY", 330_000L, 1.5, 8.0, from1
        ), "127.0.0.1");
        Long config1 = cfg1.configId();

        LocalDate from2 = from1.plusMonths(2);
        SalaryConfigCreateResponse cfg2 = hrService.createSalaryConfig(adminId, new SalaryConfigRequest(
                farmStaffId, "FIXED_DAILY", 360_000L, 1.5, 8.0, from2
        ), "127.0.0.1");
        assertNotNull(cfg2.configId());

        LocalDate closedTo = jdbc.queryForObject(
                "SELECT effective_to FROM salary_configs WHERE config_id = ?",
                LocalDate.class, config1
        );
        assertEquals(from2.minusDays(1), closedTo);

        // Use a dedicated pay period that seed does not occupy (seed uses 2026-11)
        int payYear = 2026;
        int payMonth = 10;
        jdbc.update("DELETE FROM payrolls WHERE user_id = ? AND pay_year = ? AND pay_month = ?",
                farmStaffId, payYear, payMonth);

        // Timesheet with explicit work_date
        hrService.recordTimesheet(adminPrincipal, new TimesheetRequest(
                farmStaffId, LocalDate.of(payYear, payMonth, 1), true, true, null, 2.0, null, "full day"
        ), "127.0.0.1");
        hrService.recordTimesheet(adminPrincipal, new TimesheetRequest(
                farmStaffId, LocalDate.of(payYear, payMonth, 2), true, false, null, 0.0, null, "half"
        ), "127.0.0.1");

        GeneratePayrollsResponse generated = hrService.generatePayrolls(adminId, new GeneratePayrollRequest(
                payYear, payMonth, farmStaffId
        ), "127.0.0.1");
        assertEquals(1, generated.count());
        Long payrollId = generated.payrolls().get(0).payrollId();

        hrService.adjustPayroll(adminId, payrollId, new AdjustPayrollRequest(50_000L, "Thưởng chuyên cần"), "127.0.0.1");
        hrService.finalizePayroll(adminId, payrollId, "127.0.0.1");

        BusinessException finalized = assertThrows(BusinessException.class, () ->
                hrService.adjustPayroll(adminId, payrollId, new AdjustPayrollRequest(-10_000L, "fail"), "127.0.0.1")
        );
        assertEquals(ErrorCode.CONFLICT, finalized.getErrorCode());
    }

    private Long findUserId(String roleCode) {
        return jdbc.queryForObject(
                "SELECT u.user_id FROM users u JOIN roles r ON r.role_id = u.role_id WHERE r.role_code = ? AND u.is_active = TRUE LIMIT 1",
                Long.class, roleCode
        );
    }
}
