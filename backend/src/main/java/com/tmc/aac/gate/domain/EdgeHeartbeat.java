package com.tmc.aac.gate.domain;

import java.time.Instant;

/**
 * Periodic status heartbeat reported by an Edge Kiosk lane.
 */
public record EdgeHeartbeat(
		String kioskId,
		String factoryId,
		String gateId,
		String direction,
		int pendingEvents,
		Instant at
) {
}
