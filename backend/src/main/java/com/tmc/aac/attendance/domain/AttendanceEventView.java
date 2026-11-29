package com.tmc.aac.attendance.domain;

import java.time.Instant;
import java.util.UUID;

/**
 * Read model combining an attendance event with employee and gate station labels for UI tables.
 */
public record AttendanceEventView(
		UUID id,
		String transactionId,
		UUID employeeId,
		String employeeCode,
		String employeeName,
		UUID gateId,
		String gateCode,
		String gateName,
		String factoryCode,
		AttendanceDirection direction,
		AttendanceStatus status,
		Instant occurredAt
) {
}
