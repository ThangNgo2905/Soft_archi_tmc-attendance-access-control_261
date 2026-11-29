package com.tmc.aac.attendance.domain;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Objects;

/**
 * Immutable attendance event delivered in batches by Edge Kiosk outbox sync.
 */
public record EdgeAttendanceEvent(
		String eventId,
		String transactionId,
		int sequence,
		String kioskId,
		String factoryId,
		String gateId,
		String employeeId,
		String direction,
		String state,
		String verificationMode,
		String reason,
		Instant occurredAt,
		Instant updatedAt
) {

	/**
	 * Compares payloads for idempotency while tolerating PostgreSQL TIMESTAMPTZ microsecond rounding.
	 */
	public boolean hasSameContent(EdgeAttendanceEvent other) {
		if (other == null) {
			return false;
		}
		return Objects.equals(eventId, other.eventId)
				&& Objects.equals(transactionId, other.transactionId)
				&& sequence == other.sequence
				&& Objects.equals(kioskId, other.kioskId)
				&& Objects.equals(factoryId, other.factoryId)
				&& Objects.equals(gateId, other.gateId)
				&& Objects.equals(employeeId, other.employeeId)
				&& Objects.equals(direction, other.direction)
				&& Objects.equals(state, other.state)
				&& Objects.equals(verificationMode, other.verificationMode)
				&& Objects.equals(reason, other.reason)
				&& sameInstantMicros(occurredAt, other.occurredAt)
				&& sameInstantMicros(updatedAt, other.updatedAt);
	}

	private static boolean sameInstantMicros(Instant left, Instant right) {
		if (left == null && right == null) {
			return true;
		}
		if (left == null || right == null) {
			return false;
		}
		return Math.abs(ChronoUnit.MICROS.between(left, right)) <= 1L;
	}
}
