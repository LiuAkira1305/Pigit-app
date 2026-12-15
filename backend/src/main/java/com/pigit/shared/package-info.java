/**
 * Shared kernel types and cross-cutting utilities for Pigit modules.
 * Marked OPEN so all business modules can consume BusinessClock, DualDate,
 * VietnameseLunarCalendarService, BusinessProperties, and shared exception types.
 */
@org.springframework.modulith.ApplicationModule(
        displayName = "Shared",
        type = org.springframework.modulith.ApplicationModule.Type.OPEN
)
package com.pigit.shared;
