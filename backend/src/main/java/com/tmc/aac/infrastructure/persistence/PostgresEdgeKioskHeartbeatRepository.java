package com.tmc.aac.infrastructure.persistence;

import com.tmc.aac.gate.domain.EdgeHeartbeat;
import com.tmc.aac.gate.port.IEdgeKioskHeartbeatRepository;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;

@Repository
@Primary
public class PostgresEdgeKioskHeartbeatRepository implements IEdgeKioskHeartbeatRepository {

	private final SpringDataEdgeKioskHeartbeatJpaRepository jpaRepository;

	public PostgresEdgeKioskHeartbeatRepository(SpringDataEdgeKioskHeartbeatJpaRepository jpaRepository) {
		this.jpaRepository = jpaRepository;
	}

	@Override
	public EdgeHeartbeat save(EdgeHeartbeat heartbeat) {
		EdgeKioskHeartbeatJpaEntity entity = jpaRepository.findById(heartbeat.kioskId())
				.orElseGet(EdgeKioskHeartbeatJpaEntity::new);
		entity.setKioskId(heartbeat.kioskId());
		entity.setFactoryId(heartbeat.factoryId());
		entity.setGateId(heartbeat.gateId());
		entity.setDirection(heartbeat.direction());
		entity.setPendingEvents(heartbeat.pendingEvents());
		entity.setLastHeartbeatAt(heartbeat.at());
		entity.setUpdatedAt(Instant.now());
		EdgeKioskHeartbeatJpaEntity saved = jpaRepository.saveAndFlush(entity);
		return toDomain(saved);
	}

	@Override
	public List<EdgeHeartbeat> findAll() {
		return jpaRepository.findAllByOrderByKioskIdAsc().stream()
				.map(this::toDomain)
				.toList();
	}

	private EdgeHeartbeat toDomain(EdgeKioskHeartbeatJpaEntity entity) {
		return new EdgeHeartbeat(
				entity.getKioskId(),
				entity.getFactoryId(),
				entity.getGateId(),
				entity.getDirection(),
				entity.getPendingEvents(),
				entity.getLastHeartbeatAt()
		);
	}
}
