package com.tmc.aac.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SpringDataEdgeKioskHeartbeatJpaRepository extends JpaRepository<EdgeKioskHeartbeatJpaEntity, String> {

	List<EdgeKioskHeartbeatJpaEntity> findAllByOrderByKioskIdAsc();
}
