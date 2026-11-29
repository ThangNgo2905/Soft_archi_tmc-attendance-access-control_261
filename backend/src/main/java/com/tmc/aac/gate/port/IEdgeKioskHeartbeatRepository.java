package com.tmc.aac.gate.port;

import com.tmc.aac.gate.domain.EdgeHeartbeat;

import java.util.List;

public interface IEdgeKioskHeartbeatRepository {

	EdgeHeartbeat save(EdgeHeartbeat heartbeat);

	List<EdgeHeartbeat> findAll();
}
