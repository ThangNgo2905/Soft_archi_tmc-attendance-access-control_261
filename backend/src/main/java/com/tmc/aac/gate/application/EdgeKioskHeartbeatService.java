package com.tmc.aac.gate.application;

import com.tmc.aac.gate.domain.EdgeHeartbeat;
import com.tmc.aac.gate.port.IEdgeKioskHeartbeatRepository;
import com.tmc.aac.shared.exception.BadRequestException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Application service managing Edge Kiosk lane heartbeat registration and status inspection.
 */
@Service
public class EdgeKioskHeartbeatService {

	private final IEdgeKioskHeartbeatRepository heartbeatRepository;

	public EdgeKioskHeartbeatService(IEdgeKioskHeartbeatRepository heartbeatRepository) {
		this.heartbeatRepository = heartbeatRepository;
	}

	@Transactional
	public void recordHeartbeat(EdgeHeartbeat heartbeat) {
		if (heartbeat == null
				|| isBlank(heartbeat.kioskId())
				|| isBlank(heartbeat.factoryId())
				|| isBlank(heartbeat.gateId())
				|| !isValidDirection(heartbeat.direction())
				|| heartbeat.pendingEvents() < 0
				|| heartbeat.at() == null) {
			throw new BadRequestException("INVALID_HEARTBEAT: Invalid Edge Kiosk heartbeat payload");
		}
		heartbeatRepository.save(heartbeat);
	}

	@Transactional(readOnly = true)
	public List<EdgeHeartbeat> listKiosks() {
		return heartbeatRepository.findAll();
	}

	private static boolean isValidDirection(String direction) {
		return "IN".equals(direction) || "OUT".equals(direction);
	}

	private static boolean isBlank(String value) {
		return value == null || value.isBlank();
	}
}
