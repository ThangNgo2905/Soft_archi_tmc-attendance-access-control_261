package com.tmc.aac.infrastructure.persistence;

import com.tmc.aac.attendance.domain.AttendanceEvent;
import com.tmc.aac.attendance.domain.AttendanceStatus;
import com.tmc.aac.attendance.port.IAttendanceRepository;
import com.tmc.aac.shared.exception.ConflictException;
import org.springframework.context.annotation.Primary;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Append-only PostgreSQL adapter implementing {@link IAttendanceRepository}.
 */
@Repository
@Primary
public class PostgresAttendanceRepository implements IAttendanceRepository {

	private final SpringDataAttendanceJpaRepository jpaRepository;

	public PostgresAttendanceRepository(SpringDataAttendanceJpaRepository jpaRepository) {
		this.jpaRepository = jpaRepository;
	}

	@Override
	public List<AttendanceEvent> findRecent(int limit) {
		int safeLimit = Math.min(Math.max(limit, 1), 500);
		return jpaRepository.findAllByOrderByOccurredAtDesc(PageRequest.of(0, safeLimit)).stream()
				.map(this::toDomain)
				.toList();
	}

	@Override
	public List<AttendanceEvent> findRecentByEmployeeId(UUID employeeId, int limit) {
		if (employeeId == null) {
			return List.of();
		}
		int safeLimit = Math.min(Math.max(limit, 1), 500);
		return jpaRepository.findByEmployeeIdOrderByOccurredAtDesc(employeeId, PageRequest.of(0, safeLimit)).stream()
				.map(this::toDomain)
				.toList();
	}

	@Override
	public AttendanceEvent save(AttendanceEvent event) {
		AttendanceEventJpaEntity entity = toEntity(event);
		try {
			AttendanceEventJpaEntity saved = jpaRepository.saveAndFlush(entity);
			return toDomain(saved);
		} catch (DataIntegrityViolationException ex) {
			throw new ConflictException("REPLAY_NONCE_DETECTED: QR token or transaction has already been used");
		}
	}

	@Override
	public boolean existsByNonce(String nonce) {
		return nonce != null && jpaRepository.existsByNonce(nonce);
	}

	@Override
	public Optional<AttendanceEvent> findByTransactionId(String transactionId) {
		if (transactionId == null) {
			return Optional.empty();
		}
		return jpaRepository.findByTransactionId(transactionId).map(this::toDomain);
	}

	@Override
	public Optional<AttendanceEvent> findLatestByEmployeeId(UUID employeeId) {
		if (employeeId == null) {
			return Optional.empty();
		}
		return jpaRepository.findFirstByEmployeeIdOrderByOccurredAtDesc(employeeId)
				.map(this::toDomain);
	}

	private AttendanceEvent toDomain(AttendanceEventJpaEntity entity) {
		AttendanceEvent domain = new AttendanceEvent();
		domain.setId(entity.getId());
		domain.setEmployeeId(entity.getEmployeeId());
		domain.setGateId(entity.getGateId());
		domain.setDirection(entity.getDirection());
		domain.setOccurredAt(entity.getOccurredAt());
		domain.setTransactionId(entity.getTransactionId());
		domain.setNonce(entity.getNonce());
		domain.setStatus(entity.getStatus());
		return domain;
	}

	private AttendanceEventJpaEntity toEntity(AttendanceEvent domain) {
		AttendanceEventJpaEntity entity = new AttendanceEventJpaEntity();
		entity.setId(domain.getId() != null ? domain.getId() : UUID.randomUUID());
		entity.setTransactionId(domain.getTransactionId());
		entity.setEmployeeId(domain.getEmployeeId());
		entity.setGateId(domain.getGateId());
		entity.setDirection(domain.getDirection());
		entity.setNonce(domain.getNonce());
		entity.setStatus(domain.getStatus() != null ? domain.getStatus() : AttendanceStatus.GRANTED);
		entity.setOccurredAt(domain.getOccurredAt() != null ? domain.getOccurredAt() : Instant.now());
		entity.setCreatedAt(Instant.now());
		return entity;
	}
}
