package com.tmc.aac.attendance.application;

import com.tmc.aac.attendance.domain.EdgeAttendanceEvent;
import com.tmc.aac.attendance.domain.EdgeBatchAck;
import com.tmc.aac.infrastructure.persistence.InMemoryEdgeKioskEventRepository;
import com.tmc.aac.shared.exception.BadRequestException;
import com.tmc.aac.shared.exception.ConflictException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EdgeKioskSyncServiceTest {

	private InMemoryEdgeKioskEventRepository eventRepo;
	private List<EdgeAttendanceEvent> projectedEvents;
	private EdgeKioskSyncService syncService;

	@BeforeEach
	void setUp() {
		eventRepo = new InMemoryEdgeKioskEventRepository();
		projectedEvents = new ArrayList<>();
		syncService = new EdgeKioskSyncService(eventRepo, projectedEvents::add);
	}

	private static EdgeAttendanceEvent sampleEvent(String eventId, String txId, int seq, String state) {
		Instant ts = Instant.parse("2026-11-29T10:00:00Z");
		return new EdgeAttendanceEvent(
				eventId, txId, seq, "BD-IN-01", "BD", "BD-GATE-01",
				"EMP001", "IN", state, "REGISTRY_VERIFIED", "OPEN_CONFIRMED", ts, ts
		);
	}

	@Test
	void ingestsBatchIdempotentlyWithoutDuplicatePersistence() {
		EdgeAttendanceEvent ev = sampleEvent("ev-1", "tx-1", 1, "OPEN_CONFIRMED");

		EdgeBatchAck first = syncService.ingestBatch(List.of(ev));
		EdgeBatchAck retry = syncService.ingestBatch(List.of(ev));

		assertEquals(List.of("ev-1"), first.acknowledgedEventIds());
		assertEquals(List.of("ev-1"), retry.acknowledgedEventIds());
		assertEquals(1, syncService.listRecentEvents(10).size());
		assertEquals(1, projectedEvents.size());
	}

	@Test
	void rejectsConflictingEventIdOrSequenceWith409() {
		EdgeAttendanceEvent ev1 = sampleEvent("ev-1", "tx-1", 1, "OPEN_CONFIRMED");
		syncService.ingestBatch(List.of(ev1));

		EdgeAttendanceEvent sameIdDifferentState = sampleEvent("ev-1", "tx-1", 1, "DENIED");
		ConflictException idConflict = assertThrows(
				ConflictException.class,
				() -> syncService.ingestBatch(List.of(sameIdDifferentState)));
		assertTrue(idConflict.getMessage().contains("EVENT_ID_CONFLICT"));

		EdgeAttendanceEvent differentIdSameTxSeq = sampleEvent("ev-2", "tx-1", 1, "OPEN_CONFIRMED");
		ConflictException seqConflict = assertThrows(
				ConflictException.class,
				() -> syncService.ingestBatch(List.of(differentIdSameTxSeq)));
		assertTrue(seqConflict.getMessage().contains("EVENT_SEQUENCE_CONFLICT"));
	}

	@Test
	void rejectsBatchOver100Events() {
		List<EdgeAttendanceEvent> oversized = new ArrayList<>();
		for (int i = 0; i < 101; i++) {
			oversized.add(sampleEvent("ev-" + i, "tx-" + i, 1, "OPEN_CONFIRMED"));
		}

		BadRequestException ex = assertThrows(
				BadRequestException.class,
				() -> syncService.ingestBatch(oversized));
		assertTrue(ex.getMessage().contains("BATCH_TOO_LARGE"));
	}
}
