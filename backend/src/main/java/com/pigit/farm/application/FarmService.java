package com.pigit.farm.application;

import com.pigit.farm.infrastructure.FarmRepository;
import com.pigit.identity.IdentityApi;
import com.pigit.identity.UserPrincipal;
import com.pigit.notification.NotificationApi;
import com.pigit.warehouse.WarehouseApi;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Service
public class FarmService {

    private final FarmRepository farmRepository;
    private final IdentityApi identityApi;
    private final NotificationApi notificationApi;
    private final WarehouseApi warehouseApi;

    public FarmService(
            FarmRepository farmRepository,
            IdentityApi identityApi,
            NotificationApi notificationApi,
            WarehouseApi warehouseApi
    ) {
        this.farmRepository = farmRepository;
        this.identityApi = identityApi;
        this.notificationApi = notificationApi;
        this.warehouseApi = warehouseApi;
    }

    public Map<String, Object> overview(UserPrincipal principal) {
        boolean isFarmStaff = "FARM_STAFF".equals(principal.roleCode());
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
        List<Map<String, Object>> healthReports = isFarmStaff
                ? farmRepository.listHealthReportsForStaff(userId)
                : farmRepository.listAllHealthReports();

        return Map.of(
                "farms", farms,
                "pens", pens,
                "allocations", allocations,
                "healthReports", healthReports,
                "feedLogs", farmRepository.recentFeedLogs()
        );
    }

    public Map<String, Object> createPen(Long adminUserId, Long farmId, String penName, String ip) {
        if (penName.isEmpty()) {
            throw new IllegalArgumentException("Tên ô chuồng không được để trống.");
        }
        Long id = farmRepository.insertPen(farmId, penName);
        identityApi.audit(adminUserId, "CREATE_PEN", "pens", id, ip);
        return Map.of("penId", id, "message", "Đã thêm ô chuồng " + penName + " thành công.");
    }

    @Transactional
    public Map<String, Object> logFeed(UserPrincipal principal, Long allocationId, Long productId, int bags, String ip) {
        if (bags <= 0) {
            throw new IllegalArgumentException("Số bao cám phải lớn hơn 0.");
        }

        Map<String, Object> alloc = farmRepository.findAllocationFarmPen(allocationId);
        Long farmId = ((Number) alloc.get("farm_id")).longValue();
        Long penId = ((Number) alloc.get("pen_id")).longValue();
        enforceFarmAccess(principal, farmId);

        Long unitCost = farmRepository.findProductImportPrice(productId);
        Long usageId = farmRepository.insertFeedUsage(
                farmId, penId, allocationId, productId, bags, unitCost != null ? unitCost : 0L,
                LocalDate.now(), principal.userId()
        );

        warehouseApi.issueForFeedUsage(usageId, productId, bags, farmId, principal.userId());

        identityApi.audit(principal.userId(), "LOG_FEED", "feed_usages", usageId, ip);
        return Map.of("usageId", usageId, "message", "Đã ghi nhận cho ăn " + bags + " bao cám và trừ tồn kho!");
    }

    @Transactional
    public Map<String, Object> reportHealth(
            UserPrincipal principal,
            Long allocationId,
            int sickQty,
            int deadQty,
            String symptoms,
            String ip
    ) {
        Map<String, Object> alloc = farmRepository.findAllocationHealthContext(allocationId);
        Long farmId = ((Number) alloc.get("farm_id")).longValue();
        String penName = (String) alloc.get("pen_name");
        enforceFarmAccess(principal, farmId);

        Long healthId = null;
        if (sickQty > 0) {
            healthId = farmRepository.insertHealthReport(allocationId, sickQty, symptoms, principal.userId());
            notificationApi.notifyAdmins(
                    "PIG_SICK",
                    penName + " báo " + sickQty + " con heo cần kiểm tra thú y",
                    "PIG_HEALTH",
                    healthId
            );
        }

        if (deadQty > 0) {
            int currentQty = ((Number) alloc.get("current_qty")).intValue();
            if (deadQty > currentQty) {
                throw new IllegalArgumentException("Số con hao hụt vượt quá số lượng đang nuôi trong ô.");
            }
            farmRepository.insertPigDeath(allocationId, deadQty, symptoms, principal.userId());
        }

        identityApi.audit(principal.userId(), "REPORT_PIG_HEALTH", "pig_health_reports", healthId, ip);
        return Map.of("healthId", healthId != null ? healthId : 0L, "message", "Đã gửi báo cáo sức khỏe đàn heo về chủ trại!");
    }

    public Map<String, Object> resolveHealth(Long adminUserId, Long healthId, String note, long cost, String ip) {
        farmRepository.resolveHealthReport(healthId, note, cost, adminUserId);
        identityApi.audit(adminUserId, "RESOLVE_HEALTH", "pig_health_reports", healthId, ip);
        return Map.of("message", "Đã lưu phác đồ điều trị và cộng chi phí thuốc vào sổ trại!");
    }

    @Transactional
    public Map<String, Object> harvest(
            Long adminUserId,
            Long allocationId,
            int soldQty,
            double totalWeightKg,
            long pricePerKg,
            String buyer,
            String ip
    ) {
        Integer currentQty = farmRepository.findAllocationCurrentQty(allocationId);
        if (currentQty == null || soldQty <= 0 || soldQty > currentQty) {
            throw new IllegalArgumentException("Số con xuất bán không hợp lệ (hiện còn " + currentQty + " con).");
        }

        long revenue = Math.round(totalWeightKg * pricePerKg);
        Long saleId = farmRepository.insertPigSale(
                allocationId, soldQty, totalWeightKg, revenue, buyer, adminUserId
        );
        farmRepository.updateAllocationAfterSale(allocationId, currentQty - soldQty);

        identityApi.audit(adminUserId, "PIG_HARVEST", "pig_sales", saleId, ip);
        return Map.of("saleId", saleId, "revenue", revenue, "message", "Đã chốt xuất chuồng " + soldQty + " con heo thành công!");
    }

    private void enforceFarmAccess(UserPrincipal principal, Long farmId) {
        if ("FARM_STAFF".equals(principal.roleCode())
                && !farmRepository.isStaffAssignedToFarm(principal.userId(), farmId)) {
            throw new SecurityException("Bạn không được phân công thao tác tại trang trại này.");
        }
    }
}