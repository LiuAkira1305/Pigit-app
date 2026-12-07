package com.pigit.farm.application;

import com.pigit.farm.domain.FeedUsage;
import com.pigit.farm.domain.Pen;
import com.pigit.farm.domain.PigBatchAllocation;
import com.pigit.farm.domain.PigDeath;
import com.pigit.farm.domain.PigHealthReport;
import com.pigit.farm.domain.PigSale;
import com.pigit.farm.infrastructure.FarmRepository;
import com.pigit.farm.infrastructure.FeedUsageJpaRepository;
import com.pigit.farm.infrastructure.PenJpaRepository;
import com.pigit.farm.infrastructure.PigBatchAllocationJpaRepository;
import com.pigit.farm.infrastructure.PigDeathJpaRepository;
import com.pigit.farm.infrastructure.PigHealthReportJpaRepository;
import com.pigit.farm.infrastructure.PigSaleJpaRepository;
import com.pigit.farm.web.dto.request.CreatePenRequest;
import com.pigit.farm.web.dto.request.HarvestRequest;
import com.pigit.farm.web.dto.request.LogFeedRequest;
import com.pigit.farm.web.dto.request.ReportHealthRequest;
import com.pigit.farm.web.dto.request.ResolveHealthRequest;
import com.pigit.farm.web.dto.response.CreatePenResponse;
import com.pigit.farm.web.dto.response.FarmAllocationResponse;
import com.pigit.farm.web.dto.response.FarmHealthReportResponse;
import com.pigit.farm.web.dto.response.FarmItemResponse;
import com.pigit.farm.web.dto.response.FarmOverviewResponse;
import com.pigit.farm.web.dto.response.FarmPenResponse;
import com.pigit.farm.web.dto.response.HarvestResponse;
import com.pigit.farm.web.dto.response.LogFeedResponse;
import com.pigit.farm.web.dto.response.ReportHealthResponse;
import com.pigit.farm.web.dto.response.ResolveHealthResponse;
import com.pigit.identity.IdentityApi;
import com.pigit.identity.UserPrincipal;
import com.pigit.notification.NotificationApi;
import com.pigit.warehouse.WarehouseApi;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;

@Service
public class FarmService {

    private final FarmRepository farmRepository;
    private final PenJpaRepository penJpaRepository;
    private final PigBatchAllocationJpaRepository allocationJpaRepository;
    private final PigHealthReportJpaRepository healthReportJpaRepository;
    private final PigDeathJpaRepository pigDeathJpaRepository;
    private final PigSaleJpaRepository pigSaleJpaRepository;
    private final FeedUsageJpaRepository feedUsageJpaRepository;
    private final IdentityApi identityApi;
    private final NotificationApi notificationApi;
    private final WarehouseApi warehouseApi;

    public FarmService(
            FarmRepository farmRepository,
            PenJpaRepository penJpaRepository,
            PigBatchAllocationJpaRepository allocationJpaRepository,
            PigHealthReportJpaRepository healthReportJpaRepository,
            PigDeathJpaRepository pigDeathJpaRepository,
            PigSaleJpaRepository pigSaleJpaRepository,
            FeedUsageJpaRepository feedUsageJpaRepository,
            IdentityApi identityApi,
            NotificationApi notificationApi,
            WarehouseApi warehouseApi
    ) {
        this.farmRepository = farmRepository;
        this.penJpaRepository = penJpaRepository;
        this.allocationJpaRepository = allocationJpaRepository;
        this.healthReportJpaRepository = healthReportJpaRepository;
        this.pigDeathJpaRepository = pigDeathJpaRepository;
        this.pigSaleJpaRepository = pigSaleJpaRepository;
        this.feedUsageJpaRepository = feedUsageJpaRepository;
        this.identityApi = identityApi;
        this.notificationApi = notificationApi;
        this.warehouseApi = warehouseApi;
    }

    @Transactional(readOnly = true)
    public FarmOverviewResponse overview(UserPrincipal principal) {
        boolean isFarmStaff = "FARM_STAFF".equals(principal.roleCode());
        Long userId = principal.userId();

        List<FarmItemResponse> farms = isFarmStaff
                ? farmRepository.listFarmsForStaff(userId)
                : farmRepository.listAllActiveFarms();
        List<FarmPenResponse> pens = isFarmStaff
                ? farmRepository.listPensForStaff(userId)
                : farmRepository.listAllPens();
        List<FarmAllocationResponse> allocations = isFarmStaff
                ? farmRepository.listAllocationsForStaff(userId)
                : farmRepository.listAllAllocations();
        List<FarmHealthReportResponse> healthReports = isFarmStaff
                ? farmRepository.listHealthReportsForStaff(userId)
                : farmRepository.listAllHealthReports();

        return new FarmOverviewResponse(
                farms,
                pens,
                allocations,
                healthReports,
                farmRepository.recentFeedLogs()
        );
    }

    @Transactional
    public CreatePenResponse createPen(Long adminUserId, CreatePenRequest request, String ip) {
        String penName = request.penName().trim();
        if (penName.isEmpty()) {
            throw new IllegalArgumentException("Tên ô chuồng không được để trống.");
        }
        Pen saved = penJpaRepository.save(new Pen(request.farmId(), penName));
        Long id = saved.getPenId();
        identityApi.audit(adminUserId, "CREATE_PEN", "pens", id, ip);
        return new CreatePenResponse(id, "Đã thêm ô chuồng " + penName + " thành công.");
    }

