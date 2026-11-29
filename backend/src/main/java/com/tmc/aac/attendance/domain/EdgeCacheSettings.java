package com.tmc.aac.attendance.domain;

/**
 * Pure domain configuration holder for Edge Kiosk cache snapshot generation.
 */
public record EdgeCacheSettings(
		String keyId,
		String hmacSecret,
		boolean includeDemoEmployees
) {

	public EdgeCacheSettings {
		keyId = (keyId != null && !keyId.isBlank()) ? keyId.trim() : "tmc-key-v1";
		hmacSecret = hmacSecret != null ? hmacSecret : "";
	}

	@Override
	public String toString() {
		return "EdgeCacheSettings[keyId=" + keyId
				+ ", hmacSecret=[REDACTED], includeDemoEmployees=" + includeDemoEmployees + "]";
	}
}
