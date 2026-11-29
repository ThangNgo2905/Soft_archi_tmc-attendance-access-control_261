package com.tmc.aac.infrastructure.persistence;

import com.tmc.aac.attendance.domain.AttendanceDirection;
import com.tmc.aac.attendance.domain.AttendanceEvent;
import com.tmc.aac.attendance.domain.AttendanceStatus;
import com.tmc.aac.shared.exception.ConflictException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InMemoryAttendanceRepositoryTest {

	private InMemoryAttendanceRepository repo;
	private UUID employeeId;
	private UUID gateId;

	@BeforeEach
	void setUp() {
		repo = new InMemoryAttendanceRepository();
		employeeId = UUID.randomUUID();
		gateId = UUID.randomUUID();
	}

	private AttendanceEvent event(String txId, String nonce, Instant occurredAt) {
		AttendanceEvent ev = new AttendanceEvent();
		ev.setId(UUID.randomUUID());
		ev.setTransactionId(txId);
		ev.setEmployeeId(employeeId);
		ev.setGateId(gateId);
		ev.setDirection(AttendanceDirection.IN);
		ev.setNonce(nonce);
		ev.setStatus(AttendanceStatus.GRANTED);
		ev.setOccurredAt(occurredAt);
		return ev;
	}

	@Test
	void clampsLimitBetweenOneAnd500MatchingPostgresContract() {
		repo.save(event("tx-1", "n-1", Instant.parse("2026-11-29T10:00:00Z")));
		repo.save(event("tx-2", "n-2", Instant.parse("2026-11-29T10:01:00Z")));

		assertEquals(1, repo.findRecent(0).size());
		assertEquals(1, repo.findRecent(-5).size());
		assertEquals(1, repo.findRecentByEmployeeId(employeeId, 0).size());
		assertTrue(repo.findRecentByEmployeeId(null, 10).isEmpty());
	}

	@Test
	void throwsConflictOnDuplicateNonceOrTransactionId() {
		repo.save(event("tx-1", "n-1", Instant.parse("2026-11-29T10:00:00Z")));

		assertThrows(
				ConflictException.class,
				() -> repo.save(event("tx-2", "n-1", Instant.parse("2026-11-29T10:01:00Z"))));

		assertThrows(
				ConflictException.class,
				() -> repo.save(event("tx-1", "n-2", Instant.parse("2026-11-29T10:02:00Z"))));
	}
}
