package com.tmc.aac.identity.domain;

import java.time.Instant;

/**
 * Issued dynamic QR token metadata returned to employee clients (e.g., Web Portal /my-qr).
 */
public record IssuedQrToken(
		String employeeCode,
		String fullName,
		String factoryCode,
		String qrPayload,
		String jsonQrPayload,
		QrTokenFormat format,
		String keyId,
		Instant issuedAt,
		Instant expiresAt,
		long ttlSeconds
) {
}
