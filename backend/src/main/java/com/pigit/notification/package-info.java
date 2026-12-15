/**
 * Notification inbox, SSE fan-out, and durable domain-event listeners.
 */
@org.springframework.modulith.ApplicationModule(
        displayName = "Notification",
        allowedDependencies = {
                "shared",
                "identity",
                "ledger",
                "sales",
                "farm",
                "warehouse",
                "shipping :: events"
        }
)
package com.pigit.notification;
