package com.tmc.aac.gate.application;

import com.tmc.aac.gate.domain.GateStation;
import com.tmc.aac.gate.domain.TurnstileStatus;
import com.tmc.aac.gate.port.IGateRepository;
import com.tmc.aac.gate.port.ITurnstileCommandPort;
import com.tmc.aac.gate.port.ITurnstileStatusPort;
import com.tmc.aac.shared.exception.BadRequestException;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Application service owning gate directory queries and turnstile control/status operations.
 */
@Service
public class GateService {

	private final IGateRepository gateRepository;
	private final ITurnstileCommandPort turnstileCommandPort;
	private final ITurnstileStatusPort turnstileStatusPort;

	public GateService(
			IGateRepository gateRepository,
			ITurnstileCommandPort turnstileCommandPort,
			ITurnstileStatusPort turnstileStatusPort) {
		this.gateRepository = gateRepository;
		this.turnstileCommandPort = turnstileCommandPort;
		this.turnstileStatusPort = turnstileStatusPort;
	}

	public List<GateStation> listGates() {
		return gateRepository.findAll();
	}

	public boolean unlockGate(String gateId, String transactionId) {
		if (gateId == null || gateId.isBlank()) {
			throw new BadRequestException("GATE_ID_REQUIRED: gateId is required");
		}
		if (transactionId == null || transactionId.isBlank()) {
			throw new BadRequestException("TRANSACTION_ID_REQUIRED: transactionId is required");
		}
		return turnstileCommandPort.unlock(gateId.trim(), transactionId.trim());
	}

	public TurnstileStatus queryTurnstileStatus(String transactionId) {
		if (transactionId == null || transactionId.isBlank()) {
			throw new BadRequestException("TRANSACTION_ID_REQUIRED: transactionId is required");
		}
		return turnstileStatusPort.queryStatus(transactionId.trim());
	}
}
