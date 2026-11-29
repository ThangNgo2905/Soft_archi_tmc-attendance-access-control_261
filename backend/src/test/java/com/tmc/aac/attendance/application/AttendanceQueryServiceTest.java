package com.tmc.aac.attendance.application;

import com.tmc.aac.attendance.domain.AttendanceDirection;
import com.tmc.aac.attendance.domain.AttendanceEvent;
import com.tmc.aac.attendance.domain.AttendanceEventView;
import com.tmc.aac.attendance.domain.AttendanceStatus;
import com.tmc.aac.gate.domain.GateDirection;
import com.tmc.aac.gate.domain.GateStation;
import com.tmc.aac.identity.domain.Employee;
import com.tmc.aac.infrastructure.persistence.InMemoryAttendanceRepository;
import com.tmc.aac.infrastructure.persistence.InMemoryEmployeeRepository;
import com.tmc.aac.infrastructure.persistence.InMemoryGateRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AttendanceQueryServiceTest {

	private InMemoryAttendanceRepository attendanceRepo;
	private InMemoryEmployeeRepository employeeRepo;
	private InMemoryGateRepository gateRepo;
	private AttendanceQueryService queryService;

	private Employee emp1;
	private Employee emp2;
	private GateStation gate1;

	@BeforeEach
	void setUp() {
		attendanceRepo = new InMemoryAttendanceRepository();
		employeeRepo = new InMemoryEmployeeRepository();
		gateRepo = new InMemoryGateRepository();
		queryService = new AttendanceQueryService(attendanceRepo, employeeRepo, gateRepo);

		emp1 = new Employee();
		emp1.setId(UUID.randomUUID());
		emp1.setEmployeeCode("EMP001");
		emp1.setFullName("Nguyen Van An");
		emp1.setFactoryCode("Binh Duong");
		emp1.setActive(true);
		employeeRepo.save(emp1);

		emp2 = new Employee();
		emp2.setId(UUID.randomUUID());
		emp2.setEmployeeCode("EMP002");
		emp2.setFullName("Tran Thi Binh");
		emp2.setFactoryCode("Binh Duong");
		emp2.setActive(true);
		employeeRepo.save(emp2);

		gate1 = new GateStation();
		gate1.setId(UUID.randomUUID());
		gate1.setCode("GATE_BD_IN_01");
		gate1.setName("Cong Vao 01 - Binh Duong");
		gate1.setFactoryCode("Binh Duong");
		gate1.setDirection(GateDirection.IN);
		gate1.setActive(true);
		gateRepo.save(gate1);
	}

	@Test
	void listRecentEnrichesEventsAndFiltersByEmployeeCode() {
		AttendanceEvent ev1 = new AttendanceEvent();
		ev1.setId(UUID.randomUUID());
		ev1.setTransactionId("tx-1");
		ev1.setEmployeeId(emp1.getId());
		ev1.setGateId(gate1.getId());
		ev1.setDirection(AttendanceDirection.IN);
		ev1.setStatus(AttendanceStatus.GRANTED);
		ev1.setOccurredAt(Instant.parse("2026-11-29T08:00:00Z"));
		attendanceRepo.save(ev1);

		AttendanceEvent ev2 = new AttendanceEvent();
		ev2.setId(UUID.randomUUID());
		ev2.setTransactionId("tx-2");
		ev2.setEmployeeId(emp2.getId());
		ev2.setGateId(gate1.getId());
		ev2.setDirection(AttendanceDirection.IN);
		ev2.setStatus(AttendanceStatus.SYNCED_OFFLINE);
		ev2.setOccurredAt(Instant.parse("2026-11-29T09:00:00Z"));
		attendanceRepo.save(ev2);

		List<AttendanceEventView> all = queryService.listRecent(10, null);
		assertEquals(2, all.size());
		assertEquals("EMP002", all.get(0).employeeCode());
		assertEquals("Tran Thi Binh", all.get(0).employeeName());
		assertEquals("GATE_BD_IN_01", all.get(0).gateCode());
		assertEquals("Binh Duong", all.get(0).factoryCode());

		List<AttendanceEventView> filtered = queryService.listRecent(10, "EMP001");
		assertEquals(1, filtered.size());
		assertEquals("tx-1", filtered.get(0).transactionId());
		assertEquals("Nguyen Van An", filtered.get(0).employeeName());

		assertTrue(queryService.listRecent(10, "UNKNOWN").isEmpty());
	}
}
