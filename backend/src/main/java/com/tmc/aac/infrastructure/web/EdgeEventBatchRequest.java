package com.tmc.aac.infrastructure.web;

import com.tmc.aac.attendance.domain.EdgeAttendanceEvent;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;

public record EdgeEventBatchRequest(
		@NotNull @Size(max = 100) List<@Valid EdgeEventItem> events
) {

	public List<EdgeAttendanceEvent> toDomainEvents() {
		return events.stream().map(EdgeEventItem::toDomain).toList();
	}

	public record EdgeEventItem(
			@NotBlank String eventId,
			@NotBlank String transactionId,
			@Min(0) int sequence,
			@NotBlank String kioskId,
			@NotBlank String factoryId,
			@NotBlank String gateId,
			@NotBlank String employeeId,
			@NotBlank String direction,
			@NotBlank String state,
			@NotBlank String verificationMode,
			@NotNull String reason,
			@NotNull Instant occurredAt,
			@NotNull Instant updatedAt
	) {

		public EdgeAttendanceEvent toDomain() {
			return new EdgeAttendanceEvent(
					eventId.trim(),
					transactionId.trim(),
					sequence,
					kioskId.trim(),
					factoryId.trim(),
					gateId.trim(),
					employeeId.trim(),
					direction.trim(),
					state.trim(),
					verificationMode.trim(),
					reason,
					occurredAt,
					updatedAt
			);
		}
	}
}
