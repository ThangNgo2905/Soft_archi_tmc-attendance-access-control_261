package com.tmc.aac.identity.domain;

import com.tmc.aac.shared.exception.InvalidQrException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Pure domain service for generating, parsing, and verifying HMAC-SHA256 Dynamic QR tokens
 * in both Edge v1 pipe-delimited format and canonical JSON format.
 */
public class QrVerifier {

	private static final Pattern PLAIN_CODE_PATTERN = Pattern.compile("^[A-Za-z0-9_.-]{2,64}$");
	private static final Pattern EDGE_ID_PATTERN = Pattern.compile("^[A-Za-z0-9_-]{1,100}$");
	private static final ObjectMapper JSON_MAPPER = JsonMapper.builder().build();

	private final String hmacSecret;
	private final String keyId;
	private final long ttlSeconds;
	private final long ttlMillis;
	private final long clockSkewSeconds;
	private final long clockSkewMillis;
	private final boolean allowUnsignedDev;

	public QrVerifier(
			String hmacSecret,
			long ttlSeconds,
			long clockSkewSeconds,
			boolean allowUnsignedDev) {
		this(hmacSecret, "tmc-key-v1", ttlSeconds, clockSkewSeconds, allowUnsignedDev);
	}

	public QrVerifier(
			String hmacSecret,
			String keyId,
			long ttlSeconds,
			long clockSkewSeconds,
			boolean allowUnsignedDev) {
		this.hmacSecret = hmacSecret != null ? hmacSecret : "";
		this.keyId = (keyId != null && !keyId.isBlank()) ? keyId.trim() : "tmc-key-v1";
		this.ttlSeconds = Math.max(ttlSeconds, 1L);
		this.ttlMillis = this.ttlSeconds * 1000L;
		this.clockSkewSeconds = Math.max(clockSkewSeconds, 0L);
		this.clockSkewMillis = this.clockSkewSeconds * 1000L;
		this.allowUnsignedDev = allowUnsignedDev;
	}

	public String getKeyId() {
		return keyId;
	}

	public long getTtlSeconds() {
		return ttlSeconds;
	}

	public ParsedQrToken parseAndValidate(String rawPayload, Instant referenceTime) {
		if (rawPayload == null || rawPayload.isBlank()) {
			throw new InvalidQrException("INVALID_QR_FORMAT: QR payload must not be blank");
		}

		String trimmed = rawPayload.trim();
		if (trimmed.startsWith("v1|")) {
			return parseAndValidateEdgeV1(trimmed, referenceTime);
		}

		ParsedQrToken parsed = parseJsonOrDevToken(trimmed);
		validateJsonTimestamp(parsed, referenceTime);
		validateJsonSignature(parsed);
		return parsed;
	}

	public String generateEdgeV1QrPayload(String employeeCode, Instant issuedAt, String nonce) {
		long issuedAtSec = issuedAt.getEpochSecond();
		long effectiveTtl = Math.min(ttlSeconds, 30L);
		long expiresAtSec = issuedAtSec + effectiveTtl;
		String unsigned = String.join("|",
				"v1",
				employeeCode,
				Long.toString(issuedAtSec),
				Long.toString(expiresAtSec),
				nonce,
				keyId);
		String signature = Base64.getUrlEncoder().withoutPadding().encodeToString(hmacBytes(unsigned));
		return unsigned + "|" + signature;
	}

	public String generateDynamicQrPayload(String employeeCode, Instant issuedAt, String nonce) {
		long timestamp = issuedAt.toEpochMilli();
		String signature = computeHmacHex(employeeCode, timestamp, nonce);
		Map<String, Object> payload = new LinkedHashMap<>();
		payload.put("employeeId", employeeCode);
		payload.put("timestamp", timestamp);
		payload.put("nonce", nonce);
		payload.put("signature", signature);
		return JSON_MAPPER.writeValueAsString(payload);
	}

	public String computeHmacHex(String employeeCode, long timestampMillis, String nonce) {
		String message = employeeCode + ":" + timestampMillis + ":" + nonce;
		return HexFormat.of().formatHex(hmacBytes(message));
	}

