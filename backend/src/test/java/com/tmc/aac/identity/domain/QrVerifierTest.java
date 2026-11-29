package com.tmc.aac.identity.domain;

import com.tmc.aac.shared.exception.InvalidQrException;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class QrVerifierTest {

	private static final String SECRET = "test-hmac-secret";
	private static final String KEY_ID = "tmc-key-v1";
	private final QrVerifier verifier = new QrVerifier(SECRET, KEY_ID, 30, 5, false);

	@Test
	void generatesAndVerifiesValidDynamicQr() {
		Instant issuedAt = Instant.parse("2026-11-24T08:00:00Z");
		String payload = verifier.generateDynamicQrPayload("EMP001", issuedAt, "nonce-abc");

		ParsedQrToken parsed = verifier.parseAndValidate(payload, issuedAt.plusSeconds(15));
		assertEquals("EMP001", parsed.employeeCode());
		assertEquals("nonce-abc", parsed.nonce());
		assertEquals(issuedAt.toEpochMilli(), parsed.timestampMillis());
	}

	@Test
	void rejectsExpiredQrBeyondTtlAndClockSkew() {
		Instant issuedAt = Instant.parse("2026-11-24T08:00:00Z");
		String payload = verifier.generateDynamicQrPayload("EMP001", issuedAt, "nonce-exp");

		InvalidQrException ex = assertThrows(
				InvalidQrException.class,
				() -> verifier.parseAndValidate(payload, issuedAt.plusSeconds(36))
		);
		assertTrue(ex.getMessage().contains("QR_EXPIRED"));
	}

	@Test
	void rejectsTamperedSignature() {
		Instant issuedAt = Instant.parse("2026-11-24T08:00:00Z");
		String payload = verifier.generateDynamicQrPayload("EMP001", issuedAt, "nonce-1")
				.replace("EMP001", "EMP002");

		InvalidQrException ex = assertThrows(
				InvalidQrException.class,
				() -> verifier.parseAndValidate(payload, issuedAt.plusSeconds(2))
		);
		assertTrue(ex.getMessage().contains("QR_INVALID_SIGNATURE"));
	}

	@Test
	void rejectsStaticPlainTextQrWhenStrictModeEnabled() {
		InvalidQrException ex = assertThrows(
				InvalidQrException.class,
				() -> verifier.parseAndValidate("EMP001", Instant.now())
		);
		assertTrue(ex.getMessage().contains("INVALID_QR_FORMAT"));
	}

	@Test
	void generatesAndVerifiesEdgeV1TokenWithExact7Fields() {
		Instant issuedAt = Instant.parse("2026-11-29T10:00:00Z");
		String payload = verifier.generateEdgeV1QrPayload("EMP001", issuedAt, "edge-nonce-1");

		String[] fields = payload.split("\\|", -1);
		assertEquals(7, fields.length);
		assertEquals("v1", fields[0]);
		assertEquals("EMP001", fields[1]);
		assertEquals(Long.toString(issuedAt.getEpochSecond()), fields[2]);
		assertEquals(Long.toString(issuedAt.getEpochSecond() + 30L), fields[3]);
		assertEquals("edge-nonce-1", fields[4]);
		assertEquals(KEY_ID, fields[5]);
		assertFalse(fields[6].contains("="));

		ParsedQrToken parsed = verifier.parseAndValidate(payload, issuedAt.plusSeconds(10));
		assertEquals("EMP001", parsed.employeeCode());
		assertEquals("edge-nonce-1", parsed.nonce());
		assertEquals(issuedAt.getEpochSecond() * 1000L, parsed.timestampMillis());
	}

	@Test
	void rejectsExpiredEdgeV1Token() {
		Instant issuedAt = Instant.parse("2026-11-29T10:00:00Z");
		String payload = verifier.generateEdgeV1QrPayload("EMP001", issuedAt, "edge-nonce-exp");

		InvalidQrException ex = assertThrows(
				InvalidQrException.class,
				() -> verifier.parseAndValidate(payload, issuedAt.plusSeconds(35))
		);
		assertTrue(ex.getMessage().contains("QR_EXPIRED"));
	}

	@Test
	void rejectsTamperedEdgeV1Signature() {
		Instant issuedAt = Instant.parse("2026-11-29T10:00:00Z");
		String payload = verifier.generateEdgeV1QrPayload("EMP001", issuedAt, "edge-nonce-tamper")
				.replace("EMP001", "EMP002");

		InvalidQrException ex = assertThrows(
				InvalidQrException.class,
				() -> verifier.parseAndValidate(payload, issuedAt.plusSeconds(2))
		);
		assertTrue(ex.getMessage().contains("QR_INVALID_SIGNATURE"));
	}

	@Test
	void rejectsEdgeV1WithUnknownKeyId() {
		QrVerifier otherKeyVerifier = new QrVerifier(SECRET, "other-key", 30, 5, false);
		Instant issuedAt = Instant.parse("2026-11-29T10:00:00Z");
		String payload = otherKeyVerifier.generateEdgeV1QrPayload("EMP001", issuedAt, "edge-nonce-key");

		InvalidQrException ex = assertThrows(
				InvalidQrException.class,
				() -> verifier.parseAndValidate(payload, issuedAt.plusSeconds(2))
		);
		assertTrue(ex.getMessage().contains("QR_INVALID_SIGNATURE"));
	}
}
