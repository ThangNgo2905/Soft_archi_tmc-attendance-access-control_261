package com.tmc.aac.attendance.domain;

import java.time.Instant;

/**
 * Pure domain command for recording an online or offline-synced attendance scan.
 */
public record ScanCommand(
		String qrPayload,
		String gateCode,
		String transactionId,
		Instant occurredAt,
		boolean offlineSync
) {

	public ScanCommand(String qrPayload, String gateCode) {
		this(qrPayload, gateCode, null, null, false);
	}
}