	private byte[] hmacBytes(String message) {
		try {
			Mac mac = Mac.getInstance("HmacSHA256");
			SecretKeySpec keySpec = new SecretKeySpec(
					hmacSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
			mac.init(keySpec);
			return mac.doFinal(message.getBytes(StandardCharsets.UTF_8));
		} catch (GeneralSecurityException ex) {
			throw new IllegalStateException("Failed to compute QR HMAC-SHA256", ex);
		}
	}

	private ParsedQrToken parseAndValidateEdgeV1(String trimmed, Instant referenceTime) {
		String[] fields = trimmed.split("\\|", -1);
		if (fields.length != 7 || !"v1".equals(fields[0])) {
			throw new InvalidQrException("INVALID_QR_FORMAT: Malformed v1 QR payload");
		}
		for (int idx : new int[]{1, 4, 5}) {
			if (!EDGE_ID_PATTERN.matcher(fields[idx]).matches()) {
				throw new InvalidQrException("INVALID_QR_FORMAT: Invalid identifier in v1 QR payload");
			}
		}

		long issuedAtSec;
		long expiresAtSec;
		try {
			issuedAtSec = Long.parseLong(fields[2]);
			expiresAtSec = Long.parseLong(fields[3]);
		} catch (NumberFormatException ex) {
			throw new InvalidQrException("INVALID_QR_FORMAT: Invalid timestamps in v1 QR payload");
		}

		if (expiresAtSec <= issuedAtSec || expiresAtSec - issuedAtSec > Math.max(ttlSeconds, 30L)) {
			throw new InvalidQrException("QR_INVALID_TIMESTAMP: Invalid v1 QR validity window");
		}

		long nowSec = referenceTime.getEpochSecond();
		if (issuedAtSec > nowSec + clockSkewSeconds) {
			throw new InvalidQrException("QR_INVALID_TIMESTAMP: QR timestamp is in the future");
		}
		if (nowSec >= expiresAtSec + clockSkewSeconds) {
			throw new InvalidQrException("QR_EXPIRED: Dynamic QR token has expired");
		}

		String tokenKeyId = fields[5];
		if (!keyId.equals(tokenKeyId)) {
			throw new InvalidQrException("QR_INVALID_SIGNATURE: Unknown QR keyId");
		}

		String unsigned = String.join("|", fields[0], fields[1], fields[2], fields[3], fields[4], fields[5]);
		byte[] actualSignature;
		try {
			actualSignature = Base64.getUrlDecoder().decode(fields[6]);
		} catch (IllegalArgumentException ex) {
			throw new InvalidQrException("QR_INVALID_SIGNATURE: Invalid Dynamic QR HMAC signature");
		}

		if (actualSignature.length == 0 || !MessageDigest.isEqual(hmacBytes(unsigned), actualSignature)) {
			throw new InvalidQrException("QR_INVALID_SIGNATURE: Invalid Dynamic QR HMAC signature");
		}

		return new ParsedQrToken(fields[1], issuedAtSec * 1000L, fields[4], fields[6]);
	}

	private ParsedQrToken parseJsonOrDevToken(String trimmed) {
		if (trimmed.startsWith("{")) {
			try {
				JsonNode node = JSON_MAPPER.readTree(trimmed);
				String employeeCode = firstText(node, "employeeCode", "employeeId", "empId", "employee_id");
				if (employeeCode == null || employeeCode.isBlank()) {
					throw new InvalidQrException("INVALID_QR_FORMAT: Missing employeeId/employeeCode in QR JSON");
				}
				Long timestamp = extractLong(node, "timestamp", "ts");
				String nonce = firstText(node, "nonce", "salt");
				String signature = firstText(node, "signature", "sig");
				return new ParsedQrToken(employeeCode.trim(), timestamp, trimToNull(nonce), trimToNull(signature));
			} catch (InvalidQrException ex) {
				throw ex;
			} catch (Exception ex) {
				throw new InvalidQrException("INVALID_QR_FORMAT: Malformed QR JSON payload");
			}
		}

		if (allowUnsignedDev && PLAIN_CODE_PATTERN.matcher(trimmed).matches()) {
			return new ParsedQrToken(trimmed, null, null, null);
		}

		throw new InvalidQrException("INVALID_QR_FORMAT: Dynamic QR payload (v1 or JSON) is required");
	}

	private void validateJsonTimestamp(ParsedQrToken parsed, Instant referenceTime) {
		if (parsed.timestampMillis() == null) {
			if (!allowUnsignedDev) {
				throw new InvalidQrException("QR_MISSING_TIMESTAMP: Dynamic QR requires timestamp");
			}
			return;
		}

		long nowMillis = referenceTime.toEpochMilli();
		long ageMillis = nowMillis - parsed.timestampMillis();
		if (ageMillis > ttlMillis + clockSkewMillis) {
			throw new InvalidQrException("QR_EXPIRED: Dynamic QR token has expired");
		}
		if (parsed.timestampMillis() - nowMillis > clockSkewMillis) {
			throw new InvalidQrException("QR_INVALID_TIMESTAMP: QR timestamp is in the future");
		}
	}

	private void validateJsonSignature(ParsedQrToken parsed) {
		if (allowUnsignedDev && parsed.signature() == null) {
			return;
		}

		if (parsed.timestampMillis() == null || parsed.nonce() == null || parsed.signature() == null) {
			throw new InvalidQrException("QR_MISSING_SIGNATURE: Dynamic QR requires timestamp, nonce, and signature");
		}

		String expected = computeHmacHex(parsed.employeeCode(), parsed.timestampMillis(), parsed.nonce());
		byte[] expectedBytes = expected.toLowerCase().getBytes(StandardCharsets.UTF_8);
		byte[] actualBytes = parsed.signature().toLowerCase().getBytes(StandardCharsets.UTF_8);

		if (!MessageDigest.isEqual(expectedBytes, actualBytes)) {
			throw new InvalidQrException("QR_INVALID_SIGNATURE: Invalid Dynamic QR HMAC signature");
		}
	}

	private static String firstText(JsonNode node, String... keys) {
		for (String key : keys) {
			JsonNode child = node.get(key);
			if (child != null && child.isString()) {
				return child.asString();
			}
		}
		return null;
	}

	private static Long extractLong(JsonNode node, String... keys) {
		for (String key : keys) {
			JsonNode child = node.get(key);
			if (child == null || child.isNull()) {
				continue;
			}
			if (child.isIntegralNumber()) {
				return child.asLong();
			}
			if (child.isString() && child.asString().matches("^\\d+$")) {
				return Long.parseLong(child.asString());
			}
		}
		return null;
	}

	private static String trimToNull(String value) {
		if (value == null) {
			return null;
		}
		String trimmed = value.trim();
		return trimmed.isEmpty() ? null : trimmed;
	}
}
