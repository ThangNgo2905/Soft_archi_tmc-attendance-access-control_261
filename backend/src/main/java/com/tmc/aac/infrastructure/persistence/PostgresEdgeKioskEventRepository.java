package com.tmc.aac.infrastructure.persistence;

import com.tmc.aac.attendance.domain.EdgeAttendanceEvent;
import com.tmc.aac.attendance.port.IEdgeKioskEventRepository;
import com.tmc.aac.shared.exception.ConflictException;
import org.springframework.context.annotation.Primary;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Repository
@Primary
public class PostgresEdgeKioskEventRepository implements IEdgeKioskEventRepository {

	private final SpringDataEdgeKioskEventJpaRepository jpaRepository;

	public PostgresEdgeKioskEventRepository(SpringDataEdgeKioskEventJpaRepository jpaRepository) {
		this.jpaRepository = jpaRepository;
	}

	@Override
	public Optional<EdgeAttendanceEvent> findByEventId(String eventId) {
		if (eventId == null) {
			return Optional.empty();
		}
		return jpaRepository.findById(eventId).map(this::toDomain);
	}

	@Override
	public Optional<EdgeAttendanceEvent> findByTransactionIdAndSequence(String transactionId, int sequence) {
		if (transactionId == null) {
			return Optional.empty();
		}
		return jpaRepository.findByTransactionIdAndSequence(transactionId, sequence).map(this::toDomain);
	}

	@Override
	public EdgeAttendanceEvent save(EdgeAttendanceEvent event) {
		EdgeKioskEventJpaEntity entity = toEntity(event);
		try {
			EdgeKioskEventJpaEntity saved = jpaRepository.saveAndFlush(entity);
			return toDomain(saved);
		} catch (DataIntegrityViolationException ex) {
			throw new ConflictException("EVENT_CONFLICT: Edge event id or (transactionId, sequence) already exists");
		}
	}

	@Override
	public List<EdgeAttendanceEvent> findRecent(int limit) {
		int safeLimit = Math.min(Math.max(limit, 1), 500);
		return jpaRepository.findAllByOrderByOccurredAtDesc(PageRequest.of(0, safeLimit)).stream()
				.map(this::toDomain)
				.toList();
	}

	private EdgeAttendanceEvent toDomain(EdgeKioskEventJpaEntity entity) {
		return new EdgeAttendanceEvent(
				entity.getEventId(),
				entity.getTransactionId(),
				entity.getSequence(),
				entity.getKioskId(),
				entity.getFactoryId(),
				entity.getGateId(),
				entity.getEmployeeCode(),
				entity.getDirection(),
				entity.getState(),
				entity.getVerificationMode(),
				entity.getReason(),
				entity.getOccurredAt(),
				entity.getUpdatedAt()
		);
	}

	private EdgeKioskEventJpaEntity toEntity(EdgeAttendanceEvent domain) {
		EdgeKioskEventJpaEntity entity = new EdgeKioskEventJpaEntity();
		entity.setEventId(domain.eventId());
		entity.setTransactionId(domain.transactionId());
		entity.setSequence(domain.sequence());
		entity.setKioskId(domain.kioskId());
		entity.setFactoryId(domain.factoryId());
		entity.setGateId(domain.gateId());
		entity.setEmployeeCode(domain.employeeId());
		entity.setDirection(domain.direction());
		entity.setState(domain.state());
		entity.setVerificationMode(domain.verificationMode());
		entity.setReason(domain.reason());
		entity.setOccurredAt(domain.occurredAt());
		entity.setUpdatedAt(domain.updatedAt());
		entity.setReceivedAt(Instant.now());
		return entity;
	}
}
