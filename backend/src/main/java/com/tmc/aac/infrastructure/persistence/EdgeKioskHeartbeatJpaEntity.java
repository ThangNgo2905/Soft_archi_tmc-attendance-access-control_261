package com.tmc.aac.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "edge_kiosk_heartbeats")
public class EdgeKioskHeartbeatJpaEntity {

	@Id
	@Column(name = "kiosk_id", nullable = false, length = 64)
	private String kioskId;

	@Column(name = "factory_id", nullable = false, length = 64)
	private String factoryId;

	@Column(name = "gate_id", nullable = false, length = 64)
	private String gateId;

	@Column(name = "direction", nullable = false, length = 10)
	private String direction;

	@Column(name = "pending_events", nullable = false)
	private int pendingEvents;

	@Column(name = "last_heartbeat_at", nullable = false)
	private Instant lastHeartbeatAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	protected EdgeKioskHeartbeatJpaEntity() {
	}

	public String getKioskId() {
		return kioskId;
	}

	public void setKioskId(String kioskId) {
		this.kioskId = kioskId;
	}

	public String getFactoryId() {
		return factoryId;
	}

	public void setFactoryId(String factoryId) {
		this.factoryId = factoryId;
	}

	public String getGateId() {
		return gateId;
	}

	public void setGateId(String gateId) {
		this.gateId = gateId;
	}

	public String getDirection() {
		return direction;
	}

	public void setDirection(String direction) {
		this.direction = direction;
	}

	public int getPendingEvents() {
		return pendingEvents;
	}

	public void setPendingEvents(int pendingEvents) {
		this.pendingEvents = pendingEvents;
	}

	public Instant getLastHeartbeatAt() {
		return lastHeartbeatAt;
	}

	public void setLastHeartbeatAt(Instant lastHeartbeatAt) {
		this.lastHeartbeatAt = lastHeartbeatAt;
	}

	public Instant getUpdatedAt() {
		return updatedAt;
	}

	public void setUpdatedAt(Instant updatedAt) {
		this.updatedAt = updatedAt;
	}
}
