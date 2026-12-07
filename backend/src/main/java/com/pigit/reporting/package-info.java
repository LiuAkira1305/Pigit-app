/**
 * Read-only reporting subsystem. May query across owned tables of other modules
 * via SQL/views; never writes. Marked OPEN so dashboards can consume it freely.
 */
@org.springframework.modulith.ApplicationModule(type = org.springframework.modulith.ApplicationModule.Type.OPEN)
package com.pigit.reporting;
