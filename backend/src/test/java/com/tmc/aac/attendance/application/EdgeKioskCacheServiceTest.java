package com.tmc.aac.attendance.application;

import com.tmc.aac.attendance.domain.EdgeCacheSettings;
import com.tmc.aac.attendance.domain.EdgeCacheSnapshot;
import com.tmc.aac.attendance.domain.EdgeEmployeeAccess;
import com.tmc.aac.identity.domain.Employee;
import com.tmc.aac.infrastructure.persistence.InMemoryEmployeeRepository;
import com.tmc.aac.shift.domain.ShiftPolicy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EdgeKioskCacheServiceTest {

	private InMemoryEmployeeRepository employeeRepo;

	@BeforeEach
	void setUp() {
		employeeRepo = new InMemoryEmployeeRepository();
		Employee emp1 = new Employee();
		emp1.setId(UUID.randomUUID());
		emp1.setEmployeeCode("EMP001");
		emp1.setFullName("Nguyen Van An");
		emp1.setFactoryCode("Binh Duong");
		emp1.setActive(true);
		employeeRepo.save(emp1);

		Employee emp3 = new Employee();
		emp3.setId(UUID.randomUUID());
		emp3.setEmployeeCode("EMP003");
		emp3.setFullName("Le Van Cuong");
		emp3.setFactoryCode("Long An");
		emp3.setActive(true);
		employeeRepo.save(emp3);
	}

	@Test
	void normalizesFactoryCodesUsesConfiguredShiftAndMeetsMinimumVersionWithDemoFixtures() {
		LocalTime start = LocalTime.of(6, 0);
		LocalTime end = LocalTime.of(18, 0);
		EdgeKioskCacheService service = new EdgeKioskCacheService(
				employeeRepo,
				new ShiftPolicy(start, end, ZoneOffset.UTC),
				new EdgeCacheSettings("tmc-key-v1", "tmc-secret", true)
		);

		EdgeCacheSnapshot bdSnapshot = service.buildSnapshot("BD");
		assertTrue(bdSnapshot.version() >= 10L);
		assertEquals(7, bdSnapshot.employees().size());

		EdgeEmployeeAccess emp1 = bdSnapshot.employees().stream()
				.filter(e -> e.employeeId().equals("EMP001"))
				.findFirst()
				.orElseThrow();
		assertEquals("BD", emp1.factoryId());
		assertEquals("tmc-key-v1", emp1.keyId());
		assertEquals("tmc-secret", emp1.secret());
		assertEquals(start, emp1.shiftStart());
		assertEquals(end, emp1.shiftEnd());

		EdgeEmployeeAccess emp3 = bdSnapshot.employees().stream()
				.filter(e -> e.employeeId().equals("EMP003"))
				.findFirst()
				.orElseThrow();
		assertEquals("LA", emp3.factoryId());
	}

	@Test
	void respectsDisabledDemoEmployeesFlag() {
		EdgeKioskCacheService service = new EdgeKioskCacheService(
				employeeRepo,
				new ShiftPolicy(LocalTime.MIN, LocalTime.MAX, ZoneOffset.UTC),
				new EdgeCacheSettings("tmc-key-v1", "tmc-secret", false)
		);

		EdgeCacheSnapshot snapshot = service.buildSnapshot("BD");
		assertEquals(2, snapshot.employees().size());
		assertFalse(snapshot.employees().stream().anyMatch(e -> e.employeeId().startsWith("DEMO-")));
	}
}
