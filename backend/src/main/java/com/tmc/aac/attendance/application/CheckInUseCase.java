package com.tmc.aac.attendance.application;

import com.tmc.aac.attendance.domain.AntiPassbackPolicy;
import com.tmc.aac.attendance.domain.AttendanceDirection;
import com.tmc.aac.attendance.domain.AttendanceEvent;
import com.tmc.aac.attendance.domain.AttendanceStatus;
import com.tmc.aac.attendance.domain.OfflineSyncTimestampPolicy;
import com.tmc.aac.attendance.domain.ScanCommand;
import com.tmc.aac.attendance.domain.ScanResult;
import com.tmc.aac.attendance.port.IAttendanceRepository;
import com.tmc.aac.gate.domain.GateDirection;
import com.tmc.aac.gate.domain.GateStation;
import com.tmc.aac.gate.port.IGateRepository;
import com.tmc.aac.gate.port.ITurnstileCommandPort;
import com.tmc.aac.identity.domain.Employee;
import com.tmc.aac.identity.domain.ParsedQrToken;
import com.tmc.aac.identity.domain.QrVerifier;
import com.tmc.aac.identity.port.IEmployeeRepository;
import com.tmc.aac.shared.exception.ConflictException;
import com.tmc.aac.shared.exception.ExternalServiceException;
import com.tmc.aac.shared.exception.ResourceNotFoundException;
import com.tmc.aac.shift.domain.ShiftPolicy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/**
 * Core attendance use case orchestrating dynamic QR verification, shift & anti-passback policies,
 * append-only persistence, and turnstile unlock commands.
 */
@Service
public class CheckInUseCase {

	private final IAttendanceRepository attendanceRepository;
	private final IEmployeeRepository employeeRepository;
	private final IGateRepository gateRepository;
	private final ITurnstileCommandPort turnstileCommandPort;
	private final QrVerifier qrVerifier;
	private final ShiftPolicy shiftPolicy;
	private final AntiPassbackPolicy antiPassbackPolicy;
	private final OfflineSyncTimestampPolicy offlineSyncTimestampPolicy;
	private final Clock clock;

	public CheckInUseCase(
			IAttendanceRepository attendanceRepository,
			IEmployeeRepository employeeRepository,
			IGateRepository gateRepository,
			ITurnstileCommandPort turnstileCommandPort,
			QrVerifier qrVerifier,
			ShiftPolicy shiftPolicy,
			AntiPassbackPolicy antiPassbackPolicy,
			OfflineSyncTimestampPolicy offlineSyncTimestampPolicy,
			Clock clock) {
		this.attendanceRepository = attendanceRepository;
		this.employeeRepository = employeeRepository;
		this.gateRepository = gateRepository;
		this.turnstileCommandPort = turnstileCommandPort;
		this.qrVerifier = qrVerifier;
		this.shiftPolicy = shiftPolicy;
		this.antiPassbackPolicy = antiPassbackPolicy;
		this.offlineSyncTimestampPolicy = offlineSyncTimestampPolicy;
		this.clock = clock;
	}

