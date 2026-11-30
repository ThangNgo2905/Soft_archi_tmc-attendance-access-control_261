package com.tmc.aac.infrastructure.persistence;

import com.tmc.aac.attendance.domain.AttendanceDirection;
import com.tmc.aac.attendance.domain.AttendanceEvent;
import com.tmc.aac.attendance.domain.AttendanceStatus;
import com.tmc.aac.attendance.domain.EdgeAttendanceEvent;
import com.tmc.aac.gate.domain.GateDirection;
import com.tmc.aac.gate.domain.GateStation;
import com.tmc.aac.identity.domain.Employee;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class EdgeToAttendanceProjectionAdapterTest {

	private InMemoryAttendanceRepository attendanceRepo;
	private InMemoryEmployeeRepository employeeRepo;
	private InMemoryGateRepository gateRepo;
	private EdgeToAttendanceProjectionAdapter adapter;

	@BeforeEach
	void setUp() {
		attendanceRepo = new InMemoryAttendanceRepository();
		employeeRepo = new InMemoryEmployeeRepository();
		gateRepo = new InMemoryGateRepository();
		adapter = new EdgeToAttendanceProjectionAdapter(attendanceRepo, employeeRepo, gateRepo);

		Employee emp = new Employee();
		emp.setId(UUID.randomUUID());
		emp.setEmployeeCode("EMP001");
		emp.setFullName("Nguyen Van An");
		emp.setFactoryCode("Binh Duong");
		emp.setActive(true);
		employeeRepo.save(emp);

		GateStation gateIn = new GateStation();
		gateIn.setId(UUID.randomUUID());
		gateIn.setCode("BD-GATE-01");
		gateIn.setName("Edge Kiosk IN 01 - Binh Duong");
		gateIn.setFactoryCode("Binh Duong");
		gateIn.setDirection(GateDirection.IN);
		gateIn.setActive(true);
		gateRepo.save(gateIn);
	}

	private static EdgeAttendanceEvent edgeEvent(
			String txId, String employeeId, String gateId, String direction, String state, String verificationMode) {
		Instant ts = Instant.parse("2026-11-29T10:00:00Z");
		return new EdgeAttendanceEvent(
				UUID.randomUUID().toString(),
				txId,
				1,
				"BD-IN-01",
				"BD",
				gateId,
				employeeId,
				direction,
				state,
				verificationMode,
				state,
				ts,
				ts
		);
	}

	@Test
	void projectsOpenConfirmedEventsWithCorrectStatusAndNullNonce() {
		adapter.project(edgeEvent("tx-online", "EMP001", "BD-GATE-01", "IN", "OPEN_CONFIRMED", "REGISTRY_VERIFIED"));
		adapter.project(edgeEvent("tx-offline", "EMP001", "UNKNOWN-GATE", "IN", "OPEN_CONFIRMED", "OFFLINE_UNVERIFIED"));
		// Idempotent replay of tx-online
		adapter.project(edgeEvent("tx-online", "EMP001", "BD-GATE-01", "IN", "OPEN_CONFIRMED", "REGISTRY_VERIFIED"));

		List<AttendanceEvent> events = attendanceRepo.findRecent(10);
		assertEquals(2, events.size());

		AttendanceEvent first = events.stream().filter(e -> e.getTransactionId().equals("tx-online")).findFirst().orElseThrow();
		assertEquals(AttendanceStatus.GRANTED, first.getStatus());
		assertEquals(AttendanceDirection.IN, first.getDirection());
		assertNull(first.getNonce());

		AttendanceEvent second = events.stream().filter(e -> e.getTransactionId().equals("tx-offline")).findFirst().orElseThrow();
		assertEquals(AttendanceStatus.SYNCED_OFFLINE, second.getStatus());
	}

	@Test
	void skipsDeniedUnknownAndSyntheticDemoEventsGracefully() {
		adapter.project(edgeEvent("tx-denied", "EMP001", "BD-GATE-01", "IN", "DENIED", "REGISTRY_VERIFIED"));
		adapter.project(edgeEvent("tx-unknown", "EMP001", "BD-GATE-01", "IN", "OPEN_UNKNOWN", "REGISTRY_VERIFIED"));
		adapter.project(edgeEvent("tx-demo", "DEMO-001", "BD-GATE-01", "IN", "OPEN_CONFIRMED", "REGISTRY_VERIFIED"));

		assertEquals(0, attendanceRepo.findRecent(10).size());
	}
}
