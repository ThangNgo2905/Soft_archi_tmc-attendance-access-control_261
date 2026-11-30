package com.tmc.aac.identity.application;

import com.tmc.aac.identity.domain.Employee;
import com.tmc.aac.identity.domain.IssuedQrToken;
import com.tmc.aac.identity.domain.QrTokenFormat;
import com.tmc.aac.identity.domain.QrVerifier;
import com.tmc.aac.identity.port.IEmployeeRepository;
import com.tmc.aac.shared.exception.BadRequestException;
import com.tmc.aac.shared.exception.ConflictException;
import com.tmc.aac.shared.exception.ResourceNotFoundException;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

/**
 * Application service dedicated to issuing short-lived HMAC-signed Dynamic QR tokens.
 */
@Service
public class QrTokenIssuanceService {

	private final IEmployeeRepository employeeRepository;
	private final QrVerifier qrVerifier;
	private final Clock clock;

	public QrTokenIssuanceService(
			IEmployeeRepository employeeRepository,
			QrVerifier qrVerifier,
			Clock clock) {
		this.employeeRepository = employeeRepository;
		this.qrVerifier = qrVerifier;
		this.clock = clock;
	}

	public IssuedQrToken issueToken(String employeeCode, QrTokenFormat format) {
		if (employeeCode == null || employeeCode.isBlank()) {
			throw new BadRequestException("EMPLOYEE_CODE_REQUIRED: employeeCode is required");
		}

		Employee employee = employeeRepository.findByEmployeeCode(employeeCode.trim())
				.orElseThrow(() -> new ResourceNotFoundException("Employee", employeeCode));
		if (!employee.isActive()) {
			throw new ConflictException("EMPLOYEE_INACTIVE: Employee is not active");
		}

		Instant now = Instant.now(clock).truncatedTo(ChronoUnit.SECONDS);
		String nonce = UUID.randomUUID().toString();
		String edgeV1Payload = qrVerifier.generateEdgeV1QrPayload(employee.getEmployeeCode(), now, nonce);
		String jsonPayload = qrVerifier.generateDynamicQrPayload(employee.getEmployeeCode(), now, nonce);

		QrTokenFormat effectiveFormat = format != null ? format : QrTokenFormat.EDGE_V1;
		String primaryPayload = effectiveFormat == QrTokenFormat.JSON ? jsonPayload : edgeV1Payload;
		long effectiveTtl = effectiveFormat == QrTokenFormat.EDGE_V1
				? Math.min(qrVerifier.getTtlSeconds(), 30L)
				: qrVerifier.getTtlSeconds();

		return new IssuedQrToken(
				employee.getEmployeeCode(),
				employee.getFullName(),
				employee.getFactoryCode(),
				primaryPayload,
				jsonPayload,
				effectiveFormat,
				qrVerifier.getKeyId(),
				now,
				now.plusSeconds(effectiveTtl),
				effectiveTtl
		);
	}
}
