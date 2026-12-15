package com.pigit.hr.schedule;

import com.pigit.hr.application.HrService;
import com.pigit.hr.web.dto.HrDtos.GeneratePayrollRequest;
import com.pigit.hr.web.dto.HrDtos.GeneratePayrollsResponse;
import com.pigit.identity.IdentityApi;
import com.pigit.shared.time.BusinessClock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;

/**
 * On the 1st of each VN month, auto-generate DRAFT payrolls for the previous month.
 */
@Component
public class MonthlyPayrollDraftJob {

    private static final Logger log = LoggerFactory.getLogger(MonthlyPayrollDraftJob.class);

    private final HrService hrService;
    private final IdentityApi identityApi;
    private final BusinessClock clock;

    public MonthlyPayrollDraftJob(HrService hrService, IdentityApi identityApi, BusinessClock clock) {
        this.hrService = hrService;
        this.identityApi = identityApi;
        this.clock = clock;
    }

    @Scheduled(cron = "0 0 8 1 * *", zone = "Asia/Ho_Chi_Minh")
    public void generatePreviousMonthDrafts() {
        LocalDate previous = clock.today().minusMonths(1);
        List<Long> admins = identityApi.listAdminUserIds();
        if (admins.isEmpty()) {
            log.warn("MonthlyPayrollDraftJob skipped: no ADMIN users to own the audit trail");
            return;
        }

        Long actorId = admins.getFirst();
        try {
            GeneratePayrollsResponse result = hrService.generatePayrolls(
                    actorId,
                    new GeneratePayrollRequest(previous.getYear(), previous.getMonthValue(), null),
                    "scheduler"
            );
            log.info("MonthlyPayrollDraftJob created {} DRAFT payrolls for {}/{}",
                    result.count(), previous.getMonthValue(), previous.getYear());
        } catch (Exception ex) {
            log.error("MonthlyPayrollDraftJob failed for {}/{}: {}",
                    previous.getMonthValue(), previous.getYear(), ex.getMessage(), ex);
        }
    }
}
