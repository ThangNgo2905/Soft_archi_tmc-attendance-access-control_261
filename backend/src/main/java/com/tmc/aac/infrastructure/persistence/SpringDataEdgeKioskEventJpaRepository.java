package com.tmc.aac.infrastructure.persistence;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SpringDataEdgeKioskEventJpaRepository extends JpaRepository<EdgeKioskEventJpaEntity, String> {

	Optional<EdgeKioskEventJpaEntity> findByTransactionIdAndSequence(String transactionId, int sequence);

	List<EdgeKioskEventJpaEntity> findAllByOrderByOccurredAtDesc(Pageable pageable);
}
