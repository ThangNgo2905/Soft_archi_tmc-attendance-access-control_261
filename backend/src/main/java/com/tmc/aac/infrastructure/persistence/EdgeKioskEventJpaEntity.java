package com.tmc.aac.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PostLoad;
import jakarta.persistence.PostPersist;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import org.springframework.data.domain.Persistable;

import java.time.Instant;

@Entity
@Table(name = "edge_kiosk_events")
public class EdgeKioskEventJpaEntity implements Persistable<String> {

	@Id
	@Column(name = "event_id", nullable = false, length = 100)
	private String eventId;

	@Column(name = "transaction_id", nullable = false, length = 100)
	private String transactionId;

	@Column(name = "sequence", nullable = false)
	private int sequence;

	@Column(name = "kiosk_id", nullable = false, length = 64)
	private String kioskId;

	@Column(name = "factory_id", nullable = false, length = 64)
	private String factoryId;

	@Column(name = "gate_id", nullable = false, length = 64)
	private String gateId;

	@Column(name = "employee_code", nullable = false, length = 100)
	private String employeeCode;

	@Column(name = "direction", nullable = false, length = 10)
	private String direction;

	@Column(name = "state", nullable = false, length = 32)
	private String state;

	@Column(name = "verification_mode", nullable = false, length = 32)
	private String verificationMode;

	@Column(name = "reason", nullable = false, length = 255)
	private String reason;

	@Column(name = "occurred_at", nullable = false)
	private Instant occurredAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	@Column(name = "received_at", nullable = false, updatable = false)
	private Instant receivedAt;

	@Transient
	private boolean newEntity = true;

	protected EdgeKioskEventJpaEntity() {
	}

	@Override
	public String getId() {
		return eventId;
	}

	@Override
	public boolean isNew() {
		return newEntity;
	}

	@PostLoad
	@PostPersist
	void markPersisted() {
		this.newEntity = false;
	}

	public String getEventId() {
		return eventId;
	}

	public void setEventId(String eventId) {
		this.eventId = eventId;
	}

	public String getTransactionId() {
		return transactionId;
	}

	public void setTransactionId(String transactionId) {
		this.transactionId = transactionId;
	}

	public int getSequence() {
		return sequence;
	}

	public void setSequence(int sequence) {
		this.sequence = sequence;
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

	public String getEmployeeCode() {
		return employeeCode;
	}

	public void setEmployeeCode(String employeeCode) {
		this.employeeCode = employeeCode;
	}

	public String getDirection() {
		return direction;
	}

	public void setDirection(String direction) {
		this.direction = direction;
	}

	public String getState() {
		return state;
	}

	public void setState(String state) {
		this.state = state;
	}

	public String getVerificationMode() {
		return verificationMode;
	}

	public void setVerificationMode(String verificationMode) {
		this.verificationMode = verificationMode;
	}

	public String getReason() {
		return reason;
	}

	public void setReason(String reason) {
		this.reason = reason;
	}

	public Instant getOccurredAt() {
		return occurredAt;
	}

	public void setOccurredAt(Instant occurredAt) {
		this.occurredAt = occurredAt;
	}

	public Instant getUpdatedAt() {
		return updatedAt;
	}

	public void setUpdatedAt(Instant updatedAt) {
		this.updatedAt = updatedAt;
	}

	public Instant getReceivedAt() {
		return receivedAt;
	}

	public void setReceivedAt(Instant receivedAt) {
		this.receivedAt = receivedAt;
	}
}