    @Transactional
    public LogFeedResponse logFeed(UserPrincipal principal, LogFeedRequest request, String ip) {
        int bags = request.bags();
        if (bags <= 0) {
            throw new IllegalArgumentException("Số bao cám phải lớn hơn 0.");
        }

        FarmRepository.AllocationContext alloc = farmRepository.findAllocationContext(request.allocationId())
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy đàn phân bổ."));
        enforceFarmAccess(principal, alloc.farmId());

        Long unitCost = farmRepository.findProductImportPrice(request.productId());
        FeedUsage saved = feedUsageJpaRepository.save(new FeedUsage(
                alloc.farmId(),
                alloc.penId(),
                request.allocationId(),
                request.productId(),
                bags,
                unitCost != null ? unitCost : 0L,
                LocalDate.now(),
                principal.userId()
        ));
        Long usageId = saved.getUsageId();

        warehouseApi.issueForFeedUsage(usageId, request.productId(), bags, alloc.farmId(), principal.userId());

        identityApi.audit(principal.userId(), "LOG_FEED", "feed_usages", usageId, ip);
        return new LogFeedResponse(usageId, "Đã ghi nhận cho ăn " + bags + " bao cám và trừ tồn kho!");
    }

    @Transactional
    public ReportHealthResponse reportHealth(UserPrincipal principal, ReportHealthRequest request, String ip) {
        FarmRepository.AllocationContext alloc = farmRepository.findAllocationContext(request.allocationId())
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy đàn phân bổ."));
        enforceFarmAccess(principal, alloc.farmId());

        int sickQty = request.sickQty() != null ? request.sickQty() : 0;
        int deadQty = request.deadQty() != null ? request.deadQty() : 0;
        String symptoms = request.symptoms() != null ? request.symptoms().trim() : "";

        Long healthId = null;
        if (sickQty > 0) {
            PigHealthReport report = healthReportJpaRepository.save(new PigHealthReport(
                    request.allocationId(),
                    LocalDate.now(),
                    sickQty,
                    symptoms,
                    principal.userId()
            ));
            healthId = report.getHealthId();
            notificationApi.notifyAdmins(
                    "PIG_SICK",
                    alloc.penName() + " báo " + sickQty + " con heo cần kiểm tra thú y",
                    "PIG_HEALTH",
                    healthId
            );
        }

        if (deadQty > 0) {
            if (deadQty > alloc.currentQty()) {
                throw new IllegalArgumentException("Số con hao hụt vượt quá số lượng đang nuôi trong ô.");
            }
            pigDeathJpaRepository.save(new PigDeath(
                    request.allocationId(),
                    deadQty,
                    symptoms,
                    LocalDate.now(),
                    principal.userId()
            ));
            PigBatchAllocation allocation = allocationJpaRepository.findById(request.allocationId())
                    .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy đàn phân bổ."));
            allocation.setCurrentQty(allocation.getCurrentQty() - deadQty);
            allocationJpaRepository.save(allocation);
        }

        identityApi.audit(principal.userId(), "REPORT_PIG_HEALTH", "pig_health_reports", healthId, ip);
        return new ReportHealthResponse(
                healthId != null ? healthId : 0L,
                "Đã gửi báo cáo sức khỏe đàn heo về chủ trại!"
        );
    }

    @Transactional
    public ResolveHealthResponse resolveHealth(Long adminUserId, Long healthId, ResolveHealthRequest request, String ip) {
        PigHealthReport report = healthReportJpaRepository.findById(healthId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy báo cáo sức khỏe."));
        String note = request.treatmentNote() != null ? request.treatmentNote().trim() : "";
        long cost = request.treatmentCost() != null ? request.treatmentCost() : 0L;

        report.resolve(note, cost, adminUserId, LocalDateTime.now(ZoneOffset.UTC));
        healthReportJpaRepository.save(report);

        identityApi.audit(adminUserId, "RESOLVE_HEALTH", "pig_health_reports", healthId, ip);
        return new ResolveHealthResponse("Đã lưu phác đồ điều trị và cộng chi phí thuốc vào sổ trại!");
    }

    @Transactional
    public HarvestResponse harvest(Long adminUserId, HarvestRequest request, String ip) {
        PigBatchAllocation allocation = allocationJpaRepository.findById(request.allocationId())
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy đàn phân bổ."));
        Integer currentQty = allocation.getCurrentQty();
        int soldQty = request.soldQty();
        if (currentQty == null || soldQty <= 0 || soldQty > currentQty) {
            throw new IllegalArgumentException("Số con xuất bán không hợp lệ (hiện còn " + currentQty + " con).");
        }

        double totalWeightKg = request.totalWeightKg();
        long pricePerKg = request.pricePerKg();
        String buyer = request.buyer() != null && !request.buyer().trim().isEmpty()
                ? request.buyer().trim()
                : "Thương lái";

        long revenue = Math.round(totalWeightKg * pricePerKg);
        PigSale savedSale = pigSaleJpaRepository.save(new PigSale(
                request.allocationId(),
                LocalDate.now(),
                soldQty,
                BigDecimal.valueOf(totalWeightKg),
                revenue,
                buyer,
                adminUserId
        ));
        Long saleId = savedSale.getSaleId();

        int remaining = currentQty - soldQty;
        allocation.setCurrentQty(remaining);
        if (remaining == 0) {
            allocation.setStatus("CLOSED");
            allocation.setActualExportDate(LocalDate.now());
        }
        allocationJpaRepository.save(allocation);

        identityApi.audit(adminUserId, "PIG_HARVEST", "pig_sales", saleId, ip);
        return new HarvestResponse(saleId, revenue, "Đã chốt xuất chuồng " + soldQty + " con heo thành công!");
    }

    private void enforceFarmAccess(UserPrincipal principal, Long farmId) {
        if ("FARM_STAFF".equals(principal.roleCode())
                && !farmRepository.isStaffAssignedToFarm(principal.userId(), farmId)) {
            throw new SecurityException("Bạn không được phân công thao tác tại trang trại này.");
        }
    }
}
