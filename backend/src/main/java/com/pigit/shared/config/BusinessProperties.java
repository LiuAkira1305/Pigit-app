package com.pigit.shared.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "pigit.business")
public record BusinessProperties(
        Auth auth,
        Warehouse warehouse,
        Farm farm,
        Hr hr
) {

    public BusinessProperties {
        auth = auth != null ? auth : new Auth(5, 15);
        warehouse = warehouse != null ? warehouse : new Warehouse(2, 30, 50);
        farm = farm != null ? farm : new Farm(120);
        hr = hr != null ? hr : new Hr(8.0, 1.5);
    }

    public record Auth(
            int maxFailedLoginAttempts,
            int lockDurationMinutes
    ) {
        public Auth {
            if (maxFailedLoginAttempts <= 0) {
                maxFailedLoginAttempts = 5;
            }
            if (lockDurationMinutes <= 0) {
                lockDurationMinutes = 15;
            }
        }
    }

    public record Warehouse(
            int shelfLifeMonths,
            int nearExpiryAlertDays,
            int defaultMinStockAlert
    ) {
        public Warehouse {
            if (shelfLifeMonths <= 0) {
                shelfLifeMonths = 2;
            }
            if (nearExpiryAlertDays <= 0) {
                nearExpiryAlertDays = 30;
            }
            if (defaultMinStockAlert < 0) {
                defaultMinStockAlert = 50;
            }
        }
    }

    public record Farm(
            int expectedExportDays
    ) {
        public Farm {
            if (expectedExportDays <= 0) {
                expectedExportDays = 120;
            }
        }
    }

    public record Hr(
            double defaultStandardHoursPerDay,
            double defaultOvertimeMultiplier
    ) {
        public Hr {
            if (defaultStandardHoursPerDay <= 0) {
                defaultStandardHoursPerDay = 8.0;
            }
            if (defaultOvertimeMultiplier < 1.0) {
                defaultOvertimeMultiplier = 1.5;
            }
        }
    }
}
