package com.tmc.aac.infrastructure.persistence;

import com.tmc.aac.gate.domain.EdgeHeartbeat;
import com.tmc.aac.gate.port.IEdgeKioskHeartbeatRepository;
import org.springframework.stereotype.Repository;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Repository
public class InMemoryEdgeKioskHeartbeatRepository implements IEdgeKioskHeartbeatRepository {

	private final Map<String, EdgeHeartbeat> store = new ConcurrentHashMap<>();

	@Override
	public EdgeHeartbeat save(EdgeHeartbeat heartbeat) {
		store.put(heartbeat.kioskId(), heartbeat);
		return heartbeat;
	}

	@Override
	public List<EdgeHeartbeat> findAll() {
		return store.values().stream()
				.sorted(Comparator.comparing(EdgeHeartbeat::kioskId))
				.toList();
	}
}
