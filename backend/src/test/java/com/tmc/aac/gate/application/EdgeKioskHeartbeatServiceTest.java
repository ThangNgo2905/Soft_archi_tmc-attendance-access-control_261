package com.tmc.aac.gate.application;

import com.tmc.aac.gate.domain.EdgeHeartbeat;
import com.tmc.aac.infrastructure.persistence.InMemoryEdgeKioskHeartbeatRepository;
import com.tmc.aac.shared.exception.BadRequestException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EdgeKioskHeartbeatServiceTest {

	private InMemoryEdgeKioskHeartbeatRepository heartbeatRepo;
	private EdgeKioskHeartbeatService heartbeatService;

	@BeforeEach
	void setUp() {
		heartbeatRepo = new InMemoryEdgeKioskHeartbeatRepository();
		heartbeatService = new EdgeKioskHeartbeatService(heartbeatRepo);
	}

	@Test
	void upsertsHeartbeatByKioskId() {
		Instant t1 = Instant.parse("2026-11-29T10:00:00Z");
		Instant t2 = Instant.parse("2026-11-29T10:01:00Z");

		heartbeatService.recordHeartbeat(new EdgeHeartbeat("BD-IN-01", "BD", "BD-GATE-01", "IN", 3, t1));
		heartbeatService.recordHeartbeat(new EdgeHeartbeat("BD-IN-01", "BD", "BD-GATE-01", "IN", 0, t2));

		List<EdgeHeartbeat> kiosks = heartbeatService.listKiosks();
		assertEquals(1, kiosks.size());
		assertEquals(0, kiosks.get(0).pendingEvents());
		assertEquals(t2, kiosks.get(0).at());
	}

	@Test
	void rejectsInvalidDirectionOrNegativePendingEvents() {
		Instant ts = Instant.parse("2026-11-29T10:00:00Z");

		BadRequestException badDir = assertThrows(
				BadRequestException.class,
				() -> heartbeatService.recordHeartbeat(new EdgeHeartbeat("BD-IN-01", "BD", "BD-GATE-01", "SIDEWAYS", 0, ts)));
		assertTrue(badDir.getMessage().contains("INVALID_HEARTBEAT"));

		BadRequestException negativeCount = assertThrows(
				BadRequestException.class,
				() -> heartbeatService.recordHeartbeat(new EdgeHeartbeat("BD-IN-01", "BD", "BD-GATE-01", "OUT", -1, ts)));
		assertTrue(negativeCount.getMessage().contains("INVALID_HEARTBEAT"));
	}
}
