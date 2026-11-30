package com.tmc.aac.identity.application;

import com.tmc.aac.identity.domain.Employee;
import com.tmc.aac.identity.domain.IssuedQrToken;
import com.tmc.aac.identity.domain.QrTokenFormat;
import com.tmc.aac.identity.domain.QrVerifier;
import com.tmc.aac.infrastructure.persistence.InMemoryEmployeeRepository;
import com.tmc.aac.shared.exception.ConflictException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class QrTokenIssuanceServiceTest {

	private static final Instant FIXED_NOW = Instant.parse("2026-11-29T10:00:00.500Z");

	private InMemoryEmployeeRepository employeeRepo;
	private QrTokenIssuanceService issuanceService;

	@BeforeEach
	void setUp() {
		employeeRepo = new InMemoryEmployeeRepository();
		QrVerifier qrVerifier = new QrVerifier("test-secret", "tmc-key-v1", 30, 5, false);
		issuanceService = new QrTokenIssuanceService(
				employeeRepo,
				qrVerifier,
				Clock.fixed(FIXED_NOW, ZoneOffset.UTC));

		Employee active = new Employee();
		active.setId(UUID.randomUUID());
		active.setEmployeeCode("EMP001");
		active.setFullName("Nguyen Van An");
		active.setFactoryCode("Binh Duong");
		active.setActive(true);
		employeeRepo.save(active);

		Employee inactive = new Employee();
		inactive.setId(UUID.randomUUID());
		inactive.setEmployeeCode("EMP_OFF");
		inactive.setFullName("Inactive User");
		inactive.setFactoryCode("Binh Duong");
		inactive.setActive(false);
		employeeRepo.save(inactive);
	}

	@Test
	void issuesEdgeV1ByDefaultWithWholeSecondTtl() {
		IssuedQrToken token = issuanceService.issueToken("EMP001", QrTokenFormat.EDGE_V1);

		assertEquals("EMP001", token.employeeCode());
		assertEquals("Nguyen Van An", token.fullName());
		assertEquals("Binh Duong", token.factoryCode());
		assertEquals(QrTokenFormat.EDGE_V1, token.format());
		assertEquals("tmc-key-v1", token.keyId());
		assertEquals(30L, token.ttlSeconds());
		assertEquals(Instant.parse("2026-11-29T10:00:00Z"), token.issuedAt());
		assertEquals(Instant.parse("2026-11-29T10:00:30Z"), token.expiresAt());
		assertTrue(token.qrPayload().startsWith("v1|EMP001|"));
		assertTrue(token.jsonQrPayload().startsWith("{"));
	}

	@Test
	void issuesJsonWhenRequested() {
		IssuedQrToken token = issuanceService.issueToken("EMP001", QrTokenFormat.JSON);

		assertEquals(QrTokenFormat.JSON, token.format());
		assertEquals(token.jsonQrPayload(), token.qrPayload());
		assertTrue(token.qrPayload().contains("\"employeeId\":\"EMP001\""));
	}

	@Test
	void rejectsInactiveEmployee() {
		ConflictException ex = assertThrows(
				ConflictException.class,
				() -> issuanceService.issueToken("EMP_OFF", QrTokenFormat.EDGE_V1));
		assertTrue(ex.getMessage().contains("EMPLOYEE_INACTIVE"));
	}
}
