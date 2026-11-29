package com.tmc.aac.attendance.application;

import com.tmc.aac.attendance.domain.AntiPassbackPolicy;
import com.tmc.aac.attendance.domain.AttendanceDirection;
import com.tmc.aac.attendance.domain.AttendanceEvent;
import com.tmc.aac.attendance.domain.AttendanceStatus;
import com.tmc.aac.attendance.domain.OfflineSyncTimestampPolicy;
import com.tmc.aac.attendance.domain.ScanCommand;
import com.tmc.aac.attendance.domain.ScanResult;
import com.tmc.aac.gate.domain.GateDirection;
import com.tmc.aac.gate.domain.GateStation;
import com.tmc.aac.gate.port.ITurnstileCommandPort;
import com.tmc.aac.identity.domain.Employee;
import com.tmc.aac.identity.domain.QrVerifier;
import com.tmc.aac.infrastructure.persistence.InMemoryAttendanceRepository;
import com.tmc.aac.infrastructure.persistence.InMemoryEmployeeRepository;
import com.tmc.aac.infrastructure.persistence.InMemoryGateRepository;
import com.tmc.aac.shared.exception.BadRequestException;
import com.tmc.aac.shared.exception.ConflictException;
import com.tmc.aac.shared.exception.ExternalServiceException;
import com.tmc.aac.shared.exception.InvalidQrException;
import com.tmc.aac.shift.domain.ShiftPolicy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CheckInUseCaseTest {

	private static final Instant FIXED_NOW = Instant.parse("2026-11-24T08:00:00Z");

	private InMemoryAttendanceRepository attendanceRepo;
	private InMemoryEmployeeRepository employeeRepo;
	private InMemoryGateRepository gateRepo;
	private StubTurnstileCommandPort turnstileCommandPort;
	private QrVerifier qrVerifier;
	private CheckInUseCase checkInUseCase;

	@BeforeEach
	void setUp() {
		attendanceRepo = new InMemoryAttendanceRepository();
		employeeRepo = new InMemoryEmployeeRepository();
		gateRepo = new InMemoryGateRepository();
		turnstileCommandPort = new StubTurnstileCommandPort();
		qrVerifier = new QrVerifier("unit-test-secret", "tmc-key-v1", 30, 5, false);

		Employee emp = new Employee();
		emp.setId(UUID.randomUUID());
		emp.setEmployeeCode("EMP001");
		emp.setFullName("Nguyen Van An");
		emp.setFactoryCode("Binh Duong");
		emp.setActive(true);
		employeeRepo.save(emp);

		GateStation gateInA = new GateStation();
		gateInA.setId(UUID.randomUUID());
		gateInA.setCode("GATE_BD_IN_01");
		gateInA.setName("Cong Vao 01");
		gateInA.setFactoryCode("Binh Duong");
		gateInA.setDirection(GateDirection.IN);
		gateInA.setActive(true);
		gateRepo.save(gateInA);

		GateStation gateInB = new GateStation();
		gateInB.setId(UUID.randomUUID());
		gateInB.setCode("GATE_BD_IN_02");
		gateInB.setName("Cong Vao 02");
		gateInB.setFactoryCode("Binh Duong");
		gateInB.setDirection(GateDirection.IN);
		gateInB.setActive(true);
		gateRepo.save(gateInB);

		GateStation gateOut = new GateStation();
		gateOut.setId(UUID.randomUUID());
		gateOut.setCode("GATE_BD_OUT_01");
		gateOut.setName("Cong Ra 01");
		gateOut.setFactoryCode("Binh Duong");
		gateOut.setDirection(GateDirection.OUT);
		gateOut.setActive(true);
		gateRepo.save(gateOut);

		checkInUseCase = newUseCase(attendanceRepo, new ShiftPolicy(LocalTime.MIN, LocalTime.MAX, ZoneOffset.UTC));
	}

	private CheckInUseCase newUseCase(InMemoryAttendanceRepository repo, ShiftPolicy shiftPolicy) {
		return new CheckInUseCase(
				repo,
				employeeRepo,
				gateRepo,
				turnstileCommandPort,
				qrVerifier,
				shiftPolicy,
				new AntiPassbackPolicy(true),
				new OfflineSyncTimestampPolicy(Duration.ofHours(24), Duration.ofSeconds(5)),
				Clock.fixed(FIXED_NOW, ZoneOffset.UTC)
		);
	}

	@Test
	void recordScanUnlocksTurnstileAndPersistsEvent() {
		String qr = qrVerifier.generateDynamicQrPayload("EMP001", FIXED_NOW, "nonce-1");

		ScanResult result = checkInUseCase.recordScan(new ScanCommand(qr, "GATE_BD_IN_01"));

		assertEquals("EMP001", result.employeeCode());
		assertEquals("GATE_BD_IN_01", result.gateCode());
		assertEquals(AttendanceDirection.IN, result.direction());
		assertEquals(AttendanceStatus.GRANTED, result.status());
		assertTrue(result.turnstileOpened());
		assertEquals(1, turnstileCommandPort.calls.size());
		assertEquals(1, attendanceRepo.findRecent(10).size());
	}

	@Test
	void recordScanAcceptsEdgeV1QrTokenEndToEnd() {
		String edgeQr = qrVerifier.generateEdgeV1QrPayload("EMP001", FIXED_NOW, "edge-nonce-1");

		ScanResult result = checkInUseCase.recordScan(new ScanCommand(edgeQr, "GATE_BD_IN_01"));

		assertEquals("EMP001", result.employeeCode());
		assertEquals("GATE_BD_IN_01", result.gateCode());
		assertEquals(AttendanceDirection.IN, result.direction());
		assertEquals(AttendanceStatus.GRANTED, result.status());
		assertTrue(result.turnstileOpened());
		assertEquals(1, attendanceRepo.findRecent(10).size());
	}

	@Test
	void rejectsOnlineScanOutsideShiftWithoutUnlocking() {
		CheckInUseCase narrowShiftUseCase = newUseCase(
				attendanceRepo,
				new ShiftPolicy(LocalTime.of(9, 0), LocalTime.of(17, 0), ZoneOffset.UTC));
		String qr = qrVerifier.generateEdgeV1QrPayload("EMP001", FIXED_NOW, "nonce-outside-shift");

		ConflictException ex = assertThrows(
				ConflictException.class,
				() -> narrowShiftUseCase.recordScan(new ScanCommand(qr, "GATE_BD_IN_01"))
		);
		assertTrue(ex.getMessage().contains("OUTSIDE_SHIFT"));
		assertEquals(0, turnstileCommandPort.calls.size());
		assertEquals(0, attendanceRepo.findRecent(10).size());
	}

	@Test
	void rejectsReplayAttackWithSameNonce() {
		String qr = qrVerifier.generateDynamicQrPayload("EMP001", FIXED_NOW, "nonce-replay");
		checkInUseCase.recordScan(new ScanCommand(qr, "GATE_BD_IN_01"));

		ConflictException ex = assertThrows(
				ConflictException.class,
				() -> checkInUseCase.recordScan(new ScanCommand(qr, "GATE_BD_OUT_01"))
		);
		assertTrue(ex.getMessage().contains("REPLAY_NONCE_DETECTED"));
		assertEquals(1, turnstileCommandPort.calls.size());
	}

	@Test
	void enforcesAntiPassbackAndAllowsValidExit() {
		String qrIn = qrVerifier.generateDynamicQrPayload("EMP001", FIXED_NOW, "nonce-in");
		checkInUseCase.recordScan(new ScanCommand(qrIn, "GATE_BD_IN_01"));

		String qrSecondIn = qrVerifier.generateDynamicQrPayload("EMP001", FIXED_NOW, "nonce-in-2");
		ConflictException ex = assertThrows(
				ConflictException.class,
				() -> checkInUseCase.recordScan(new ScanCommand(qrSecondIn, "GATE_BD_IN_02"))
		);
		assertTrue(ex.getMessage().contains("ANTI_PASSBACK_VIOLATION"));

		String qrOut = qrVerifier.generateDynamicQrPayload("EMP001", FIXED_NOW, "nonce-out");
		ScanResult outResult = checkInUseCase.recordScan(new ScanCommand(qrOut, "GATE_BD_OUT_01"));
		assertEquals(AttendanceDirection.OUT, outResult.direction());
		assertEquals(2, attendanceRepo.findRecent(10).size());
	}

	@Test
	void persistsBeforeUnlockingSoTurnstileFailureRollsBack() throws NoSuchMethodException {
		turnstileCommandPort.shouldSucceed = false;
		turnstileCommandPort.repoToInspect = attendanceRepo;
		String qr = qrVerifier.generateDynamicQrPayload("EMP001", FIXED_NOW, "nonce-fail");

		assertThrows(
				ExternalServiceException.class,
				() -> checkInUseCase.recordScan(new ScanCommand(qr, "GATE_BD_IN_01"))
		);
		assertEquals(1, turnstileCommandPort.persistedCountAtUnlock);
		Transactional tx = CheckInUseCase.class
				.getMethod("recordScan", ScanCommand.class)
				.getAnnotation(Transactional.class);
		assertNotNull(tx);
	}

	@Test
	void concurrentReplayFailsOnSaveWithoutSecondUnlock() {
		InMemoryAttendanceRepository racyRepo = new InMemoryAttendanceRepository() {
			@Override
			public boolean existsByNonce(String nonce) {
				return false;
			}
		};
		CheckInUseCase racyUseCase = newUseCase(racyRepo, new ShiftPolicy(LocalTime.MIN, LocalTime.MAX, ZoneOffset.UTC));
		String qr = qrVerifier.generateDynamicQrPayload("EMP001", FIXED_NOW, "nonce-race");

		racyUseCase.recordScan(new ScanCommand(qr, "GATE_BD_IN_01"));
		ConflictException ex = assertThrows(
				ConflictException.class,
				() -> racyUseCase.recordScan(new ScanCommand(qr, "GATE_BD_OUT_01"))
		);
		assertTrue(ex.getMessage().contains("REPLAY_NONCE_DETECTED"));
		assertEquals(1, turnstileCommandPort.calls.size());
	}

	@Test
	void onlineScanUsesServerClockNotClientTimestamp() {
		Instant old = FIXED_NOW.minusSeconds(600);
		String qr = qrVerifier.generateDynamicQrPayload("EMP001", old, "nonce-old");

		assertThrows(
				InvalidQrException.class,
				() -> checkInUseCase.recordScan(new ScanCommand(qr, "GATE_BD_IN_01", "tx-old", old, false))
		);
		assertEquals(0, turnstileCommandPort.calls.size());
	}

	@Test
	void offlineSyncRejectsTooOldTimestamp() {
		Instant tooOld = FIXED_NOW.minus(Duration.ofHours(25));
		String qr = qrVerifier.generateDynamicQrPayload("EMP001", tooOld, "nonce-too-old");

		BadRequestException ex = assertThrows(
				BadRequestException.class,
				() -> checkInUseCase.recordScan(new ScanCommand(qr, "GATE_BD_IN_01", "tx-too-old", tooOld, true))
		);
		assertTrue(ex.getMessage().contains("OFFLINE_SYNC_TOO_OLD"));
		assertEquals(0, attendanceRepo.findRecent(10).size());
	}

	@Test
	void offlineSyncRejectsFutureTimestamp() {
		Instant future = FIXED_NOW.plusSeconds(60);
		String qr = qrVerifier.generateDynamicQrPayload("EMP001", future, "nonce-future");

		BadRequestException ex = assertThrows(
				BadRequestException.class,
				() -> checkInUseCase.recordScan(new ScanCommand(qr, "GATE_BD_IN_01", "tx-future", future, true))
		);
		assertTrue(ex.getMessage().contains("OFFLINE_SYNC_FUTURE_TIMESTAMP"));
	}

	@Test
	void offlineSyncRequiresTimestamp() {
		String qr = qrVerifier.generateDynamicQrPayload("EMP001", FIXED_NOW, "nonce-no-ts");

		BadRequestException ex = assertThrows(
				BadRequestException.class,
				() -> checkInUseCase.recordScan(new ScanCommand(qr, "GATE_BD_IN_01", "tx-no-ts", null, true))
		);
		assertTrue(ex.getMessage().contains("OFFLINE_SYNC_TIMESTAMP_REQUIRED"));
	}

	@Test
	void syncsOfflineScanIdempotentlyWithoutReunlockingTurnstile() {
		Instant offlineScannedAt = FIXED_NOW.minusSeconds(600);
		String qr = qrVerifier.generateDynamicQrPayload("EMP001", offlineScannedAt, "nonce-offline");
		ScanCommand syncReq = new ScanCommand(qr, "GATE_BD_IN_01", "tx-offline-1", offlineScannedAt, true);

		ScanResult first = checkInUseCase.recordScan(syncReq);
		ScanResult duplicate = checkInUseCase.recordScan(syncReq);

		assertEquals("tx-offline-1", first.transactionId());
		assertEquals("tx-offline-1", duplicate.transactionId());
		assertFalse(first.turnstileOpened());
		assertEquals(AttendanceStatus.SYNCED_OFFLINE, first.status());
		assertEquals(0, turnstileCommandPort.calls.size());
		assertEquals(1, attendanceRepo.findRecent(10).size());
	}

	private static class StubTurnstileCommandPort implements ITurnstileCommandPort {
		boolean shouldSucceed = true;
		final List<String> calls = new ArrayList<>();
		InMemoryAttendanceRepository repoToInspect;
		int persistedCountAtUnlock = -1;

		@Override
		public boolean unlock(String gateId, String transactionId) {
			calls.add(gateId + ":" + transactionId);
			if (repoToInspect != null) {
				List<AttendanceEvent> persisted = repoToInspect.findRecent(10);
				persistedCountAtUnlock = persisted.size();
			}
			return shouldSucceed;
		}
	}
}
