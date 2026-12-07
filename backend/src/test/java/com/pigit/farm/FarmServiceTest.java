package com.pigit.farm;

import com.pigit.farm.application.FarmService;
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
import com.pigit.farm.web.dto.response.FarmOverviewResponse;
import com.pigit.farm.web.dto.response.HarvestResponse;
import com.pigit.farm.web.dto.response.LogFeedResponse;
import com.pigit.farm.web.dto.response.ReportHealthResponse;
import com.pigit.farm.web.dto.response.ResolveHealthResponse;
import com.pigit.identity.IdentityApi;
import com.pigit.identity.UserPrincipal;
import com.pigit.notification.NotificationApi;
import com.pigit.warehouse.WarehouseApi;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FarmServiceTest {

    @Mock
    private FarmRepository farmRepository;
    @Mock
    private PenJpaRepository penJpaRepository;
    @Mock
    private PigBatchAllocationJpaRepository allocationJpaRepository;
    @Mock
    private PigHealthReportJpaRepository healthReportJpaRepository;
    @Mock
    private PigDeathJpaRepository pigDeathJpaRepository;
    @Mock
    private PigSaleJpaRepository pigSaleJpaRepository;
    @Mock
    private FeedUsageJpaRepository feedUsageJpaRepository;
    @Mock
    private IdentityApi identityApi;
    @Mock
    private NotificationApi notificationApi;
    @Mock
    private WarehouseApi warehouseApi;

    private FarmService farmService;

    @BeforeEach
    void setUp() {
        farmService = new FarmService(
                farmRepository,
                penJpaRepository,
                allocationJpaRepository,
                healthReportJpaRepository,
                pigDeathJpaRepository,
                pigSaleJpaRepository,
                feedUsageJpaRepository,
                identityApi,
                notificationApi,
                warehouseApi
        );
    }

    @Test
    void overviewUsesStaffQueriesForFarmStaff() {
        UserPrincipal staff = new UserPrincipal(5L, "0905000005", "Nhân viên trại", "FARM_STAFF", "Nhân viên trại", true);
        when(farmRepository.listFarmsForStaff(5L)).thenReturn(List.of());
        when(farmRepository.listPensForStaff(5L)).thenReturn(List.of());
        when(farmRepository.listAllocationsForStaff(5L)).thenReturn(List.of());
        when(farmRepository.listHealthReportsForStaff(5L)).thenReturn(List.of());
        when(farmRepository.recentFeedLogs()).thenReturn(List.of());

        FarmOverviewResponse response = farmService.overview(staff);

        assertNotNull(response);
        verify(farmRepository).listFarmsForStaff(5L);
        verify(farmRepository).listPensForStaff(5L);
        verify(farmRepository).listAllocationsForStaff(5L);
        verify(farmRepository).listHealthReportsForStaff(5L);
    }

    @Test
    void createPenSavesEntityAndAudits() {
        when(penJpaRepository.save(any(Pen.class))).thenAnswer(inv -> inv.getArgument(0));

        CreatePenResponse response = farmService.createPen(1L, new CreatePenRequest(2L, "  Chuồng A5 "), "127.0.0.1");

        ArgumentCaptor<Pen> captor = ArgumentCaptor.forClass(Pen.class);
        verify(penJpaRepository).save(captor.capture());
        assertEquals(2L, captor.getValue().getFarmId());
        assertEquals("Chuồng A5", captor.getValue().getPenName());
        assertEquals("Đã thêm ô chuồng Chuồng A5 thành công.", response.message());
        verify(identityApi).audit(1L, "CREATE_PEN", "pens", null, "127.0.0.1");
    }

    @Test
    void logFeedSavesUsageAndIssuesWarehouseStock() {
        UserPrincipal admin = new UserPrincipal(1L, "0905000001", "Admin", "ADMIN", "Quản trị viên", true);
        when(farmRepository.findAllocationContext(10L))
                .thenReturn(Optional.of(new FarmRepository.AllocationContext(2L, 3L, "Chuồng A1", 40)));
        when(farmRepository.findProductImportPrice(7L)).thenReturn(420_000L);
        when(feedUsageJpaRepository.save(any(FeedUsage.class))).thenAnswer(inv -> inv.getArgument(0));

        LogFeedResponse response = farmService.logFeed(admin, new LogFeedRequest(10L, 7L, 4), "127.0.0.1");

        verify(feedUsageJpaRepository).save(any(FeedUsage.class));
        verify(warehouseApi).issueForFeedUsage(null, 7L, 4, 2L, 1L);
        assertEquals("Đã ghi nhận cho ăn 4 bao cám và trừ tồn kho!", response.message());
    }

    @Test
    void reportHealthNotifiesAdminsAndUpdatesDeadQty() {
        UserPrincipal staff = new UserPrincipal(5L, "0905000005", "NV Trại", "FARM_STAFF", "Nhân viên trại", true);
        when(farmRepository.findAllocationContext(10L))
                .thenReturn(Optional.of(new FarmRepository.AllocationContext(2L, 3L, "Chuồng A1", 40)));
        when(farmRepository.isStaffAssignedToFarm(5L, 2L)).thenReturn(true);
        when(healthReportJpaRepository.save(any(PigHealthReport.class))).thenAnswer(inv -> inv.getArgument(0));
        when(pigDeathJpaRepository.save(any(PigDeath.class))).thenAnswer(inv -> inv.getArgument(0));
        PigBatchAllocation allocation = org.mockito.Mockito.mock(PigBatchAllocation.class);
        when(allocation.getCurrentQty()).thenReturn(40);
        when(allocationJpaRepository.findById(10L)).thenReturn(Optional.of(allocation));

        ReportHealthResponse response = farmService.reportHealth(
                staff,
                new ReportHealthRequest(10L, 2, 1, "Bỏ ăn"),
                "127.0.0.1"
        );

        verify(notificationApi).notifyAdmins("PIG_SICK", "Chuồng A1 báo 2 con heo cần kiểm tra thú y", "PIG_HEALTH", null);
        verify(pigDeathJpaRepository).save(any(PigDeath.class));
        verify(allocation).setCurrentQty(39);
        assertEquals("Đã gửi báo cáo sức khỏe đàn heo về chủ trại!", response.message());
    }

    @Test
    void resolveHealthUpdatesReportAndAudits() {
        PigHealthReport report = new PigHealthReport(10L, LocalDate.now(), 2, "Sốt", 5L);
        when(healthReportJpaRepository.findById(8L)).thenReturn(Optional.of(report));

        ResolveHealthResponse response = farmService.resolveHealth(
                1L,
                8L,
                new ResolveHealthRequest("Tiêm kháng sinh", 1_500_000L),
                "127.0.0.1"
        );

        assertEquals("RESOLVED", report.getStatus());
        assertEquals("Tiêm kháng sinh", report.getTreatmentNote());
        assertEquals(1_500_000L, report.getTreatmentCost());
        verify(healthReportJpaRepository).save(report);
        verify(identityApi).audit(1L, "RESOLVE_HEALTH", "pig_health_reports", 8L, "127.0.0.1");
        assertEquals("Đã lưu phác đồ điều trị và cộng chi phí thuốc vào sổ trại!", response.message());
    }

    @Test
    void harvestClosesAllocationWhenRemainingIsZero() {
        PigBatchAllocation allocation = org.mockito.Mockito.mock(PigBatchAllocation.class);
        when(allocation.getCurrentQty()).thenReturn(10);
        when(allocationJpaRepository.findById(10L)).thenReturn(Optional.of(allocation));
        when(pigSaleJpaRepository.save(any(PigSale.class))).thenAnswer(inv -> inv.getArgument(0));

        HarvestResponse response = farmService.harvest(
                1L,
                new HarvestRequest(10L, 10, 1050.0, 68_000L, null),
                "127.0.0.1"
        );

        assertEquals(71_400_000L, response.revenue());
        verify(allocation).setCurrentQty(0);
        verify(allocation).setStatus("CLOSED");
        verify(allocation).setActualExportDate(any(LocalDate.class));
        verify(allocationJpaRepository).save(allocation);
    }

    @Test
    void harvestThrowsWhenSoldQtyExceedsCurrentQty() {
        PigBatchAllocation allocation = org.mockito.Mockito.mock(PigBatchAllocation.class);
        when(allocation.getCurrentQty()).thenReturn(5);
        when(allocationJpaRepository.findById(10L)).thenReturn(Optional.of(allocation));

        assertThrows(
                IllegalArgumentException.class,
                () -> farmService.harvest(1L, new HarvestRequest(10L, 6, 600.0, 68_000L, "Thương lái"), "127.0.0.1")
        );
    }
}