	@Transactional
	public ScanResult recordScan(ScanCommand command) {
		String transactionId = resolveTransactionId(command.transactionId());

		Optional<AttendanceEvent> existing = attendanceRepository.findByTransactionId(transactionId);
		if (existing.isPresent()) {
			return toScanResult(existing.get(), false);
		}

		boolean isOfflineSync = command.offlineSync();
		// Online scans are timed by the server clock; only offline sync may carry a client timestamp,
		// and that timestamp must fall inside the allowed offline window.
		Instant now = Instant.now(clock);
		Instant occurredAt = isOfflineSync
				? offlineSyncTimestampPolicy.validate(command.occurredAt(), now)
				: now;

		ParsedQrToken token = qrVerifier.parseAndValidate(command.qrPayload(), occurredAt);

		if (token.nonce() != null && attendanceRepository.existsByNonce(token.nonce())) {
			throw new ConflictException("REPLAY_NONCE_DETECTED: Dynamic QR token has already been used");
		}

		Employee employee = employeeRepository.findByEmployeeCode(token.employeeCode())
				.orElseThrow(() -> new ResourceNotFoundException("Employee", token.employeeCode()));
		if (!employee.isActive()) {
			throw new ConflictException("EMPLOYEE_INACTIVE: Employee is not active");
		}

		GateStation gate = gateRepository.findByCode(command.gateCode().trim())
				.orElseThrow(() -> new ResourceNotFoundException("GateStation", command.gateCode()));
		if (!gate.isActive()) {
			throw new ConflictException("GATE_INACTIVE: Gate station is not active");
		}

		AttendanceDirection direction = mapDirection(gate.getDirection());

		if (!isOfflineSync) {
			shiftPolicy.validate(occurredAt);
			antiPassbackPolicy.validate(
					attendanceRepository.findLatestByEmployeeId(employee.getId()),
					direction);
		}

		AttendanceEvent event = new AttendanceEvent();
		event.setId(UUID.randomUUID());
		event.setTransactionId(transactionId);
		event.setEmployeeId(employee.getId());
		event.setGateId(gate.getId());
		event.setDirection(direction);
		event.setNonce(token.nonce());
		event.setStatus(isOfflineSync ? AttendanceStatus.SYNCED_OFFLINE : AttendanceStatus.GRANTED);
		event.setOccurredAt(occurredAt);

		// Persist (and flush) first: a concurrent replay of the same nonce fails here on the UNIQUE
		// constraint, before the turnstile is touched. If unlocking fails afterwards, the exception
		// rolls back this transaction so no GRANTED row is left without an opened gate.
		AttendanceEvent saved = attendanceRepository.save(event);

		boolean turnstileOpened = false;
		if (!isOfflineSync) {
			turnstileOpened = unlockTurnstile(gate.getCode(), transactionId);
		}

		return new ScanResult(
				saved.getTransactionId(),
				employee.getEmployeeCode(),
				employee.getFullName(),
				gate.getCode(),
				gate.getFactoryCode(),
				saved.getDirection(),
				saved.getStatus(),
				turnstileOpened,
				saved.getOccurredAt()
		);
	}

	private boolean unlockTurnstile(String gateCode, String transactionId) {
		try {
			boolean unlocked = turnstileCommandPort.unlock(gateCode, transactionId);
			if (!unlocked) {
				throw new ExternalServiceException(
						"TURNSTILE_UNLOCK_REJECTED: Turnstile controller refused to unlock gate " + gateCode);
			}
			return true;
		} catch (ExternalServiceException ex) {
			throw ex;
		} catch (RuntimeException ex) {
			throw new ExternalServiceException(
					"TURNSTILE_UNREACHABLE: Failed to reach turnstile controller for gate " + gateCode);
		}
	}

	private ScanResult toScanResult(AttendanceEvent event, boolean turnstileOpened) {
		Employee employee = employeeRepository.findById(event.getEmployeeId()).orElse(null);
		GateStation gate = gateRepository.findById(event.getGateId()).orElse(null);
		return new ScanResult(
				event.getTransactionId(),
				employee != null ? employee.getEmployeeCode() : null,
				employee != null ? employee.getFullName() : null,
				gate != null ? gate.getCode() : null,
				gate != null ? gate.getFactoryCode() : null,
				event.getDirection(),
				event.getStatus() != null ? event.getStatus() : AttendanceStatus.GRANTED,
				turnstileOpened,
				event.getOccurredAt()
		);
	}

	private static AttendanceDirection mapDirection(GateDirection gateDirection) {
		return gateDirection == GateDirection.OUT ? AttendanceDirection.OUT : AttendanceDirection.IN;
	}

	private static String resolveTransactionId(String rawTransactionId) {
		if (rawTransactionId != null && !rawTransactionId.isBlank()) {
			return rawTransactionId.trim();
		}
		return UUID.randomUUID().toString();
	}
}
