package com.tmc.aac.infrastructure.web;

import com.tmc.aac.gate.domain.EdgeHeartbeat;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;

public record EdgeHeartbeatRequest(
		@NotBlank String kioskId,
		@NotBlank String factoryId,
		@NotBlank String gateId,
		@NotBlank String direction,
		@Min(0) int pendingEvents,
		@NotNull Instant at
) {

	public EdgeHeartbeat toDomain() {
		return new EdgeHeartbeat(
				kioskId.trim(),
				factoryId.trim(),
				gateId.trim(),
				direction.trim(),
				pendingEvents,
				at
		);
	}
}
