package com.pigit.farm.application;

import com.pigit.farm.FarmApi;
import com.pigit.farm.PigSick;
import com.pigit.farm.infrastructure.FarmRepository;
import com.pigit.farm.web.dto.FarmDtos.*;
import com.pigit.identity.IdentityApi;
import com.pigit.shared.web.jdbc.JdbcRows;
import com.pigit.identity.UserPrincipal;
import com.pigit.shared.exception.BusinessException;
import com.pigit.shared.exception.ErrorCode;
import com.pigit.shared.time.BusinessClock;
import com.pigit.warehouse.WarehouseApi;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class FarmService {

    private static final Set<String> ASSIGNABLE_ROLES = Set.of("FARM_STAFF", "SENIOR_STAFF", "COMPANY_STAFF");
    private static final Set<String> PIG_TYPES = Set.of("FARM_PIG", "NORMAL_PIG");

    private final FarmRepository farmRepository;
    private final FarmApi farmApi;
    private final IdentityApi identityApi;
    private final WarehouseApi warehouseApi;
    private final BusinessClock clock;
    private final ApplicationEventPublisher events;

    public FarmService(
            FarmRepository farmRepository,
            FarmApi farmApi,
            IdentityApi identityApi,
            WarehouseApi warehouseApi,
            BusinessClock clock,
            ApplicationEventPublisher events
    ) {
        this.farmRepository = farmRepository;
        this.farmApi = farmApi;
        this.identityApi = identityApi;
        this.warehouseApi = warehouseApi;
        this.clock = clock;
        this.events = events;
    }

    public FarmOverviewResponse overview(UserPrincipal principal) {
        String role = principal.roleCode();
        boolean isFarmStaff = "FARM_STAFF".equals(role);
        boolean canSeeAll = "ADMIN".equals(role) || "SENIOR_STAFF".equals(role);
        if (!isFarmStaff && !canSeeAll) {
            throw BusinessException.forbidden("Bạn không có quyền xem tổng quan trang trại.");
        }

        Long userId = principal.userId();

        List<Map<String, Object>> farms = isFarmStaff
                ? farmRepository.listFarmsForStaff(userId)
                : farmRepository.listAllActiveFarms();
        List<Map<String, Object>> pens = isFarmStaff
                ? farmRepository.listPensForStaff(userId)
                : farmRepository.listAllPens();
        List<Map<String, Object>> allocations = isFarmStaff
                ? farmRepository.listAllocationsForStaff(userId)
                : farmRepository.listAllAllocations();
        List<Map<String, Object>> healthReports = enrichHealthReports(isFarmStaff
                ? farmRepository.listHealthReportsForStaff(userId)
                : farmRepository.listAllHealthReports());
        List<Map<String, Object>> feedLogs = enrichFeedLogs(isFarmStaff
                ? farmRepository.recentFeedLogsForStaff(userId)
                : farmRepository.recentFeedLogs());
        List<Map<String, Object>> pigBatches = isFarmStaff
                ? farmRepository.listPigImportBatchesForStaff(userId)
                : farmRepository.listPigImportBatches();

        return new FarmOverviewResponse(
                JdbcRows.asJsonNodes(farms),
                JdbcRows.asJsonNodes(pens),
                JdbcRows.asJsonNodes(allocations),
                JdbcRows.asJsonNodes(healthReports),
                JdbcRows.asJsonNodes(feedLogs),
                JdbcRows.asJsonNodes(pigBatches)
        );
    }

    // ---- Farms CRUD ----

    public List<FarmSummaryRow> listFarms() {
        return JdbcRows.many(farmRepository.listAllFarms(), FarmSummaryRow.class);
    }

    @Transactional
    public FarmIdMessageResponse createFarm(Long adminUserId, FarmRequest req, String ip) {
        Long id = farmRepository.insertFarm(req.farmName().trim(), normalize(req.address()));
        identityApi.audit(adminUserId, "CREATE_FARM", "farms", id, ip);
        return new FarmIdMessageResponse(id, "Đã tạo trang trại " + req.farmName().trim() + " thành công.");
    }

    @Transactional
    public FarmIdMessageResponse updateFarm(Long adminUserId, Long farmId, FarmRequest req, String ip) {
        farmRepository.updateFarm(farmId, req.farmName().trim(), normalize(req.address()));
        identityApi.audit(adminUserId, "UPDATE_FARM", "farms", farmId, ip);
        return new FarmIdMessageResponse(farmId, "Đã cập nhật trang trại thành công.");
    }

    @Transactional
    public FarmIdMessageResponse softDeleteFarm(Long adminUserId, Long farmId, String ip) {
        farmRepository.softDeleteFarm(farmId);
        identityApi.audit(adminUserId, "SOFT_DELETE_FARM", "farms", farmId, ip);
        return new FarmIdMessageResponse(farmId, "Đã vô hiệu hóa trang trại thành công.");
    }

    // ---- Employee farms ----

    public List<FarmEmployeeRow> listFarmEmployees(Long farmId) {
        ensureFarm(farmId);
        List<Map<String, Object>> rows = farmRepository.listEmployeesForFarm(farmId);
        Set<Long> userIds = rows.stream()
                .map(r -> ((Number) r.get("user_id")).longValue())
                .collect(Collectors.toCollection(HashSet::new));
        Map<Long, IdentityApi.UserView> users = identityApi.findUsersByIds(userIds);
        List<FarmEmployeeRow> result = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            Long uid = ((Number) row.get("user_id")).longValue();
            IdentityApi.UserView user = users.get(uid);
            if (user == null) {
                continue;
            }
            result.add(new FarmEmployeeRow(uid, user.fullName(), user.phone(), user.roleCode(), user.roleName()));
        }
        return result;
    }

    @Transactional
    public FarmEmployeeAssignmentResponse assignEmployee(Long adminUserId, Long farmId, Long userId, String ip) {
        ensureFarm(farmId);
        IdentityApi.UserView user = identityApi.findUser(userId)
                .orElseThrow(() -> BusinessException.notFound("Không tìm thấy nhân viên #" + userId));
        if (!user.active()) {
            throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR, "Tài khoản nhân viên đã bị khóa.");
        }
        if (!ASSIGNABLE_ROLES.contains(user.roleCode())) {
            throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR,
                    "Chỉ được phân công nhân viên có vai trò FARM_STAFF / SENIOR_STAFF / COMPANY_STAFF.");
        }
        farmRepository.assignEmployee(userId, farmId);
        identityApi.audit(adminUserId, "ASSIGN_EMPLOYEE_FARM", "employee_farms", farmId, ip);
        return new FarmEmployeeAssignmentResponse(farmId, userId, "Đã phân công nhân viên vào trang trại.");
    }

    @Transactional
    public FarmEmployeeAssignmentResponse unassignEmployee(Long adminUserId, Long farmId, Long userId, String ip) {
        ensureFarm(farmId);
        farmRepository.unassignEmployee(userId, farmId);
        identityApi.audit(adminUserId, "UNASSIGN_EMPLOYEE_FARM", "employee_farms", farmId, ip);
        return new FarmEmployeeAssignmentResponse(farmId, userId, "Đã gỡ phân công nhân viên khỏi trang trại.");
    }

    @Transactional
    public ReplaceUserFarmsResponse replaceUserFarms(Long adminUserId, Long userId, List<Long> farmIds, String ip) {
        if (!identityApi.userExists(userId)) {
            throw BusinessException.notFound("Không tìm thấy tài khoản #" + userId);
        }
        List<Long> oldFarms = farmApi.listFarmIdsForUser(userId);
        List<Long> newFarms = farmApi.replaceFarmsForUser(userId, farmIds);
        identityApi.audit(
                adminUserId,
                "ASSIGN_EMPLOYEE_FARMS",
                "employee_farms",
                userId,
                Map.of("farmIds", oldFarms),
                Map.of("farmIds", newFarms),
                ip
        );
        return new ReplaceUserFarmsResponse(userId, newFarms, "Đã cập nhật phân công trang trại thành công.");
    }

    public PenIdMessageResponse createPen(Long adminUserId, PenRequest req, String ip) {
        ensureFarm(req.farmId());
        Long id = farmRepository.insertPen(req.farmId(), req.penName().trim());
        identityApi.audit(adminUserId, "CREATE_PEN", "pens", id, ip);
        return new PenIdMessageResponse(id, "Đã thêm ô chuồng " + req.penName().trim() + " thành công.");
    }

    // ---- Pig batches ----

    @Transactional
    public PigImportBatchResponse createPigImportBatch(Long adminUserId, PigImportBatchRequest req, String ip) {
        String pigType = req.pigType().trim().toUpperCase();
        if (!PIG_TYPES.contains(pigType)) {
            throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR, "Loại heo phải là FARM_PIG hoặc NORMAL_PIG.");
        }
        LocalDate importDate = req.importDate() != null ? req.importDate() : clock.today();
        Long id = farmRepository.insertPigImportBatch(
                req.batchCode().trim(),
                importDate,
                req.source().trim(),
                pigType,
                req.totalQty(),
                req.purchaseCost(),
                normalize(req.note()),
                adminUserId
        );
        identityApi.audit(adminUserId, "CREATE_PIG_IMPORT_BATCH", "pig_import_batches", id, ip);
        return new PigImportBatchResponse(id, req.batchCode().trim(),
                "Đã nhập lô heo " + req.batchCode().trim() + " thành công.");
    }

    @Transactional
    public AllocatePigsResponse allocatePigs(Long adminUserId, PigAllocateRequest req, String ip) {
        Map<String, Object> batch = farmRepository.findPigImportBatchForUpdate(req.importBatchId());
        int totalQty = ((Number) batch.get("total_qty")).intValue();
        int alreadyAllocated = farmRepository.sumAllocatedQty(req.importBatchId());

        int requestQty = req.lines().stream().mapToInt(PigAllocationLineRequest::initialQty).sum();
        if (alreadyAllocated + requestQty > totalQty) {
            throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR,
                    "Tổng số heo phân bổ (" + (alreadyAllocated + requestQty)
                            + ") vượt quá tổng lô (" + totalQty + "). Đã phân bổ: " + alreadyAllocated);
        }

        LocalDate allocatedDate = req.allocatedDate() != null ? req.allocatedDate() : clock.today();
        List<Long> allocationIds = new ArrayList<>();
        for (PigAllocationLineRequest line : req.lines()) {
            Map<String, Object> pen = farmRepository.findPen(line.penId());
            Object active = pen.get("is_active");
            boolean ok = active instanceof Boolean b ? b : active != null && ((Number) active).intValue() == 1;
            if (!ok) {
                throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR, "Ô chuồng #" + line.penId() + " đã bị vô hiệu.");
            }
            Long allocationId = farmRepository.insertAllocation(
                    req.importBatchId(), line.penId(), allocatedDate, line.initialQty()
            );
            allocationIds.add(allocationId);
        }

        identityApi.audit(adminUserId, "ALLOCATE_PIGS", "pig_batch_allocations", req.importBatchId(), ip);
        return new AllocatePigsResponse(
                req.importBatchId(),
                allocationIds,
                "Đã phân bổ " + requestQty + " con heo vào " + allocationIds.size() + " ô chuồng."
        );
    }

    // ---- Feed ----

    @Transactional
    public FeedUsageResponse logWarehouseFeed(UserPrincipal principal, WarehouseFeedRequest req, String ip) {
        if (req.bags() <= 0) {
            throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR, "Số bao cám phải lớn hơn 0.");
        }
        Map<String, Object> alloc = farmRepository.findAllocationFarmPen(req.allocationId());
        Long farmId = ((Number) alloc.get("farm_id")).longValue();
        Long penId = ((Number) alloc.get("pen_id")).longValue();
        enforceFarmAccess(principal, farmId);

        long unitCost = warehouseApi.findImportPrice(req.productId()).orElse(0L);
        Long usageId = farmRepository.insertWarehouseFeedUsage(
                farmId, penId, req.allocationId(), req.productId(), req.bags(),
                unitCost, clock.today(), principal.userId()
        );
        warehouseApi.issueForFeedUsage(usageId, req.productId(), req.bags(), farmId, principal.userId());

        identityApi.audit(principal.userId(), "LOG_FEED", "feed_usages", usageId, ip);
        return new FeedUsageResponse(usageId, "Đã ghi nhận cho ăn " + req.bags() + " bao cám và trừ tồn kho!");
    }

    @Transactional
    public FeedUsageResponse logManualFeed(UserPrincipal principal, ManualFeedRequest req, String ip) {
        Map<String, Object> alloc = farmRepository.findAllocationFarmPen(req.allocationId());
        Long farmId = ((Number) alloc.get("farm_id")).longValue();
        Long penId = ((Number) alloc.get("pen_id")).longValue();
        enforceFarmAccess(principal, farmId);

        String unit = req.unit() != null && !req.unit().isBlank() ? req.unit().trim() : "bao";
        long unitCost = req.unitCost() != null ? req.unitCost() : 0L;
        Long usageId = farmRepository.insertManualFeedUsage(
                farmId, penId, req.allocationId(), req.feedName().trim(),
                req.quantity(), unit, unitCost, clock.today(), principal.userId()
        );
        identityApi.audit(principal.userId(), "LOG_MANUAL_FEED", "feed_usages", usageId, ip);
        return new FeedUsageResponse(usageId, "Đã ghi nhận cho ăn nguồn MANUAL (không trừ kho)!");
    }

    // ---- Health / harvest with FOR UPDATE ----

    @Transactional
    public HealthReportResponse reportHealth(UserPrincipal principal, HealthReportRequest req, String ip) {
        int sickQty = req.sickQty() != null ? req.sickQty() : 0;
        int deadQty = req.deadQty() != null ? req.deadQty() : 0;
        if (sickQty <= 0 && deadQty <= 0) {
            throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR, "Cần báo ít nhất số heo bệnh hoặc heo chết.");
        }

        Map<String, Object> alloc = farmRepository.lockAllocationForUpdate(req.allocationId());
        Long farmId = ((Number) alloc.get("farm_id")).longValue();
        String penName = (String) alloc.get("pen_name");
        enforceFarmAccess(principal, farmId);

        if (!"RAISING".equals(String.valueOf(alloc.get("status")))) {
            throw BusinessException.conflict(ErrorCode.CONFLICT, "Đàn heo đã đóng, không thể báo cáo sức khỏe.");
        }

        Long healthId = null;
        String symptoms = normalize(req.symptoms());
        if (sickQty > 0) {
            healthId = farmRepository.insertHealthReport(req.allocationId(), sickQty, symptoms, principal.userId());
            events.publishEvent(new PigSick(
                    healthId, req.allocationId(), farmId, penName, sickQty, symptoms
            ));
        }

        if (deadQty > 0) {
            int currentQty = ((Number) alloc.get("current_qty")).intValue();
            if (deadQty > currentQty) {
                throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR,
                        "Số con hao hụt vượt quá số lượng đang nuôi trong ô (" + currentQty + ").");
            }
            farmRepository.insertPigDeath(req.allocationId(), deadQty, symptoms, principal.userId());
            farmRepository.deductAllocationQtyAndMaybeClose(req.allocationId(), deadQty);
        }

        identityApi.audit(principal.userId(), "REPORT_PIG_HEALTH", "pig_health_reports",
                healthId != null ? healthId : req.allocationId(), ip);
        return new HealthReportResponse(healthId != null ? healthId : 0L, "Đã gửi báo cáo sức khỏe đàn heo về chủ trại!");
    }

    public MessageOnlyResponse resolveHealth(Long adminUserId, Long healthId, ResolveHealthRequest req, String ip) {
        long cost = req.treatmentCost() != null ? req.treatmentCost() : 0L;
        farmRepository.resolveHealthReport(healthId, normalize(req.treatmentNote()), cost, adminUserId);
        identityApi.audit(adminUserId, "RESOLVE_HEALTH", "pig_health_reports", healthId, ip);
        return new MessageOnlyResponse("Đã lưu phác đồ điều trị và cộng chi phí thuốc vào sổ trại!");
    }

    @Transactional
    public HarvestResponse harvest(Long adminUserId, HarvestRequest req, String ip) {
        Map<String, Object> alloc = farmRepository.lockAllocationForUpdate(req.allocationId());
        if (!"RAISING".equals(String.valueOf(alloc.get("status")))) {
            throw BusinessException.conflict(ErrorCode.CONFLICT, "Đàn heo đã đóng, không thể xuất bán.");
        }
        int currentQty = ((Number) alloc.get("current_qty")).intValue();
        if (req.soldQty() <= 0 || req.soldQty() > currentQty) {
            throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR,
                    "Số con xuất bán không hợp lệ (hiện còn " + currentQty + " con).");
        }

        long revenue = Math.round(req.totalWeightKg() * req.pricePerKg());
        String buyer = req.buyer() != null && !req.buyer().isBlank() ? req.buyer().trim() : "Thương lái";
        Long saleId = farmRepository.insertPigSale(
                req.allocationId(), req.soldQty(), req.totalWeightKg(), revenue, buyer, adminUserId
        );
        farmRepository.deductAllocationQtyAndMaybeClose(req.allocationId(), req.soldQty());

        identityApi.audit(adminUserId, "PIG_HARVEST", "pig_sales", saleId, ip);
        return new HarvestResponse(saleId, revenue, "Đã chốt xuất chuồng " + req.soldQty() + " con heo thành công!");
    }

    private void ensureFarm(Long farmId) {
        if (!farmRepository.farmExists(farmId)) {
            throw BusinessException.notFound("Không tìm thấy trang trại #" + farmId);
        }
    }

    private void enforceFarmAccess(UserPrincipal principal, Long farmId) {
        if ("FARM_STAFF".equals(principal.roleCode())
                && !farmRepository.isStaffAssignedToFarm(principal.userId(), farmId)) {
            throw BusinessException.forbidden("Bạn không được phân công thao tác tại trang trại này.");
        }
    }

    private static String normalize(String v) {
        if (v == null || v.trim().isEmpty()) {
            return null;
        }
        return v.trim();
    }

    private List<Map<String, Object>> enrichFeedLogs(List<Map<String, Object>> rows) {
        Set<Long> productIds = new HashSet<>();
        Set<Long> userIds = new HashSet<>();
        for (Map<String, Object> row : rows) {
            if (row.get("product_id") != null) {
                productIds.add(((Number) row.get("product_id")).longValue());
            }
            if (row.get("recorded_by") != null) {
                userIds.add(((Number) row.get("recorded_by")).longValue());
            }
        }
        Map<Long, WarehouseApi.ProductView> products = warehouseApi.findProductsByIds(productIds);
        Map<Long, IdentityApi.UserView> users = identityApi.findUsersByIds(userIds);
        for (Map<String, Object> row : rows) {
            String feedLabel = row.get("feed_name") != null ? String.valueOf(row.get("feed_name")) : null;
            if (row.get("product_id") != null) {
                WarehouseApi.ProductView product = products.get(((Number) row.get("product_id")).longValue());
                if (product != null && product.productName() != null) {
                    feedLabel = product.productName();
                }
            }
            row.put("feed_label", feedLabel);
            if (row.get("recorded_by") != null) {
                IdentityApi.UserView recorder = users.get(((Number) row.get("recorded_by")).longValue());
                if (recorder != null) {
                    row.put("recorded_by_name", recorder.fullName());
                }
            }
        }
        return rows;
    }

    private List<Map<String, Object>> enrichHealthReports(List<Map<String, Object>> rows) {
        Set<Long> userIds = new HashSet<>();
        for (Map<String, Object> row : rows) {
            if (row.get("reported_by") != null) {
                userIds.add(((Number) row.get("reported_by")).longValue());
            }
            if (row.get("resolved_by") != null) {
                userIds.add(((Number) row.get("resolved_by")).longValue());
            }
        }
        Map<Long, IdentityApi.UserView> users = identityApi.findUsersByIds(userIds);
        for (Map<String, Object> row : rows) {
            if (row.get("reported_by") != null) {
                IdentityApi.UserView reporter = users.get(((Number) row.get("reported_by")).longValue());
                if (reporter != null) {
                    row.put("reported_by_name", reporter.fullName());
                }
            }
            if (row.get("resolved_by") != null) {
                IdentityApi.UserView resolver = users.get(((Number) row.get("resolved_by")).longValue());
                if (resolver != null) {
                    row.put("resolved_by_name", resolver.fullName());
                }
            }
        }
        return rows;
    }
}
