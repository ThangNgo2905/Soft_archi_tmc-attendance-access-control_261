package com.tmc.aac.attendance.domain;

import java.time.LocalTime;

/**
 * Employee access record exported to Edge Kiosk local SQLite cache.
 */
public record EdgeEmployeeAccess(
		String employeeId,
		String factoryId,
		String keyId,
		String secret,
		boolean active,
		LocalTime shiftStart,
		LocalTime shiftEnd
) {
}
